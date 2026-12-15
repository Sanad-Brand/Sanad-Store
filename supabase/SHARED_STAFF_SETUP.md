# ZAHYA shared staff accounts setup

Staff accounts now use Supabase Auth and the shared `public.staff_profiles` table. The browser never stores staff passwords or password hashes.

## One-time Supabase setup

1. Open the Supabase project for ZAHYA.
2. Open **SQL Editor**, paste and run `supabase/migrations/20261215040000_shared_staff_accounts.sql`.
3. In **Edge Functions**, deploy a function named `staff-admin` using `supabase/functions/staff-admin/index.ts`.
4. Set these function secrets (never put the service-role key in GitHub or the website):
   - `SUPABASE_URL`
   - `SUPABASE_ANON_KEY`
   - `SUPABASE_SERVICE_ROLE_KEY`
5. Keep the existing `is_admin()` RPC owner check enabled. The owner email is currently `medoatlm83@gmail.com`.

## Staff account changes

- Create staff with a unique English username and temporary password. The Edge Function creates a private internal Supabase Auth email alias; staff do not need to provide personal email addresses.
- Staff sign in with their username and temporary password (the owner still signs in with the owner email).
- On first login, they must choose a new password. The password is changed in Supabase Auth and the shared profile flag is cleared.
- Owner password resets set the first-login flag again.
- Deleting a staff account deletes its Supabase Auth user and profile.
- Existing browser-only staff accounts are not automatically migrated. Re-create each active staff account in the owner dashboard using its username and a temporary password.

The static GitHub Pages site cannot securely create Auth users by itself; the Edge Function performs those privileged operations after verifying the signed-in owner. Do not expose the service-role key in frontend code.
