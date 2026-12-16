package com.banimazar.projectf;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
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
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.LinearInterpolator;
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
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private static final String APP_URL =
            "https://script.google.com/macros/s/AKfycbxTieARl5hoqKOqg2-50q5gSiYUTlBXFZSgUV84MTA7_4PVA68kZjMuxsnoxj02nUCVhA/exec";

    private static final long MIN_SPLASH_DURATION_MS = 7000L;
    private static final long SAFETY_TIMEOUT_MS = 18000L;

    // ارتفاع إزاحة شريط Google Apps Script العلوي بالـ dp
    private static final float GAS_TOP_BANNER_OFFSET_DP = 46f;

    private static final float LOGO_BASE_SCALE = 1.5f;
    private static final float LOGO_PULSE_MIN = 1.46f;
    private static final float LOGO_PULSE_MAX = 1.54f;

    private static final int PURPLE_PRIMARY = Color.parseColor("#4A148C");
    private static final int PURPLE_TRACK = Color.parseColor("#334A148C");

    // إعدادات شريط التغطية العلوي لإخفاء رسالة Google Apps Script
    private static final float TOP_MASK_HEIGHT_DP = 44f;
    private static final int TOP_MASK_COLOR = Color.parseColor("#F4F6F9");

    private FrameLayout webHostContainer;
    private WebView webView;
    private View topMaskView;
    private FrameLayout splashOverlay;
    private ImageView bgImageView;
    private ImageView logoView;
    private FrameLayout barContainer;
    private View barFillView;
    private LinearLayout errorBanner;
    private TextView errorMessageText;
    private Button reconnectButton;

    private ValueAnimator barPaceAnimator;
    private ObjectAnimator logoPulseAnimator;

    private int currentProgress = 0;
    private int barWidthPx = 0;
    private int gasBannerScrollPx = 0;
    private boolean isDismissing = false;
    private boolean isPageFinished = false;
    private boolean minDurationElapsed = false;
    private boolean hasLoadError = false;
    private boolean canStartBar = false;
    private float density = 1f;

    private final Handler uiHandler = new Handler(Looper.getMainLooper());

    private final Runnable enableBarRunnable = () -> {
        if (hasLoadError || isDismissing) {
            return;
        }
        canStartBar = true;
        startSmoothBarPace();
    };

    private final Runnable minSplashDurationRunnable = () -> {
        minDurationElapsed = true;
        tryDismissIfReady();
    };

    private final Runnable safetyTimeoutRunnable = () -> {
        if (!hasLoadError && isNetworkAvailable()) {
            minDurationElapsed = true;
            isPageFinished = true;
            setBarProgress(100);
            dismissOverlaySmoothly();
        } else if (hasLoadError || !isNetworkAvailable()) {
            stopBarPaceAnimator();
            stopLogoPulse();
            showNetworkErrorBanner("تعذر الاتصال بالإنترنت. يرجى التحقق من الشبكة ثم الضغط على RECONNECT.");
        }
    };

    private final Runnable hideGasBannerRunnable = this::scrollPastGasBanner;

    @SuppressLint({"SetJavaScriptEnabled", "ClickableViewAccessibility"})
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
        );

        density = getResources().getDisplayMetrics().density;
        gasBannerScrollPx = (int) (GAS_TOP_BANNER_OFFSET_DP * density);

        FrameLayout rootLayout = new FrameLayout(this);
        rootLayout.setBackgroundColor(Color.WHITE);
        rootLayout.setClipChildren(false);
        rootLayout.setClipToPadding(false);
        rootLayout.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        webHostContainer = new FrameLayout(this);
        webHostContainer.setBackgroundColor(Color.WHITE);
        webHostContainer.setClipChildren(true);
        webHostContainer.setClipToPadding(true);
        webHostContainer.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        webView = new WebView(this);
        webView.setBackgroundColor(Color.WHITE);
        webView.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));
        webHostContainer.addView(webView);

        // إضافة شريط التغطية العلوي لتغطية رسالة Google Apps Script
        int topMaskHeightPx = (int) (TOP_MASK_HEIGHT_DP * density);
        topMaskView = new View(this);
        topMaskView.setBackgroundColor(TOP_MASK_COLOR);
        topMaskView.setClickable(false);
        topMaskView.setFocusable(false);
        webHostContainer.addView(topMaskView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                topMaskHeightPx,
                Gravity.TOP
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

        FrameLayout staticHeroLayer = new FrameLayout(this);
        staticHeroLayer.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
        ));
        staticHeroLayer.setClipChildren(false);
        staticHeroLayer.setClipToPadding(false);

        bgImageView = new ImageView(this);
        bgImageView.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
        ));
        bgImageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        bgImageView.setImageResource(R.drawable.splash_bg);
        bgImageView.setContentDescription("Splash Background");

        int logoSizePx = (int) (120 * density);
        logoView = new ImageView(this);
        FrameLayout.LayoutParams logoParams = new FrameLayout.LayoutParams(
                logoSizePx,
                logoSizePx,
                Gravity.CENTER
        );
        logoView.setLayoutParams(logoParams);
        logoView.setImageResource(R.drawable.ic_dental_shield);
        logoView.setScaleX(LOGO_BASE_SCALE);
        logoView.setScaleY(LOGO_BASE_SCALE);
        logoView.setContentDescription("Logo");

        staticHeroLayer.addView(bgImageView);
        staticHeroLayer.addView(logoView);

        barWidthPx = (int) (220 * density);
        int barHeightPx = (int) (6 * density);

        barContainer = new FrameLayout(this);
        FrameLayout.LayoutParams barParams = new FrameLayout.LayoutParams(
                barWidthPx,
                barHeightPx,
                Gravity.TOP | Gravity.CENTER_HORIZONTAL
        );
        barContainer.setLayoutParams(barParams);

        GradientDrawable trackBg = new GradientDrawable();
        trackBg.setColor(PURPLE_TRACK);
        trackBg.setCornerRadius(barHeightPx / 2f);
        barContainer.setBackground(trackBg);

        barFillView = new View(this);
        GradientDrawable fillBg = new GradientDrawable();
        fillBg.setColor(PURPLE_PRIMARY);
        fillBg.setCornerRadius(barHeightPx / 2f);
        barFillView.setBackground(fillBg);
        barContainer.addView(barFillView, new FrameLayout.LayoutParams(0, barHeightPx));

        errorBanner = buildErrorBanner();
        FrameLayout.LayoutParams errorParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.CENTER_HORIZONTAL
        );
        int horizontalMarginPx = (int) (24 * density);
        errorParams.leftMargin = horizontalMarginPx;
        errorParams.rightMargin = horizontalMarginPx;
        errorBanner.setLayoutParams(errorParams);
        errorBanner.setVisibility(View.GONE);

        splashOverlay.addView(staticHeroLayer);
        splashOverlay.addView(barContainer);
        splashOverlay.addView(errorBanner);

        rootLayout.addView(webHostContainer);
        rootLayout.addView(splashOverlay);
        setContentView(rootLayout);

        rootLayout.post(() -> {
            int parentH = rootLayout.getHeight();
            if (parentH <= 0) {
                return;
            }
            int barTopMargin = (int) ((parentH / 2f) + (132f * density));
            FrameLayout.LayoutParams updatedBarParams =
                    (FrameLayout.LayoutParams) barContainer.getLayoutParams();
            updatedBarParams.topMargin = barTopMargin;
            barContainer.setLayoutParams(updatedBarParams);

            FrameLayout.LayoutParams updatedErrorParams =
                    (FrameLayout.LayoutParams) errorBanner.getLayoutParams();
            updatedErrorParams.topMargin = barTopMargin + barHeightPx + (int) (18f * density);
            errorBanner.setLayoutParams(updatedErrorParams);

            updateBarFillWidth(currentProgress);
        });

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);

        webView.setOnScrollChangeListener((v, scrollX, scrollY, oldScrollX, oldScrollY) -> {
            if (scrollY < gasBannerScrollPx && isPageFinished && !hasLoadError) {
                webView.scrollTo(scrollX, gasBannerScrollPx);
            }
        });

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                if ("about:blank".equals(url)) {
                    return;
                }
                isPageFinished = false;
                hasLoadError = false;
                hideErrorBanner();
                if (canStartBar && currentProgress < 15) {
                    setBarProgress(15);
                }
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                if ("about:blank".equals(url) || hasLoadError) {
                    return;
                }
                isPageFinished = true;
                hideErrorBanner();

                scrollPastGasBanner();
                uiHandler.removeCallbacks(hideGasBannerRunnable);
                uiHandler.postDelayed(hideGasBannerRunnable, 350);
                uiHandler.postDelayed(hideGasBannerRunnable, 900);
                uiHandler.postDelayed(hideGasBannerRunnable, 1800);

                tryDismissIfReady();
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
                if (newProgress > currentProgress && newProgress < 90) {
                    setBarProgress(newProgress);
                }
            }
        });

        startLoadingSession();
    }

    private void scrollPastGasBanner() {
        if (webView == null || hasLoadError) {
            return;
        }
        webView.post(() -> {
            if (webView == null || hasLoadError) {
                return;
            }
            webView.scrollTo(0, gasBannerScrollPx);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                String js = "(function() {"
                        + "var targetY = " + (int) GAS_TOP_BANNER_OFFSET_DP + ";"
                        + "window.scrollTo(0, targetY);"
                        + "if (document.documentElement) { document.documentElement.scrollTop = targetY; }"
                        + "if (document.body) { document.body.scrollTop = targetY; }"
                        + "var all = document.querySelectorAll('div, section, main');"
                        + "for (var i = 0; i < all.length; i++) {"
                        + "  var el = all[i];"
                        + "  if (el.scrollHeight > el.clientHeight && el.clientHeight > 200) {"
                        + "    el.scrollTop = targetY;"
                        + "  }"
                        + "}"
                        + "})();";
                webView.evaluateJavascript(js, null);
            }
        });
    }

    private void updateBarFillWidth(int progress) {
        if (barFillView == null || barWidthPx <= 0) {
            return;
        }
        int clamped = Math.max(0, Math.min(100, progress));
        int targetW = (int) ((barWidthPx * clamped) / 100f);
        ViewGroup.LayoutParams params = barFillView.getLayoutParams();
        if (params != null && params.width != targetW) {
            params.width = targetW;
            barFillView.setLayoutParams(params);
        }
    }

    private void startLoadingSession() {
        isPageFinished = false;
        minDurationElapsed = false;
        hasLoadError = false;
        canStartBar = false;
        currentProgress = 0;

        uiHandler.removeCallbacks(enableBarRunnable);
        uiHandler.removeCallbacks(minSplashDurationRunnable);
        uiHandler.removeCallbacks(safetyTimeoutRunnable);
        uiHandler.removeCallbacks(hideGasBannerRunnable);
        stopBarPaceAnimator();
        stopLogoPulse();

        if (!isNetworkAvailable()) {
            hasLoadError = true;
            if (barContainer != null) {
                barContainer.setAlpha(0f);
            }
            updateBarFillWidth(0);
            showNetworkErrorBanner("لا يوجد اتصال بالإنترنت حالياً. اضغط RECONNECT للمحاولة.");
            return;
        }

        hideErrorBanner();
        updateBarFillWidth(0);
        if (barContainer != null) {
            barContainer.setAlpha(1f);
        }

        startLogoPulse();

        uiHandler.postDelayed(enableBarRunnable, 150);
        uiHandler.postDelayed(minSplashDurationRunnable, MIN_SPLASH_DURATION_MS);
        uiHandler.postDelayed(safetyTimeoutRunnable, SAFETY_TIMEOUT_MS);

        webView.loadUrl(APP_URL);
    }

    private void startLogoPulse() {
        stopLogoPulse();
        if (logoView == null || isDismissing) {
            return;
        }
        logoView.setScaleX(LOGO_PULSE_MIN);
        logoView.setScaleY(LOGO_PULSE_MIN);

        PropertyValuesHolder scaleXHolder = PropertyValuesHolder.ofFloat(
                View.SCALE_X, LOGO_PULSE_MIN, LOGO_PULSE_MAX
        );
        PropertyValuesHolder scaleYHolder = PropertyValuesHolder.ofFloat(
                View.SCALE_Y, LOGO_PULSE_MIN, LOGO_PULSE_MAX
        );

        logoPulseAnimator = ObjectAnimator.ofPropertyValuesHolder(logoView, scaleXHolder, scaleYHolder);
        logoPulseAnimator.setDuration(1000L);
        logoPulseAnimator.setRepeatCount(ValueAnimator.INFINITE);
        logoPulseAnimator.setRepeatMode(ValueAnimator.REVERSE);
        logoPulseAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        logoPulseAnimator.start();
    }

    private void stopLogoPulse() {
        if (logoPulseAnimator != null) {
            logoPulseAnimator.cancel();
            logoPulseAnimator = null;
        }
        if (logoView != null) {
            logoView.setScaleX(LOGO_BASE_SCALE);
            logoView.setScaleY(LOGO_BASE_SCALE);
        }
    }

    private void startSmoothBarPace() {
        stopBarPaceAnimator();
        if (barContainer == null || hasLoadError || isDismissing) {
            return;
        }
        int startVal = Math.max(8, currentProgress);
        barPaceAnimator = ValueAnimator.ofInt(startVal, 85);
        barPaceAnimator.setDuration(MIN_SPLASH_DURATION_MS - 150);
        barPaceAnimator.setInterpolator(new LinearInterpolator());
        barPaceAnimator.addUpdateListener(animator -> {
            if (!hasLoadError && !isDismissing) {
                int animatedVal = (int) animator.getAnimatedValue();
                if (animatedVal >= currentProgress) {
                    setBarProgress(animatedVal);
                }
            }
        });
        barPaceAnimator.start();
    }

    private void stopBarPaceAnimator() {
        if (barPaceAnimator != null) {
            barPaceAnimator.cancel();
            barPaceAnimator = null;
        }
    }

    private void tryDismissIfReady() {
        if (hasLoadError || isDismissing) {
            return;
        }
        if (isPageFinished && minDurationElapsed) {
            stopBarPaceAnimator();
            if (barContainer != null) {
                barContainer.setAlpha(1f);
            }
            setBarProgress(100);
            uiHandler.postDelayed(this::dismissOverlaySmoothly, 220);
        }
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

    private void handleMainFrameError(WebView view) {
        hasLoadError = true;
        isPageFinished = false;
        stopBarPaceAnimator();
        stopLogoPulse();
        if (barContainer != null) {
            barContainer.setAlpha(0f);
        }
        currentProgress = 0;
        updateBarFillWidth(0);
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
            stopBarPaceAnimator();
            stopLogoPulse();
            if (barContainer != null) {
                barContainer.setAlpha(0f);
            }
            showNetworkErrorBanner("ما زال الاتصال بالإنترنت غير متاح. حاول مرة أخرى.");
            return;
        }

        startLoadingSession();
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
        if (barFillView == null || isDismissing || hasLoadError) {
            return;
        }
        int clamped = Math.max(0, Math.min(100, value));
        currentProgress = clamped;
        updateBarFillWidth(clamped);
    }

    private void dismissOverlaySmoothly() {
        uiHandler.removeCallbacks(safetyTimeoutRunnable);
        uiHandler.removeCallbacks(enableBarRunnable);
        uiHandler.removeCallbacks(minSplashDurationRunnable);
        stopBarPaceAnimator();
        stopLogoPulse();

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
        uiHandler.removeCallbacks(minSplashDurationRunnable);
        uiHandler.removeCallbacks(hideGasBannerRunnable);
        stopBarPaceAnimator();
        stopLogoPulse();
        super.onDestroy();
    }
}
