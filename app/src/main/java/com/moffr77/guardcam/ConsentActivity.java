package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;

/**
 * أول تشغيل: موافقة صريحة قبل أي تصوير. من غير الموافقة دي الحماية مش بتشتغل،
 * ومفيش أي صورة بتتاخد. الشرط ده مطلوب لأي متجر.
 */
public class ConsentActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_consent);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        final Prefs prefs = new Prefs(this);

        findViewById(R.id.btnAgree).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                prefs.setConsent(true);
                startActivity(new Intent(ConsentActivity.this, MainActivity.class));
                finish();
            }
        });
        findViewById(R.id.btnDecline).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                prefs.setConsent(false);
                finishAffinity();
            }
        });
    }

    @Override
    public void onBackPressed() {
        // مفيش تجاوز: لازم موافقة أو خروج
        finishAffinity();
    }
}
