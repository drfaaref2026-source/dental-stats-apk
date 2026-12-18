package com.banimazar.projectf;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.app.DownloadManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.util.Base64;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.URLUtil;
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
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import android.content.Intent;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.FileProvider;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

public class MainActivity extends AppCompatActivity {

    private static final String APP_URL =
            "https://script.google.com/macros/s/AKfycbxTieARl5hoqKOqg2-50q5gSiYUTlBXFZSgUV84MTA7_4PVA68kZjMuxsnoxj02nUCVhA/exec";

    private static final long MIN_SPLASH_DURATION_MS = 7000L;
    private static final long SAFETY_TIMEOUT_MS = 18000L;

    private static final float LOGO_BASE_SCALE = 1.5f;
    private static final float LOGO_PULSE_MIN = 1.46f;
    private static final float LOGO_PULSE_MAX = 1.54f;

    private static final int PURPLE_PRIMARY = Color.parseColor("#4A148C");
    private static final int PURPLE_TRACK = Color.parseColor("#334A148C");

    private static final float TOP_MASK_HEIGHT_DP = 90f;
    private static final int TOP_MASK_COLOR = Color.parseColor("#4A148C");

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

    @SuppressLint({"SetJavaScriptEnabled", "ClickableViewAccessibility"})
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
        );

        density = getResources().getDisplayMetrics().density;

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

        int topMaskHeightPx = (int) (TOP_MASK_HEIGHT_DP * density);
        topMaskView = new View(this);
        topMaskView.setBackgroundColor(TOP_MASK_COLOR);
        topMaskView.setClickable(true);
        topMaskView.setFocusable(true);
        topMaskView.setOnTouchListener((v, event) -> true);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            topMaskView.setElevation(8f * density);
        }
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            splashOverlay.setElevation(16f * density);
        }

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
            int barTopMargin = (int) ((parentH / 2f) + (160f * density));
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
        settings.setAllowFileAccess(true);
        settings.setJavaScriptCanOpenWindowsAutomatically(true);
        settings.setSupportMultipleWindows(true);

        webView.addJavascriptInterface(new ExportBridge(), "ExportBridge");

        webView.setDownloadListener((url, userAgent, contentDisposition, mimetype, contentLength) ->
                handleIncomingDownload(url, userAgent, contentDisposition, mimetype));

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
                if (request != null && request.getUrl() != null) {
                    String targetUrl = request.getUrl().toString();
                    if (isDownloadableUrl(targetUrl)) {
                        handleIncomingDownload(targetUrl, settings.getUserAgentString(), null, null);
                        return true;
                    }
                }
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

            @Override
            public boolean onCreateWindow(WebView view, boolean isDialog, boolean isUserGesture, Message resultMsg) {
                WebView tempView = new WebView(MainActivity.this);
                tempView.getSettings().setJavaScriptEnabled(true);
                tempView.setWebViewClient(new WebViewClient() {
                    @Override
                    public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                        if (req != null && req.getUrl() != null) {
                            String url = req.getUrl().toString();
                            if (isDownloadableUrl(url)) {
                                handleIncomingDownload(url, tempView.getSettings().getUserAgentString(), null, null);
                            } else {
                                webView.loadUrl(url);
                            }
                        }
                        return true;
                    }

                    @Override
                    @SuppressWarnings("deprecation")
                    public boolean shouldOverrideUrlLoading(WebView v, String url) {
                        if (url != null) {
                            if (isDownloadableUrl(url)) {
                                handleIncomingDownload(url, tempView.getSettings().getUserAgentString(), null, null);
                            } else {
                                webView.loadUrl(url);
                            }
                        }
                        return true;
                    }
                });
                tempView.setDownloadListener((url, userAgent, contentDisposition, mimetype, contentLength) ->
                        handleIncomingDownload(url, userAgent, contentDisposition, mimetype));

                if (resultMsg != null && resultMsg.obj instanceof WebView.WebViewTransport) {
                    WebView.WebViewTransport transport = (WebView.WebViewTransport) resultMsg.obj;
                    transport.setWebView(tempView);
                    resultMsg.sendToTarget();
                    return true;
                }
                return false;
            }
        });

        startLoadingSession();
    }

    private boolean isDownloadableUrl(String url) {
        if (url == null) {
            return false;
        }
        String lower = url.toLowerCase();
        return lower.startsWith("blob:")
                || lower.startsWith("data:")
                || lower.contains("export=download")
                || lower.contains("format=xlsx")
                || lower.contains("format=csv")
                || lower.contains("format=pdf")
                || lower.endsWith(".xlsx")
                || lower.endsWith(".xls")
                || lower.endsWith(".csv")
                || lower.endsWith(".pdf")
                || lower.endsWith(".docx")
                || lower.endsWith(".zip");
    }

    private void handleIncomingDownload(String url, String userAgent, String contentDisposition, String mimetype) {
        if (url == null || url.trim().isEmpty()) {
            return;
        }
        String fileName = URLUtil.guessFileName(url, contentDisposition, mimetype);
        if (url.startsWith("blob:")) {
            downloadBlobUrl(url, fileName, mimetype);
            return;
        }
        if (url.startsWith("data:")) {
            saveDataUrlToDownloads(url, fileName);
            return;
        }
        startStandardDownload(url, userAgent, mimetype, fileName);
    }

    private void startStandardDownload(String url, String userAgent, String mimetype, String fileName) {
        try {
            DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url));
            if (mimetype != null && !mimetype.trim().isEmpty()) {
                request.setMimeType(mimetype);
            }
            String cookies = CookieManager.getInstance().getCookie(url);
            if (cookies != null && !cookies.isEmpty()) {
                request.addRequestHeader("Cookie", cookies);
            }
            if (userAgent != null && !userAgent.isEmpty()) {
                request.addRequestHeader("User-Agent", userAgent);
            }
            request.setDescription("جاري تحميل الملف...");
            request.setTitle(fileName);
            request.allowScanningByMediaScanner();
            request.setNotificationVisibility(
                    DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
            );
            request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName);

            DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm != null) {
                dm.enqueue(request);
                Toast.makeText(this, "بدأ تحميل: " + fileName, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "تعذر الوصول لمدير التحميل", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, "تعذر بدء التحميل: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void downloadBlobUrl(String blobUrl, String fileName, String mimetype) {
        if (webView == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.KITKAT) {
            Toast.makeText(this, "هذا النوع من التحميل غير مدعوم على هذا الجهاز", Toast.LENGTH_SHORT).show();
            return;
        }
        String safeFileName = (fileName == null || fileName.trim().isEmpty())
                ? "exported_file"
                : fileName.replace("'", "_");
        String safeMime = (mimetype == null || mimetype.trim().isEmpty())
                ? "application/octet-stream"
                : mimetype.replace("'", "");

        String js = "(function() {"
                + "fetch('" + blobUrl + "')"
                + ".then(function(res) { return res.blob(); })"
                + ".then(function(blob) {"
                + "  var reader = new FileReader();"
                + "  reader.onloadend = function() {"
                + "    ExportBridge.receiveFileData('" + safeFileName + "', '" + safeMime + "', reader.result);"
                + "  };"
                + "  reader.readAsDataURL(blob);"
                + "})"
                + ".catch(function(err) {"
                + "  ExportBridge.onExportError(String(err));"
                + "});"
                + "})();";
        webView.evaluateJavascript(js, null);
    }

    private void saveDataUrlToDownloads(String dataUrl, String fileName) {
        try {
            int commaIndex = dataUrl.indexOf(',');
            if (commaIndex == -1) {
                Toast.makeText(this, "بيانات الملف غير صالحة", Toast.LENGTH_SHORT).show();
                return;
            }
            String base64Part = dataUrl.substring(commaIndex + 1);
            byte[] fileBytes = Base64.decode(base64Part, Base64.DEFAULT);

            File downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
            if (!downloadsDir.exists() && !downloadsDir.mkdirs()) {
                Toast.makeText(this, "تعذر الوصول لمجلد التنزيلات", Toast.LENGTH_SHORT).show();
                return;
            }
            String cleanName = (fileName == null) ? "" : fileName.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
            String targetName = cleanName.isEmpty()
                    ? "exported_file_" + System.currentTimeMillis()
                    : cleanName;
            File outFile = new File(downloadsDir, targetName);
            try (FileOutputStream fos = new FileOutputStream(outFile)) {
                fos.write(fileBytes);
                fos.flush();
            }
            Toast.makeText(this, "تم حفظ الملف في التنزيلات: " + targetName, Toast.LENGTH_LONG).show();
            promptOpenDownloadedFile(outFile);
        } catch (IOException | IllegalArgumentException e) {
            Toast.makeText(this, "فشل حفظ الملف: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private class ExportBridge {
        @JavascriptInterface
        public void receiveFileData(String fileName, String mimetype, String dataUrl) {
            runOnUiThread(() -> saveDataUrlToDownloads(dataUrl, fileName));
        }

        @JavascriptInterface
        public void onExportError(String error) {
            runOnUiThread(() ->
                    Toast.makeText(MainActivity.this, "تعذر تصدير الملف: " + error, Toast.LENGTH_SHORT).show()
            );
        }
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

    private void promptOpenDownloadedFile(File file) {
        if (file == null || !file.exists() || isFinishing() || isDestroyed()) {
            return;
        }

        int greenStroke = Color.parseColor("#2E7D32");
        int greenFill = Color.parseColor("#2E7D32");
        int cardBgColor = Color.parseColor("#F6FBF7");

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int padH = (int) (20 * density);
        int padV = (int) (18 * density);
        container.setPadding(padH, padV, padH, padV);

        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(cardBgColor);
        cardBg.setCornerRadius(16f * density);
        cardBg.setStroke((int) (2.5f * density), greenStroke);
        container.setBackground(cardBg);

        TextView titleView = new TextView(this);
        titleView.setText("تم حفظ الملف بنجاح");
        titleView.setTextColor(Color.parseColor("#1B5E20"));
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
        titleView.setTypeface(titleView.getTypeface(), android.graphics.Typeface.BOLD);
        titleView.setGravity(Gravity.START);
        container.addView(titleView);

        TextView msgView = new TextView(this);
        msgView.setText("هل تريد فتح الملف الآن؟\n" + file.getName());
        msgView.setTextColor(Color.parseColor("#263238"));
        msgView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        msgView.setGravity(Gravity.START);
        LinearLayout.LayoutParams msgParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        msgParams.topMargin = (int) (10 * density);
        container.addView(msgView, msgParams);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(container)
                .setCancelable(true)
                .create();

        LinearLayout buttonsRow = new LinearLayout(this);
        buttonsRow.setOrientation(LinearLayout.HORIZONTAL);
        buttonsRow.setGravity(Gravity.END);
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        rowParams.topMargin = (int) (18 * density);
        buttonsRow.setLayoutParams(rowParams);

        Button noBtn = new Button(this);
        noBtn.setText("لا");
        noBtn.setTextColor(greenStroke);
        noBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        noBtn.setAllCaps(false);
        int btnPadH = (int) (22 * density);
        int btnPadV = (int) (9 * density);
        noBtn.setPadding(btnPadH, btnPadV, btnPadH, btnPadV);

        GradientDrawable noBg = new GradientDrawable();
        noBg.setColor(Color.WHITE);
        noBg.setCornerRadius(10f * density);
        noBg.setStroke((int) (1.5f * density), greenStroke);
        noBtn.setBackground(noBg);

        LinearLayout.LayoutParams noParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        noParams.setMarginEnd((int) (10 * density));
        noBtn.setLayoutParams(noParams);

        Button yesBtn = new Button(this);
        yesBtn.setText("نعم");
        yesBtn.setTextColor(Color.WHITE);
        yesBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        yesBtn.setAllCaps(false);
        yesBtn.setPadding(btnPadH, btnPadV, btnPadH, btnPadV);

        GradientDrawable yesBg = new GradientDrawable();
        yesBg.setColor(greenFill);
        yesBg.setCornerRadius(10f * density);
        yesBtn.setBackground(yesBg);

        yesBtn.setOnClickListener(v -> {
            dialog.dismiss();
            openDownloadedFile(file);
        });
        noBtn.setOnClickListener(v -> dialog.dismiss());

        buttonsRow.addView(noBtn);
        buttonsRow.addView(yesBtn);
        container.addView(buttonsRow);

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        }

        dialog.show();
    }

    private void openDownloadedFile(File file) {
        try {
            Uri uri = FileProvider.getUriForFile(
                    this,
                    getPackageName() + ".fileprovider",
                    file
            );
            String mime = getMimeTypeFromName(file.getName());
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, mime);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "لا يوجد تطبيق مناسب لفتح هذا الملف", Toast.LENGTH_SHORT).show();
        }
    }

    private String getMimeTypeFromName(String name) {
        String lower = name.toLowerCase();
        if (lower.endsWith(".pdf")) return "application/pdf";
        if (lower.endsWith(".csv")) return "text/csv";
        if (lower.endsWith(".xlsx")) return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
        if (lower.endsWith(".xls")) return "application/vnd.ms-excel";
        if (lower.endsWith(".docx")) return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
        return "*/*";
    }

    @Override
    protected void onDestroy() {
        uiHandler.removeCallbacks(safetyTimeoutRunnable);
        uiHandler.removeCallbacks(enableBarRunnable);
        uiHandler.removeCallbacks(minSplashDurationRunnable);
        stopBarPaceAnimator();
        stopLogoPulse();
        super.onDestroy();
    }
}
