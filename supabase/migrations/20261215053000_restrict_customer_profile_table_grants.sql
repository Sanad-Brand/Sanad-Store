revoke all privileges on table public.customer_profiles from anon, authenticated;
grant select, insert, update on table public.customer_profiles to authenticated;
