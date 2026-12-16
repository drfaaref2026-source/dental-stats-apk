package com.banimazar.projectf;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.animation.AccelerateDecelerateInterpolator;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public class GreenGradientDrawable extends Drawable {

    private static final float CIRCLE_DIAMETER_DP = 215f;

    private final Paint baseGradientPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint topGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint circleFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint topLeftDebossPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bottomRightHighlightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint outerRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final ValueAnimator glowAnimator;
    private float glowFactor = 0.5f;
    private int masterAlpha = 255;
    private float density = 1f;

    public GreenGradientDrawable() {
        this(1f);
    }

    public GreenGradientDrawable(float density) {
        this.density = Math.max(1f, density);
        circleFillPaint.setColor(Color.WHITE);

        glowAnimator = ValueAnimator.ofFloat(0f, 1f);
        glowAnimator.setDuration(2600);
        glowAnimator.setRepeatCount(ValueAnimator.INFINITE);
        glowAnimator.setRepeatMode(ValueAnimator.REVERSE);
        glowAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        glowAnimator.addUpdateListener(animation -> {
            glowFactor = (float) animation.getAnimatedValue();
            invalidateSelf();
        });
    }

    public void startGlow() {
        if (!glowAnimator.isStarted()) {
            glowAnimator.start();
        } else if (glowAnimator.isPaused()) {
            glowAnimator.resume();
        }
    }

    public void stopGlow() {
        if (glowAnimator.isRunning() || glowAnimator.isStarted()) {
            glowAnimator.cancel();
        }
    }

    @Override
    protected void onBoundsChange(Rect bounds) {
        super.onBoundsChange(bounds);
        int width = bounds.width();
        int height = bounds.height();
        if (width <= 0 || height <= 0) {
            return;
        }

        LinearGradient bgGradient = new LinearGradient(
                0f, 0f,
                0f, height,
                new int[]{
                        Color.parseColor("#1E8E4E"),
                        Color.parseColor("#4CAF7D"),
                        Color.parseColor("#B8DFC8"),
                        Color.parseColor("#EEF7F1"),
                        Color.parseColor("#FFFFFF")
                },
                new float[]{0f, 0.25f, 0.50f, 0.74f, 1f},
                Shader.TileMode.CLAMP
        );
        baseGradientPaint.setShader(bgGradient);

        RadialGradient topGlow = new RadialGradient(
                width * 0.5f,
                height * 0.08f,
                Math.max(width, height) * 0.65f,
                new int[]{
                        Color.parseColor("#AA2EBD59"),
                        Color.parseColor("#4466BB6A"),
                        Color.TRANSPARENT
                },
                new float[]{0f, 0.55f, 1f},
                Shader.TileMode.CLAMP
        );
        topGlowPaint.setShader(topGlow);

        float cx = width * 0.5f;
        float cy = height * 0.5f;
        float radius = (CIRCLE_DIAMETER_DP * density) * 0.5f;

        // ظل داخلي متوسط يتركز في الأعلى واليسار ليعطي عمق الحفر للأسفل
        RadialGradient debossShadow = new RadialGradient(
                cx - radius * 0.22f,
                cy - radius * 0.22f,
                radius * 1.15f,
                new int[]{
                        Color.parseColor("#54135C33"),
                        Color.parseColor("#241B5E20"),
                        Color.TRANSPARENT
                },
                new float[]{0.68f, 0.90f, 1f},
                Shader.TileMode.CLAMP
        );
        topLeftDebossPaint.setShader(debossShadow);

        // إضاءة داخلية خفيفة في الأسفل واليمين لإبراز حافة التجويف
        RadialGradient innerHighlight = new RadialGradient(
                cx + radius * 0.25f,
                cy + radius * 0.25f,
                radius * 1.12f,
                new int[]{
                        Color.TRANSPARENT,
                        Color.parseColor("#88FFFFFF"),
                        Color.parseColor("#CCFFFFFF")
                },
                new float[]{0f, 0.82f, 1f},
                Shader.TileMode.CLAMP
        );
        bottomRightHighlightPaint.setShader(innerHighlight);

        outerRimPaint.setStyle(Paint.Style.STROKE);
        outerRimPaint.setStrokeWidth(1.5f * density);
        outerRimPaint.setColor(Color.parseColor("#381B5E20"));
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        int width = getBounds().width();
        int height = getBounds().height();
        if (width <= 0 || height <= 0) {
            return;
        }

        canvas.drawRect(0f, 0f, width, height, baseGradientPaint);

        float alphaRatio = masterAlpha / 255f;
        int glowAlpha = (int) (alphaRatio * (110 + 115 * glowFactor));
        topGlowPaint.setAlpha(glowAlpha);
        canvas.drawRect(0f, 0f, width, height, topGlowPaint);

        float cx = width * 0.5f;
        float cy = height * 0.5f;
        float radius = (CIRCLE_DIAMETER_DP * density) * 0.5f;
        RectF circleRect = new RectF(cx - radius, cy - radius, cx + radius, cy + radius);

        int circleAlpha = (int) (255 * alphaRatio);
        circleFillPaint.setAlpha(circleAlpha);
        canvas.drawCircle(cx, cy, radius, circleFillPaint);

        int saveCount = canvas.save();
        canvas.clipPath(createCirclePath(circleRect));

        topLeftDebossPaint.setAlpha((int) (255 * alphaRatio));
        canvas.drawRect(circleRect, topLeftDebossPaint);

        bottomRightHighlightPaint.setAlpha((int) (255 * alphaRatio));
        canvas.drawRect(circleRect, bottomRightHighlightPaint);

        canvas.restoreToCount(saveCount);

        outerRimPaint.setAlpha((int) (255 * alphaRatio));
        canvas.drawCircle(cx, cy, radius, outerRimPaint);
    }

    private android.graphics.Path createCirclePath(RectF rect) {
        android.graphics.Path path = new android.graphics.Path();
        path.addOval(rect, android.graphics.Path.Direction.CW);
        return path;
    }

    @Override
    public void setAlpha(int alpha) {
        this.masterAlpha = alpha;
        baseGradientPaint.setAlpha(alpha);
        invalidateSelf();
    }

    @Override
    public int getAlpha() {
        return masterAlpha;
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter colorFilter) {
        baseGradientPaint.setColorFilter(colorFilter);
        topGlowPaint.setColorFilter(colorFilter);
        circleFillPaint.setColorFilter(colorFilter);
        topLeftDebossPaint.setColorFilter(colorFilter);
        bottomRightHighlightPaint.setColorFilter(colorFilter);
        outerRimPaint.setColorFilter(colorFilter);
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
