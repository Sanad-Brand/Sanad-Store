import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

const cors = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
  "Content-Type": "application/json",
};
const response = (status: number, body: Record<string, unknown>) =>
  new Response(JSON.stringify(body), { status, headers: cors });
const hash = async (s: string) => {
  const b = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(s));
  return [...new Uint8Array(b)].map(x => x.toString(16).padStart(2, "0")).join("");
};

Deno.serve(async req => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: cors });
  if (req.method !== "POST") return response(405, { error: "طريقة الطلب غير مدعومة." });

  try {
    const body = await req.json();
    const email = String(body.email || "").trim().toLowerCase();
    if (email !== "medoatlm83@gmail.com") return response(403, { error: "بيانات الدخول غير صحيحة." });

    const url = Deno.env.get("SUPABASE_URL")!;
    const anon = Deno.env.get("SUPABASE_ANON_KEY")!;
    const service = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;
    const pepper = Deno.env.get("OTP_PEPPER")!;
    if (!url || !anon || !service || !pepper) return response(503, { error: "خدمة التحقق غير مكتملة الإعداد." });

    const admin = createClient(url, service, { auth: { persistSession: false } });

    if (body.action === "request") {
      const password = String(body.password || "");
      if (!password || password.length > 256) return response(400, { error: "بيانات الدخول غير صحيحة." });

      // Verify password without issuing a browser session.
      const verifier = createClient(url, anon, { auth: { persistSession: false, autoRefreshToken: false } });
      const { data: authData, error: authError } =
        await verifier.auth.signInWithPassword({ email, password });
      await verifier.auth.signOut();
      if (authError || !authData.user) return response(401, { error: "البريد الإلكتروني أو كلمة المرور غير صحيحة." });

      // Confirm this authenticated account is explicitly an administrator.
      const { data: adminRow, error: adminError } = await admin
        .from("admin_users").select("user_id").eq("user_id", authData.user.id).maybeSingle();
      if (adminError || !adminRow) return response(403, { error: "الحساب غير مسجل كمسؤول." });

      const { data: recent } = await admin.from("admin_email_otp_challenges")
        .select("id").eq("user_id", authData.user.id)
        .gte("created_at", new Date(Date.now() - 60_000).toISOString())
        .is("consumed_at", null).limit(1);
      if (recent?.length) return response(429, { error: "انتظر دقيقة قبل طلب رمز جديد." });

      const n = crypto.getRandomValues(new Uint32Array(1))[0] % 1_000_000;
      const code = String(n).padStart(6, "0");
      const otpHash = await hash(pepper + ":" + authData.user.id + ":" + code);
      const { data: challenge, error: insertError } = await admin
        .from("admin_email_otp_challenges")
        .insert({
          user_id: authData.user.id,
          otp_hash: otpHash,
          expires_at: new Date(Date.now() + 5 * 60_000).toISOString(),
        }).select("id").single();
      if (insertError || !challenge) return response(500, { error: "تعذر إنشاء رمز التحقق." });

      const serviceId = Deno.env.get("EMAILJS_SERVICE_ID");
      const publicKey = Deno.env.get("EMAILJS_PUBLIC_KEY");
      const privateKey = Deno.env.get("EMAILJS_PRIVATE_KEY");
      const templateId = Deno.env.get("EMAILJS_OTP_TEMPLATE_ID");
      if (!serviceId || !publicKey || !privateKey || !templateId) {
        await admin.from("admin_email_otp_challenges").delete().eq("id", challenge.id);
        return response(503, { error: "إعدادات قالب OTP غير مكتملة." });
      }

      const mail = await fetch("https://api.emailjs.com/api/v1.0/email/send", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          service_id: serviceId, template_id: templateId, user_id: publicKey,
          accessToken: privateKey,
          template_params: {
            to_email: email, email, otp_code: code, verification_code: code,
            expires_in: "5 دقائق", app_name: "ZAHYA",
          },
        }),
      });
      if (!mail.ok) {
        await admin.from("admin_email_otp_challenges").delete().eq("id", challenge.id);
        return response(502, { error: "تعذر إرسال رمز التحقق عبر البريد." });
      }
      return response(200, { challengeId: challenge.id });
    }

    if (body.action === "verify") {
      const challengeId = String(body.challengeId || "");
      const code = String(body.code || "");
      if (!/^[0-9a-f-]{36}$/i.test(challengeId) || !/^\d{6}$/.test(code))
        return response(400, { error: "رمز التحقق غير صحيح أو انتهت صلاحيته." });

      const { data: userData, error: userError } = await admin.auth.admin.getUserByEmail(email);
      if (userError || !userData.user) return response(403, { error: "الحساب غير مصرح." });
      const { data: isAdmin } = await admin.from("admin_users")
        .select("user_id").eq("user_id", userData.user.id).maybeSingle();
      if (!isAdmin) return response(403, { error: "الحساب غير مسجل كمسؤول." });

      const otpHash = await hash(pepper + ":" + userData.user.id + ":" + code);
      const { data: valid, error } = await admin.rpc("consume_admin_email_otp", {
        p_id: challengeId, p_user_id: userData.user.id, p_otp_hash: otpHash,
      });
      if (error || valid !== true) return response(401, { error: "رمز التحقق غير صحيح أو انتهت صلاحيته." });
      return response(200, { verified: true });
    }
    return response(400, { error: "طلب غير معروف." });
  } catch (error) {
    console.error("admin-email-otp error", error);
    return response(500, { error: "حدث خطأ أثناء التحقق. حاول مرة أخرى." });
  }
});
