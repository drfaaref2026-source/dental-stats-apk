package com.banimazar.projectf;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.animation.AccelerateDecelerateInterpolator;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public class PurpleShimmerDrawable extends Drawable {

    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shimmerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private LinearGradient shimmerShader;
    private final Matrix shimmerMatrix = new Matrix();

    private final ValueAnimator shimmerAnimator;
    private final ValueAnimator glowAnimator;

    private float shimmerProgress = -0.35f;
    private float glowFactor = 0.5f;
    private int masterAlpha = 255;

    public PurpleShimmerDrawable() {
        shimmerAnimator = ValueAnimator.ofFloat(-0.35f, 1.35f);
        shimmerAnimator.setDuration(1900);
        shimmerAnimator.setRepeatCount(ValueAnimator.INFINITE);
        shimmerAnimator.setRepeatMode(ValueAnimator.RESTART);
        shimmerAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        shimmerAnimator.addUpdateListener(animation -> {
            shimmerProgress = (float) animation.getAnimatedValue();
            invalidateSelf();
        });

        glowAnimator = ValueAnimator.ofFloat(0.25f, 0.85f);
        glowAnimator.setDuration(2400);
        glowAnimator.setRepeatCount(ValueAnimator.INFINITE);
        glowAnimator.setRepeatMode(ValueAnimator.REVERSE);
        glowAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        glowAnimator.addUpdateListener(animation -> {
            glowFactor = (float) animation.getAnimatedValue();
            invalidateSelf();
        });
    }

    public void startEffects() {
        if (!shimmerAnimator.isStarted()) {
            shimmerAnimator.start();
        } else if (shimmerAnimator.isPaused()) {
            shimmerAnimator.resume();
        }

        if (!glowAnimator.isStarted()) {
            glowAnimator.start();
        } else if (glowAnimator.isPaused()) {
            glowAnimator.resume();
        }
    }

    public void stopEffects() {
        if (shimmerAnimator.isRunning() || shimmerAnimator.isStarted()) {
            shimmerAnimator.cancel();
        }
        if (glowAnimator.isRunning() || glowAnimator.isStarted()) {
            glowAnimator.cancel();
        }
    }

    @Override
    protected void onBoundsChange(android.graphics.Rect bounds) {
        super.onBoundsChange(bounds);
        int width = bounds.width();
        int height = bounds.height();
        if (width <= 0 || height <= 0) {
            return;
        }

        LinearGradient verticalBg = new LinearGradient(
                0f, 0f,
                0f, height,
                new int[]{
                        Color.parseColor("#FFFFFF"),
                        Color.parseColor("#FFFFFF"),
                        Color.parseColor("#F5E6FA"),
                        Color.parseColor("#BA68C8"),
                        Color.parseColor("#8E24AA")
                },
                new float[]{0f, 0.24f, 0.56f, 0.82f, 1f},
                Shader.TileMode.CLAMP
        );
        bgPaint.setShader(verticalBg);

        RadialGradient bottomGlow = new RadialGradient(
                width * 0.5f,
                height * 0.92f,
                Math.max(width, height) * 0.55f,
                new int[]{
                        Color.parseColor("#88E040FB"),
                        Color.parseColor("#33BA68C8"),
                        Color.TRANSPARENT
                },
                new float[]{0f, 0.55f, 1f},
                Shader.TileMode.CLAMP
        );
        glowPaint.setShader(bottomGlow);

        float diagLength = (float) Math.hypot(width, height);
        shimmerShader = new LinearGradient(
                0f, 0f,
                diagLength * 0.36f, diagLength * 0.36f,
                new int[]{
                        Color.TRANSPARENT,
                        Color.parseColor("#44FFFFFF"),
                        Color.parseColor("#CCFFFFFF"),
                        Color.parseColor("#44FFFFFF"),
                        Color.TRANSPARENT
                },
                new float[]{0f, 0.34f, 0.50f, 0.66f, 1f},
                Shader.TileMode.CLAMP
        );
        shimmerPaint.setShader(shimmerShader);
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        int width = getBounds().width();
        int height = getBounds().height();
        if (width <= 0 || height <= 0) {
            return;
        }

        // 1. التدرج الأساسي من الأبيض الناصع في الأعلى إلى الموف البراق في الأسفل
        canvas.drawRect(0f, 0f, width, height, bgPaint);

        // 2. التوهج الموف الهادئ في الأسفل
        int glowAlpha = (int) ((masterAlpha / 255f) * (120 * glowFactor));
        glowPaint.setAlpha(glowAlpha);
        canvas.drawRect(0f, 0f, width, height, glowPaint);

        // 3. حزمة البريق الأبيض المائل العابر من الزاوية العلوية إلى الزاوية السفلية
        if (shimmerShader != null) {
            float travelX = (width + height) * shimmerProgress;
            float travelY = (width + height) * shimmerProgress;
            shimmerMatrix.reset();
            shimmerMatrix.setTranslate(travelX - height * 0.35f, travelY - width * 0.35f);
            shimmerShader.setLocalMatrix(shimmerMatrix);
            shimmerPaint.setAlpha(masterAlpha);
            canvas.drawRect(0f, 0f, width, height, shimmerPaint);
        }
    }

    @Override
    public void setAlpha(int alpha) {
        this.masterAlpha = alpha;
        bgPaint.setAlpha(alpha);
        shimmerPaint.setAlpha(alpha);
        invalidateSelf();
    }

    @Override
    public int getAlpha() {
        return masterAlpha;
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter colorFilter) {
        bgPaint.setColorFilter(colorFilter);
        glowPaint.setColorFilter(colorFilter);
        shimmerPaint.setColorFilter(colorFilter);
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
