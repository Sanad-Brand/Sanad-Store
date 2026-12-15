-- The staff-admin Edge Function uses the service_role client to create,
-- update and remove staff_profiles after managing Auth users.
grant select, insert, update, delete on table public.staff_profiles to service_role;
