# ZAHYA | زاهية

متجر إلكتروني عربي لدار أزياء زاهية.

## النشر على GitHub Pages

1. افتح **Settings → Pages** داخل المستودع.
2. من **Build and deployment** اختر **Deploy from a branch**.
3. اختر الفرع `main` والمجلد `/(root)` ثم اضغط **Save**.
4. انتظر اكتمال النشر، وخذ رابط الموقع النهائي من نفس صفحة Pages. لا تفترض رابطًا قبل ظهوره هناك.
5. افتح الرابط من الهاتف والكمبيوتر واختبر الطلبات وتسجيل الدخول.

## قبل الإطلاق

- تأكد أن مشروع Supabase مضبوط على سياسات RLS المناسبة لكل جدول، وأن صلاحيات الكتابة/القراءة لا تُمنح للزوار بلا داعٍ.
- تأكد من إعدادات Auth: روابط الموقع المسموح بها، رابط إعادة التوجيه، وسياسات كلمات المرور.
- مفاتيح Supabase السرية وService Role وEmailJS Private Key يجب أن تبقى في Supabase Secrets فقط، ولا تضعها في ملفات الواجهة.
- مفتاح Supabase Publishable/Anon ومفتاح EmailJS Public مخصصان للواجهة، لكنهما لا يغنيان عن RLS وقيود EmailJS.
- اختبر إنشاء الطلب، حساب الخصم والشحن، رسائل التأكيد، تحديث حالة الطلب، دخول الأدمن وخروجه.
- اختبر الواجهة على هاتف صغير وشاشة كمبيوتر، وتأكد من عدم وجود أخطاء في Console أو Network.

## ملاحظات تقنية

- الموقع حاليًا صفحة HTML واحدة تعتمد على CDN لمكتبات الواجهة وSupabase.
- بيانات المشروع والخدمات الخلفية تعتمد على إعدادات Supabase وEmailJS الحالية.
- رابط Canonical وOpen Graph لم يُثبت بعد لأن رابط GitHub Pages النهائي لم يتم تأكيده من إعدادات Pages.
- هذا المستودع لا يحتوي على إعداد بناء (build pipeline)؛ GitHub Pages يمكنه تقديم ملف `index.html` مباشرة من جذر الفرع.


## تطبيق Android (APK)

- مشروع التطبيق الأصلي موجود داخل مجلد `app/` ويستخدم WebView لفتح متجر زاهية المنشور مع دعم JavaScript وDOM storage.
- البناء الآلي يعمل عبر GitHub Actions عند كل تحديث للفرع `main`.
- افتح تبويب **Actions** ثم سير العمل **Build ZAHYA Android APK**.
- بعد نجاح البناء، افتح تشغيل الـ workflow وحمّل artifact باسم `ZAHYA-Android-APK`؛ يحتوي على `app-debug.apk`.
- هذا إصدار تجريبي Debug للتثبيت والاختبار، وليس إصدار متجر Play موقّعًا بمفتاح نشر Production.

## ZAHYA Android editions (v2)

The Android build now produces two separate APKs from the same project and Supabase-backed web application:

- **ZAHYA STORE** (`com.zahya.store`): customer storefront.
- **ZAHYA CONTROL** (`com.zahya.control`): opens the existing protected staff/admin portal at `/#staff`, using the same Supabase data, staff roles, and permissions as the website.

Both editions use a native Android top bar, visible system status/navigation bars, and a web content area below the toolbar. The Control app does not create a second database or bypass existing authentication.

Build workflow: **Actions → Build ZAHYA Android APK**. Download artifact `ZAHYA-STORE-and-CONTROL-APKs` after the run succeeds.
