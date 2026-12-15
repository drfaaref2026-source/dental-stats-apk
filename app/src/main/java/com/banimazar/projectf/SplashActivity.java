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

        View splashRoot = findViewById(R.id.splashRoot);
        ImageView splashLogo = findViewById(R.id.splashLogo);

        splashLogo.setScaleX(0.5f);
        splashLogo.setScaleY(0.5f);
        splashLogo.setAlpha(0f);

        splashLogo.animate()
                .scaleX(1.4f)
                .scaleY(1.4f)
                .alpha(1.0f)
                .setDuration(1400)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        Handler handler = new Handler(Looper.getMainLooper());

        handler.postDelayed(() -> {
            splashRoot.animate()
                    .alpha(0f)
                    .setDuration(500)
                    .setInterpolator(new DecelerateInterpolator())
                    .withEndAction(() -> {
                        Intent intent = new Intent(SplashActivity.this, MainActivity.class);
                        startActivity(intent);
                        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
                        finish();
                    })
                    .start();
        }, 1450);
    }
}
