-- Flow v1. Metadata and compact editor state only. Never accept a client-supplied owner.
create schema hw_flow;
revoke all on schema hw_flow from public, anon, authenticated, service_role;
create table hw_flow.accounts (
  owner uuid primary key references auth.users(id) on delete cascade,
  cursor_no bigint not null default 0,
  introduction integer not null default 0,
  active_id uuid
);
create table hw_flow.items (
  owner uuid references hw_flow.accounts on delete cascade,
  id uuid,
  kind text not null check (kind in ('profile','document','sample')),
  title text not null,
  rev integer not null check (rev > 0),
  changed bigint not null,
  removed boolean not null default false,
  primary key (owner,id)
);
create index item_delta on hw_flow.items(owner,changed);
create table hw_flow.versions (
  owner uuid, id uuid, rev integer,
  title text not null,
  content jsonb not null check (jsonb_typeof(content)='object' and octet_length(content::text) between 3 and 2200000),
  saved_at timestamptz not null default clock_timestamp(),
  primary key (owner,id,rev),
  foreign key (owner,id) references hw_flow.items on delete cascade
);
create table hw_flow.operations (
  owner uuid references hw_flow.accounts on delete cascade,
  operation uuid,
  fingerprint bytea not null,
  response jsonb not null,
  primary key(owner,operation)
);
alter table hw_flow.accounts enable row level security;
alter table hw_flow.items enable row level security;
alter table hw_flow.versions enable row level security;
alter table hw_flow.operations enable row level security;
revoke all on all tables in schema hw_flow from public, anon, authenticated, service_role;

-- Only the definer can access these private tables. Reads use a consistent snapshot,
-- mutations serialize on the owning account before checking operation or revision.
create function public.hw_flow(p_action text, p_input jsonb default '{}') returns jsonb
language plpgsql security definer set search_path = '' as $$
declare
  uid uuid := hw_ink.owner_id();
  acc hw_flow.accounts;
  item hw_flow.items;
  cached hw_flow.operations;
  item_id uuid;
  op uuid;
  sig bytea;
  answer jsonb;
  after_no bigint;
  base_no integer;
  new_rev integer;
  body jsonb;
  caption text;
  typ text;
