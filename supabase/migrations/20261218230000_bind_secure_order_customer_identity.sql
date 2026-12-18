-- Prevent unauthenticated checkout requests from attaching an order to another customer's email.
-- Authenticated checkout must use the email in the verified Supabase JWT.
do $do$
declare
  v_def text;
  v_old_guard text := $old$  v_customer_email := lower(trim(coalesce(p_order->>'customerEmail','guest@zahya.com')));$old$;
  v_new_guard text := $new$  if (select auth.uid()) is not null then
    if nullif(trim(coalesce(auth.jwt()->>'email','')),'') is not null
       and lower(trim(coalesce(p_order->>'customerEmail',''))) <> lower(trim(auth.jwt()->>'email')) then
      raise exception 'البريد الإلكتروني للطلب لا يطابق الحساب المسجل' using errcode='42501';
    end if;
    v_customer_email := lower(trim(coalesce(auth.jwt()->>'email','guest@zahya.com')));
  else
    v_customer_email := 'guest@zahya.com';
  end if;$new$;
  v_old_json text := $oldjson$    'id',v_order_code,'items',v_items,'subtotal',round(v_subtotal,2),$oldjson$;
  v_new_json text := $newjson$    'id',v_order_code,'customerEmail',v_customer_email,'items',v_items,'subtotal',round(v_subtotal,2),$newjson$;
begin
  v_def := pg_get_functiondef('public.create_secure_order(jsonb)'::regprocedure);
  if position(v_old_guard in v_def) = 0 or position(v_old_json in v_def) = 0 then
    raise exception 'Expected secure checkout function source not found; migration stopped safely.';
  end if;
  v_def := replace(v_def, v_old_guard, v_new_guard);
  v_def := replace(v_def, v_old_json, v_new_json);
  execute v_def;
end;
$do$;
