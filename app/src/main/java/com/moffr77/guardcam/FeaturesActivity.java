package com.moffr77.guardcam;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * شبكة المميزات: كل ميزة وحالتها الحقيقية، والضغط على أي كارت يفتح شرحها
 * وإزاي تفعّلها، مع زر ينقلك للمكان اللي فيه المفتاح.
 */
public class FeaturesActivity extends Activity {

    private static final int NONE = 0, SETTINGS = 1, MAIN = 2, MAP = 3, SETUP = 4, HOWTO = 5;

    /** الأعمدة: الأيقونة، الاسم، الحالة، الشرح، إزاي تفعّلها، الشاشة اللي فيها المفتاح. */
    private static final String[][] FEATURES = new String[][] {
            { "🛡", "تصوير صامت مزدوج", "مُفعّلة",
              "صورة بالكاميرا الأمامية وصورة بالخلفية في نفس لحظة المحاولة الخاطئة، بدون صوت وبدون معاينة.",
              "يتفعّل تلقائيًا مع الحماية. المفتاح في الإعدادات ← التسجيل.",
              "" + SETTINGS },
            { "🎥", "فيديو قصير صامت", "مُفعّلة",
              "مقطع ٥ ثوانٍ بدون صوت يوضّح المحيط، أنسب من الصورة في الأماكن الضلمة.",
              "المفتاح في الإعدادات ← التسجيل، ومدة الفيديو بتتظبط من نفس القسم.",
              "" + SETTINGS },
            { "🎙", "تسجيل صوتي محيطي", "مُفعّلة",
              "تسجيل ١٥ ثانية من الميكروفون مع كل حدث، بيتوقف لوحده.",
              "المفتاح في الإعدادات ← التسجيل.",
              "" + SETTINGS },
            { "📶", "كشف تغيير الشريحة", "مُفعّلة",
              "لو الشريحة اتشالت أو اتغيرت، التطبيق يسجّل الحدث ويبعت صورة وموقع.",
              "المفتاح في الإعدادات ← التنبيهات.",
              "" + SETTINGS },
            { "⚡", "كشف فصل الشاحن", "مُفعّلة",
              "لو الشاحن اتفصل والجهاز مقفول، يجيلك تنبيه بصورة وموقع فورًا.",
              "المفتاح في الإعدادات ← التنبيهات.",
              "" + SETTINGS },
            { "📍", "تتبع الموقع", "جزئية",
              "كل حدث بيتسجل بموقع، ومسار التحرّك يظهر على شاشة الخريطة. التتبع الحيّ المستمر بين الأحداث لسه مش مبني.",
              "شوف المسار من شاشة الخريطة. الإذن من الصلاحيات في الشاشة الرئيسية.",
              "" + MAP },
            { "✉", "إرسال متعدد القنوات", "جزئية",
              "الإيميل هو القناة الأساسية وبيوصل من السيرفر مهما كانت صلاحيات التليفون. رسالة SMS قناة إضافية لما النت يقطع، ومحتاجة إذن خاص أندرويد ١٣+ ممكن يقفله.",
              "الإيميل من شاشة الإعداد الأولي. SMS (اختياري) من الإعدادات ← التنبيهات.",
              "" + SETUP },
            { "⏳", "نظام الطابور الذكي", "جزئية",
              "لو الإرسال فشل، الحدث بيتسجل عندك في السجل وبتحاول تبعته تاني من شاشة التفاصيل بزر «إعادة الإرسال». الطابور المشفّر اللي يبعت لوحده لسه مش مبني.",
              "من شاشة التفاصيل لأي حدث: زر «إعادة الإرسال».",
              "" + NONE },
            { "🔋", "تنبيه البطارية الحرجة", "مُفعّلة",
              "لما البطارية توصل ٣٪ يبعت آخر موقع معروف قبل ما الجهاز يقفل، مرة واحدة بس.",
              "المفتاح في الإعدادات ← التنبيهات.",
              "" + SETTINGS },
            { "🎭", "التمويه وتغيير الأيقونة", "جزئية",
              "إخفاء الأيقونة من الشاشة شغال، والآلة الحاسبة اللي بتفتح التطبيق عند 1234= جاهزة. تحويل أيقونة التطبيق نفسها لآلة حاسبة لسه مش متوصّل بمفتاح.",
              "إخفاء الأيقونة من الإعدادات ← إخفاء الأيقونة.",
              "" + SETTINGS },
            { "🔒", "منع إغلاق الهاتف", "جزئية",
              "قفل الجهاز وقت الخطر شغال. منع قائمة الطاقة وكتم الطيران مش ممكن لأي تطبيق على أندرويد، والبديل (شاشة إطفاء وهمية) لسه مش مبني.",
              "شوف شاشة القفل من الإعدادات ← الحماية.",
              "" + SETTINGS },
            { "🛡", "درع الحماية ضد الحذف", "مُفعّلة",
              "مدير الجهاز بيمنع إلغاء التثبيت أو تعطيل الحماية من غير كلمة المرور.",
              "لو مش مفعّل، زر «مدير الجهاز» في الصلاحيات بالشاشة الرئيسية.",
              "" + MAIN },
            { "🔐", "قفل التطبيق PIN", "جزئية",
              "قفل تطبيقات مختارة بكلمة مرور، بيحتاج خدمة إمكانية الوصول. القفل بالبصمة لسه مش مبني.",
              "الإعدادات ← قفل التطبيقات ← اختيار التطبيقات المقفلة.",
              "" + SETTINGS },
            { "🎛", "التحكم عن بُعد", "مُفعّلة",
              "من رقم الأمان ابعت «كاشف موقع» أو «كاشف صورة» أو «كاشف صوت» فينفّذ ويبعتلك تأكيد.",
              "حدّد رقم الأمان في الإعدادات ← التنبيهات.",
              "" + SETTINGS },
            { "🌙", "وضع السكون (بطارية)", "مُفعّلة",
              "الخدمة بتنام لما الجهاز يبقى ساكن وتصحى على أي حركة، فمش بتاكل بطارية على الفاضي.",
              "شغال تلقائي. استثناء البطارية من الصلاحيات بيخليه أثبت.",
              "" + MAIN },
            { "⚙", "معالج إعداد ولوحة تحكم", "مُفعّلة",
              "إعداد أول مرة بالإيميل وكلمة المرور، ولوحة تحكم فيها الحالة وآخر الأحداث وكل الصلاحيات.",
              "الشاشة الرئيسية.",
              "" + MAIN },
    };

