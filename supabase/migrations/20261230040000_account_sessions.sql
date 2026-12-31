-- Functions inspect only the authenticated caller. PostgREST supplies verified JWT claims.
create function public.handwriting_session_active() returns boolean
language plpgsql stable security definer set search_path = '' as $$
begin
  return exists(
    select 1 from auth.sessions s
    where s.user_id=auth.uid() and s.id=(auth.jwt()->>'session_id')::uuid
      and (s.not_after is null or s.not_after>now())
  );
end $$;
revoke all on function public.handwriting_session_active() from public, anon, authenticated, service_role;
grant execute on function public.handwriting_session_active() to authenticated;

-- Keep the existing owner policies. A logout must close direct table access too.
create policy profile_live_session on public.profiles as restrictive to authenticated
  using ((select public.handwriting_session_active()))
  with check ((select public.handwriting_session_active()));
create policy settings_live_session on public.account_settings as restrictive to authenticated
  using ((select public.handwriting_session_active()))
  with check ((select public.handwriting_session_active()));

-- A refresh changes iat but cannot make the original authentication recent.
-- Return the checked identity, never an id from an app-supplied argument.
create function public.handwriting_delete_identity() returns uuid
language plpgsql stable security definer set search_path = '' as $$
declare
  methods jsonb := auth.jwt()->'amr';
begin
  if jsonb_typeof(methods) is distinct from 'array' or not public.handwriting_session_active() then
    return null;
  end if;
  if exists(
    select 1 from jsonb_array_elements(methods) as m
    where m->>'method' in ('password','oauth')
      and jsonb_typeof(m->'timestamp')='number'
      and (m->>'timestamp')::numeric between extract(epoch from now())-300 and extract(epoch from now())+5
  ) then return auth.uid(); end if;
  return null;
end $$;
revoke all on function public.handwriting_delete_identity() from public, anon, authenticated, service_role;
grant execute on function public.handwriting_delete_identity() to authenticated;
