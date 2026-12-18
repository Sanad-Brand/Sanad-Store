-- Final security review hardening for ZAHYA.
-- Applied to the linked Supabase project during the 2026-12-18 review.

-- Only the explicit owner role is considered an owner/admin.
create or replace function public.is_admin()
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select exists (
    select 1
    from public.admin_users
    where user_id = (select auth.uid())
      and lower(coalesce(role,'')) = 'owner'
  );
$$;
revoke all on function public.is_admin() from public;
grant execute on function public.is_admin() to authenticated;

-- Staff permissions shown in the admin UI must also be enforced by RLS.
drop policy if exists "Staff with product permission can view all products" on public.products;
drop policy if exists "Staff with product permission can insert products" on public.products;
drop policy if exists "Staff with product permission can update products" on public.products;
drop policy if exists "Staff with product permission can delete products" on public.products;

create policy "Staff with product permission can view all products"
on public.products for select to authenticated
using (exists (
  select 1 from public.staff_profiles sp
  where sp.user_id = (select auth.uid()) and sp.active = true
    and 'products' = any(sp.permissions)
));

create policy "Staff with product permission can insert products"
on public.products for insert to authenticated
with check (exists (
  select 1 from public.staff_profiles sp
  where sp.user_id = (select auth.uid()) and sp.active = true
    and 'products' = any(sp.permissions)
));

create policy "Staff with product permission can update products"
on public.products for update to authenticated
using (exists (
  select 1 from public.staff_profiles sp
  where sp.user_id = (select auth.uid()) and sp.active = true
    and 'products' = any(sp.permissions)
))
with check (exists (
  select 1 from public.staff_profiles sp
  where sp.user_id = (select auth.uid()) and sp.active = true
    and 'products' = any(sp.permissions)
));

create policy "Staff with product permission can delete products"
on public.products for delete to authenticated
using (exists (
  select 1 from public.staff_profiles sp
  where sp.user_id = (select auth.uid()) and sp.active = true
    and 'products' = any(sp.permissions)
));

-- Normalize checkout phone numbers to digits only. This makes LUCKY20
-- eligibility consistent for formatted/unformatted Egyptian phone numbers.
do $do$
declare
  v_def text;
  v_old text := chr(39) || chr(92) || 's+' || chr(39);
  v_new text := chr(39) || '[^0-9]' || chr(39);
begin
  v_def := pg_get_functiondef('public.create_secure_order(jsonb)'::regprocedure);
  if position(v_old in v_def) = 0 then
    raise exception 'Expected phone-normalization pattern not found; migration stopped safely.';
  end if;
  v_def := replace(v_def, v_old, v_new);
  execute v_def;
end;
$do$;
