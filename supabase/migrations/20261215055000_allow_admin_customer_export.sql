drop policy if exists "Admins can export customer profiles" on public.customer_profiles;
create policy "Admins can export customer profiles"
on public.customer_profiles for select to authenticated
using ((select public.is_admin()));
