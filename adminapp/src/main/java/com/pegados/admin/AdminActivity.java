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
import org.json.JSONObject;

public class AdminActivity extends Activity {
    private WebView web;
    private Intent pendingCallback;
    public class AdminBridge {
        @JavascriptInterface public void startOAuth(String url) {
            if (url == null || !url.startsWith("https://yfmapfvwyiatxsknaliu.supabase.co/auth/v1/authorize")) return;
            Uri original=Uri.parse(url);
            Uri.Builder builder=new Uri.Builder()
                .scheme(original.getScheme())
                .authority(original.getAuthority())
                .appendPath("auth")
                .appendPath("v1")
                .appendPath("authorize");
            for(String name:original.getQueryParameterNames()){
                if("redirect_to".equals(name)) continue;
                for(String value:original.getQueryParameters(name)) builder.appendQueryParameter(name,value);
            }
            builder.appendQueryParameter("redirect_to","pegadosadmin://auth-callback");
            Uri fixed=builder.build();
            runOnUiThread(() -> { try { new CustomTabsIntent.Builder().build().launchUrl(AdminActivity.this, fixed); } catch(Exception e) { startActivity(new Intent(Intent.ACTION_VIEW, fixed)); } });
        }
    }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(android.graphics.Color.rgb(9,13,24));
        getWindow().setNavigationBarColor(android.graphics.Color.rgb(9,13,24));
        web=new WebView(this); web.setBackgroundColor(android.graphics.Color.rgb(9,13,24));
        WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(true);s.setAllowContentAccess(true);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);s.setSupportZoom(false);
        web.addJavascriptInterface(new AdminBridge(),"PegadosAdmin");
        web.setWebViewClient(new WebViewClient(){@Override public void onPageFinished(WebView v,String u){super.onPageFinished(v,u);Intent pending=pendingCallback!=null?pendingCallback:getIntent();deliverCallback(pending);}});
        web.setWebChromeClient(new WebChromeClient());setContentView(web);web.loadUrl("file:///android_asset/index.html");
    }
    private void deliverCallback(Intent intent) {
        Uri data=intent!=null?intent.getData():null;
        if(data==null||!"pegadosadmin".equals(data.getScheme())||!"auth-callback".equals(data.getHost()))return;
        String fragment=data.getFragment();
        String query=data.getQuery();
        String payload=(fragment!=null&&!fragment.isEmpty())?fragment:query;
        if(payload==null||payload.isEmpty())return;
        Uri params=Uri.parse("https://callback.local/?"+payload);
        String oauthError=params.getQueryParameter("error_description");
        if(oauthError!=null){web.evaluateJavascript("document.getElementById('auth-error').textContent="+JSONObject.quote(oauthError),null);setIntent(new Intent());pendingCallback=null;return;}
        try {
            JSONObject tokens=new JSONObject();
            for(String key:new String[]{"code","access_token","refresh_token","expires_in","token_type","provider_token","error","error_description"}){String value=params.getQueryParameter(key);if(value!=null)tokens.put(key.equals("error_description")?"error":key,value);}
            web.evaluateJavascript("window.handleNativeOAuthCallback && window.handleNativeOAuthCallback("+tokens.toString()+")",null);
            setIntent(new Intent());pendingCallback=null;
        }catch(Exception ignored){}
    }
    @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);pendingCallback=intent;if(web!=null&&web.getProgress()>=100)deliverCallback(intent);}
    @Override public void onBackPressed(){if(web!=null&&web.canGoBack())web.goBack();else super.onBackPressed();}
    @Override protected void onDestroy(){if(web!=null){web.destroy();web=null;}super.onDestroy();}
}
