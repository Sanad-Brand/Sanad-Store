GRANT DELETE ON TABLE public.orders TO authenticated;
DROP POLICY IF EXISTS "Admins and permitted staff can delete orders" ON public.orders;
CREATE POLICY "Admins and permitted staff can delete orders"
ON public.orders
FOR DELETE
TO authenticated
USING (
  (SELECT public.is_admin())
  OR EXISTS (
    SELECT 1
    FROM public.staff_profiles sp
    WHERE sp.user_id = (SELECT auth.uid())
      AND sp.active = true
      AND 'orders' = ANY(sp.permissions)
  )
);
