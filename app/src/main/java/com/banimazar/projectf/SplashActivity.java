package com.banimazar.projectf;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageView;
import androidx.appcompat.app.AppCompatActivity;

public class SplashActivity extends AppCompatActivity {

    private PurplePulseDrawable purpleBackground;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        View splashRoot = findViewById(R.id.splashRoot);
        purpleBackground = new PurplePulseDrawable();
        splashRoot.setBackground(purpleBackground);
        purpleBackground.startPulse();

        ImageView splashLogo = findViewById(R.id.splashLogo);

        splashLogo.setScaleX(0.5f);
        splashLogo.setScaleY(0.5f);
        splashLogo.setAlpha(0f);

        splashLogo.animate()
                .scaleX(1.5f)
                .scaleY(1.5f)
                .alpha(1.0f)
                .setDuration(1400)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> {
                    purpleBackground.stopPulse();
                    Intent intent = new Intent(SplashActivity.this, MainActivity.class);
                    startActivity(intent);
                    overridePendingTransition(0, 0);
                    finish();
                })
                .start();
    }

    @Override
    protected void onDestroy() {
        if (purpleBackground != null) {
            purpleBackground.stopPulse();
        }
        super.onDestroy();
    }
}
