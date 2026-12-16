package com.banimazar.projectf;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private static final String APP_URL =
            "https://script.google.com/macros/s/AKfycbxTieARl5hoqKOqg2-50q5gSiYUTlBXFZSgUV84MTA7_4PVA68kZjMuxsnoxj02nUCVhA/exec";

    private WebView webView;
    private FrameLayout splashOverlay;
    private ProgressBar progressBar;
    private LinearLayout errorBanner;
    private TextView errorMessageText;
    private Button reconnectButton;

    private boolean isDismissing = false;
    private boolean isPageFinished = false;
    private boolean hasLoadError = false;
    private boolean canStartBar = false;
    private float density = 1f;

    private final Handler uiHandler = new Handler(Looper.getMainLooper());
    private final Runnable enableBarRunnable = () -> {
        canStartBar = true;
        if (progressBar != null && !isDismissing && !hasLoadError) {
            progressBar.setAlpha(1f);
            if (progressBar.getProgress() < 15) {
                setBarProgress(15);
            }
        }
    };
    private final Runnable safetyTimeoutRunnable = () -> {
        if (!hasLoadError && isNetworkAvailable()) {
            dismissOverlaySmoothly();
        } else if (hasLoadError || !isNetworkAvailable()) {
            showNetworkErrorBanner("تعذر الاتصال بالإنترنت. يرجى التحقق من الشبكة ثم الضغط على إعادة الاتصال.");
        }
    };

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        density = getResources().getDisplayMetrics().density;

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
        splashOverlay.setClipChildren(false);
        splashOverlay.setClipToPadding(false);
        splashOverlay.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));
        splashOverlay.setAlpha(1f);
        splashOverlay.setVisibility(View.VISIBLE);

        // خلفية الصورة الجديدة بملء الشاشة
        ImageView bgImageView = new ImageView(this);
        bgImageView.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
        ));
        bgImageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        bgImageView.setImageResource(R.drawable.splash_bg);
        bgImageView.setContentDescription("Splash Background");

        // الشعار بحجمه الكامل داخل الدائرة البيضاء في المنتصف
        ImageView logoView = new ImageView(this);
        int logoSizePx = (int) (120 * density);
        FrameLayout.LayoutParams logoParams = new FrameLayout.LayoutParams(
                logoSizePx,
                logoSizePx,
                Gravity.CENTER
        );
        logoView.setLayoutParams(logoParams);
        logoView.setImageResource(R.drawable.ic_dental_shield);
        logoView.setScaleX(1.5f);
        logoView.setScaleY(1.5f);
        logoView.setContentDescription("Logo");

        // شريط التحميل أسفل الدائرة
        int barWidthPx = (int) (220 * density);
        int barHeightPx = (int) (6 * density);
        int topOffsetFromCenterPx = (int) (132 * density);

        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        FrameLayout.LayoutParams barParams = new FrameLayout.LayoutParams(
                barWidthPx,
                barHeightPx,
                Gravity.CENTER_HORIZONTAL | Gravity.CENTER_VERTICAL
        );
        barParams.topMargin = topOffsetFromCenterPx;
        progressBar.setLayoutParams(barParams);
        progressBar.setMax(100);
        progressBar.setProgress(0);
        progressBar.setAlpha(0f);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            ColorStateList activeTint = ColorStateList.valueOf(Color.parseColor("#1B5E20"));
            ColorStateList trackTint = ColorStateList.valueOf(Color.parseColor("#2E1B5E20"));
            progressBar.setProgressTintList(activeTint);
            progressBar.setProgressBackgroundTintList(trackTint);
        }

        // تنبيه بإطار أحمر + مفتاح RECONNECT عند غياب الإنترنت أو فشل التحميل
        errorBanner = buildErrorBanner();
        FrameLayout.LayoutParams errorParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER_HORIZONTAL | Gravity.CENTER_VERTICAL
        );
        int horizontalMarginPx = (int) (24 * density);
        errorParams.leftMargin = horizontalMarginPx;
        errorParams.rightMargin = horizontalMarginPx;
        errorParams.topMargin = topOffsetFromCenterPx + (int) (20 * density);
        errorBanner.setLayoutParams(errorParams);
        errorBanner.setVisibility(View.GONE);

        splashOverlay.addView(bgImageView);
        splashOverlay.addView(logoView);
        splashOverlay.addView(progressBar);
        splashOverlay.addView(errorBanner);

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
                if ("about:blank".equals(url)) {
                    return;
                }
                isPageFinished = false;
                hasLoadError = false;
                hideErrorBanner();
                if (canStartBar) {
                    progressBar.setAlpha(1f);
                    setBarProgress(15);
                }
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                if ("about:blank".equals(url)) {
                    return;
                }
                if (hasLoadError) {
                    return;
                }
                isPageFinished = true;
                hideErrorBanner();
                progressBar.setAlpha(1f);
                setBarProgress(100);
                uiHandler.postDelayed(MainActivity.this::dismissOverlaySmoothly, 250);
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request == null || request.isForMainFrame()) {
                    handleMainFrameError(view);
                }
            }

            @Override
            @SuppressWarnings("deprecation")
            public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
                    if (failingUrl == null || failingUrl.equals(APP_URL) || failingUrl.equals(view.getUrl())) {
                        handleMainFrameError(view);
                    }
                }
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return false;
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                if (!canStartBar || hasLoadError) {
                    return;
                }
                progressBar.setAlpha(1f);
                setBarProgress(Math.max(newProgress, 15));
                if (newProgress >= 100 && isPageFinished) {
                    dismissOverlaySmoothly();
                }
            }
        });

        startInitialLoad();
    }

    private LinearLayout buildErrorBanner() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setGravity(Gravity.CENTER_HORIZONTAL);
        int padH = (int) (16 * density);
        int padV = (int) (14 * density);
        container.setPadding(padH, padV, padH, padV);

        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(Color.parseColor("#FFF5F5"));
        cardBg.setCornerRadius(14f * density);
        cardBg.setStroke((int) (2 * density), Color.parseColor("#D32F2F"));
        container.setBackground(cardBg);

        errorMessageText = new TextView(this);
        errorMessageText.setText("لا يوجد اتصال بالإنترنت حالياً");
        errorMessageText.setTextColor(Color.parseColor("#B71C1C"));
        errorMessageText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        errorMessageText.setGravity(Gravity.CENTER);
        errorMessageText.setTextDirection(View.TEXT_DIRECTION_ANY_RTL);

        reconnectButton = new Button(this);
        reconnectButton.setText("RECONNECT");
        reconnectButton.setTextColor(Color.WHITE);
        reconnectButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        reconnectButton.setAllCaps(true);
        int btnPadH = (int) (24 * density);
        int btnPadV = (int) (8 * density);
        reconnectButton.setPadding(btnPadH, btnPadV, btnPadH, btnPadV);

        GradientDrawable btnBg = new GradientDrawable();
        btnBg.setColor(Color.parseColor("#D32F2F"));
        btnBg.setCornerRadius(10f * density);
        reconnectButton.setBackground(btnBg);

        LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        btnParams.topMargin = (int) (10 * density);
        reconnectButton.setLayoutParams(btnParams);

        reconnectButton.setOnClickListener(v -> retryConnection());

        container.addView(errorMessageText);
        container.addView(reconnectButton);
        return container;
    }

    private void startInitialLoad() {
        isPageFinished = false;
        if (!isNetworkAvailable()) {
            hasLoadError = true;
            if (progressBar != null) {
                progressBar.setAlpha(0f);
            }
            showNetworkErrorBanner("لا يوجد اتصال بالإنترنت حالياً. اضغط RECONNECT للمحاولة.");
            return;
        }
        hasLoadError = false;
        hideErrorBanner();
        webView.loadUrl(APP_URL);
    }

    private void handleMainFrameError(WebView view) {
        hasLoadError = true;
        isPageFinished = false;
        if (progressBar != null) {
            progressBar.setAlpha(0f);
            progressBar.setProgress(0);
        }
        // منع ظهور صفحة الخطأ البيضاء الافتراضية WEB PAGE NOT AVAILABLE
        if (view != null) {
            view.stopLoading();
            view.loadUrl("about:blank");
        }
        showNetworkErrorBanner("تعذر تحميل الصفحة. تأكد من الاتصال بالإنترنت واضغط RECONNECT.");
    }

    private void retryConnection() {
        if (isDismissing) {
            return;
        }
        if (!isNetworkAvailable()) {
            hasLoadError = true;
            if (progressBar != null) {
                progressBar.setAlpha(0f);
            }
            showNetworkErrorBanner("ما زال الاتصال بالإنترنت غير متاح. حاول مرة أخرى.");
            return;
        }

        hasLoadError = false;
        isPageFinished = false;
        hideErrorBanner();
        canStartBar = true;
        if (progressBar != null) {
            progressBar.setAlpha(1f);
            setBarProgress(15);
        }

        uiHandler.removeCallbacks(safetyTimeoutRunnable);
        uiHandler.postDelayed(safetyTimeoutRunnable, 12000);

        webView.loadUrl(APP_URL);
    }

    private void showNetworkErrorBanner(String message) {
        if (splashOverlay != null && splashOverlay.getVisibility() != View.VISIBLE) {
            splashOverlay.setAlpha(1f);
            splashOverlay.setVisibility(View.VISIBLE);
        }
        if (errorMessageText != null && message != null) {
            errorMessageText.setText(message);
        }
        if (errorBanner != null) {
            errorBanner.setAlpha(1f);
            errorBanner.setVisibility(View.VISIBLE);
        }
    }

    private void hideErrorBanner() {
        if (errorBanner != null) {
            errorBanner.setVisibility(View.GONE);
        }
    }

    private boolean isNetworkAvailable() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) {
            return false;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            NetworkCapabilities caps = cm.getNetworkCapabilities(cm.getActiveNetwork());
            return caps != null && (
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                            || caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
                            || caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
            );
        } else {
            @SuppressWarnings("deprecation")
            NetworkInfo activeNetwork = cm.getActiveNetworkInfo();
            @SuppressWarnings("deprecation")
            boolean connected = activeNetwork != null && activeNetwork.isConnected();
            return connected;
        }
    }

    private void setBarProgress(int value) {
        if (progressBar == null || isDismissing || hasLoadError) {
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
        if (hasLoadError) {
            return;
        }
        if (splashOverlay == null || splashOverlay.getVisibility() != View.VISIBLE || isDismissing) {
            return;
        }
        isDismissing = true;
        hideErrorBanner();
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
