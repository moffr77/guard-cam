package com.moffr77.guardcam;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.List;

/** شاشة الخصوصية: إيه اللي بيتسجل، اللي مبيتسجلش، البيانات بتروح فين، ومسح كل الأدلة. */
public class PrivacyActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_privacy);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        findViewById(R.id.btnPrivacyBack).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });
        findViewById(R.id.btnPrivacyPolicy).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(AboutActivity.PRIVACY_URL)));
                } catch (Throwable t) {
                    Toast.makeText(PrivacyActivity.this, "مش قادر أفتح الصفحة دلوقتي", Toast.LENGTH_SHORT).show();
                }
            }
        });
        findViewById(R.id.btnPrivacyWipe).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { confirmWipe(); }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateCount();
    }

    private void updateCount() {
        TextView t = (TextView) findViewById(R.id.txtPrivacyCount);
        if (t == null) return;
        int n = AttemptStore.load(this).size();
        // قاعدة الشاشة: أي زر مش مفيد في الحالة الحالية بيبهت (مش بيفضل شكله شغال وهو مش شغال)
        View wipe = findViewById(R.id.btnPrivacyWipe);
        if (wipe != null) {
            wipe.setEnabled(n > 0);
            wipe.setAlpha(n > 0 ? 1f : 0.38f);
        }
        if (n == 0) {
            t.setText("مفيش أدلة متسجلة على الجهاز دلوقتي.");
        } else {
            t.setText("على الجهاز دلوقتي: " + Util.span(n, "حدث واحد", "حدثين", "أحداث", "حدث")
                    + " بصورهم وتسجيلاتهم. المسح بيشيلهم من الجهاز خالص — ومش بيتمسح حاجة من بريدك.");
        }
    }

    private void confirmWipe() {
        int n = AttemptStore.load(this).size();
        if (n == 0) {
            Toast.makeText(this, "مفيش أدلة تتمسح أصلًا", Toast.LENGTH_SHORT).show();
            return;
        }
        AlertDialog d = new AlertDialog.Builder(this)
                .setTitle("مسح كل الأدلة؟")
                .setMessage("هيتمسح " + Util.span(n, "حدث واحد", "حدثين", "أحداث", "حدث")
                        + " وكل صورهم وفيديوهاتهم وتسجيلاتهم وتقاريرهم من الجهاز. الخطوة دي مفيش رجوع فيها.")
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("امسح", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dlg, int which) {
                        wipeAll();
                    }
                })
                .create();
        d.show();
        // المسح إجراء خطر: الزرار الموجب أحمر مش ذهبي
        android.widget.Button pos = d.getButton(DialogInterface.BUTTON_POSITIVE);
        if (pos != null) pos.setTextColor(0xFFFF2E3F);
    }

    private void wipeAll() {
        AttemptStore.clear(this);
        // أي ملف تاني فاضل في مجلد الأدلة (تقارير PDF مثلًا) بيتشال كمان
        try {
            File dir = Store.attemptsDir(this);
            File[] files = dir.listFiles();
            if (files != null) {
                for (int i = 0; i < files.length; i++) {
                    if (files[i].isFile()) files[i].delete();
                }
            }
        } catch (Throwable t) { }
        updateCount();
        Toast.makeText(this, "اتمسح كل حاجة من الجهاز", Toast.LENGTH_SHORT).show();
    }
}
