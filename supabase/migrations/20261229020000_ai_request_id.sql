-- Client opt-in. The request id is random, never the document or a saved response.
-- Keep the existing reservation RPC, quotas, budget lock, billing and legacy clients.
alter table public.ai_runs
  add column request_hash text check (request_hash ~ '^[0-9a-f]{64}$');
create unique index ai_runs_owner_request on public.ai_runs(owner,request_hash)
  where request_hash is not null;

create function public.reserve_ai_once(p_owner uuid, p_action text, p_fingerprint text, p_request_hash text)
returns text language plpgsql security invoker set search_path = '' as $$
declare
  ticket uuid;
begin
  if p_request_hash is null or p_request_hash !~ '^[0-9a-f]{64}$' then
    raise exception 'invalid request hash';
  end if;
  -- Same transaction lock as reserve_ai/finish_ai. Do not book a second attempt.
  perform pg_advisory_xact_lock(679432189);
  if exists (select from public.ai_runs where owner=p_owner and request_hash=p_request_hash) then
    return 'duplicate_request';
  end if;
  ticket := public.reserve_ai(p_owner,p_action,p_fingerprint);
  if ticket is null then return null; end if;
  update public.ai_runs set request_hash=p_request_hash where owner=p_owner and id=ticket;
  if not found then raise exception 'reservation lost'; end if;
  return ticket::text;
end $$;

revoke execute on function public.reserve_ai_once(uuid,text,text,text) from public,anon,authenticated;
grant execute on function public.reserve_ai_once(uuid,text,text,text) to service_role;
