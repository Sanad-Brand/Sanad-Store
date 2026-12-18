package com.zahya.app;

import android.app.Activity;
import android.print.PrintManager;
import android.print.PrintAttributes;
import android.webkit.JavascriptInterface;
import android.widget.PopupMenu;
import android.content.SharedPreferences;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.fragment.app.FragmentActivity;
import androidx.core.content.ContextCompat;
import java.util.concurrent.Executor;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.AlphaAnimation;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.net.ConnectivityManager;
import android.net.Network;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.ProgressBar;
import androidx.core.view.WindowCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.graphics.Insets;
import androidx.activity.OnBackPressedCallback;
import com.zahya.app.AppUpdateHelper;

public class MainActivity extends FragmentActivity {
    private static final int DARK = Color.rgb(23,18,17);
    private static final int GOLD = Color.rgb(198,161,91);
    private static final int CREAM = Color.rgb(250,243,236);
    private WebView web;
    private View splash;
    private TextView networkLabel;
    private ConnectivityManager connectivity;
    private ConnectivityManager.NetworkCallback networkCallback;
    private boolean isControl;
    private LinearLayout appRoot;
    private LinearLayout appToolbar;
    private boolean biometricPromptShownThisLaunch = false;
    private boolean hasResumedOnce = false;
    private boolean skipNextResumeRefresh = false;
    private SharedPreferences appPrefs;
    private static final String PREFS = "zahya_app_preferences";
    private static final String BIOMETRIC_MODE = "staff_biometric_mode";

    private int dp(float value) { return (int)(value * getResources().getDisplayMetrics().density + .5f); }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        isControl = BuildConfig.FLAVOR.equals("control");
        appPrefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        applyNativeTheme("system");
        getWindow().setStatusBarColor(DARK);
        getWindow().setNavigationBarColor(DARK);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().getDecorView().setSystemUiVisibility(0);

