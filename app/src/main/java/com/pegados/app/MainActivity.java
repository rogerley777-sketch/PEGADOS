package com.pegados.app;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.net.Uri;
import android.content.Intent;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.browser.customtabs.CustomTabsIntent;
import android.util.Base64;
import java.security.MessageDigest;
import java.security.SecureRandom;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private WebView webView;
    private static final String APP_URL = "file:///android_asset/index.html";
    private static final String SUPABASE_AUTH_PREFIX = "https://yfmapfvwyiatxsknaliu.supabase.co/auth/v1/authorize";

    public class PegadosBridge {
        @JavascriptInterface
        public String createPkce() {
            try {
                byte[] bytes = new byte[32];
                new SecureRandom().nextBytes(bytes);
                String verifier = Base64.encodeToString(bytes, Base64.URL_SAFE | Base64.NO_PADDING | Base64.NO_WRAP);
                byte[] digest = MessageDigest.getInstance("SHA-256").digest(verifier.getBytes("UTF-8"));
                String challenge = Base64.encodeToString(digest, Base64.URL_SAFE | Base64.NO_PADDING | Base64.NO_WRAP);
                JSONObject result = new JSONObject();
                result.put("verifier", verifier);
                result.put("challenge", challenge);
                return result.toString();
            } catch (Exception e) {
                return "";
            }
        }

        @JavascriptInterface
        public void startOAuth(String url) {
            if (url == null || !url.startsWith(SUPABASE_AUTH_PREFIX)) return;
            runOnUiThread(() -> {
                try {
                    CustomTabsIntent tabs = new CustomTabsIntent.Builder().build();
                    tabs.launchUrl(MainActivity.this, Uri.parse(url));
                } catch (Exception e) {
                    Intent browser = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                    startActivity(browser);
                }
            });
        }
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        WindowSetup();
        webView = new WebView(this);
        webView.setBackgroundColor(Color.rgb(5, 6, 12));
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        webView.addJavascriptInterface(new PegadosBridge(), "PegadosNative");
        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new WebChromeClient());
        setContentView(webView);
        loadInitialIntent(getIntent());
    }

    private void WindowSetup() {
        getWindow().setStatusBarColor(Color.rgb(5, 6, 12));
        getWindow().setNavigationBarColor(Color.rgb(5, 6, 12));
        getWindow().getDecorView().setSystemUiVisibility(0);
    }

    private void loadInitialIntent(Intent intent) {
        Uri data = intent != null ? intent.getData() : null;
        if (data != null && "pegados".equals(data.getScheme()) && "auth-callback".equals(data.getHost())) {
            String callback = APP_URL + "?" + (data.getEncodedQuery() == null ? "" : data.getEncodedQuery());
            webView.loadUrl(callback);
        } else {
            webView.loadUrl(APP_URL);
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (webView != null) loadInitialIntent(intent);
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }
}