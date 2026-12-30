package com.navid.banknote;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import org.json.JSONArray;
import org.json.JSONObject;

public final class MainActivity extends Activity {
    private static final String PAGE = "file:///android_asset/index.html";
    private SharedPreferences prefs;
    private WebView web;
    private FrameLayout root;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("MyAppPrefs", MODE_PRIVATE);
        root = new FrameLayout(this);
        web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setAllowFileAccess(false);
        web.getSettings().setAllowContentAccess(false);
        web.getSettings().setBlockNetworkLoads(true);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, String url) { return !PAGE.equals(url); }
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) { return !PAGE.equals(r.getUrl().toString()); }
        });
        web.addJavascriptInterface(new BankNoteBridge(), "BankNoteHost");
        root.addView(web);
        setContentView(root);
        paintBars(systemDark());
        web.loadUrl(PAGE);
    }

    private boolean systemDark() {
        return (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    }
    @Override public void onConfigurationChanged(Configuration config) {
        super.onConfigurationChanged(config);
        web.evaluateJavascript("window.bankSystemTheme && window.bankSystemTheme(" + systemDark() + ")", null);
    }
    private void paintBars(boolean dark) {
        int bg = Color.parseColor(dark ? "#16131d" : "#fbf8ff");
        root.setBackgroundColor(bg);
        web.setBackgroundColor(bg);
        getWindow().setStatusBarColor(Build.VERSION.SDK_INT < 23 ? Color.rgb(22,19,29) : bg);
        getWindow().setNavigationBarColor(Build.VERSION.SDK_INT < 26 ? Color.rgb(22,19,29) : bg);
        int flags = 0;
        if (!dark && Build.VERSION.SDK_INT >= 23) flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        if (!dark && Build.VERSION.SDK_INT >= 26) flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        getWindow().getDecorView().setSystemUiVisibility(flags);
    }

    public final class BankNoteBridge {
        @JavascriptInterface public String load() {
            String saved = prefs.getString("v2_state", null);
            if (saved != null) return saved;
            try {
                JSONObject data = new JSONObject();
                JSONArray values = new JSONArray();
                for (int i = 1; i <= 5; i++) values.put(prefs.getString("a" + i, ""));
                data.put("legacy", values);
                data.put("unit", prefs.getBoolean("currency_type", true) ? "toman" : "rial");
                return data.toString();
            } catch (Exception e) { return "{}"; }
        }
        @JavascriptInterface public void save(String state) {
            if (state != null && state.length() < 4096) prefs.edit().putString("v2_state", state).apply();
        }
        @JavascriptInterface public boolean isDark() { return systemDark(); }
        @JavascriptInterface public void theme(final boolean dark) {
            runOnUiThread(new Runnable() {
                @Override public void run() { paintBars(dark); }
            });
        }
        @JavascriptInterface public void copy(final String value) {
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    ClipboardManager manager = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                    if (manager != null) manager.setPrimaryClip(ClipData.newPlainText("BankNote", value));
                }
            });
        }
    }
}
