-- Staff can process orders but must not be able to rewrite customer financial data.
create or replace function public.guard_customer_order_financial_fields()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  if (select auth.uid()) is null then
    raise exception 'Authentication required for order updates' using errcode = '42501';
  end if;

  if public.is_admin() then
    return new;
  end if;

  if exists (
    select 1 from public.staff_profiles sp
    where sp.user_id = (select auth.uid())
      and sp.active = true
      and 'orders' = any(sp.permissions)
  ) then
    if new.order_code is distinct from old.order_code
       or new.data->'items' is distinct from old.data->'items'
       or new.data->'subtotal' is distinct from old.data->'subtotal'
       or new.data->'discount' is distinct from old.data->'discount'
       or new.data->'shipping' is distinct from old.data->'shipping'
       or new.data->'total' is distinct from old.data->'total'
       or new.data->'promoCode' is distinct from old.data->'promoCode'
       or new.data->>'customerEmail' is distinct from old.data->>'customerEmail'
       or new.data->>'customerPhone' is distinct from old.data->>'customerPhone'
       or new.data->>'id' is distinct from old.data->>'id'
    then
      raise exception 'Staff cannot change order financial data or customer ownership' using errcode = '42501';
    end if;
    return new;
  end if;

  if new.order_code is distinct from old.order_code
     or new.status is distinct from old.status
     or new.data->'items' is distinct from old.data->'items'
     or new.data->'subtotal' is distinct from old.data->'subtotal'
     or new.data->'discount' is distinct from old.data->'discount'
     or new.data->'shipping' is distinct from old.data->'shipping'
     or new.data->'total' is distinct from old.data->'total'
     or new.data->'promoCode' is distinct from old.data->'promoCode'
     or new.data->>'customerEmail' is distinct from old.data->>'customerEmail'
     or new.data->>'customerPhone' is distinct from old.data->>'customerPhone'
     or new.data->>'id' is distinct from old.data->>'id'
  then
    raise exception 'Order financial data and ownership cannot be changed by customers' using errcode = '42501';
  end if;
  return new;
end;
$$;
