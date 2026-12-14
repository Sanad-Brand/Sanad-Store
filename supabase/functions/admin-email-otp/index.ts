import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

const headers = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
  "Content-Type": "application/json",
};

const reply = (status: number, payload: Record<string, unknown>) =>
  new Response(JSON.stringify(payload), { status, headers });

async function digest(value: string) {
  const bytes = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(value));
  return [...new Uint8Array(bytes)].map((v) => v.toString(16).padStart(2, "0")).join("");
}

Deno.serve(async (request) => {
  if (request.method === "OPTIONS") return new Response("ok", { headers });
  if (request.method !== "POST") return reply(405, { error: "طريقة الطلب غير مدعومة." });

  try {
    const input = await request.json();
    const email = String(input.email || "").trim().toLowerCase();
    if (email !== "medoatlm83@gmail.com") return reply(403, { error: "بيانات الدخول غير صحيحة." });

    const url = Deno.env.get("SUPABASE_URL");
    const anon = Deno.env.get("SUPABASE_ANON_KEY");
    const service = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");
    const pepper = Deno.env.get("OTP_PEPPER");
    if (!url || !anon || !service || !pepper) return reply(503, { error: "خدمة التحقق غير مكتملة الإعداد." });

    const admin = createClient(url, service, { auth: { persistSession: false } });

    if (input.action === "request") {
      const password = String(input.password || "");
      const auth = createClient(url, anon, { auth: { persistSession: false, autoRefreshToken: false } });
      const checked = await auth.auth.signInWithPassword({ email, password });
      if (checked.error || !checked.data.user) return reply(401, { error: "البريد الإلكتروني أو كلمة المرور غير صحيحة." });
      await auth.auth.signOut();

      const { data: recent } = await admin.from("admin_email_otp_challenges")
        .select("id").eq("email", email)
        .gte("created_at", new Date(Date.now() - 60_000).toISOString())
        .is("used_at", null).limit(1);
      if (recent?.length) return reply(429, { error: "انتظر دقيقة قبل طلب رمز جديد." });

      const random = crypto.getRandomValues(new Uint32Array(1))[0] % 1_000_000;
      const code = String(random).padStart(6, "0");
      const { data: row, error } = await admin.from("admin_email_otp_challenges").insert({
        email, code_hash: await digest(pepper + ":" + code),
        expires_at: new Date(Date.now() + 300_000).toISOString(),
      }).select("id").single();
      if (error || !row) return reply(500, { error: "تعذر إنشاء رمز التحقق." });

      const mail = await fetch("https://api.emailjs.com/api/v1.0/email/send", {
        method: "POST", headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          service_id: Deno.env.get("EMAILJS_SERVICE_ID"),
          template_id: Deno.env.get("EMAILJS_OTP_TEMPLATE_ID"),
          user_id: Deno.env.get("EMAILJS_PUBLIC_KEY"),
          accessToken: Deno.env.get("EMAILJS_PRIVATE_KEY"),
          template_params: { to_email: email, email, otp_code: code, verification_code: code, expires_in: "5 دقائق", app_name: "ZAHYA" },
        }),
      });
      if (!mail.ok) {
        await admin.from("admin_email_otp_challenges").delete().eq("id", row.id);
        return reply(502, { error: "تعذر إرسال رمز التحقق. راجع إعدادات البريد." });
      }
      return reply(200, { challengeId: row.id });
    }

    if (input.action === "verify") {
      const id = String(input.challengeId || "");
      const code = String(input.code || "");
      if (!/^[0-9a-f-]{36}$/i.test(id) || !/^\d{6}$/.test(code)) return reply(400, { error: "رمز التحقق غير صحيح أو منتهي." });
      const { data, error } = await admin.rpc("consume_admin_email_otp", {
        p_id: id, p_email: email, p_code_hash: await digest(pepper + ":" + code),
      });
      if (error || data !== true) return reply(401, { error: "رمز التحقق غير صحيح أو منتهي." });
      return reply(200, { verified: true });
    }

    return reply(400, { error: "طلب غير معروف." });
  } catch {
    return reply(500, { error: "حصل خطأ غير متوقع. حاول مرة تانية." });
  }
});
