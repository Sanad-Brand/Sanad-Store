create table if not exists public.customer_profiles (
  user_id uuid primary key references auth.users(id) on delete cascade,
  full_name text not null,
  email text not null unique,
  phone text not null,
  date_of_birth date,
  gender text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
alter table public.customer_profiles enable row level security;
revoke all on public.customer_profiles from anon;
grant select, insert, update on public.customer_profiles to authenticated;
drop policy if exists "Customers can read own profile" on public.customer_profiles;
drop policy if exists "Customers can create own profile" on public.customer_profiles;
drop policy if exists "Customers can update own profile" on public.customer_profiles;
create policy "Customers can read own profile" on public.customer_profiles for select to authenticated
  using ((select auth.uid()) = user_id);
create policy "Customers can create own profile" on public.customer_profiles for insert to authenticated
  with check ((select auth.uid()) = user_id);
create policy "Customers can update own profile" on public.customer_profiles for update to authenticated
  using ((select auth.uid()) = user_id) with check ((select auth.uid()) = user_id);
drop policy if exists "Customers can view their own orders" on public.orders;
drop policy if exists "Customers can update their own pending orders" on public.orders;
create policy "Customers can view their own orders" on public.orders for select to authenticated
  using ((data ->> 'customerEmail') = ((select auth.jwt()) ->> 'email')
    and (data ->> 'customerEmail') is not null and (data ->> 'customerEmail') <> 'guest@zahya.com');
create policy "Customers can update their own pending orders" on public.orders for update to authenticated
  using ((data ->> 'customerEmail') = ((select auth.jwt()) ->> 'email')
    and status = 'قيد المراجعة' and created_at >= now() - interval '24 hours')
  with check ((data ->> 'customerEmail') = ((select auth.jwt()) ->> 'email')
    and status = 'قيد المراجعة');
