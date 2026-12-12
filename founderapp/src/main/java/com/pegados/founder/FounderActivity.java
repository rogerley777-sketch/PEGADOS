package com.pegados.founder;

import android.app.Activity;
import android.os.Bundle;
import android.net.Uri;
import android.content.Intent;
import android.util.Base64;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.browser.customtabs.CustomTabsIntent;
import java.security.MessageDigest;
import java.security.SecureRandom;
import org.json.JSONObject;

public class FounderActivity extends Activity {
    private WebView web;
    private static final String APP_URL = "file:///android_asset/index.html";
    private static final String APP_ASSET_PREFIX = "file:///android_asset/";
    private static final String SUPABASE_AUTH_PREFIX = "https://yfmapfvwyiatxsknaliu.supabase.co/auth/v1/authorize";

    public class FounderBridge {
        @JavascriptInterface public String createPkce() {
            try {
                byte[] bytes = new byte[32]; new SecureRandom().nextBytes(bytes);
                String verifier = Base64.encodeToString(bytes, Base64.URL_SAFE | Base64.NO_PADDING | Base64.NO_WRAP);
                byte[] digest = MessageDigest.getInstance("SHA-256").digest(verifier.getBytes("UTF-8"));
                String challenge = Base64.encodeToString(digest, Base64.URL_SAFE | Base64.NO_PADDING | Base64.NO_WRAP);
                JSONObject result = new JSONObject(); result.put("verifier", verifier); result.put("challenge", challenge);
                return result.toString();
            } catch (Exception e) { return ""; }
        }
        @JavascriptInterface public void startOAuth(String url) {
            if (url == null || !url.startsWith(SUPABASE_AUTH_PREFIX + "?")) return;
            runOnUiThread(() -> {
                try { new CustomTabsIntent.Builder().build().launchUrl(FounderActivity.this, Uri.parse(url)); }
                catch (Exception e) { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
            });
        }
    }

    private boolean isLocalAppUrl(String url) {
        return url != null && url.startsWith(APP_ASSET_PREFIX);
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(android.graphics.Color.rgb(8,10,18));
        getWindow().setNavigationBarColor(android.graphics.Color.rgb(8,10,18));
        web = new WebView(this); web.setBackgroundColor(android.graphics.Color.rgb(8,10,18));
        WebSettings s = web.getSettings(); s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(false); s.setAllowFileAccess(true); s.setAllowContentAccess(false);
        s.setAllowFileAccessFromFileURLs(false); s.setAllowUniversalAccessFromFileURLs(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW); s.setSupportZoom(false);
        CookieManager.getInstance().setAcceptCookie(true);
        web.addJavascriptInterface(new FounderBridge(), "PegadosFounder");
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return !isLocalAppUrl(url);
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return !isLocalAppUrl(request.getUrl().toString());
            }
        });
        web.setWebChromeClient(new WebChromeClient());
        setContentView(web); loadInitialIntent(getIntent());
    }
    private void loadInitialIntent(Intent intent) {
        Uri data = intent != null ? intent.getData() : null;
        if (data != null && "pegadosfounder".equals(data.getScheme()) && "auth-callback".equals(data.getHost())) {
            web.loadUrl(APP_URL + "?" + (data.getEncodedQuery() == null ? "" : data.getEncodedQuery()));
        } else web.loadUrl(APP_URL);
    }
    @Override protected void onNewIntent(Intent intent) { super.onNewIntent(intent); setIntent(intent); if(web!=null)loadInitialIntent(intent); }
    @Override public void onBackPressed() { if(web!=null&&web.canGoBack())web.goBack();else super.onBackPressed(); }
    @Override protected void onDestroy() { if(web!=null){web.destroy();web=null;}super.onDestroy(); }
}
