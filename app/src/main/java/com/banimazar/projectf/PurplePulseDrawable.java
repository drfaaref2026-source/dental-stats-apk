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

public class PurplePulseDrawable extends Drawable {

    private final Paint baseGradientPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint topPulsePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint logoHaloPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final ValueAnimator pulseAnimator;
    private float pulseFactor = 0.5f;
    private int masterAlpha = 255;

    public PurplePulseDrawable() {
        pulseAnimator = ValueAnimator.ofFloat(0f, 1f);
        pulseAnimator.setDuration(4200);
        pulseAnimator.setRepeatCount(ValueAnimator.INFINITE);
        pulseAnimator.setRepeatMode(ValueAnimator.REVERSE);
        pulseAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        pulseAnimator.addUpdateListener(animation -> {
            pulseFactor = (float) animation.getAnimatedValue();
            invalidateSelf();
        });
    }

    public void startPulse() {
        if (!pulseAnimator.isStarted()) {
            pulseAnimator.start();
        } else if (pulseAnimator.isPaused()) {
            pulseAnimator.resume();
        }
    }

    public void stopPulse() {
        if (pulseAnimator.isRunning() || pulseAnimator.isStarted()) {
            pulseAnimator.cancel();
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

        // تدرج ناعم: بنفسجي برّاق في الأعلى يتدرج نحو الأبيض الناصع في الأسفل
        LinearGradient bgGradient = new LinearGradient(
                0f, 0f,
                0f, height,
                new int[]{
                        Color.parseColor("#8E24AA"),
                        Color.parseColor("#B347CC"),
                        Color.parseColor("#E1BEE7"),
                        Color.parseColor("#FAF5FC"),
                        Color.parseColor("#FFFFFF")
                },
                new float[]{0f, 0.24f, 0.48f, 0.72f, 1f},
                Shader.TileMode.CLAMP
        );
        baseGradientPaint.setShader(bgGradient);

        // نبض علوي بنفسجي برّاق واسع وناعم
        RadialGradient topGlow = new RadialGradient(
                width * 0.5f,
                height * 0.06f,
                Math.max(width, height) * 0.62f,
                new int[]{
                        Color.parseColor("#77D500F9"),
                        Color.parseColor("#339C27B0"),
                        Color.TRANSPARENT
                },
                new float[]{0f, 0.55f, 1f},
                Shader.TileMode.CLAMP
        );
        topPulsePaint.setShader(topGlow);

        // هالة بيضاء ضبابية فائقة النعومة في منتصف الشاشة خلف الشعار
        RadialGradient centerHalo = new RadialGradient(
                width * 0.5f,
                height * 0.5f,
                Math.min(width, height) * 0.34f,
                new int[]{
                        Color.parseColor("#44FFFFFF"),
                        Color.parseColor("#18FFFFFF"),
                        Color.TRANSPARENT
                },
                new float[]{0f, 0.55f, 1f},
                Shader.TileMode.CLAMP
        );
        logoHaloPaint.setShader(centerHalo);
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

        int topAlpha = (int) (alphaRatio * (115 + 75 * pulseFactor));
        topPulsePaint.setAlpha(topAlpha);
        canvas.drawRect(0f, 0f, width, height, topPulsePaint);

        int haloAlpha = (int) (alphaRatio * (135 + 45 * pulseFactor));
        logoHaloPaint.setAlpha(haloAlpha);
        canvas.drawRect(0f, 0f, width, height, logoHaloPaint);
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
        topPulsePaint.setColorFilter(colorFilter);
        logoHaloPaint.setColorFilter(colorFilter);
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
