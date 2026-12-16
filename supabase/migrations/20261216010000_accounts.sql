-- Account metadata only. The client may create these rows lazily.
create table public.profiles (
    id uuid primary key default auth.uid() references auth.users(id) on delete cascade,
    display_name text not null default '' check (char_length(display_name) <= 60)
);
create table public.account_settings (
    user_id uuid primary key default auth.uid() references auth.users(id) on delete cascade,
    language text not null default 'system' check (language in ('system','de','en'))
);

alter table public.profiles enable row level security;
alter table public.account_settings enable row level security;
revoke all on public.profiles, public.account_settings from public, anon, authenticated;
grant select, insert on public.profiles, public.account_settings to authenticated;
grant update (display_name) on public.profiles to authenticated;
grant update (language) on public.account_settings to authenticated;

create policy profile_read on public.profiles for select to authenticated
    using (id = (select auth.uid()));
create policy profile_create on public.profiles for insert to authenticated
    with check (id = (select auth.uid()));
create policy profile_change on public.profiles for update to authenticated
    using (id = (select auth.uid())) with check (id = (select auth.uid()));

create policy settings_read on public.account_settings for select to authenticated
    using (user_id = (select auth.uid()));
create policy settings_create on public.account_settings for insert to authenticated
    with check (user_id = (select auth.uid()));
create policy settings_change on public.account_settings for update to authenticated
    using (user_id = (select auth.uid())) with check (user_id = (select auth.uid()));
