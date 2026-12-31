-- No prices, offers, or enabled plans. Activation is an explicit operator decision.
create table public.play_plans (
  environment text primary key check (environment in ('license-test','production')),
  enabled boolean not null default false,
  free_pages integer not null default 5 check (free_pages between 0 and 5),
  pro_pages integer not null default 150 check (pro_pages between free_pages and 150),
  free_profiles integer not null default 1 check (free_profiles between 1 and 5),
  pro_profiles integer not null default 5 check (pro_profiles between free_profiles and 5),
  free_pdfs integer not null default 5 check (free_pdfs >= 0),
  free_papers integer not null default 2 check (free_papers >= 1),
  free_inks integer not null default 2 check (free_inks >= 1)
);
insert into public.play_plans(environment) values ('license-test'),('production');

-- Access always joins back to a live, freshly verified, non-revoked binding.
create table public.play_delivery (
  fingerprint text primary key references public.play_bindings(fingerprint) on delete cascade,
  delivered_at timestamptz not null default clock_timestamp(),
  ack_until timestamptz
);
alter table public.play_plans enable row level security;
alter table public.play_delivery enable row level security;
revoke all on public.play_plans,public.play_delivery from public,anon,authenticated,service_role;

alter table public.ai_runs
  add column quota_environment text references public.play_plans(environment),
  add column quota_pages smallint,
  add constraint page_context check (
    (quota_environment is null and quota_pages is null) or
    (action='homework' and quota_environment is not null and quota_pages is not null and quota_pages between 1 and 6)
  );
create index ai_page_month on public.ai_runs(owner, quota_environment, budget_day) where quota_environment is not null;

create function public.play_deliver(p_owner uuid,p_environment text,p_fingerprint text)
returns boolean language plpgsql security definer set search_path='' as $$
begin
  if p_fingerprint is null or p_fingerprint !~ '^[a-f0-9]{64}$' then return false; end if;
  perform pg_advisory_xact_lock(hashtextextended(p_fingerprint,8234));
  perform 1 from public.play_bindings b
    join public.play_offers o using(environment,product,base_plan)
    join public.play_plans p using(environment)
    where b.fingerprint=p_fingerprint and b.owner=p_owner and b.environment=p_environment
      and o.enabled and p.enabled and b.expires_at>clock_timestamp()
      and b.verified_at>clock_timestamp()-interval '30 seconds'
      and (b.status='active' or (not b.ack_pending and b.status in ('grace','canceled')))
    for share of b,o,p;
  if not found then return false; end if;
  insert into public.play_delivery(fingerprint) values(p_fingerprint) on conflict do nothing;
  return true;
end $$;

-- Pending access is time-bound to the first actual delivery. Restore cannot extend this deadline.
create function public.play_entitlement(p_owner uuid,p_environment text)
returns jsonb language plpgsql security definer set search_path='' as $$
declare
  plan public.play_plans%rowtype;
  paid boolean;
  spent integer;
  cap integer;
  today date := (now() at time zone 'UTC')::date;
begin
  select * into plan from public.play_plans where enabled and environment=p_environment;
  if not found or p_owner is null or not exists(select from auth.users where id=p_owner) then return null; end if;
  select exists(
    select 1 from public.play_bindings b join public.play_offers o using(environment,product,base_plan)
      join public.play_delivery d using(fingerprint)
      where b.owner=p_owner and b.environment=p_environment and o.enabled
        and b.status in ('active','grace','canceled') and b.expires_at>clock_timestamp()
        and b.verified_at>clock_timestamp()-interval '24 hours'
        and (not b.ack_pending or (b.status='active' and d.delivered_at>clock_timestamp()-interval '24 hours'))
  ) into paid;
  select coalesce(sum(quota_pages),0) into spent from public.ai_runs
    where owner=p_owner and quota_environment=p_environment
      and budget_day between date_trunc('month',today::timestamp)::date and today
      and (state='completed' or (state='reserved' and created_at > now()-interval '15 minutes'));
  cap := case when paid then plan.pro_pages else plan.free_pages end;
  return jsonb_build_object(
    'plan',case when paid then 'pro' else 'free' end,
    'pages',cap,'remaining',greatest(cap-spent,0),
    'profiles',case when paid then plan.pro_profiles else plan.free_profiles end,
    'localPdfs',case when not paid then plan.free_pdfs end,
    'paper',case when not paid then plan.free_papers end,
    'ink',case when not paid then plan.free_inks end,
    'advanced',paid,'export',true,'ads',false
  );
