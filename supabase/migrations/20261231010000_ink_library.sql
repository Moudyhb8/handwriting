-- Private, immutable copies of handwriting profiles. Expose public RPCs only.
-- Installation follows 20261230040000_account_sessions.sql.
create schema hw_ink;
revoke all on schema hw_ink from public, anon, authenticated, service_role;
grant usage on schema hw_ink to authenticated;

-- This is the only elevated function. It never accepts an identity from the caller.
create function hw_ink.owner_id() returns uuid
language plpgsql stable security definer set search_path = '' as $$
declare
  subject uuid := auth.uid();
  methods jsonb := auth.jwt()->'amr';
begin
  if subject is null or not public.handwriting_session_active()
     or jsonb_typeof(methods) is distinct from 'array'
     or not exists (
       select 1 from jsonb_array_elements(methods) as m
       where m->>'method' in ('password','oauth','email/signup','email_change')
     ) or exists (
       select 1 from jsonb_array_elements(methods) as m
       where m->>'method' = 'recovery'
     ) or not exists (
       select 1 from auth.users u
       where u.id = subject and not u.is_anonymous and u.email_confirmed_at is not null
         and u.deleted_at is null and (u.banned_until is null or u.banned_until <= now())
     ) then
    raise exception using errcode = '42501', message = 'ink_sign_in_required';
  end if;
  return subject;
end
$$;
revoke all on function hw_ink.owner_id() from public, anon, authenticated, service_role;
grant execute on function hw_ink.owner_id() to authenticated;

-- A unique slot and the range check enforce the cap even with simultaneous writes.
-- Keep decoded bytes, with a maximum corresponding to 2 MiB of standard Base64.
create table hw_ink.versions (
  id uuid primary key default gen_random_uuid(),
  owner_id uuid not null default hw_ink.owner_id() references auth.users(id) on delete cascade,
  slot smallint not null check (slot between 1 and 20),
  unique(owner_id, slot),
  name text not null check (char_length(name) between 1 and 60 and name !~ '[[:cntrl:]]'
                            and name ~ '[^[:space:]]'),
  payload bytea not null check (octet_length(payload) between 1 and 1572864),
  created_at timestamptz not null default clock_timestamp()
);
alter table hw_ink.versions enable row level security;
alter table hw_ink.versions force row level security;
revoke all on hw_ink.versions from public, anon, authenticated, service_role;
grant select, insert(slot, name, payload), delete on hw_ink.versions to authenticated;
create policy ink_read on hw_ink.versions for select to authenticated
  using (owner_id = (select hw_ink.owner_id()));
create policy ink_create on hw_ink.versions for insert to authenticated
  with check (owner_id = (select hw_ink.owner_id()));
create policy ink_remove on hw_ink.versions for delete to authenticated
  using (owner_id = (select hw_ink.owner_id()));

create function public.hw_ink_list() returns jsonb
language plpgsql stable security invoker set search_path = '' as $$
declare
  caller uuid := hw_ink.owner_id();
begin
  return jsonb_build_object('items', coalesce((
    select jsonb_agg(jsonb_build_object('id', v.id, 'name', v.name, 'created_at', v.created_at)
                     order by v.created_at desc, v.id)
    from hw_ink.versions v where v.owner_id = caller
  ), '[]'::jsonb));
end
$$;

create function public.hw_ink_save(p_name text, p_payload text) returns jsonb
language plpgsql volatile security invoker set search_path = '' as $$
declare
  caller uuid := hw_ink.owner_id();
  raw bytea;
  next_slot smallint;
  new_id uuid;
begin
  if p_name is null or char_length(p_name) not between 1 and 60
     or p_name ~ '[[:cntrl:]]' or p_name !~ '[^[:space:]]'
     or p_payload is null or octet_length(p_payload) not between 4 and 2097152
     or octet_length(p_payload) % 4 <> 0 then
    raise exception using errcode = 'PT400', message = 'ink_invalid_input';
  end if;
  begin
    raw := decode(p_payload, 'base64');
  exception when data_exception then
    raise exception using errcode = 'PT400', message = 'ink_invalid_input';
  end;
  if replace(encode(raw, 'base64'), chr(10), '') <> p_payload then
    raise exception using errcode = 'PT400', message = 'ink_invalid_input';
  end if;
  perform pg_advisory_xact_lock(hashtextextended(caller::text, 16310));
  select n into next_slot from generate_series(1,20) as n
    where not exists (select 1 from hw_ink.versions v where v.owner_id = caller and v.slot = n)
    order by n limit 1;
  if next_slot is null then
    raise exception using errcode = 'PT409', message = 'ink_full';
  end if;
  insert into hw_ink.versions (slot, name, payload) values (next_slot, p_name, raw)
  returning id into new_id;
  return jsonb_build_object('id', new_id);
end
$$;

create function public.hw_ink_get(p_id uuid) returns jsonb
language plpgsql stable security invoker set search_path = '' as $$
declare
  caller uuid := hw_ink.owner_id();
  raw bytea;
begin
  select payload into raw from hw_ink.versions where owner_id = caller and id = p_id;
  if not found then
    raise exception using errcode = 'PT404', message = 'ink_not_found';
  end if;
  return jsonb_build_object('id', p_id, 'payload', replace(encode(raw, 'base64'), chr(10), ''));
end
$$;

create function public.hw_ink_delete(p_id uuid) returns jsonb
language plpgsql volatile security invoker set search_path = '' as $$
declare
  caller uuid := hw_ink.owner_id();
begin
  delete from hw_ink.versions where owner_id = caller and id = p_id;
  if not found then
    raise exception using errcode = 'PT404', message = 'ink_not_found';
  end if;
  return jsonb_build_object('deleted', true);
end
$$;

revoke all on function public.hw_ink_list(), public.hw_ink_save(text,text),
  public.hw_ink_get(uuid), public.hw_ink_delete(uuid) from public, anon, authenticated, service_role;
grant execute on function public.hw_ink_list(), public.hw_ink_save(text,text),
  public.hw_ink_get(uuid), public.hw_ink_delete(uuid) to authenticated;
