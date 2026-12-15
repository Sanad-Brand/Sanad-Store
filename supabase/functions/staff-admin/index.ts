// Supabase Edge Function: staff-admin
// Required secrets: SUPABASE_URL, SUPABASE_ANON_KEY, SUPABASE_SERVICE_ROLE_KEY
import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

const cors = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};
const reply = (body: unknown, status = 200) =>
  new Response(JSON.stringify(body), { status, headers: { ...cors, "Content-Type": "application/json" } });

Deno.serve(async (req) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: cors });
  if (req.method !== "POST") return reply({ error: "Method not allowed" }, 405);

  const url = Deno.env.get("SUPABASE_URL")!;
  const anon = Deno.env.get("SUPABASE_ANON_KEY")!;
  const serviceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;
  const authHeader = req.headers.get("Authorization") || "";
  if (!authHeader.startsWith("Bearer ")) return reply({ error: "Unauthorized" }, 401);

  const caller = createClient(url, anon, { global: { headers: { Authorization: authHeader } } });
  const { data: { user }, error: userError } = await caller.auth.getUser();
  if (userError || !user) return reply({ error: "Unauthorized" }, 401);
  const { data: isOwner, error: ownerError } = await caller.rpc("is_admin");
  if (ownerError || isOwner !== true || user.email?.toLowerCase() !== "medoatlm83@gmail.com") {
    return reply({ error: "Owner access required" }, 403);
  }

  const admin = createClient(url, serviceKey, { auth: { persistSession: false, autoRefreshToken: false } });
  try {
    const body = await req.json();
    if (body.action === "create") {
      const username = String(body.username || "").trim();
      const slug = username.toLowerCase().replace(/[^a-z0-9._-]+/g, "-").replace(/^-+|-+$/g, "");
      const email = slug ? `staff-${slug}@staff.zahya.com` : "";
      const password = String(body.password || "");
      const permissions = Array.isArray(body.permissions) ? body.permissions.filter((p: unknown) =>
        ["orders", "products", "promos", "messaging", "branding", "social"].includes(String(p))
      ) : [];
      if (!username || !slug || slug.length < 3 || password.length < 8) {
        return reply({ error: "Use an English username of at least 3 characters and a password of at least 8 characters." }, 400);
      }
      const { data, error } = await admin.auth.admin.createUser({ email, password, email_confirm: true });
      if (error || !data.user) return reply({ error: error?.message || "Could not create user." }, 400);
      const { error: profileError } = await admin.from("staff_profiles").insert({
        user_id: data.user.id, username, email, permissions, must_change_password: true, active: true
      });
      if (profileError) {
        await admin.auth.admin.deleteUser(data.user.id);
        return reply({ error: profileError.message }, 400);
      }
      return reply({ ok: true, user_id: data.user.id });
    }

    const userId = String(body.user_id || "");
    if (!userId) return reply({ error: "Missing user_id" }, 400);
    if (body.action === "reset_password") {
      const password = String(body.password || "");
      if (password.length < 8) return reply({ error: "Password must be at least 8 characters." }, 400);
      const { error } = await admin.auth.admin.updateUserById(userId, { password });
      if (error) return reply({ error: error.message }, 400);
      const { error: profileError } = await admin.from("staff_profiles")
        .update({ must_change_password: true, updated_at: new Date().toISOString() }).eq("user_id", userId);
      if (profileError) return reply({ error: profileError.message }, 400);
      return reply({ ok: true });
    }
    if (body.action === "delete") {
      const { error } = await admin.auth.admin.deleteUser(userId);
      if (error) return reply({ error: error.message }, 400);
      return reply({ ok: true });
    }
    return reply({ error: "Unknown action" }, 400);
  } catch (error) {
    return reply({ error: error instanceof Error ? error.message : "Unexpected error" }, 500);
  }
});
