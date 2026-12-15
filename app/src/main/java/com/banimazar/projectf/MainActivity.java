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
import android.widget.ProgressBar;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private static final String APP_URL =
            "https://script.google.com/macros/s/AKfycbxTieARl5hoqKOqg2-50q5gSiYUTlBXFZSgUV84MTA7_4PVA68kZjMuxsnoxj02nUCVhA/exec";

    private WebView webView;
    private ProgressBar topProgressBar;
    private ProgressBar centerLoader;
    private final Handler uiHandler = new Handler(Looper.getMainLooper());
    private final Runnable hideLoaderRunnable = this::hideCenterLoaderSmoothly;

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

        int barHeightPx = (int) (5 * getResources().getDisplayMetrics().density);
        topProgressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        FrameLayout.LayoutParams barParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                barHeightPx,
                Gravity.TOP
        );
        topProgressBar.setLayoutParams(barParams);
        topProgressBar.setMax(100);
        topProgressBar.setProgress(0);
        topProgressBar.setVisibility(View.GONE);

        centerLoader = new ProgressBar(this);
        int loaderSizePx = (int) (48 * getResources().getDisplayMetrics().density);
        FrameLayout.LayoutParams loaderParams = new FrameLayout.LayoutParams(
                loaderSizePx,
                loaderSizePx,
                Gravity.CENTER
        );
        centerLoader.setLayoutParams(loaderParams);
        centerLoader.setVisibility(View.VISIBLE);
        centerLoader.setAlpha(1f);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            ColorStateList primaryTint = ColorStateList.valueOf(Color.parseColor("#0D47A1"));
            topProgressBar.setProgressTintList(primaryTint);
            topProgressBar.setProgressBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#D6EAF8")));
            centerLoader.setIndeterminateTintList(primaryTint);
        }

        rootLayout.addView(webView);
        rootLayout.addView(centerLoader);
        rootLayout.addView(topProgressBar);
        setContentView(rootLayout);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                showTopProgress(15);
                centerLoader.setVisibility(View.VISIBLE);
                centerLoader.setAlpha(1f);
                uiHandler.removeCallbacks(hideLoaderRunnable);
                uiHandler.postDelayed(hideLoaderRunnable, 8000);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                finishTopProgress();
                hideCenterLoaderSmoothly();
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return false;
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                if (newProgress < 100) {
                    showTopProgress(Math.max(newProgress, 15));
                    if (newProgress >= 70) {
                        hideCenterLoaderSmoothly();
                    }
                } else {
                    finishTopProgress();
                    hideCenterLoaderSmoothly();
                }
            }
        });

        webView.loadUrl(APP_URL);
    }

    private void showTopProgress(int value) {
        if (topProgressBar.getVisibility() != View.VISIBLE) {
            topProgressBar.setVisibility(View.VISIBLE);
            topProgressBar.setAlpha(1f);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            topProgressBar.setProgress(value, true);
        } else {
            topProgressBar.setProgress(value);
        }
    }

    private void finishTopProgress() {
        topProgressBar.setProgress(100);
        topProgressBar.animate()
                .alpha(0f)
                .setDuration(250)
                .withEndAction(() -> {
                    topProgressBar.setVisibility(View.GONE);
                    topProgressBar.setProgress(0);
                })
                .start();
    }

    private void hideCenterLoaderSmoothly() {
        uiHandler.removeCallbacks(hideLoaderRunnable);
        if (centerLoader.getVisibility() == View.VISIBLE) {
            centerLoader.animate()
                    .alpha(0f)
                    .setDuration(250)
                    .withEndAction(() -> centerLoader.setVisibility(View.GONE))
                    .start();
        }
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
        uiHandler.removeCallbacks(hideLoaderRunnable);
        super.onDestroy();
    }
}
