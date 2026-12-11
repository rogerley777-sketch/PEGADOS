package com.pegados.admin;
import android.app.Activity;
import android.os.Bundle;
import android.net.Uri;
import android.content.Intent;
import android.webkit.WebView;
import android.webkit.WebSettings;
import android.webkit.WebViewClient;
import android.webkit.WebChromeClient;
import android.webkit.JavascriptInterface;
import androidx.browser.customtabs.CustomTabsIntent;

public class AdminActivity extends Activity {
    private WebView web;
    public class AdminBridge {
        @JavascriptInterface public void startOAuth(String url) {
            if (url == null || !url.startsWith("https://yfmapfvwyiatxsknaliu.supabase.co/auth/v1/authorize")) return;
            runOnUiThread(() -> { try { new CustomTabsIntent.Builder().build().launchUrl(AdminActivity.this, Uri.parse(url)); } catch(Exception e) { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); } });
        }
    }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(android.graphics.Color.rgb(9,13,24));
        getWindow().setNavigationBarColor(android.graphics.Color.rgb(9,13,24));
        web = new WebView(this); web.setBackgroundColor(android.graphics.Color.rgb(9,13,24));
        WebSettings s=web.getSettings(); s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true); s.setAllowFileAccess(true); s.setAllowContentAccess(true); s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW); s.setSupportZoom(false);
        web.addJavascriptInterface(new AdminBridge(),"PegadosAdmin");
        web.setWebViewClient(new WebViewClient()); web.setWebChromeClient(new WebChromeClient()); setContentView(web);
        loadIntent(getIntent());
    }
    private void loadIntent(Intent intent) {
        Uri data=intent!=null?intent.getData():null;
        if(data!=null && "pegadosadmin".equals(data.getScheme()) && "auth-callback".equals(data.getHost())) web.loadUrl("file:///android_asset/index.html?"+(data.getEncodedQuery()==null?"":data.getEncodedQuery()));
        else web.loadUrl("file:///android_asset/index.html");
    }
    @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);if(web!=null)loadIntent(intent);}
    @Override public void onBackPressed(){if(web!=null&&web.canGoBack())web.goBack();else super.onBackPressed();}
    @Override protected void onDestroy(){if(web!=null){web.destroy();web=null;}super.onDestroy();}
}
