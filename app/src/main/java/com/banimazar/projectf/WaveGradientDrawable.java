package com.banimazar.projectf;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.animation.LinearInterpolator;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public class WaveGradientDrawable extends Drawable {

    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint wavePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path wavePath = new Path();
    private final ValueAnimator animator;

    private float phase = 0f;
    private int alpha = 255;

    public WaveGradientDrawable() {
        wavePaint.setStyle(Paint.Style.FILL);
        wavePaint.setColor(Color.parseColor("#38A8FF78"));

        animator = ValueAnimator.ofFloat(0f, (float) (Math.PI * 2));
        animator.setDuration(5500);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setRepeatMode(ValueAnimator.RESTART);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(animation -> {
            phase = (float) animation.getAnimatedValue();
            invalidateSelf();
        });
    }

    public void startWave() {
        if (!animator.isStarted()) {
            animator.start();
        } else if (animator.isPaused()) {
            animator.resume();
        }
    }

    public void stopWave() {
        if (animator.isRunning() || animator.isStarted()) {
            animator.cancel();
        }
    }

    @Override
    protected void onBoundsChange(android.graphics.Rect bounds) {
        super.onBoundsChange(bounds);
        if (bounds.height() > 0) {
            LinearGradient gradient = new LinearGradient(
                    0f, 0f,
                    0f, bounds.height(),
                    new int[]{
                            Color.parseColor("#FFFFFF"),
                            Color.parseColor("#F5FFF9"),
                            Color.parseColor("#C8FFE0")
                    },
                    new float[]{0f, 0.58f, 1f},
                    Shader.TileMode.CLAMP
            );
            bgPaint.setShader(gradient);
        }
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        int width = getBounds().width();
        int height = getBounds().height();
        if (width <= 0 || height <= 0) {
            return;
        }

        canvas.drawRect(0f, 0f, width, height, bgPaint);

        wavePath.reset();
        float baseY = height * 0.72f + (float) Math.sin(phase) * (height * 0.018f);
        float amp1 = height * 0.032f;
        float amp2 = height * 0.014f;

        wavePath.moveTo(0f, height);
        wavePath.lineTo(0f, baseY);

        int step = Math.max(12, width / 40);
        for (int x = 0; x <= width; x += step) {
            float nx = (float) x / (float) width;
            float y = baseY
                    + (float) Math.sin(nx * Math.PI * 2.0 + phase) * amp1
                    + (float) Math.cos(nx * Math.PI * 4.0 - phase * 0.7) * amp2;
            wavePath.lineTo(x, y);
        }

        wavePath.lineTo(width, baseY);
        wavePath.lineTo(width, height);
        wavePath.close();

        canvas.drawPath(wavePath, wavePaint);
    }

    @Override
    public void setAlpha(int alpha) {
        this.alpha = alpha;
        bgPaint.setAlpha(alpha);
        wavePaint.setAlpha((int) ((alpha / 255f) * 56));
        invalidateSelf();
    }

    @Override
    public int getAlpha() {
        return alpha;
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter colorFilter) {
        bgPaint.setColorFilter(colorFilter);
        wavePaint.setColorFilter(colorFilter);
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
