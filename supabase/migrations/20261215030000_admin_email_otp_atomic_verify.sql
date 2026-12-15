-- ZAHYA admin OTP: atomic, one-time verification for the schema already created.
-- Expected columns: id, user_id, otp_hash, expires_at, attempts, consumed_at, created_at.

create or replace function public.consume_admin_email_otp(
  p_id uuid,
  p_user_id uuid,
  p_otp_hash text
) returns boolean
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_row public.admin_email_otp_challenges%rowtype;
begin
  select *
    into v_row
    from public.admin_email_otp_challenges
   where id = p_id
     and user_id = p_user_id
   for update;

  if not found
     or v_row.consumed_at is not null
     or v_row.expires_at <= now()
     or v_row.attempts >= 5 then
    return false;
  end if;

  if v_row.otp_hash <> p_otp_hash then
    update public.admin_email_otp_challenges
       set attempts = attempts + 1
     where id = p_id;
    return false;
  end if;

  update public.admin_email_otp_challenges
     set consumed_at = now()
   where id = p_id;

  return true;
end;
$$;

revoke all on function public.consume_admin_email_otp(uuid, uuid, text)
  from public, anon, authenticated;
grant execute on function public.consume_admin_email_otp(uuid, uuid, text)
  to service_role;
