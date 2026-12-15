package com.banimazar.projectf;

import android.annotation.SuppressLint;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private static final String APP_URL =
            "https://script.google.com/macros/s/AKfycbxTieARl5hoqKOqg2-50q5gSiYUTlBXFZSgUV84MTA7_4PVA68kZjMuxsnoxj02nUCVhA/exec";

    private WebView webView;
    private FrameLayout splashOverlay;
    private ProgressBar overlayProgressBar;
    private boolean isDismissingOverlay = false;
    private boolean isPageReady = false;

    private final Handler uiHandler = new Handler(Looper.getMainLooper());
    private final Runnable safetyTimeoutRunnable = this::dismissSplashOverlaySmoothly;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        FrameLayout rootLayout = new FrameLayout(this);
        rootLayout.setBackgroundColor(Color.WHITE);
        rootLayout.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        webView = new WebView(this);
        webView.setBackgroundColor(Color.WHITE);
        webView.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        splashOverlay = new FrameLayout(this);
        splashOverlay.setBackgroundColor(Color.WHITE);
        splashOverlay.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));
        splashOverlay.setAlpha(1f);
        splashOverlay.setVisibility(View.VISIBLE);

        LinearLayout centerBox = new LinearLayout(this);
        centerBox.setOrientation(LinearLayout.VERTICAL);
        centerBox.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams centerParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
        );
        centerBox.setLayoutParams(centerParams);

        ImageView logoView = new ImageView(this);
        int logoSizePx = (int) (140 * getResources().getDisplayMetrics().density);
        LinearLayout.LayoutParams logoParams = new LinearLayout.LayoutParams(logoSizePx, logoSizePx);
        logoView.setLayoutParams(logoParams);
        logoView.setImageResource(R.drawable.ic_dental_shield);
        logoView.setScaleX(1.35f);
        logoView.setScaleY(1.35f);
        logoView.setContentDescription("Logo");

        int barWidthPx = (int) (220 * getResources().getDisplayMetrics().density);
        int barHeightPx = (int) (6 * getResources().getDisplayMetrics().density);
        int topMarginPx = (int) (36 * getResources().getDisplayMetrics().density);

        overlayProgressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(barWidthPx, barHeightPx);
        barParams.topMargin = topMarginPx;
        overlayProgressBar.setLayoutParams(barParams);
        overlayProgressBar.setMax(100);
        overlayProgressBar.setProgress(15);
        overlayProgressBar.setVisibility(View.VISIBLE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            ColorStateList activeTint = ColorStateList.valueOf(Color.parseColor("#0D47A1"));
            ColorStateList trackTint = ColorStateList.valueOf(Color.parseColor("#D6EAF8"));
            overlayProgressBar.setProgressTintList(activeTint);
            overlayProgressBar.setProgressBackgroundTintList(trackTint);
        }

        centerBox.addView(logoView);
        centerBox.addView(overlayProgressBar);
        splashOverlay.addView(centerBox);

        rootLayout.addView(webView);
        rootLayout.addView(splashOverlay);
        setContentView(rootLayout);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                isPageReady = false;
                updateOverlayProgress(18);
                uiHandler.removeCallbacks(safetyTimeoutRunnable);
                uiHandler.postDelayed(safetyTimeoutRunnable, 12000);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                isPageReady = true;
                updateOverlayProgress(100);
                uiHandler.postDelayed(MainActivity.this::dismissSplashOverlaySmoothly, 250);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return false;
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                int target = Math.max(newProgress, 18);
                updateOverlayProgress(target);
                if (newProgress >= 100 && isPageReady) {
                    dismissSplashOverlaySmoothly();
                }
            }
        });

        uiHandler.postDelayed(safetyTimeoutRunnable, 12000);
        webView.loadUrl(APP_URL);
    }

    private void updateOverlayProgress(int progressValue) {
        if (overlayProgressBar == null || isDismissingOverlay) {
            return;
        }
        int clamped = Math.max(0, Math.min(100, progressValue));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            overlayProgressBar.setProgress(clamped, true);
        } else {
            overlayProgressBar.setProgress(clamped);
        }
    }

    private void dismissSplashOverlaySmoothly() {
        uiHandler.removeCallbacks(safetyTimeoutRunnable);
        if (splashOverlay == null || splashOverlay.getVisibility() != View.VISIBLE || isDismissingOverlay) {
            return;
        }
        isDismissingOverlay = true;
        updateOverlayProgress(100);

        splashOverlay.animate()
                .alpha(0f)
                .setDuration(550)
                .withEndAction(() -> {
                    splashOverlay.setVisibility(View.GONE);
                })
                .start();
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        uiHandler.removeCallbacks(safetyTimeoutRunnable);
        super.onDestroy();
    }
}
