-- Staged adapter only. No products enabled, no effect on reserve_ai or user-facing entitlements.
-- Credentials and purchase tokens must never enter RPCs. The server sends a SHA-256 fingerprint.
create table public.play_offers (
  environment text not null check (environment in ('license-test','production')),
  product text not null check (char_length(product) between 1 and 150),
  base_plan text not null check (char_length(base_plan) between 1 and 150),
  enabled boolean not null default false,
  primary key (environment, product, base_plan)
);

create table public.play_accounts (
  owner uuid primary key references auth.users(id) on delete cascade,
  opaque_id uuid unique not null default gen_random_uuid()
);

-- At most one in-flight verification per account. A newer check supersedes an older response.
create table public.play_checks (
  owner uuid primary key references public.play_accounts(owner) on delete cascade,
  fingerprint text not null check (fingerprint ~ '^[0-9a-f]{64}$'),
  environment text not null check (environment in ('license-test','production')),
  ticket uuid unique not null,
  deadline timestamptz not null
);
create index play_checks_fingerprint on public.play_checks(fingerprint);

-- A purchase fingerprint is unique across products, environments and accounts.
create table public.play_bindings (
  fingerprint text primary key check (fingerprint ~ '^[0-9a-f]{64}$'),
  owner uuid not null references public.play_accounts(owner) on delete cascade,
  environment text not null,
  product text not null,
  base_plan text not null,
  status text not null check (status in ('active','grace','canceled','inactive','revoked')),
  expires_at timestamptz not null check (isfinite(expires_at)),
  verified_at timestamptz not null,
  ack_pending boolean not null,
  foreign key (environment, product, base_plan)
    references public.play_offers(environment, product, base_plan)
);
create index play_bindings_owner on public.play_bindings(owner);

alter table public.play_offers enable row level security;
alter table public.play_accounts enable row level security;
alter table public.play_checks enable row level security;
alter table public.play_bindings enable row level security;
revoke all on public.play_offers, public.play_accounts, public.play_checks, public.play_bindings
  from public, anon, authenticated, service_role;

-- Trusted service only. The caller must authenticate the user and obtain this mapping before checkout.
create function public.play_account_id(p_owner uuid)
returns uuid language plpgsql security definer set search_path = '' as $$
begin
  insert into public.play_accounts(owner) values (p_owner) on conflict (owner) do nothing;
  return (select opaque_id from public.play_accounts where owner = p_owner);
end $$;

create function public.play_begin(p_owner uuid, p_fingerprint text, p_environment text)
returns jsonb language plpgsql security definer set search_path = '' as $$
declare account_id uuid; nonce uuid := gen_random_uuid(); existing public.play_bindings%rowtype;
begin
  if p_fingerprint is null or p_fingerprint !~ '^[0-9a-f]{64}$' or
     not exists(select from public.play_offers where environment = p_environment and enabled)
     then return null; end if;
  select opaque_id into account_id from public.play_accounts where owner = p_owner for key share;
  if not found then return null; end if;
  perform pg_advisory_xact_lock(hashtextextended(p_fingerprint, 8234));
  select * into existing from public.play_bindings where fingerprint = p_fingerprint;
  if found and (existing.owner <> p_owner or existing.environment <> p_environment or
                existing.status = 'revoked') then return null; end if;
  insert into public.play_checks(owner, fingerprint, environment, ticket, deadline)
    values (p_owner, p_fingerprint, p_environment, nonce, clock_timestamp() + interval '30 seconds')
    on conflict (owner) do update set fingerprint = excluded.fingerprint, environment = excluded.environment,
      ticket = excluded.ticket, deadline = excluded.deadline;
  return jsonb_build_object('ticket', nonce, 'account', account_id,
    'ownership', case when existing.owner is null then 'unclaimed' else 'same_account' end);
end $$;

-- The ticket belongs to the exact lookup above. The server passes verified purchase data, never app JSON.
create function public.play_settle(p_owner uuid, p_fingerprint text, p_environment text, p_ticket uuid,
  p_status text, p_product text, p_base_plan text, p_expires_at timestamptz, p_ack_pending boolean)
