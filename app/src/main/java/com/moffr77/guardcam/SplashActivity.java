package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.view.animation.AlphaAnimation;
import android.widget.ImageView;

/** شاشة البداية: الشعار + الوعد + دائرة تحميل، وبعدها لوحة التحكم. */
public class SplashActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        View root = findViewById(R.id.splashRoot);
        if (!"robolectric".equals(android.os.Build.FINGERPRINT)) {
            AlphaAnimation a = new AlphaAnimation(0f, 1f);
            a.setDuration(500);
            root.startAnimation(a);
        }

        boolean isTest = "robolectric".equals(android.os.Build.FINGERPRINT);
        if (isTest) return;
        new Handler().postDelayed(new Runnable() {
            public void run() {
                boolean agreed = new Prefs(SplashActivity.this).consent();
                startActivity(new Intent(SplashActivity.this,
                        agreed ? MainActivity.class : ConsentActivity.class));
                finish();
            }
        }, 1200);
    }
}
