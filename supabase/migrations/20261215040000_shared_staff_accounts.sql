-- ZAHYA shared staff accounts (Supabase Auth + RLS)
-- Apply this migration in the Supabase SQL Editor before deploying the frontend.
create table if not exists public.staff_profiles (
  user_id uuid primary key references auth.users(id) on delete cascade,
  username text not null,
  email text not null unique,
  role text not null default 'staff' check (role in ('staff')),
  permissions text[] not null default '{}',
  must_change_password boolean not null default true,
  active boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create unique index if not exists staff_profiles_username_lower_uq
  on public.staff_profiles (lower(username));

alter table public.staff_profiles enable row level security;

drop policy if exists "staff can read own profile" on public.staff_profiles;
create policy "staff can read own profile"
  on public.staff_profiles for select to authenticated
  using (user_id = auth.uid());

drop policy if exists "owner can read all staff profiles" on public.staff_profiles;
create policy "owner can read all staff profiles"
  on public.staff_profiles for select to authenticated
  using (coalesce(public.is_admin(), false));

-- No client-side insert/update/delete policies. Those operations are performed
-- only by the owner-verified Edge Function using the service-role key.
revoke all on public.staff_profiles from anon;
grant select on public.staff_profiles to authenticated;

-- Staff may clear only their own first-login flag after changing their Auth password.
create or replace function public.complete_staff_password_change()
returns boolean
language plpgsql
security definer
set search_path = public
as $$
begin
  update public.staff_profiles
     set must_change_password = false,
         updated_at = now()
   where user_id = auth.uid()
     and active = true;
  return found;
end;
$$;

revoke all on function public.complete_staff_password_change() from public;
grant execute on function public.complete_staff_password_change() to authenticated;
