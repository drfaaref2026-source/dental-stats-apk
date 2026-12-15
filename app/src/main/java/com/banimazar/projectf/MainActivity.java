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
    private ProgressBar progressBar;
    private boolean isDismissing = false;
    private boolean isPageFinished = false;
    private boolean canStartBar = false;

    private final Handler uiHandler = new Handler(Looper.getMainLooper());
    private final Runnable enableBarRunnable = () -> {
        canStartBar = true;
        if (progressBar != null && !isDismissing) {
            progressBar.setAlpha(1f);
            if (progressBar.getProgress() < 15) {
                setBarProgress(15);
            }
        }
    };
    private final Runnable safetyTimeoutRunnable = this::dismissOverlaySmoothly;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        FrameLayout rootLayout = new FrameLayout(this);
        rootLayout.setBackgroundColor(Color.WHITE);
        rootLayout.setClipChildren(false);
        rootLayout.setClipToPadding(false);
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
        splashOverlay.setClipChildren(false);
        splashOverlay.setClipToPadding(false);
        splashOverlay.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));
        splashOverlay.setAlpha(1f);
        splashOverlay.setVisibility(View.VISIBLE);

        LinearLayout centerBox = new LinearLayout(this);
        centerBox.setOrientation(LinearLayout.VERTICAL);
        centerBox.setGravity(Gravity.CENTER);
        centerBox.setClipChildren(false);
        centerBox.setClipToPadding(false);
        FrameLayout.LayoutParams centerParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
        );
        centerBox.setLayoutParams(centerParams);

        ImageView logoView = new ImageView(this);
        int logoSizePx = (int) (120 * getResources().getDisplayMetrics().density);
        LinearLayout.LayoutParams logoParams = new LinearLayout.LayoutParams(logoSizePx, logoSizePx);
        logoView.setLayoutParams(logoParams);
        logoView.setImageResource(R.drawable.ic_dental_shield);
        logoView.setScaleX(1.5f);
        logoView.setScaleY(1.5f);
        logoView.setContentDescription("Logo");

        int barWidthPx = (int) (220 * getResources().getDisplayMetrics().density);
        int barHeightPx = (int) (6 * getResources().getDisplayMetrics().density);
        int topMarginPx = (int) (54 * getResources().getDisplayMetrics().density);

        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(barWidthPx, barHeightPx);
        barParams.topMargin = topMarginPx;
        progressBar.setLayoutParams(barParams);
        progressBar.setMax(100);
        progressBar.setProgress(0);
        progressBar.setAlpha(0f);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            ColorStateList activeTint = ColorStateList.valueOf(Color.parseColor("#0D47A1"));
            ColorStateList trackTint = ColorStateList.valueOf(Color.parseColor("#D6EAF8"));
            progressBar.setProgressTintList(activeTint);
            progressBar.setProgressBackgroundTintList(trackTint);
        }

        centerBox.addView(logoView);
        centerBox.addView(progressBar);
        splashOverlay.addView(centerBox);

        rootLayout.addView(webView);
        rootLayout.addView(splashOverlay);
        setContentView(rootLayout);

        uiHandler.postDelayed(enableBarRunnable, 150);
        uiHandler.postDelayed(safetyTimeoutRunnable, 12000);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                isPageFinished = false;
                if (canStartBar) {
                    progressBar.setAlpha(1f);
                    setBarProgress(15);
                }
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                isPageFinished = true;
                progressBar.setAlpha(1f);
                setBarProgress(100);
                uiHandler.postDelayed(MainActivity.this::dismissOverlaySmoothly, 250);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return false;
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                if (!canStartBar) {
                    return;
                }
                progressBar.setAlpha(1f);
                setBarProgress(Math.max(newProgress, 15));
                if (newProgress >= 100 && isPageFinished) {
                    dismissOverlaySmoothly();
                }
            }
        });

        webView.loadUrl(APP_URL);
    }

    private void setBarProgress(int value) {
        if (progressBar == null || isDismissing) {
            return;
        }
        int clamped = Math.max(0, Math.min(100, value));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            progressBar.setProgress(clamped, true);
        } else {
            progressBar.setProgress(clamped);
        }
    }

    private void dismissOverlaySmoothly() {
        uiHandler.removeCallbacks(safetyTimeoutRunnable);
        uiHandler.removeCallbacks(enableBarRunnable);
        if (splashOverlay == null || splashOverlay.getVisibility() != View.VISIBLE || isDismissing) {
            return;
        }
        isDismissing = true;
        setBarProgress(100);

        splashOverlay.animate()
                .alpha(0f)
                .setDuration(550)
                .withEndAction(() -> splashOverlay.setVisibility(View.GONE))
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
        uiHandler.removeCallbacks(enableBarRunnable);
        super.onDestroy();
    }
}
