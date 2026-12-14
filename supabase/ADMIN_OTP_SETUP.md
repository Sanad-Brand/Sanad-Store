# ZAHYA admin email OTP setup

The admin login UI calls the Supabase Edge Function `admin-email-otp`. The function checks the admin password with Supabase Auth before issuing a short-lived, single-use email code. The browser does not send mail or store the code.

## 1. Apply the database migration

Run the SQL migration in Supabase SQL Editor:

`supabase/migrations/20261215020000_admin_email_otp.sql`

The challenge table is inaccessible to anon/authenticated roles. Only the service role can access it.

## 2. Create an EmailJS OTP template

Create a dedicated template in EmailJS. Set its recipient to the `to_email` template parameter and include `{{otp_code}}` in the message body. The code expires after five minutes. Do not reuse either order-notification template.

Set these Edge Function secrets (never put them in index.html):

- `EMAILJS_SERVICE_ID`: existing EmailJS service ID
- `EMAILJS_PUBLIC_KEY`: EmailJS public key
- `EMAILJS_PRIVATE_KEY`: EmailJS private key / access token
- `EMAILJS_OTP_TEMPLATE_ID`: ID of the new OTP-only template
- `OTP_PEPPER`: a newly generated, long random secret (32+ random bytes)

Supabase provides `SUPABASE_URL`, `SUPABASE_ANON_KEY`, and `SUPABASE_SERVICE_ROLE_KEY` to deployed Edge Functions. Do not expose the service-role key.

## 3. Deploy

Deploy the Edge Function from this repository:

`supabase functions deploy admin-email-otp`

The function must be deployed to the same Supabase project used by the storefront. After deployment, test:
1. Wrong password: no email is sent.
2. Correct password: one OTP email is sent.
3. Wrong code: rejected; after five failed attempts the challenge is locked.
4. Correct code: accepted once only.
5. Expired code and repeated requests within one minute: rejected.

## 4. Important current boundary

This function implements the administrator's password-then-email-OTP flow. The existing customer accounts in the storefront are still a separate legacy local-state account system; Google OAuth and customer email OTP must not be presented as enabled until customer accounts are migrated to Supabase Auth and the Google provider/redirect URLs are configured in Supabase.
