-- Helpers for monthly renewal and account deletion.
-- Apply after 001_initial_schema.sql

create or replace function public.renew_monthly_allowance(target_user uuid)
returns void
language plpgsql
security definer
as $$
declare
  allowance int;
begin
  select monthly_page_allowance into allowance
  from public.subscriptions
  where user_id = target_user;

  if allowance is null then
    return;
  end if;

  update public.subscriptions
  set pages_remaining = allowance,
      updated_at = now()
  where user_id = target_user;
end;
$$;

create or replace function public.delete_user_data(target_user uuid)
returns void
language plpgsql
security definer
as $$
begin
  if auth.uid() is distinct from target_user then
    raise exception 'not allowed';
  end if;

  delete from public.export_records where user_id = target_user;
  delete from public.usage_events where user_id = target_user;
  delete from public.ai_requests where user_id = target_user;
  delete from public.document_pages
    where document_id in (select id from public.documents where user_id = target_user);
  delete from public.documents where user_id = target_user;
  delete from public.handwriting_profiles where user_id = target_user;
  delete from public.subscriptions where user_id = target_user;
  delete from public.profiles where id = target_user;
end;
$$;

grant execute on function public.renew_monthly_allowance(uuid) to service_role;
grant execute on function public.delete_user_data(uuid) to authenticated;
