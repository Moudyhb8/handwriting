-- Metadata only. Clients cannot reserve quota, inspect other users or insert arbitrary reports.
create table public.ai_usage (
  owner uuid primary key references auth.users(id) on delete cascade,
  window_start timestamptz not null default now(),
  attempts integer not null default 0,
  last_call timestamptz
);
create table public.ai_runs (
  id uuid primary key default gen_random_uuid(),
  owner uuid not null references auth.users(id) on delete cascade,
  action text not null check (action in ('homework','handwriting')),
  created_at timestamptz not null default now()
);
create index ai_runs_owner on public.ai_runs(owner);
create table public.ai_reports (
  run_id uuid primary key references public.ai_runs(id) on delete cascade,
  category text not null check (category in ('harm','offensive','privacy','misleading','other')),
  created_at timestamptz not null default now(),
  reviewed_at timestamptz
);
alter table public.ai_usage enable row level security;
alter table public.ai_runs enable row level security;
alter table public.ai_reports enable row level security;
revoke all on public.ai_usage, public.ai_runs, public.ai_reports from public, anon, authenticated;
grant select,insert,update on public.ai_usage,public.ai_runs,public.ai_reports to service_role;

-- Monetary amounts are micro-USD. Keep anonymous daily totals after account deletion.
create table public.ai_budget (
  singleton boolean primary key default true check(singleton),
  enabled boolean not null default true,
  daily_limit bigint not null check(daily_limit >= 0),
  monthly_limit bigint not null check(monthly_limit >= 0),
  parallel_limit integer not null check(parallel_limit between 1 and 20)
);
insert into public.ai_budget (daily_limit,monthly_limit,parallel_limit) values(1000000,5000000,2);
create table public.ai_daily_cost (
  day date primary key,
  committed bigint not null check(committed >= 0)
);
alter table public.ai_budget enable row level security;
alter table public.ai_daily_cost enable row level security;
revoke all on public.ai_budget,public.ai_daily_cost from public,anon,authenticated,service_role;
grant select on public.ai_budget to service_role;
grant select,insert,update on public.ai_daily_cost to service_role;
alter table public.ai_runs
  add column fingerprint text not null,
  add column budget_day date not null,
  add column state text not null default 'reserved' check(state in ('reserved','completed','uncertain')),
  add column input_tokens integer,
  add column output_tokens integer,
  add column committed bigint not null default 400000;
create index ai_runs_active on public.ai_runs(created_at) where state='reserved';
create index ai_runs_duplicate on public.ai_runs(owner,fingerprint,created_at);

create function public.reserve_ai(p_owner uuid, p_action text, p_fingerprint text) returns uuid
language plpgsql security invoker set search_path = '' as $$
declare
  ticket uuid;
  limits public.ai_budget%rowtype;
  today date := (now() at time zone 'UTC')::date;
  reserve constant integer := 400000;
begin
  if p_fingerprint !~ '^[a-f0-9]{64}$' then raise exception 'invalid fingerprint'; end if;
  perform pg_advisory_xact_lock(679432189);
  select * into strict limits from public.ai_budget;
  if not limits.enabled then return null; end if;
  if exists(select from public.ai_runs where owner=p_owner and fingerprint=p_fingerprint
      and created_at > now()-interval '10 minutes') then return null; end if;
  if (select count(*) from public.ai_runs where state='reserved' and created_at>now()-interval '15 minutes')
      >=limits.parallel_limit or exists(select from public.ai_runs where owner=p_owner
      and state='reserved' and created_at>now()-interval '15 minutes') then return null; end if;
  if coalesce((select committed from public.ai_daily_cost where day=today),0)+reserve > limits.daily_limit
     or (select coalesce(sum(committed),0) from public.ai_daily_cost where day between
       date_trunc('month',today::timestamp)::date and today)+reserve > limits.monthly_limit then return null; end if;
  insert into public.ai_usage(owner) values (p_owner) on conflict do nothing;
  update public.ai_usage
  set attempts = case when window_start <= now()-interval '24 hours' then 1 else attempts+1 end,
      window_start = case when window_start <= now()-interval '24 hours' then now() else window_start end,
      last_call = now()
  where owner = p_owner and (last_call is null or last_call <= now()-interval '5 seconds')
    and (attempts < 20 or window_start <= now()-interval '24 hours');
  if not found then return null; end if;
  insert into public.ai_daily_cost values(today,reserve)
    on conflict(day) do update set committed=public.ai_daily_cost.committed+excluded.committed;
  insert into public.ai_runs(owner,action,fingerprint,budget_day) values(p_owner,p_action,p_fingerprint,today) returning id into ticket;
  return ticket;
end $$;

create function public.finish_ai(p_owner uuid,p_run uuid,p_input integer,p_output integer,p_completed boolean)
returns boolean language plpgsql security invoker set search_path='' as $$
declare r public.ai_runs%rowtype; cost bigint;
begin
  perform pg_advisory_xact_lock(679432189);
  select * into r from public.ai_runs where id=p_run and owner=p_owner and state='reserved' for update;
  if not found then return false; end if;
  -- Round up. Allow long context, cache writes and regional premium for all tokens.
  cost:=case when p_input between 1 and 1050000 and p_output between 0 and 12000
    then ceil((p_input*0.25 + p_output*0.75)*1.10)::bigint else r.committed end;
  update public.ai_daily_cost set committed=committed-r.committed+cost where day=r.budget_day;
  update public.ai_runs set input_tokens=p_input,output_tokens=p_output,committed=cost,
    state=case when p_completed then 'completed' else 'uncertain' end where id=r.id;
  return true;
end $$;

create function public.flag_ai(p_owner uuid,p_run uuid,p_category text) returns boolean
language plpgsql security invoker set search_path = '' as $$
begin
  if not exists (select 1 from public.ai_runs where id=p_run and owner=p_owner) then return false; end if;
  insert into public.ai_reports(run_id,category) values(p_run,p_category) on conflict do nothing;
  return true;
end $$;
revoke execute on function public.finish_ai(uuid,uuid,integer,integer,boolean), public.reserve_ai(uuid,text,text), public.flag_ai(uuid,uuid,text) from public,anon,authenticated;
grant execute on function public.finish_ai(uuid,uuid,integer,integer,boolean), public.reserve_ai(uuid,text,text), public.flag_ai(uuid,uuid,text) to service_role;
