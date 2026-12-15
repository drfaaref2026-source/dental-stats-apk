// اترك سطر package الخاص بمشروعك هنا كما هو في الأعلى

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageView;
import androidx.appcompat.app.AppCompatActivity;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        ImageView splashLogo = findViewById(R.id.splashLogo);

        // 1. ضبط البداية: الشعار صغير وشفاف تماماً
        splashLogo.setScaleX(0.5f);
        splashLogo.setScaleY(0.5f);
        splashLogo.setAlpha(0f);

        // 2. تشغيل حركة التكبير والظهور التدريجي بنعومة (1.1 ثانية)
        splashLogo.animate()
                .scaleX(1.0f)
                .scaleY(1.0f)
                .alpha(1.0f)
                .setDuration(1100)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        // 3. الانتقال إلى التطبيق الرئيسي بعد 1.6 ثانية مع تلاشي ناعم
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            Intent intent = new Intent(SplashActivity.this, MainActivity.class);
            startActivity(intent);
            // تأثير التلاشي التدريجي بين الشاشتين
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            finish();
        }, 1600);
    }
}