end $$;

create function public.play_reserve_ack(p_owner uuid,p_environment text,p_fingerprint text,
  p_product text,p_base_plan text,p_expires_at timestamptz)
returns boolean language plpgsql security definer set search_path='' as $$
begin
  if p_fingerprint is null or p_fingerprint !~ '^[a-f0-9]{64}$' then return false; end if;
  perform pg_advisory_xact_lock(hashtextextended(p_fingerprint,8234));
  perform 1 from public.play_bindings b
    join public.play_offers o using(environment,product,base_plan)
    join public.play_plans p using(environment)
    where b.owner=p_owner and b.environment=p_environment and b.fingerprint=p_fingerprint
      and b.product=p_product and b.base_plan=p_base_plan and o.enabled and p.enabled
      and b.status='active' and b.ack_pending and b.expires_at=p_expires_at and b.expires_at>clock_timestamp()
      and b.verified_at>clock_timestamp()-interval '30 seconds' for share of b,o,p;
  if not found then return false; end if;
  update public.play_delivery set ack_until=clock_timestamp()+interval '45 seconds'
    where fingerprint=p_fingerprint and delivered_at>clock_timestamp()-interval '24 hours'
      and (ack_until is null or ack_until<=clock_timestamp());
  return found;
end $$;

-- The Edge Function supplies the parsed page count, never a client claim or a price.
-- Retain all original cost, rate and concurrency checks and share their transaction lock.
create function public.reserve_homework(p_owner uuid,p_environment text,p_pages integer,
  p_fingerprint text,p_request_hash text)
returns text language plpgsql security definer set search_path='' as $$
declare
  rights jsonb;
  ticket text;
begin
  if p_pages is null or p_pages not between 1 and 6 or p_fingerprint is null
     or p_fingerprint !~ '^[a-f0-9]{64}$' then return null; end if;
  perform pg_advisory_xact_lock(679432189);
  if p_request_hash is not null and exists(
    select from public.ai_runs where owner=p_owner and request_hash=p_request_hash
  ) then return 'duplicate_request'; end if;
  rights := public.play_entitlement(p_owner,p_environment);
  if rights is null then return 'not_ready'; end if;
  if (rights->>'remaining')::integer < p_pages then return null; end if;
  if p_request_hash is null then
    ticket := public.reserve_ai(p_owner,'homework',p_fingerprint)::text;
  else
    ticket := public.reserve_ai_once(p_owner,'homework',p_fingerprint,p_request_hash);
  end if;
  if ticket is null or ticket='duplicate_request' then return ticket; end if;
  update public.ai_runs set quota_pages=p_pages,quota_environment=p_environment
    where id=ticket::uuid and owner=p_owner;
  if not found then raise exception 'reservation lost'; end if;
  return ticket;
end $$;

revoke all on function public.play_deliver(uuid,text,text),public.play_entitlement(uuid,text),
  public.play_reserve_ack(uuid,text,text,text,text,timestamptz),
  public.reserve_homework(uuid,text,integer,text,text) from public,anon,authenticated,service_role;
grant execute on function public.play_deliver(uuid,text,text),public.play_entitlement(uuid,text),
  public.play_reserve_ack(uuid,text,text,text,text,timestamptz),
  public.reserve_homework(uuid,text,integer,text,text) to service_role;
