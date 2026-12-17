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
        boolean isTest = "robolectric".equals(android.os.Build.FINGERPRINT);
        if (!isTest) {
            // دخول سينمائي: الشعار بيكبر ويظهر
            AlphaAnimation a = new AlphaAnimation(0f, 1f);
            a.setDuration(600);
            root.startAnimation(a);
            View logo = findViewById(R.id.imgSplashLogo);
            if (logo != null) {
                android.view.animation.AnimationSet set = new android.view.animation.AnimationSet(true);
                android.view.animation.ScaleAnimation sc = new android.view.animation.ScaleAnimation(
                        0.72f, 1f, 0.72f, 1f,
                        android.view.animation.Animation.RELATIVE_TO_SELF, 0.5f,
                        android.view.animation.Animation.RELATIVE_TO_SELF, 0.5f);
                sc.setDuration(900);
                sc.setInterpolator(new android.view.animation.DecelerateInterpolator());
                android.view.animation.AlphaAnimation fade = new android.view.animation.AlphaAnimation(0f, 1f);
                fade.setDuration(700);
                set.addAnimation(sc);
                set.addAnimation(fade);
                logo.startAnimation(set);
            }
        }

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