    /** للاختبارات: كل ميزة لازم يكون ليها شرح وطريقة تفعيل. */
    static String[][] features() { return FEATURES; }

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
            final int idx = i;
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
            state.setTextSize(11);
            state.setTextColor(colorFor(FEATURES[i][2]));
            state.setGravity(Gravity.RIGHT);
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            slp.topMargin = 4 * dp;
            state.setLayoutParams(slp);
            card.addView(state);

            TextView more = new TextView(this);
            more.setText("التفاصيل ›");
            more.setTextSize(11);
            more.setTextColor(Color.parseColor("#FF2E3F"));
            more.setGravity(Gravity.RIGHT);
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            mlp.topMargin = 6 * dp;
            more.setLayoutParams(mlp);
            card.addView(more);

            card.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { show(idx); }
            });
            row.addView(card);
        }
    }

    private void show(int idx) {
        final String[] f = FEATURES[idx];
        String body = f[3] + "\n\nكيف تفعّلها:\n" + f[4] + "\n\nالحالة: " + f[2];
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle(f[0] + " " + f[1]);
        b.setMessage(body);
        int parsed = NONE;
        try { parsed = Integer.parseInt(f[5]); } catch (Throwable t) { parsed = NONE; }
        final int target = parsed;
        if (target != NONE) {
            b.setPositiveButton("اذهب إلى مكان المفتاح", new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface d, int w) { go(target); }
            });
            b.setNegativeButton("إغلاق", null);
        } else {
            b.setPositiveButton("تمام", null);
        }
        b.show();
    }

    private void go(int target) {
        try {
            Class<?> c = target == SETTINGS ? SettingsActivity.class
                    : target == MAIN ? MainActivity.class
                    : target == MAP ? MapActivity.class
                    : target == SETUP ? SetupActivity.class
                    : HowToActivity.class;
            startActivity(new Intent(this, c));
        } catch (Throwable t) { }
    }
}
