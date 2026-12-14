create extension if not exists pgcrypto;

create table if not exists public.admin_email_otp_challenges (
  id uuid primary key default gen_random_uuid(),
  email text not null,
  code_hash text not null,
  created_at timestamptz not null default now(),
  expires_at timestamptz not null,
  attempts integer not null default 0,
  used_at timestamptz
);

create index if not exists admin_email_otp_email_created_idx
  on public.admin_email_otp_challenges (email, created_at desc);

alter table public.admin_email_otp_challenges enable row level security;
revoke all on public.admin_email_otp_challenges from anon, authenticated;
grant all on public.admin_email_otp_challenges to service_role;

create or replace function public.consume_admin_email_otp(
  p_id uuid, p_email text, p_code_hash text
) returns boolean
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_row public.admin_email_otp_challenges%rowtype;
begin
  select * into v_row
  from public.admin_email_otp_challenges
  where id = p_id and email = lower(p_email)
  for update;

  if not found or v_row.used_at is not null
     or v_row.expires_at <= now() or v_row.attempts >= 5 then
    return false;
  end if;

  if v_row.code_hash <> p_code_hash then
    update public.admin_email_otp_challenges
      set attempts = attempts + 1 where id = p_id;
    return false;
  end if;

  update public.admin_email_otp_challenges
    set used_at = now() where id = p_id;
  return true;
end;
$$;

revoke all on function public.consume_admin_email_otp(uuid,text,text) from public, anon, authenticated;
grant execute on function public.consume_admin_email_otp(uuid,text,text) to service_role;
