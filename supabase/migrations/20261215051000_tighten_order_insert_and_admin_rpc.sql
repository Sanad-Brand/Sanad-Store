-- Remove the permissive duplicate order policy so public inserts must
-- satisfy the existing order-code/status validation policy.
drop policy if exists "Public can submit orders" on public.orders;

-- is_admin only needs to be called by authenticated admin sessions.
revoke execute on function public.is_admin() from public, anon;
grant execute on function public.is_admin() to authenticated;
