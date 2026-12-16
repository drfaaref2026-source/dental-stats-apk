package com.banimazar.projectf;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import androidx.appcompat.app.AppCompatActivity;

public class SplashActivity extends AppCompatActivity {

    private static final long LOGO_ANIM_DURATION_MS = 1400L;
    private static final float START_SCALE = 0.5f;
    private static final float END_SCALE = 1.5f;

    private AnimatorSet introAnimatorSet;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
        );

        FrameLayout rootLayout = new FrameLayout(this);
        rootLayout.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
        ));

        // خلفية الصورة الجديدة بملء الشاشة
        ImageView backgroundImageView = new ImageView(this);
        backgroundImageView.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
        ));
        backgroundImageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        backgroundImageView.setImageResource(R.drawable.splash_bg);
        rootLayout.addView(backgroundImageView);

        // الشعار في المنتصف تماماً داخل الدائرة البيضاء
        int logoSizePx = (int) (120 * getResources().getDisplayMetrics().density);
        ImageView logoImageView = new ImageView(this);
        logoImageView.setImageResource(R.drawable.ic_dental_shield);
        logoImageView.setScaleType(ImageView.ScaleType.FIT_CENTER);

        FrameLayout.LayoutParams logoParams = new FrameLayout.LayoutParams(logoSizePx, logoSizePx);
        logoParams.gravity = Gravity.CENTER;
        logoImageView.setLayoutParams(logoParams);

        logoImageView.setAlpha(0f);
        logoImageView.setScaleX(START_SCALE);
        logoImageView.setScaleY(START_SCALE);
        rootLayout.addView(logoImageView);

        setContentView(rootLayout);

        startIntroAnimation(logoImageView);
    }

    private void startIntroAnimation(ImageView logoView) {
        ObjectAnimator fadeIn = ObjectAnimator.ofFloat(logoView, View.ALPHA, 0f, 1f);
        ObjectAnimator scaleX = ObjectAnimator.ofFloat(logoView, View.SCALE_X, START_SCALE, END_SCALE);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(logoView, View.SCALE_Y, START_SCALE, END_SCALE);

        introAnimatorSet = new AnimatorSet();
        introAnimatorSet.playTogether(fadeIn, scaleX, scaleY);
        introAnimatorSet.setDuration(LOGO_ANIM_DURATION_MS);
        introAnimatorSet.setInterpolator(new DecelerateInterpolator(1.6f));
        introAnimatorSet.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                navigateToMain();
            }
        });
        introAnimatorSet.start();
    }

    private void navigateToMain() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        Intent intent = new Intent(SplashActivity.this, MainActivity.class);
        startActivity(intent);
        overridePendingTransition(0, 0);
        finish();
    }

    @Override
    protected void onDestroy() {
        if (introAnimatorSet != null) {
            introAnimatorSet.cancel();
        }
        super.onDestroy();
    }
}