        LinearLayout root = new LinearLayout(this);
        appRoot = root;
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(DARK);
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return windowInsets;
        });

        LinearLayout toolbar = new LinearLayout(this);
        appToolbar = toolbar;
        toolbar.setOrientation(LinearLayout.HORIZONTAL);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setPadding(dp(16), 0, dp(12), 0);
        toolbar.setBackgroundColor(DARK);
        toolbar.setElevation(dp(5));
        TextView brand = new TextView(this);
        brand.setText(isControl ? "ZAHYA  /  CONTROL" : "ZAHYA");
        brand.setTextColor(CREAM);
        brand.setTextSize(17);
        brand.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        brand.setLetterSpacing(.08f);
        toolbar.addView(brand, new LinearLayout.LayoutParams(0, dp(56), 1));
        networkLabel = new TextView(this);
        networkLabel.setText("● متصل");
        networkLabel.setTextColor(GOLD);
        networkLabel.setTextSize(11);
        networkLabel.setPadding(dp(8),0,dp(12),0);
        toolbar.addView(networkLabel);
        TextView refresh = new TextView(this);
        refresh.setText("⟳");
        refresh.setTextColor(GOLD);
        refresh.setTextSize(27);
        refresh.setGravity(Gravity.CENTER);
        refresh.setContentDescription("تحديث الصفحة");
        refresh.setOnClickListener(v -> refreshRemoteContent());
        toolbar.addView(refresh, new LinearLayout.LayoutParams(dp(42),dp(52)));
        TextView settingsButton = new TextView(this);
        settingsButton.setText("⚙");
        settingsButton.setTextColor(GOLD); settingsButton.setTextSize(22); settingsButton.setGravity(Gravity.CENTER);
        settingsButton.setContentDescription("إعدادات اللغة والمظهر");
        settingsButton.setOnClickListener(v -> showAppPreferencesMenu(v));
        toolbar.addView(settingsButton, new LinearLayout.LayoutParams(dp(42),dp(52)));
        if (isControl) root.addView(toolbar, new LinearLayout.LayoutParams(-1,dp(56)));

        FrameLayout webFrame = new FrameLayout(this);
        web = new WebView(this);
        web.setBackgroundColor(CREAM);
        web.addJavascriptInterface(new ZahyaBridge(), "ZahyaNative");
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        // Always prefer fresh server content while retaining normal WebView caching.
        // Store UI/content updates therefore arrive without reinstalling the APK.
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);
        settings.setDatabaseEnabled(true);
        settings.setLoadsImagesAutomatically(true);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setMediaPlaybackRequiresUserGesture(true);
        settings.setSupportMultipleWindows(false);
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if ("sanad-brand.github.io".equals(uri.getHost())) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, uri)); } catch(Exception ignored) {}
                return true;
            }
            @Override public void onPageFinished(WebView view, String url) {
                view.getSettings().setCacheMode(WebSettings.LOAD_DEFAULT);
                if(!isControl || "off".equals(appPrefs.getString(BIOMETRIC_MODE, "off"))) dismissSplash();
                if(isControl) view.evaluateJavascript("if(typeof checkStaffHashRoute==='function'){checkStaffHashRoute();}", null);
                updateNetworkState();
                if(isControl && !biometricPromptShownThisLaunch) {
                    biometricPromptShownThisLaunch = true;
                    view.postDelayed(() -> authenticateStaffAppIfEnabled(), 450);
                }
            }
            @Override public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) { dismissSplash(); showConnectionError(); }
            }
            @Override public void onReceivedHttpError(WebView view, WebResourceRequest request, android.webkit.WebResourceResponse response) {
                if (request.isForMainFrame() && response.getStatusCode() == 404) { dismissSplash(); showNotFound(); }
            }
        });
        webFrame.addView(web, new FrameLayout.LayoutParams(-1,-1));
        splash = makeSplash();
        webFrame.addView(splash, new FrameLayout.LayoutParams(-1,-1));
        if (!isControl && !appPrefs.getBoolean("store_intro_seen", false)) {
            View intro = makeStoreIntro(webFrame);
            webFrame.addView(intro, new FrameLayout.LayoutParams(-1,-1));
        }
        root.addView(webFrame, new LinearLayout.LayoutParams(-1,0,1));
        setContentView(root);
        ViewCompat.requestApplyInsets(root);
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() {
                if (web != null && web.canGoBack()) web.goBack();
                else { setEnabled(false); getOnBackPressedDispatcher().onBackPressed(); }
            }
        });
        AppUpdateHelper.checkForImmediateUpdate(this);
        applyNativeTheme("system");

        if (state == null) web.loadUrl(resolveLaunchUrl(getIntent()));
        else { web.restoreState(state); if(web.getUrl()==null) web.loadUrl(BuildConfig.START_URL); }
        observeNetwork();
    }

    private String resolveLaunchUrl(Intent intent) {
        Uri callback = intent == null ? null : intent.getData();
        if (callback != null && "zahya".equals(callback.getScheme())
                && "auth-callback".equals(callback.getHost())) {
            String code = callback.getQueryParameter("code");
            if (code != null && !code.isEmpty()) {
                Uri.Builder target = Uri.parse(BuildConfig.START_URL).buildUpon()
                        .clearQuery().appendQueryParameter("code", code);
                if (isControl) target.fragment("staff");
                return target.build().toString();
            }
        }
        return BuildConfig.START_URL;
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        skipNextResumeRefresh = true; // OAuth/deep-link callback must not be overwritten by a refresh.
        String target = resolveLaunchUrl(intent);
        if (web != null && !target.equals(BuildConfig.START_URL)) web.loadUrl(target);
    }

    private void refreshRemoteContent() {
        if (web == null) return;
        // Bypass stale cached HTML once, then return to normal HTTP caching.
        web.getSettings().setCacheMode(WebSettings.LOAD_NO_CACHE);
        web.reload();
    }

    private void updateNetworkState() {
        boolean online = connectivity == null || connectivity.getActiveNetwork() != null;
        if(networkLabel != null) { networkLabel.setText(online ? "● متصل" : "● غير متصل"); networkLabel.setTextColor(online ? GOLD : Color.rgb(232,110,95)); }
    }

    private View makeStoreIntro(FrameLayout container) {
        final String[] titles = {
                "أهلاً بيك في زَاهِيَة",
                "اكتشف اختياراتك",
                "تجربة أسهل وأأمن"
        };
        final String[] descriptions = {
                "عالم من الأناقة والتفاصيل الراقية. تصفّح تشكيلتنا من العبايات والفساتين والأطقم في مكان واحد.",
                "شوف الصور والتفاصيل والمقاسات والأسعار، واختار القطع اللي تعجبك وضيفها لعربتك بسهولة.",
                "أنشئ حسابك أو كمل كضيف، واحفظ بياناتك وتابع طلباتك وفواتيرك من حسابك في أي وقت."
        };
        final String[] symbols = {"✦", "◇", "♡"};
        final int[] page = {0};

        LinearLayout screen = new LinearLayout(this);
        screen.setOrientation(LinearLayout.VERTICAL);
        screen.setGravity(Gravity.CENTER);
        screen.setPadding(dp(26), dp(30), dp(26), dp(26));
        screen.setBackground(new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                new int[]{Color.rgb(42,29,26), Color.rgb(18,14,13), Color.rgb(8,7,7)}));

        TextView skip = new TextView(this);
        skip.setText("تخطي");
        skip.setTextColor(Color.rgb(222,190,145));
        skip.setTextSize(14);
        skip.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams skipParams = new LinearLayout.LayoutParams(-2, dp(42));
        skipParams.gravity = Gravity.RIGHT;
        screen.addView(skip, skipParams);

        TextView emblem = new TextView(this);
        emblem.setText(symbols[0]);
        emblem.setTextColor(GOLD);
        emblem.setTextSize(66);
        emblem.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams emblemParams = new LinearLayout.LayoutParams(-1, dp(150));
        emblemParams.topMargin = dp(12);
        screen.addView(emblem, emblemParams);

        TextView brand = new TextView(this);
        brand.setText("Z A H Y A");
        brand.setTextColor(CREAM);
        brand.setTextSize(24);
        brand.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        brand.setLetterSpacing(.22f);
        brand.setGravity(Gravity.CENTER);
        screen.addView(brand, new LinearLayout.LayoutParams(-1, dp(48)));

        TextView title = new TextView(this);
        title.setText(titles[0]);
        title.setTextColor(CREAM);
        title.setTextSize(25);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, -2);
        titleParams.topMargin = dp(24);
        screen.addView(title, titleParams);

        TextView description = new TextView(this);
        description.setText(descriptions[0]);
        description.setTextColor(Color.rgb(220,207,194));
        description.setTextSize(15);
        description.setGravity(Gravity.CENTER);
        description.setLineSpacing(dp(5), 1.0f);
        LinearLayout.LayoutParams descParams = new LinearLayout.LayoutParams(-1, dp(100));
        descParams.topMargin = dp(12);
        screen.addView(description, descParams);

        LinearLayout dots = new LinearLayout(this);
        dots.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams dotsParams = new LinearLayout.LayoutParams(-1, dp(38));
        dotsParams.topMargin = dp(12);
        screen.addView(dots, dotsParams);
        final View[] dotViews = new View[3];
        for (int i=0;i<3;i++) {
            View dot = new View(this);
            dot.setBackground(new android.graphics.drawable.GradientDrawable(
                    android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,
                    new int[]{i==0 ? GOLD : Color.rgb(105,83,66), i==0 ? Color.rgb(244,218,166) : Color.rgb(105,83,66)}));
            LinearLayout.LayoutParams dpParams = new LinearLayout.LayoutParams(i==0 ? dp(28) : dp(8), dp(8));
            dpParams.setMargins(dp(5),0,dp(5),0);
            dots.addView(dot, dpParams);
            dotViews[i]=dot;
        }

        TextView next = new TextView(this);
        next.setText("التالي");
        next.setTextColor(DARK);
        next.setTextSize(15);
        next.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        next.setGravity(Gravity.CENTER);
        next.setBackground(new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Color.rgb(217,167,160), Color.rgb(224,194,143)}));
        LinearLayout.LayoutParams nextParams = new LinearLayout.LayoutParams(-1, dp(54));
        nextParams.topMargin = dp(20);
        screen.addView(next, nextParams);

        TextView guest = new TextView(this);
        guest.setText("المتابعة كضيف");
        guest.setTextColor(CREAM);
        guest.setTextSize(14);
        guest.setGravity(Gravity.CENTER);
        guest.setVisibility(View.GONE);
        LinearLayout.LayoutParams guestParams = new LinearLayout.LayoutParams(-1, dp(48));
        guestParams.topMargin = dp(6);
        screen.addView(guest, guestParams);

        TextView foot = new TextView(this);
        foot.setText("أناقة تبدأ من هنا");
        foot.setTextColor(Color.rgb(151,129,112));
        foot.setTextSize(11);
        foot.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams footParams = new LinearLayout.LayoutParams(-1, dp(34));
        footParams.topMargin = dp(8);
        screen.addView(foot, footParams);

        Runnable finishGate = () -> {
            next.setEnabled(false);
            guest.setEnabled(false);
            appPrefs.edit().putBoolean("store_intro_seen", true).apply();
            screen.animate().alpha(0f).translationY(-dp(18)).setDuration(260).withEndAction(() -> {
                container.removeView(screen);
                dismissSplash();
            }).start();
        };
        Runnable showGate = () -> {
            page[0] = 3;
            skip.setVisibility(View.GONE);
            emblem.setText("♡");
            title.setText("تجربتك مع زاهية تبدأ هنا");
            description.setText("سجّل دخولك لمتابعة طلباتك وفواتيرك، أو ادخل كضيف وتصفّح براحتك.");
            dots.setVisibility(View.GONE);
            next.setText("تسجيل الدخول أو إنشاء حساب");
            guest.setVisibility(View.VISIBLE);
            foot.setText("اختار الطريقة اللي تريحك");
            next.setOnClickListener(v -> {
                finishGate.run();
                web.postDelayed(() -> openCustomerLoginWhenReady(20), 300);
            });
            guest.setOnClickListener(v -> finishGate.run());
            title.setTranslationY(dp(10));
            title.animate().translationY(0).setDuration(320).start();
            emblem.setScaleX(.8f); emblem.setScaleY(.8f);
            emblem.animate().scaleX(1f).scaleY(1f).setDuration(360).start();
        };
        Runnable[] render = new Runnable[1];
        render[0] = () -> {
            title.setText(titles[page[0]]);
            description.setText(descriptions[page[0]]);
            emblem.setText(symbols[page[0]]);
            next.setText(page[0] == 2 ? "ابدأ التسوق" : "التالي");
            for(int i=0;i<3;i++) {
                LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)dotViews[i].getLayoutParams();
                lp.width=page[0]==i ? dp(28) : dp(8);
                dotViews[i].setLayoutParams(lp);
                dotViews[i].setBackground(new android.graphics.drawable.GradientDrawable(
                        android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,
                        new int[]{page[0]==i ? GOLD : Color.rgb(105,83,66), page[0]==i ? Color.rgb(244,218,166) : Color.rgb(105,83,66)}));
            }
            emblem.setScaleX(.82f); emblem.setScaleY(.82f); emblem.setAlpha(1f);
            emblem.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(360).start();
            title.setAlpha(1f); title.setTranslationY(dp(10));
            title.animate().translationY(0).setDuration(320).start();
        };
        next.setOnClickListener(v -> {
            if(page[0] < 2) { page[0]++; render[0].run(); }
            else if(page[0] == 2) showGate.run();
            else finishGate.run();
        });
        skip.setOnClickListener(v -> showGate.run());
        render[0].run();
        screen.setAlpha(1f); screen.setTranslationY(dp(10));
        screen.animate().translationY(0).setDuration(450).start();
        return screen;
    }

    private void openCustomerLoginWhenReady(int attempts) {
        if (web == null || attempts < 0) return;
        web.evaluateJavascript("(typeof window.openCustomerAccountModal === 'function')", value -> {
            if ("true".equals(value)) {
                web.evaluateJavascript("window.openCustomerAccountModal()", null);
            } else if (attempts > 0) {
                web.postDelayed(() -> openCustomerLoginWhenReady(attempts - 1), 300);
            }
        });
    }

    private View makeSplash() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackgroundColor(DARK);
        TextView star = new TextView(this);
        star.setText("✦"); star.setTextColor(GOLD); star.setTextSize(38); star.setGravity(Gravity.CENTER);
        TextView brand = new TextView(this);
        brand.setText(isControl ? "Z A H Y A   C O N T R O L" : "Z A H Y A");
        brand.setTextColor(CREAM); brand.setTextSize(isControl ? 22 : 30); brand.setLetterSpacing(.12f); brand.setGravity(Gravity.CENTER);
        TextView sub = new TextView(this);
        sub.setText(isControl ? "ADMINISTRATION • LIVE SERVER" : "THE ART OF ELEGANCE");
        sub.setTextColor(GOLD); sub.setTextSize(10); sub.setLetterSpacing(.2f); sub.setGravity(Gravity.CENTER);
        ProgressBar progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setIndeterminate(true);
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(dp(112), dp(3)); pp.topMargin = dp(30);
        box.addView(star); box.addView(brand); box.addView(sub); box.addView(progress,pp);
        return box;
    }

    private void dismissSplash() {
        if (splash == null || splash.getVisibility() != View.VISIBLE) return;
        AlphaAnimation fade = new AlphaAnimation(1f,0f); fade.setDuration(350); splash.startAnimation(fade);
        splash.postDelayed(() -> splash.setVisibility(View.GONE),350);
    }

    private void showConnectionError() {
        String html = "<html><meta name='viewport' content='width=device-width,initial-scale=1'><body style='margin:0;background:radial-gradient(#34231f,#080707);color:#fff;font-family:sans-serif;display:grid;place-items:center;height:100vh;text-align:center'><main><div style='font-size:76px;animation:j .4s infinite alternate'>⚡</div><h1>الوصلة فصلت!</h1><p>فني زاهية بيحاول يوصل السلكين... بنستنى رجوع الكهرباء.</p><button onclick='location.href=\""+BuildConfig.START_URL+"\"' style='border:0;border-radius:30px;padding:14px 28px;background:#d9a7a0;font-weight:bold'>حاول الاتصال تاني</button><style>@keyframes j{to{transform:rotate(12deg) scale(1.15)}}</style></main></body></html>";
        web.loadDataWithBaseURL(BuildConfig.START_URL, html, "text/html", "UTF-8", null);
    }
    private void showNotFound() {
        String html = "<html><meta name='viewport' content='width=device-width,initial-scale=1'><body style='margin:0;background:#171211;color:#fff;font-family:sans-serif;display:grid;place-items:center;height:100vh;text-align:center'><main><div style='font-size:64px;color:#c6a15b'>✦</div><h1>الصفحة مش موجودة</h1><p>الرابط ده مش تابع لزاهية.</p><button onclick='location.href=\""+BuildConfig.START_URL+"\"' style='border:0;border-radius:30px;padding:14px 28px;background:#c6a15b'>العودة</button></main></body></html>";
        web.loadDataWithBaseURL(BuildConfig.START_URL, html, "text/html", "UTF-8", null);
    }

    private void applyNativeTheme(String mode) {
        boolean dark = "dark".equals(mode) || ("system".equals(mode)
                && (getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                == android.content.res.Configuration.UI_MODE_NIGHT_YES);
        int bg = dark ? Color.rgb(18,18,18) : Color.rgb(250,250,250);
        if(appRoot != null) appRoot.setBackgroundColor(bg);
        if(appToolbar != null) appToolbar.setBackgroundColor(bg);
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        if(android.os.Build.VERSION.SDK_INT >= 23) {
            int flags = getWindow().getDecorView().getSystemUiVisibility();
            flags = dark ? (flags & ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR) : (flags | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
            if(android.os.Build.VERSION.SDK_INT >= 26) {
                flags = dark ? (flags & ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR) : (flags | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
            }
            getWindow().getDecorView().setSystemUiVisibility(flags);
        }
    }

    private void showAppPreferencesMenu(View anchor) {
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add(0, 1, 0, "اللغة: العربية");
        menu.getMenu().add(0, 2, 1, "Language: English");
        menu.getMenu().add(0, 3, 2, "المظهر: حسب الهاتف");
        menu.getMenu().add(0, 4, 3, "المظهر: فاتح");
        menu.getMenu().add(0, 5, 4, "المظهر: داكن");
        menu.setOnMenuItemClickListener(item -> {
            String js = null;
            String nativeTheme = null;
            switch(item.getItemId()) {
                case 1: js = "if(window.setSiteLanguage) setSiteLanguage('ar');"; break;
                case 2: js = "if(window.setSiteLanguage) setSiteLanguage('en');"; break;
                case 3: js = "if(window.setSiteTheme) setSiteTheme('system');"; nativeTheme = "system"; break;
                case 4: js = "if(window.setSiteTheme) setSiteTheme('light');"; nativeTheme = "light"; break;
                case 5: js = "if(window.setSiteTheme) setSiteTheme('dark');"; nativeTheme = "dark"; break;
            }
            if(nativeTheme != null) applyNativeTheme(nativeTheme);
            if(js != null && web != null) web.evaluateJavascript(js, null);
            return true;
        });
        menu.show();
    }

    private void authenticateStaffAppIfEnabled() {
        if(!isControl || appPrefs == null) return;
        String mode = appPrefs.getString(BIOMETRIC_MODE, "off");
        if("off".equals(mode)) return;
        // Require a Class 3 biometric only. No PIN/password fallback: the OS
        // chooses an enrolled strong face or fingerprint sensor when available.
        int authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG;
        BiometricManager manager = BiometricManager.from(this);
        if(manager.canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) {
            new android.app.AlertDialog.Builder(this)
                    .setTitle("البصمة غير جاهزة")
                    .setMessage("فعّل بصمة الوجه أو الإصبع وقفل الشاشة من إعدادات الهاتف، أو اطلب من المالك تعطيل قفل البصمة لهذا الجهاز.")
                    .setPositiveButton("حسناً", (d,w) -> finish())
                    .setCancelable(false).show();
            return;
        }
        Executor executor = ContextCompat.getMainExecutor(this);
        BiometricPrompt prompt = new BiometricPrompt(this, executor, new BiometricPrompt.AuthenticationCallback() {
            @Override public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);
                runOnUiThread(() -> dismissSplash());
            }
            @Override public void onAuthenticationError(int errorCode, CharSequence errString) {
                super.onAuthenticationError(errorCode, errString);
                if(true) {
                    new android.app.AlertDialog.Builder(MainActivity.this)
                            .setTitle("تعذر التحقق")
                            .setMessage("لا يمكن فتح تطبيق الإدارة بدون التحقق من هوية المستخدم.")
                            .setPositiveButton("إغلاق", (d,w) -> finish())
                            .setCancelable(false).show();
                }
            }
        });
        BiometricPrompt.PromptInfo info = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("تأمين ZAHYA CONTROL")
                .setSubtitle("استخدم بصمة الوجه أو الإصبع المسجلة على هاتفك")
                .setNegativeButtonText("إغلاق التطبيق")
                .setAllowedAuthenticators(authenticators)
                .build();
        prompt.authenticate(info);
    }

    private class ZahyaBridge {
        @JavascriptInterface public void openExternalUrl(String rawUrl) {
            if (rawUrl == null) return;
            try {
                Uri uri = Uri.parse(rawUrl);
                if (!"https".equals(uri.getScheme())
                        || !"zvexcvgfezdvmsovtkoa.supabase.co".equals(uri.getHost())
                        || !uri.getPath().startsWith("/auth/v1/authorize")) return;
                runOnUiThread(() -> {
                    try { startActivity(new Intent(Intent.ACTION_VIEW, uri)); }
                    catch (Exception ignored) {
                        android.widget.Toast.makeText(MainActivity.this, "تعذر فتح صفحة تسجيل الدخول.", android.widget.Toast.LENGTH_LONG).show();
                    }
                });
            } catch (Exception ignored) {}
        }
        @JavascriptInterface public boolean isStoreApp() { return !isControl; }
        @JavascriptInterface public void printInvoice() {
            runOnUiThread(() -> {
                try {
                    if(web == null) return;
                    PrintManager printManager = (PrintManager)getSystemService(Context.PRINT_SERVICE);
                    if(printManager == null) throw new IllegalStateException("خدمة الطباعة غير متاحة");
                    String jobName = "ZAHYA-Invoice";
                    printManager.print(jobName, web.createPrintDocumentAdapter(jobName),
                            new PrintAttributes.Builder().build());
                } catch(Exception ex) {
                    android.widget.Toast.makeText(MainActivity.this, "تعذر تجهيز PDF: " + ex.getMessage(), android.widget.Toast.LENGTH_LONG).show();
                }
            });
        }
        @JavascriptInterface public void setBiometricMode(String mode) {
            if(!isControl || appPrefs == null) return;
            String safe = ("face".equals(mode) || "fingerprint".equals(mode) || "system".equals(mode)) ? mode : "off";
            appPrefs.edit().putString(BIOMETRIC_MODE, safe).apply();
        }
        @JavascriptInterface public String getBiometricMode() {
            return appPrefs == null ? "off" : appPrefs.getString(BIOMETRIC_MODE, "off");
        }
    }

    private void observeNetwork() {
        connectivity = (ConnectivityManager)getSystemService(Context.CONNECTIVITY_SERVICE);
        networkCallback = new ConnectivityManager.NetworkCallback() {
            @Override public void onAvailable(Network network) {
                runOnUiThread(() -> { updateNetworkState(); if(web != null && web.getUrl() != null && web.getUrl().startsWith("data:")) web.loadUrl(BuildConfig.START_URL); });
            }
            @Override public void onLost(Network network) { runOnUiThread(() -> updateNetworkState()); }
        };
        try { connectivity.registerDefaultNetworkCallback(networkCallback); updateNetworkState(); } catch (Exception ignored) {}
    }

    @Override protected void onResume() {
        super.onResume();
        AppUpdateHelper.resumeImmediateUpdate(this);
        if (!hasResumedOnce) {
            hasResumedOnce = true;
            return;
        }
        if (skipNextResumeRefresh) {
            skipNextResumeRefresh = false;
            return;
        }
        // Refresh remote HTML/CSS/JS when the customer returns to the app.
        // Native Android changes still arrive through Google Play updates.
        if (web != null) {
            String current = web.getUrl();
            if (current != null && current.startsWith(BuildConfig.START_URL.split("#")[0])
                    && !current.startsWith("data:")) {
                web.post(() -> refreshRemoteContent());
            }
        }
    }

    @Override protected void onSaveInstanceState(Bundle out) { if(web != null) web.saveState(out); super.onSaveInstanceState(out); }
    @Override protected void onDestroy() { if(connectivity != null && networkCallback != null) try { connectivity.unregisterNetworkCallback(networkCallback); } catch(Exception ignored) {} if(web != null) web.destroy(); super.onDestroy(); }
}
