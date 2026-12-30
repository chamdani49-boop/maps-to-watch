package com.mapstowatch;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/** Shows the app's own pages from assets/ui. The same drawings make the watch faces, so the two always match. */
public final class MainActivity extends Activity {
    private static final String PAGE = "file:///android_asset/ui/index.html";
    private static final int EDGE_TO_EDGE = View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
    private static final int DARK_ICONS = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;

    private WebView web;
    private boolean isLoaded;
    private int topPx;
    private int bottomPx;

    @Override
    @SuppressLint("SetJavaScriptEnabled") // Only pages inside this app are loaded, and the app has no internet permission.
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setBlockNetworkLoads(true);
        web.getSettings().setTextZoom(100);
        web.setVerticalScrollBarEnabled(false);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                isLoaded = true;
                sendInsets();
            }

            /** Android can stop the page's process to free memory. Without this, the whole app would close. */
            @Override
            public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
                recreate();
                return true;
            }
        });
        web.addJavascriptInterface(new AppBridge(this), "Phone");
        web.setOnApplyWindowInsetsListener((view, insets) -> {
            keepInsets(insets);
            return insets;
        });
        getWindow().setStatusBarColor(0);
        getWindow().setNavigationBarColor(0);
        setContentView(web);
        setDarkIcons(false);
        web.loadUrl(PAGE);
        askForNotifications();
    }

    @Override
    protected void onResume() {
        super.onResume();
        web.onResume();
    }

    @Override
    protected void onPause() {
        web.onPause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        web.destroy();
        super.onDestroy();
    }

    /** Back closes the open page first, then the app. */
    @Override
    public void onBackPressed() {
        web.evaluateJavascript("window.App ? App.back() : false", closed -> {
            if (!"true".equals(closed)) finish();
        });
    }

    void askForNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(new String[] {Manifest.permission.POST_NOTIFICATIONS}, 0);
        }
    }

    void setDarkIcons(boolean isDark) {
        web.setSystemUiVisibility(EDGE_TO_EDGE | (isDark ? DARK_ICONS : 0));
    }

    private void keepInsets(WindowInsets insets) {
        topPx = insets.getSystemWindowInsetTop();
        bottomPx = insets.getSystemWindowInsetBottom();
        sendInsets();
    }

    private void sendInsets() {
        if (!isLoaded) return;
        float density = getResources().getDisplayMetrics().density;
        web.evaluateJavascript("App.insets(" + topPx / density + "," + bottomPx / density + ")", null);
    }
}
