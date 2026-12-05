-- HandScript initial schema
-- Apply with Supabase CLI or SQL editor after project creation.

create extension if not exists "pgcrypto";

create table if not exists public.profiles (
    id uuid primary key references auth.users (id) on delete cascade,
    display_name text,
    locale text default 'de-DE',
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create table if not exists public.handwriting_profiles (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references public.profiles (id) on delete cascade,
    name text not null,
    payload jsonb not null,
    schema_version int not null default 1,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create index if not exists handwriting_profiles_user_id_idx
    on public.handwriting_profiles (user_id);

create table if not exists public.documents (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references public.profiles (id) on delete cascade,
    title text not null,
    source_type text not null check (source_type in ('camera', 'image', 'pdf', 'manual', 'share')),
    status text not null default 'draft',
    content jsonb not null default '{}'::jsonb,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create index if not exists documents_user_id_idx on public.documents (user_id);

create table if not exists public.document_pages (
    id uuid primary key default gen_random_uuid(),
    document_id uuid not null references public.documents (id) on delete cascade,
    page_index int not null,
    render_seed bigint,
    payload jsonb not null default '{}'::jsonb,
    unique (document_id, page_index)
);

create table if not exists public.ai_requests (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references public.profiles (id) on delete cascade,
    document_id uuid references public.documents (id) on delete set null,
    idempotency_key text not null,
    model text,
    input_tokens int,
    output_tokens int,
    estimated_cost_eur numeric(10, 6),
    status text not null default 'pending',
    response jsonb,
    created_at timestamptz not null default now(),
    unique (user_id, idempotency_key)
);

create table if not exists public.usage_events (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references public.profiles (id) on delete cascade,
    event_type text not null,
    pages_delta int not null default 0,
    metadata jsonb not null default '{}'::jsonb,
    created_at timestamptz not null default now()
);

create table if not exists public.subscriptions (
    user_id uuid primary key references public.profiles (id) on delete cascade,
    entitlement text not null default 'free',
    provider text,
    provider_customer_id text,
    status text not null default 'inactive',
    current_period_end timestamptz,
    monthly_page_allowance int not null default 0,
    pages_remaining int not null default 0,
    updated_at timestamptz not null default now()
);

create table if not exists public.export_records (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references public.profiles (id) on delete cascade,
    document_id uuid references public.documents (id) on delete set null,
    page_count int not null,
    storage_path text,
    created_at timestamptz not null default now()
);

alter table public.profiles enable row level security;
alter table public.handwriting_profiles enable row level security;
alter table public.documents enable row level security;
alter table public.document_pages enable row level security;
alter table public.ai_requests enable row level security;
alter table public.usage_events enable row level security;
alter table public.subscriptions enable row level security;
alter table public.export_records enable row level security;

create policy "profiles_own" on public.profiles
    for all using (auth.uid() = id) with check (auth.uid() = id);

create policy "handwriting_own" on public.handwriting_profiles
    for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

create policy "documents_own" on public.documents
    for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

create policy "document_pages_own" on public.document_pages
    for all using (
        exists (
            select 1 from public.documents d
            where d.id = document_id and d.user_id = auth.uid()
        )
    )
    with check (
        exists (
            select 1 from public.documents d
            where d.id = document_id and d.user_id = auth.uid()
        )
    );

create policy "ai_requests_own" on public.ai_requests
    for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

create policy "usage_own" on public.usage_events
    for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

create policy "subscriptions_own" on public.subscriptions
    for select using (auth.uid() = user_id);

create policy "exports_own" on public.export_records
    for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
as $$
begin
    insert into public.profiles (id, display_name)
    values (new.id, coalesce(new.raw_user_meta_data->>'display_name', new.email));
    insert into public.subscriptions (user_id, entitlement, status, monthly_page_allowance, pages_remaining)
    values (new.id, 'free', 'active', 3, 3);
    return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
    after insert on auth.users
    for each row execute function public.handle_new_user();
