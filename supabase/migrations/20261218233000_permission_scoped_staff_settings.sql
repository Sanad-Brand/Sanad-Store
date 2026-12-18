-- Allow staff to update only public settings sections covered by their profile permissions.
-- The function performs an atomic JSONB section update and never grants direct site_data writes.
create or replace function public.staff_update_public_section(p_section text, p_data jsonb)
returns boolean
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_uid uuid := (select auth.uid());
  v_permission text;
begin
  if v_uid is null then
    raise exception 'Authentication required' using errcode='42501';
  end if;
  if p_section not in ('branding','social','promoCodes','luckyConfig') then
    raise exception 'Unsupported public settings section' using errcode='22023';
  end if;
  v_permission := case
    when p_section in ('promoCodes','luckyConfig') then 'promos'
    else p_section
  end;
  if not exists (
    select 1 from public.staff_profiles sp
    where sp.user_id = v_uid and sp.active = true
      and v_permission = any(sp.permissions)
  ) then
    raise exception 'Staff permission denied' using errcode='42501';
  end if;
  if p_section in ('branding','social','luckyConfig')
     and jsonb_typeof(p_data) <> 'object' then
    raise exception 'Settings section must be a JSON object' using errcode='22023';
  end if;
  if p_section = 'promoCodes' and jsonb_typeof(p_data) <> 'array' then
    raise exception 'Promo codes must be a JSON array' using errcode='22023';
  end if;
  if p_section = 'promoCodes' and jsonb_array_length(p_data) > 100 then
    raise exception 'Too many promo codes' using errcode='22023';
  end if;
  update public.site_data
     set data = jsonb_set(coalesce(data,'{}'::jsonb), array[p_section], p_data, true),
         updated_at = now(),
         updated_by = v_uid
   where key = 'public';
  if not found then
    raise exception 'Public site settings row is missing' using errcode='P0002';
  end if;
  return true;
end;
$$;
revoke all on function public.staff_update_public_section(text,jsonb) from public;
grant execute on function public.staff_update_public_section(text,jsonb) to authenticated;
