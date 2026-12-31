-- Store only the hash of the event key and the existing purchase fingerprint. Never a token.
create table public.play_notifications (
  event_hash text primary key check(event_hash ~ '^[0-9a-f]{64}$'),
  fingerprint text not null references public.play_bindings(fingerprint) on delete cascade,
  lease uuid not null unique,
  done boolean not null default false,
  deadline timestamptz not null,
  created_at timestamptz not null default clock_timestamp()
);
create index play_notifications_age on public.play_notifications(created_at);
create index play_notifications_binding on public.play_notifications(fingerprint);
alter table public.play_notifications enable row level security;
revoke all on public.play_notifications from public,anon,authenticated,service_role;

create function public.play_notice_prune()
returns void language sql security definer set search_path='' as $$
  -- A redelivery can renew the lease just before the original event ages out.
  -- Keep it through the short active check. Never reset the retention clock.
  delete from public.play_notifications
    where created_at < statement_timestamp()-interval '7 days'
      and (done or deadline <= statement_timestamp());
$$;

create function public.play_notice_begin(p_event text,p_fingerprint text,p_environment text)
returns jsonb language plpgsql security definer set search_path='' as $$
declare
  previous public.play_notifications%rowtype;
  who uuid;
  claim jsonb;
  offers jsonb;
begin
  if p_event is null or p_event !~ '^[0-9a-f]{64}$' or p_fingerprint is null or
     p_fingerprint !~ '^[0-9a-f]{64}$' then return null; end if;
  perform public.play_notice_prune();
  perform pg_advisory_xact_lock(hashtextextended(p_fingerprint,8234));
  select * into previous from public.play_notifications where event_hash=p_event for update;
  if found then
    if previous.fingerprint<>p_fingerprint then return null; end if;
    if previous.done then return to_jsonb('duplicate'::text); end if;
    if previous.deadline>clock_timestamp() then return null; end if;
  end if;
  select owner into who from public.play_bindings where fingerprint=p_fingerprint
    and environment=p_environment and status<>'revoked' for share;
  if not found or exists(select from public.play_checks where owner=who and deadline>clock_timestamp())
    then return null; end if;
  select jsonb_agg(jsonb_build_object('productId',product,'basePlanId',base_plan)) into offers
    from public.play_offers where environment=p_environment and enabled;
  if offers is null or jsonb_array_length(offers)>32 then return null; end if;
  claim:=public.play_begin(who,p_fingerprint,p_environment);
  if claim is null or claim->>'ownership'<>'same_account' then return null; end if;
  insert into public.play_notifications(event_hash,fingerprint,lease,deadline)
    values(p_event,p_fingerprint,(claim->>'ticket')::uuid,clock_timestamp()+interval '20 seconds')
    on conflict(event_hash) do update set lease=excluded.lease,deadline=excluded.deadline
    where play_notifications.fingerprint=excluded.fingerprint and not play_notifications.done;
  if not found then raise exception 'event conflict'; end if;
  return jsonb_build_object('lease',claim->>'ticket','account',claim->>'account',
    'ownership','same_account','offers',offers);
end $$;

create function public.play_notice_record(p_lease uuid,p_status text,p_product text,
  p_base_plan text,p_expires_at timestamptz,p_ack_pending boolean)
returns boolean language plpgsql security definer set search_path='' as $$
declare
  fp text;
  current_binding public.play_bindings%rowtype;
  settled boolean;
begin
  select fingerprint into fp from public.play_notifications where lease=p_lease and not done;
  if not found then return false; end if;
  perform pg_advisory_xact_lock(hashtextextended(fp,8234));
  perform 1 from public.play_notifications where lease=p_lease and not done
    and deadline>clock_timestamp() for update;
  if not found then return false; end if;
  select b.* into current_binding from public.play_bindings b
    join public.play_checks c using(fingerprint,owner,environment)
    where b.fingerprint=fp and b.status<>'revoked' and c.ticket=p_lease
      and c.deadline>clock_timestamp() for update of b,c;
  if not found then return false; end if;
  settled:=public.play_settle(current_binding.owner,fp,current_binding.environment,p_lease,
    p_status,p_product,p_base_plan,p_expires_at,p_ack_pending);
  -- play_settle returns false for a suspension even when it did suspend this binding.
  if not settled and not (p_status='inactive' and exists(
    select from public.play_bindings where fingerprint=fp and status='inactive'
  )) then return false; end if;
  if p_status is null then return false; end if;
  update public.play_notifications set done=true where lease=p_lease and not done;
  return found;
end $$;

create function public.play_notice_release(p_lease uuid)
returns boolean language plpgsql security definer set search_path='' as $$
begin
  delete from public.play_notifications where lease=p_lease and not done;
  if not found then return false; end if;
  delete from public.play_checks where ticket=p_lease;
  return true;
end $$;

revoke all on function public.play_notice_begin(text,text,text),
  public.play_notice_record(uuid,text,text,text,timestamptz,boolean),public.play_notice_release(uuid),
  public.play_notice_prune() from public,anon,authenticated,service_role;
grant execute on function public.play_notice_begin(text,text,text),
  public.play_notice_record(uuid,text,text,text,timestamptz,boolean),public.play_notice_release(uuid),
  public.play_notice_prune() to service_role;
