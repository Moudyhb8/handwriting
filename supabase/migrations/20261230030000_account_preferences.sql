-- Provision only low-risk account preferences. No metadata can assign a role or plan.
-- Run after 20261230020000_play_notifications.sql; existing client values take priority.
alter table public.profiles
  add column created_at timestamptz not null default now(),
  add column updated_at timestamptz not null default now();
alter table public.account_settings
  add column created_at timestamptz not null default now(),
  add column updated_at timestamptz not null default now();

-- Clients can no longer choose creation times or create shadow rows.
revoke insert on public.profiles, public.account_settings from public, anon, authenticated;
drop policy profile_create on public.profiles;
drop policy settings_create on public.account_settings;

create function public.touch_account_preference() returns trigger
language plpgsql set search_path = '' as $$
begin
  new.updated_at := clock_timestamp();
  return new;
end $$;
revoke all on function public.touch_account_preference() from public, anon, authenticated, service_role;
create trigger profile_updated before update on public.profiles
  for each row execute function public.touch_account_preference();
create trigger settings_updated before update on public.account_settings
  for each row execute function public.touch_account_preference();

create function public.sync_account_preferences() returns trigger
language plpgsql security definer set search_path = '' as $$
declare
  meta jsonb := new.raw_user_meta_data;
  previous jsonb;
  label text := case when jsonb_typeof(meta->'display_name')='string'
    then left(btrim(regexp_replace(meta->>'display_name','[[:cntrl:]]','','g')),60) else '' end;
  locale text := case when meta->>'language' in ('en','de') then meta->>'language' else 'system' end;
begin
  if tg_op='UPDATE' then previous := old.raw_user_meta_data; end if;
  if tg_op='INSERT' or meta->'display_name' is distinct from previous->'display_name' then
    insert into public.profiles(id,display_name) values (new.id,label)
    on conflict(id) do update set display_name=excluded.display_name
      where public.profiles.display_name is distinct from excluded.display_name;
  end if;
  if tg_op='INSERT' or meta->'language' is distinct from previous->'language' then
    insert into public.account_settings(user_id,language) values (new.id,locale)
    on conflict(user_id) do update set language=excluded.language
      where public.account_settings.language is distinct from excluded.language;
  end if;
  return new;
end $$;
revoke all on function public.sync_account_preferences() from public, anon, authenticated, service_role;
create trigger handwriting_account_preferences after insert or update of raw_user_meta_data on auth.users
  for each row execute function public.sync_account_preferences();

insert into public.profiles(id,display_name)
select id, case when jsonb_typeof(raw_user_meta_data->'display_name')='string'
  then left(btrim(regexp_replace(raw_user_meta_data->>'display_name','[[:cntrl:]]','','g')),60) else '' end
from auth.users on conflict(id) do nothing;
insert into public.account_settings(user_id,language)
select id, case when raw_user_meta_data->>'language' in ('en','de')
  then raw_user_meta_data->>'language' else 'system' end
from auth.users on conflict(user_id) do nothing;