returns boolean language plpgsql security definer set search_path = '' as $$
declare until_time timestamptz;
begin
  if p_fingerprint is null or p_fingerprint !~ '^[0-9a-f]{64}$' then return false; end if;
  perform pg_advisory_xact_lock(hashtextextended(p_fingerprint, 8234));
  delete from public.play_checks where owner = p_owner and fingerprint = p_fingerprint
    and ticket = p_ticket and environment = p_environment returning deadline into until_time;
  if not found or until_time <= clock_timestamp() then return false; end if;

  -- A verified inactive subscription suspends an existing binding. A failed lookup only spends the ticket.
  if p_status = 'inactive' then
    update public.play_bindings set status = 'inactive', ack_pending = false, verified_at = clock_timestamp()
      where fingerprint = p_fingerprint and environment = p_environment and owner = p_owner and status <> 'revoked';
    return false;
  end if;
  if p_status is null or p_status not in ('active','grace','canceled') or p_ack_pending is null or
     p_expires_at is null or not isfinite(p_expires_at) or p_expires_at <= clock_timestamp() then
    return false;
  end if;
  perform 1 from public.play_offers where environment = p_environment and product = p_product
    and base_plan = p_base_plan and enabled for share;
  if not found or until_time <= clock_timestamp() or p_expires_at <= clock_timestamp() then return false; end if;

  insert into public.play_bindings as b
      (owner, fingerprint, environment, product, base_plan, status, expires_at, ack_pending, verified_at)
    values (p_owner, p_fingerprint, p_environment, p_product, p_base_plan, p_status,
      p_expires_at, p_ack_pending, clock_timestamp())
    on conflict (fingerprint) do update set status = excluded.status, expires_at = excluded.expires_at,
      verified_at = excluded.verified_at, ack_pending = excluded.ack_pending
    where b.owner = excluded.owner and b.environment = excluded.environment
      and b.product = excluded.product and b.base_plan = excluded.base_plan and b.status <> 'revoked';
  return found;
end $$;

-- Only an independently confirmed revocation of this purchase should trigger this RPC.
-- A refund notification or an upstream outage by itself is insufficient.
create function public.play_revoke(p_owner uuid, p_fingerprint text, p_environment text)
returns boolean language plpgsql security definer set search_path = '' as $$
begin
  if p_fingerprint is null or p_fingerprint !~ '^[0-9a-f]{64}$' then return false; end if;
  perform pg_advisory_xact_lock(hashtextextended(p_fingerprint, 8234));
  delete from public.play_checks where owner = p_owner and fingerprint = p_fingerprint
    and environment = p_environment;
  update public.play_bindings set status = 'revoked', ack_pending = false, verified_at = clock_timestamp()
    where owner = p_owner and fingerprint = p_fingerprint and environment = p_environment;
  return found;
end $$;

-- Internal validation only. Unacknowledged, expired or stale rows never constitute a ready purchase.
create function public.play_binding_current(p_owner uuid, p_environment text)
returns boolean language sql volatile security definer set search_path = '' as $$
  select exists (
    select from public.play_bindings b join public.play_offers o using (environment, product, base_plan)
      where b.owner = p_owner and b.environment = p_environment and o.enabled
      and b.status in ('active','grace','canceled') and not b.ack_pending
      and b.expires_at > clock_timestamp() and b.verified_at > clock_timestamp() - interval '24 hours'
  )
$$;

revoke all on function public.play_account_id(uuid), public.play_begin(uuid,text,text),
  public.play_settle(uuid,text,text,uuid,text,text,text,timestamptz,boolean),
  public.play_revoke(uuid,text,text), public.play_binding_current(uuid,text)
  from public, anon, authenticated, service_role;
grant execute on function public.play_account_id(uuid), public.play_begin(uuid,text,text),
  public.play_settle(uuid,text,text,uuid,text,text,text,timestamptz,boolean),
  public.play_revoke(uuid,text,text), public.play_binding_current(uuid,text)
  to service_role;
