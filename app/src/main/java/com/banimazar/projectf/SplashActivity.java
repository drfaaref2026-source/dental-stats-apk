package com.banimazar.projectf;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageView;
import androidx.appcompat.app.AppCompatActivity;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        View splashContainer = findViewById(R.id.splashCenterContainer);
        ImageView splashLogo = findViewById(R.id.splashLogo);

        // البداية: صغير وشفاف
        splashLogo.setScaleX(0.5f);
        splashLogo.setScaleY(0.5f);
        splashLogo.setAlpha(0f);

        // تكبير وظهور تدريجي لمدة 1.4 ثانية حتى يصل إلى 1.4 ضعف الحجم
        splashLogo.animate()
                .scaleX(1.4f)
                .scaleY(1.4f)
                .alpha(1.0f)
                .setDuration(1400)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        Handler handler = new Handler(Looper.getMainLooper());

        // تلاشي تدريجي واضح لمدة 400ms بعد انتهاء التكبير
        handler.postDelayed(() -> {
            splashContainer.animate()
                    .alpha(0f)
                    .setDuration(400)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        }, 1420);

        // الانتقال إلى MainActivity بعد اكتمال التلاشي
        handler.postDelayed(() -> {
            Intent intent = new Intent(SplashActivity.this, MainActivity.class);
            startActivity(intent);
            overridePendingTransition(0, 0);
            finish();
        }, 1820);
    }
}
