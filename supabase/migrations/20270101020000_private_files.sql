-- Account files v1. Storage has no client policy. Only the server writes/reads bytes.
-- Install after Storage has created its schema, or fail closed on a DB-only instance.
create function hw_flow.install_storage() returns void
language plpgsql security definer set search_path = '' as $$
begin
  if to_regclass('storage.buckets') is null then return; end if;
  insert into storage.buckets(id,name,public,file_size_limit,allowed_mime_types)
    values('hw-private-v1','hw-private-v1',false,16777216,array['application/pdf'])
    on conflict(id) do nothing;
  if not exists(select 1 from storage.buckets where id='hw-private-v1' and not public
      and file_size_limit=16777216 and allowed_mime_types=array['application/pdf']) then
    raise exception 'private_bucket_configuration';
  end if;
  -- Restrictive policies also veto unrelated permissive policies on shared storage.
  if not exists(select 1 from pg_catalog.pg_policy where polname='hw_private_v1' and
        polrelid='storage.objects'::regclass) then
    create policy hw_private_v1 on storage.objects as restrictive for all to anon,authenticated
      using (bucket_id <> 'hw-private-v1') with check (bucket_id <> 'hw-private-v1');
  end if;
end $$;
revoke all on function hw_flow.install_storage() from public,anon,authenticated,service_role;
select hw_flow.install_storage();

create table hw_flow.files (
  owner uuid not null references auth.users on delete cascade,
  document uuid not null,
  file_id uuid not null,
  object_key uuid not null default gen_random_uuid() unique,
  bytes integer not null check (bytes between 12 and 16777216),
  sha text not null check (sha ~ '^[0-9a-f]{64}$'),
  expires timestamptz not null default clock_timestamp()+interval '15 minutes',
  checked boolean not null default false,
  published boolean not null default false check (not published or checked),
  primary key(owner,file_id)
);
create index file_expiry on hw_flow.files(expires) where not published;
create table hw_flow.removals (
  object_key uuid primary key,
  due timestamptz not null
);
alter table hw_flow.files enable row level security;
alter table hw_flow.removals enable row level security;
revoke all on hw_flow.files,hw_flow.removals from public,anon,authenticated,service_role;

create function hw_flow.enqueue_removal() returns trigger
language plpgsql security definer set search_path='' as $$
begin
  -- In-flight writes are time-limited. Never reuse their random object keys.
  insert into hw_flow.removals values(old.object_key,
      clock_timestamp()+case when old.checked then interval '0' else interval '3 minutes' end);
  return old;
end $$;
create trigger file_removed after delete on hw_flow.files for each row execute function hw_flow.enqueue_removal();
create function hw_flow.remove_documents() returns trigger
language plpgsql security definer set search_path='' as $$
begin
  delete from hw_flow.files where owner=new.owner and document=new.id;
  return new;
end $$;
create trigger document_removed after update of removed on hw_flow.items
  for each row when (new.removed) execute function hw_flow.remove_documents();

create function hw_flow.attach_files() returns trigger
language plpgsql security definer set search_path='' as $$
declare refs jsonb:=new.content->'files'; affected integer;
begin
  if refs is null then return new; end if;
  if jsonb_typeof(refs)<>'array' or jsonb_array_length(refs)>12 or
     not exists(select 1 from hw_flow.items where owner=new.owner and id=new.id and kind='document' and not removed)
     then raise exception using errcode='PT400',message='invalid_files'; end if;
  update hw_flow.files set published=true where owner=new.owner and document=new.id
    and file_id::text in (select jsonb_array_elements_text(refs))
    and checked and (published or expires>clock_timestamp());
  get diagnostics affected=row_count;
  if affected<>jsonb_array_length(refs) then
    raise exception using errcode='PT409',message='file_unavailable';
  end if;
  return new;
