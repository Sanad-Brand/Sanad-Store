-- ZAHYA no longer uses OTP authentication. Remove obsolete challenge storage and RPC.
drop function if exists public.consume_admin_email_otp(uuid, uuid, text);
drop table if exists public.admin_email_otp_challenges cascade;
