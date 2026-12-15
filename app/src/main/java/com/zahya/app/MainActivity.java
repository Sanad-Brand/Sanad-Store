package com.zahya.app;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.View;
import android.view.Window;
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
import android.webkit.ValueCallback;
import android.widget.FrameLayout;

public class MainActivity extends Activity {
    private static final String HOME = "https://sanad-brand.github.io/Sanad-Store/";
    private WebView web;
    private ConnectivityManager connectivity;
    private ConnectivityManager.NetworkCallback networkCallback;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(23,18,17));
        getWindow().setNavigationBarColor(Color.rgb(23,18,17));
        getWindow().getDecorView().setSystemUiVisibility(0);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.rgb(23,18,17));
        web = new WebView(this);
        web.setBackgroundColor(Color.rgb(23,18,17));
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setLoadsImagesAutomatically(true);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setMediaPlaybackRequiresUserGesture(true);
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if ("sanad-brand.github.io".equals(uri.getHost())) return false;
                startActivity(new Intent(Intent.ACTION_VIEW, uri));
                return true;
            }
            @Override public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) showConnectionError();
            }
            @Override public void onReceivedHttpError(WebView view, WebResourceRequest request, android.webkit.WebResourceResponse response) {
                if (request.isForMainFrame() && response.getStatusCode() == 404) showNotFound();
            }
        });
        root.addView(web, new FrameLayout.LayoutParams(-1,-1));
        setContentView(root);
        if (state == null) web.loadUrl(HOME); else web.restoreState(state);
        observeNetwork();
    }

    private void showConnectionError() {
        String html = "<html><meta name='viewport' content='width=device-width,initial-scale=1'><body style='margin:0;background:radial-gradient(#34231f,#080707);color:#fff;font-family:sans-serif;display:grid;place-items:center;height:100vh;text-align:center'><main><div style='font-size:76px;animation:j .4s infinite alternate'>⚡</div><h1>الوصلة فصلت!</h1><p>فني زاهية بيحاول يوصل السلكين... بنستنى رجوع الكهرباء.</p><button onclick='location.href=""+HOME+""' style='border:0;border-radius:30px;padding:14px 28px;background:#d9a7a0;font-weight:bold'>حاول الاتصال تاني</button><style>@keyframes j{to{transform:rotate(12deg) scale(1.15)}} </style></main></body></html>";
        web.loadDataWithBaseURL(HOME, html, "text/html", "UTF-8", null);
    }
    private void showNotFound() {
        String html = "<html><meta name='viewport' content='width=device-width,initial-scale=1'><body style='margin:0;background:#171211;color:#fff;font-family:sans-serif;display:grid;place-items:center;height:100vh;text-align:center'><main><div style='font-size:64px'>✦</div><h1>الصفحة مش موجودة</h1><p>الرابط ده مش تابع لزاهية.</p><button onclick='location.href=""+HOME+""' style='border:0;border-radius:30px;padding:14px 28px;background:#c6a15b'>العودة لزاهية</button></main></body></html>";
        web.loadDataWithBaseURL(HOME, html, "text/html", "UTF-8", null);
    }
    private void observeNetwork() {
        connectivity = (ConnectivityManager)getSystemService(Context.CONNECTIVITY_SERVICE);
        networkCallback = new ConnectivityManager.NetworkCallback() {
            @Override public void onAvailable(Network network) { runOnUiThread(() -> { if(web != null && web.getUrl() != null && web.getUrl().startsWith("data:")) web.loadUrl(HOME); }); }
        };
        try { connectivity.registerDefaultNetworkCallback(networkCallback); } catch (Exception ignored) {}
    }
    @Override protected void onSaveInstanceState(Bundle out) { if(web != null) web.saveState(out); super.onSaveInstanceState(out); }
    @Override public void onBackPressed() { if(web != null && web.canGoBack()) web.goBack(); else super.onBackPressed(); }
    @Override protected void onDestroy() { if(connectivity != null && networkCallback != null) try { connectivity.unregisterNetworkCallback(networkCallback); } catch(Exception ignored) {} if(web != null) web.destroy(); super.onDestroy(); }
}