end $$;
create trigger publish_files before insert on hw_flow.versions for each row execute function hw_flow.attach_files();
revoke all on function hw_flow.attach_files(),hw_flow.remove_documents(),hw_flow.enqueue_removal()
  from public,anon,authenticated,service_role;

create function public.hw_file(p_action text,p_input jsonb) returns jsonb
language plpgsql security definer set search_path='' as $$
declare uid uuid:=hw_ink.owner_id(); f hw_flow.files; fid uuid:=(p_input->>'file')::uuid;
  doc uuid:=(p_input->>'document')::uuid;
begin
  if fid is null or doc is null or p_input ?| array['owner','key','checked','published'] then
    raise exception using errcode='PT400',message='invalid_input'; end if;
  if p_action='stage' then
    insert into hw_flow.accounts(owner) values(uid) on conflict do nothing;
    perform 1 from hw_flow.accounts where owner=uid for update;
    if exists(select 1 from hw_flow.items where owner=uid and id=doc and (removed or kind<>'document')) then
      raise exception using errcode='PT409',message='file_unavailable'; end if;
    insert into hw_flow.files(owner,document,file_id,bytes,sha)
      values(uid,doc,fid,(p_input->>'bytes')::integer,p_input->>'sha256') on conflict(owner,file_id) do nothing;
    if (select count(*) from hw_flow.files where owner=uid and not published)>12
        or (select sum(bytes) from hw_flow.files where owner=uid)>268435456 then
      raise exception using errcode='PT413',message='storage_limit'; end if;
  elsif p_action='discard' then
    delete from hw_flow.files where owner=uid and document=doc and file_id=fid and not published;
    return jsonb_build_object('discarded',found);
  elsif p_action is distinct from 'fetch' then
    raise exception using errcode='PT400',message='invalid_input';
  end if;
  select * into f from hw_flow.files where owner=uid and document=doc and file_id=fid
    and (published or expires>clock_timestamp());
  if not found or (p_action='fetch' and not f.published) then
    raise exception using errcode='PT404',message='file_missing'; end if;
  if p_action='stage' and (f.bytes is distinct from (p_input->>'bytes')::integer
      or f.sha is distinct from p_input->>'sha256') then
    raise exception using errcode='PT409',message='file_conflict'; end if;
  return jsonb_build_object('key',f.object_key,'sha256',f.sha,'bytes',f.bytes,'checked',f.checked);
exception when invalid_text_representation or check_violation or not_null_violation or numeric_value_out_of_range then
  raise exception using errcode='PT400',message='invalid_input';
end $$;
revoke all on function public.hw_file(text,jsonb) from public,anon,service_role;
grant execute on function public.hw_file(text,jsonb) to authenticated;

create function public.hw_file_admin(p_action text,p_input jsonb) returns jsonb
language plpgsql security definer set search_path='' as $$
begin
  if p_action='check' then
    update hw_flow.files set checked=true where object_key=(p_input->>'key')::uuid
      and sha=p_input->>'sha256' and bytes=(p_input->>'bytes')::integer and expires>clock_timestamp();
    if not found then raise exception using errcode='PT409',message='file_unavailable'; end if;
  elsif p_action='collect' then
    delete from hw_flow.files where object_key in (select object_key from hw_flow.files
      where not published and expires<=clock_timestamp() order by expires limit 100 for update skip locked);
    return coalesce((select jsonb_agg(q.object_key) from (select object_key from hw_flow.removals
      where due<=clock_timestamp() order by due limit 100) q),'[]');
  elsif p_action='ack' then
    delete from hw_flow.removals where object_key=(p_input->>'key')::uuid and due<=clock_timestamp();
  else raise exception using errcode='PT400',message='invalid_input';
  end if;
  return '{"ok":true}'::jsonb;
end $$;
revoke all on function public.hw_file_admin(text,jsonb) from public,anon,authenticated;
grant execute on function public.hw_file_admin(text,jsonb) to service_role;
