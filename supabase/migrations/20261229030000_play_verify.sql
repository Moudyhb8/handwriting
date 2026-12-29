-- No products are enabled here. The server obtains the catalogue from the same
-- table checked atomically at settlement. No purchase tokens or IAM data in SQL.
alter table public.play_accounts
  add column verify_window timestamptz,
  add column verify_count integer not null default 0 check(verify_count between 0 and 12);

create function public.play_prepare(p_owner uuid, p_environment text, p_verify boolean)
returns jsonb language plpgsql security definer set search_path = '' as $$
declare
  account uuid;
  offers jsonb;
  ts timestamptz := clock_timestamp();
begin
  if p_owner is null or p_verify is null or p_environment is null
     or p_environment not in ('license-test','production') then return null; end if;
  select jsonb_agg(jsonb_build_object('productId', product, 'basePlanId', base_plan)
                   order by product, base_plan) into offers
    from public.play_offers where environment = p_environment and enabled;
  if offers is null or jsonb_array_length(offers) > 32 then return null; end if;
  account := public.play_account_id(p_owner);
  if account is null then return null; end if;
  if p_verify then
    -- Atomic per-account protection across workers. An invalid receipt also uses a check.
    update public.play_accounts
      set verify_count = case when verify_window is null or verify_window <= ts - interval '1 minute'
                              then 1 else verify_count + 1 end,
          verify_window = case when verify_window is null or verify_window <= ts - interval '1 minute'
                               then ts else verify_window end
      where owner=p_owner and (verify_count < 12 or verify_window <= ts - interval '1 minute');
    if not found then return jsonb_build_object('limited',true); end if;
  end if;
  return jsonb_build_object('account',account,'offers',offers);
end $$;

revoke all on function public.play_prepare(uuid,text,boolean) from public, anon, authenticated, service_role;
grant execute on function public.play_prepare(uuid,text,boolean) to service_role;
