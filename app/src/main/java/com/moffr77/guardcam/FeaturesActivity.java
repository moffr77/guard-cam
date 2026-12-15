package com.moffr77.guardcam;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** شبكة الـ16 ميزة: كل ميزة وحالتها الحقيقية (مُفعّلة / جزئية / قيد التنفيذ). */
public class FeaturesActivity extends Activity {

    private static final String[][] FEATURES = new String[][] {
            { "🛡", "تصوير صامت مزدوج", "مُفعّلة" },
            { "🎥", "فيديو قصير صامت", "مُفعّلة" },
            { "🎙", "تسجيل صوتي محيطي", "مُفعّلة" },
            { "📶", "كشف تغيير الشريحة", "مُفعّلة" },
            { "⚡", "كشف فصل الشاحن", "مُفعّلة" },
            { "📍", "تتبع الموقع", "جزئية" },
            { "✉", "إرسال متعدد القنوات", "جزئية" },
            { "⏳", "نظام الطابور الذكي", "جزئية" },
            { "🔋", "تنبيه البطارية الحرجة", "قيد التنفيذ" },
            { "🎭", "التمويه وتغيير الأيقونة", "جزئية" },
            { "🔒", "منع إغلاق الهاتف", "جزئية" },
            { "🛡", "درع الحماية ضد الحذف", "مُفعّلة" },
            { "🔐", "قفل التطبيق PIN", "جزئية" },
            { "🎛", "التحكم عن بُعد", "قيد التنفيذ" },
            { "🌙", "وضع السكون (بطارية)", "مُفعّلة" },
            { "⚙", "معالج إعداد ولوحة تحكم", "مُفعّلة" },
    };

    private static int colorFor(String state) {
        if ("مُفعّلة".equals(state)) return Color.parseColor("#2FD97A");
        if ("جزئية".equals(state)) return Color.parseColor("#FFB020");
        return Color.parseColor("#7A6A6E");
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_features);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout grid = (LinearLayout) findViewById(R.id.featuresGrid);
        int dp = (int) getResources().getDisplayMetrics().density;

        LinearLayout row = null;
        for (int i = 0; i < FEATURES.length; i++) {
            if (i % 2 == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                rp.topMargin = 8 * dp;
                row.setLayoutParams(rp);
                grid.addView(row);
            }
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundResource(R.drawable.card);
            card.setPadding(12 * dp, 12 * dp, 12 * dp, 12 * dp);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMarginEnd(4 * dp);
            lp.setMarginStart(4 * dp);
            card.setLayoutParams(lp);

            TextView icon = new TextView(this);
            icon.setText(FEATURES[i][0]);
            icon.setTextSize(20);
            icon.setGravity(Gravity.RIGHT);
            card.addView(icon);

            TextView name = new TextView(this);
            name.setText(FEATURES[i][1]);
            name.setTextSize(12);
            name.setTextColor(Color.parseColor("#F7F2F3"));
            name.setGravity(Gravity.RIGHT);
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            nlp.topMargin = 6 * dp;
            name.setLayoutParams(nlp);
            card.addView(name);

            TextView state = new TextView(this);
            state.setText(FEATURES[i][2]);
            state.setTextSize(10);
            state.setTextColor(colorFor(FEATURES[i][2]));
            state.setGravity(Gravity.RIGHT);
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            slp.topMargin = 4 * dp;
            state.setLayoutParams(slp);
            card.addView(state);

            row.addView(card);
        }

        findViewById(R.id.btnFeaturesBack).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });
    }
}
