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
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.animation.AccelerateDecelerateInterpolator;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public class GreenGradientDrawable extends Drawable {

    private final Paint baseGradientPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint topGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final ValueAnimator glowAnimator;
    private float glowFactor = 0.5f;
    private int masterAlpha = 255;

    public GreenGradientDrawable() {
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

        // تدرج ناعم مستوحى من الصورة: أخضر في الأعلى يتدرج نحو الأبيض في الأسفل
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

        // إضاءة خضراء واضحة وناعمة في الجزء العلوي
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
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
