-- Shared ZAHYA site settings and admin-only operational data.
create table if not exists public.site_data (
  key text primary key check (key in ('public', 'admin')),
  data jsonb not null default '{}'::jsonb,
  updated_at timestamptz not null default now(),
  updated_by uuid references auth.users(id) on delete set null
);

alter table public.site_data enable row level security;

drop policy if exists "Public can read public site settings" on public.site_data;
drop policy if exists "Admins can read admin site data" on public.site_data;
drop policy if exists "Admins can insert site data" on public.site_data;
drop policy if exists "Admins can update site data" on public.site_data;

create policy "Public can read public site settings"
  on public.site_data for select to anon, authenticated
  using (key = 'public');

create policy "Admins can read admin site data"
  on public.site_data for select to authenticated
  using (key = 'admin' and (select public.is_admin()));

create policy "Admins can insert site data"
  on public.site_data for insert to authenticated
  with check ((select public.is_admin()));

create policy "Admins can update site data"
  on public.site_data for update to authenticated
  using ((select public.is_admin()))
  with check ((select public.is_admin()));

grant select on public.site_data to anon, authenticated;
grant insert, update on public.site_data to authenticated;