begin
  if jsonb_typeof(p_input) is distinct from 'object' or p_input ?| array['owner','ownerId','userId']
     or p_action is null or octet_length(p_input::text)>2201000 then
    raise exception using errcode='PT400', message='invalid_input';
  end if;
  if p_action='state' then
    after_no := coalesce((p_input->>'after')::bigint, -1);
    select jsonb_build_object('schema',1,'owner',uid,'cursor',coalesce(a.cursor_no,0),
      'intro',coalesce(a.introduction,0),'active',a.active_id,
      'items',coalesce((select jsonb_agg(jsonb_build_object(
        'id',i.id,'kind',i.kind,'title',i.title,'revision',i.rev,'deleted',i.removed,
        'cursor',i.changed) order by i.changed desc)
        from hw_flow.items i where i.owner=uid and
          (i.changed>after_no or after_no>a.cursor_no)), '[]'::jsonb))
      into answer from (select 1) dummy left join hw_flow.accounts a on a.owner=uid;
    return answer;
  end if;
  item_id := (p_input->>'id')::uuid;
  if p_action='review' then
    -- A dialog cannot select arbitrary material or supply its own answer context.
    -- Only one unambiguous exercise from the current revision can leave the database.
    select jsonb_build_object('id',i.id,'revision',v.rev,'taskId',p_input->>'taskId',
        'question',q->>'recognizedQuestion','answer',q->>'finalResult','steps',q->'steps',
        'formula',q->>'finalMathLatex','table',q->'table') into answer
      from hw_flow.items i join hw_flow.versions v using(owner,id)
      cross join lateral jsonb_array_elements(case
        when jsonb_typeof(v.content#>'{structure,exercises}')='array'
        then v.content#>'{structure,exercises}' else '[]'::jsonb end) q
      where i.owner=uid and i.id=item_id and i.kind='document' and not i.removed
        and v.rev=i.rev and v.rev=(p_input->>'baseRevision')::int and v.content->>'format'='note/1'
        and (coalesce(q->>'sourcePage','1') || '/' || (q->>'exerciseId'))=(p_input->>'taskId')
        and length(p_input->>'taskId') between 3 and 36
        and (select count(*)=1 from jsonb_array_elements(v.content#>'{structure,exercises}') e
             where (coalesce(e->>'sourcePage','1') || '/' || (e->>'exerciseId'))=(p_input->>'taskId'));
    if not found or octet_length(answer::text)>16000 then
      raise exception using errcode='PT409',message='revision_conflict';
    end if;
    return answer;
  end if;
  if p_action='get' then
    select jsonb_build_object('id',v.id,'kind',i.kind,'title',v.title,'revision',v.rev,
      'content',v.content,'savedAt',v.saved_at) into answer
      from hw_flow.items i join hw_flow.versions v using(owner,id)
      where i.owner=uid and i.id=item_id and not i.removed
        and v.rev=coalesce((p_input->>'revision')::integer,i.rev);
    if not found then raise exception using errcode='PT404',message='missing'; end if;
    return answer;
  end if;
  if p_action not in ('intro','put','delete','undo','activate') then
    raise exception using errcode='PT400',message='invalid_action';
  end if;
  op := (p_input->>'operation')::uuid;
  if op is null then raise exception using errcode='PT400',message='missing_operation'; end if;
  sig := sha256(convert_to(p_action || p_input::text, 'UTF8'));
  insert into hw_flow.accounts(owner) values(uid) on conflict do nothing;
  select * into strict acc from hw_flow.accounts where owner=uid for update;
  select * into cached from hw_flow.operations where owner=uid and operation=op;
  if found then
    if cached.fingerprint <> sig then
      raise exception using errcode='PT409',message='operation_reused';
    end if;
    return cached.response;
  end if;
  acc.cursor_no := acc.cursor_no+1;
  if p_action='intro' then
    acc.introduction := 1;
    answer := jsonb_build_object('intro',1);
  else
    base_no := (p_input->>'baseRevision')::integer;
    select * into item from hw_flow.items where owner=uid and id=item_id;
    if item_id is null or base_no is null or base_no<0 then
      raise exception using errcode='PT400',message='invalid_input';
    elsif item.removed then
      raise exception using errcode='PT410',message='deleted';
    elsif item.id is null and p_action<>'put' then
      raise exception using errcode='PT404',message='missing';
    elsif base_no<>coalesce(item.rev,0) then
      raise exception using errcode='PT409',message='revision_conflict';
    end if;
    new_rev := base_no + 1;
    if p_action='activate' then
      if item.kind<>'profile' or not (p_input ? 'baseActive') or
        (p_input->>'baseActive')::uuid is distinct from acc.active_id then
        raise exception using errcode='PT409',message='profile_conflict';
      end if;
      acc.active_id := item_id;
      new_rev := base_no;
    elsif p_action='delete' then
      if acc.active_id=item_id then acc.active_id:=null; end if;
      delete from hw_flow.versions where owner=uid and id=item_id;
      update hw_flow.items set removed=true, title='', rev=new_rev, changed=acc.cursor_no
        where owner=uid and id=item_id;
    else
      if p_action='undo' then
        select v.title,v.content into caption,body from hw_flow.versions v
          where v.owner=uid and v.id=item_id and v.rev=(p_input->>'revision')::integer and v.rev<base_no;
        if not found then raise exception using errcode='PT404',message='missing'; end if;
        typ:=item.kind;
      else
        caption:=btrim(p_input->>'title');
        typ:=p_input->>'kind';
        body:=p_input->'content';
        if coalesce(char_length(caption),0) not between 1 and 120 or caption ~ '[[:cntrl:]]'
          or typ is null or typ not in ('profile','document','sample')
          or (item.kind is not null and item.kind<>typ)
          or jsonb_typeof(body) is distinct from 'object' or octet_length(body::text) not between 3 and 2200000 then
          raise exception using errcode='PT400',message='invalid_input';
        end if;
      end if;
      if base_no=0 and (select count(*) from hw_flow.items where owner=uid and not removed)>=1000 then
        raise exception using errcode='PT409',message='library_full';
      end if;
      insert into hw_flow.items(owner,id,kind,title,rev,changed) values(uid,item_id,typ,caption,new_rev,acc.cursor_no)
        on conflict(owner,id) do update set title=excluded.title, rev=excluded.rev, changed=excluded.changed;
      insert into hw_flow.versions(owner,id,rev,title,content) values(uid,item_id,new_rev,caption,body);
      if p_input->'makeActive'='true'::jsonb then
        if typ<>'profile' or not (p_input ? 'baseActive') or
           (p_input->>'baseActive')::uuid is distinct from acc.active_id then
          raise exception using errcode='PT409',message='profile_conflict';
        end if;
        acc.active_id:=item_id;
      elsif typ='profile' and acc.active_id is null and base_no=0 then
        acc.active_id:=item_id;
      end if;
    end if;
    answer := jsonb_build_object('id',item_id,'revision',new_rev);
  end if;
  update hw_flow.accounts set active_id=acc.active_id,cursor_no=acc.cursor_no,
    introduction=acc.introduction where owner=uid;
  answer:=answer || jsonb_build_object('cursor',acc.cursor_no,'operation',op);
  insert into hw_flow.operations values(uid,op,sig,answer);
  return answer;
exception when invalid_text_representation or numeric_value_out_of_range then
  raise exception using errcode='PT400',message='invalid_input';
end
$$;
revoke all on function public.hw_flow(text,jsonb) from public, anon, service_role;
grant execute on function public.hw_flow(text,jsonb) to authenticated;
