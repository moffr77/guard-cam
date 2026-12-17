package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** مركز المساعدة: شرح مرئي لكل ميزة + طريقة الوصول ليها. */
public class HelpActivity extends Activity {

    /** بطاقة مساعدة: رسم + عنوان + جملة كاملة + الشاشة اللي بتفتح. */
    private static final class Item {
        final int art; final String title; final String body; final Class<?> screen;
        Item(int art, String title, String body, Class<?> screen) {
            this.art = art; this.title = title; this.body = body; this.screen = screen;
        }
    }

    private static final Item[] ITEMS = new Item[] {
            new Item(HelpArt.CAMERA, "التصوير الأمامي والخلفي",
                    "الكاميرا الأمامية بتصوّر اللي فتح التليفون، والخلفية بتصوّر المكان اللي هو فيه، والصورتين بيتبعتوا مع بعض.",
                    SettingsActivity.class),
            new Item(HelpArt.VIDEO, "الفيديو القصير",
                    "لما تفعّل الفيديو، التطبيق بيسجّل مقطع قصير مع كل محاولة بدل الصورة الثابتة، وبيوقف التصوير أول ما تحتاج صورة.",
                    SettingsActivity.class),
            new Item(HelpArt.LOCATION, "الموقع على الخريطة",
                    "التطبيق بيسجّل مكان الجهاز وقت المحاولة، ولو تحديد الموقع بالأقمار مش متاح بيستخدم الشبكة عشان يطلع مكان تقريبي.",
                    SettingsActivity.class),
            new Item(HelpArt.MODES, "أوضاع الحماية",
                    "تلات أوضاع بتغيّر اللي بيترصد: الأساسي بيمشي على إعداداتك، والمشدّد بيزوّد الكاميرا الخلفية ويفعّل الفيديو، والموفّر بيقلّل الصور والجودة عشان يوفّر البطارية.",
                    ModesActivity.class),
            new Item(HelpArt.SCHEDULE, "الجدولة الأسبوعية",
                    "بتحدد لكل يوم وضع وفترة، والتطبيق بيغيّر الوضع لوحده مع الوقت، والفترة اللي بتعدّي نص الليل بتتحسب على اليوم اللي بدأت فيه.",
                    ModesActivity.class),
            new Item(HelpArt.REPORT, "التقرير الأمني",
                    "التطبيق بيجمّع كل الأحداث في تقرير واحد بفترة تختارها، وبيقسّمها حسب النوع والوضع، وتقدر تصدّره ملف بي دي إف.",
                    ReportsActivity.class),
            new Item(HelpArt.TRUSTED, "الأجهزة الموثوقة",
                    "تقدر تربط تليفون تاني بحيث يوصلك تنبيه واحد مجمّع بدل عشرات التنبيهات، وتفصل أي جهاز في أي وقت.",
                    TrustedDevicesActivity.class),
            new Item(HelpArt.BACKUP, "النسخ الاحتياطي",
                    "التطبيق بيحفظ نسخة من سجل الأحداث والإعدادات، وتقدر ترجّعها على نفس الجهاز أو على جهاز جديد.",
                    SettingsActivity.class)
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_help);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        findViewById(R.id.btnHelpBack).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });
        buildFlow();
        buildCards();
    }

    private int dp(float v) { return (int) (v * getResources().getDisplayMetrics().density); }

    /** أربع خطوات مرقّمة تشرح المسار من المحاولة لحد التقرير. */
    private void buildFlow() {
        LinearLayout flow = (LinearLayout) findViewById(R.id.helpFlow);
        flow.removeAllViews();
        String[] steps = new String[] {
                "حد بيدخل كلمة سر غلط",
                "التطبيق بيصوّر وياخد الموقع",
                "الصورة والموقع بيتبعتوا على بريدك",
                "كل الأحداث بتتجمّع في التقرير"
        };
        int[] arts = new int[] { HelpArt.LOCK, HelpArt.CAMERA, HelpArt.MAIL, HelpArt.REPORT };
        for (int i = 0; i < steps.length; i++) {
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMarginEnd(i == steps.length - 1 ? 0 : dp(6));
            col.setLayoutParams(lp);

            HelpArt art = new HelpArt(this);
            art.setKind(arts[i]);
            LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(dp(54), dp(54));
            alp.gravity = Gravity.CENTER_HORIZONTAL;
            art.setLayoutParams(alp);
            col.addView(art);

            TextView num = new TextView(this);
            num.setText(Util.ar(i + 1));
            num.setTextSize(12);
            num.setTextColor(Color.parseColor("#D4AF37"));
            num.setGravity(Gravity.CENTER);
            num.setPadding(0, dp(6), 0, 0);
            col.addView(num);

            TextView t = new TextView(this);
            t.setText(steps[i]);
            t.setTextSize(11);
            t.setTextColor(Color.parseColor("#B3A3A7"));
            t.setGravity(Gravity.CENTER);
            t.setPadding(dp(2), dp(2), dp(2), 0);
            col.addView(t);

            flow.addView(col);
        }
    }

    private void buildCards() {
        LinearLayout cards = (LinearLayout) findViewById(R.id.helpCards);
        cards.removeAllViews();
        for (int i = 0; i < ITEMS.length; i++) {
            final Item it = ITEMS[i];
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setBackgroundResource(R.drawable.card);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.topMargin = dp(8);
            card.setLayoutParams(clp);
            card.setPadding(dp(12), dp(12), dp(12), dp(12));
            card.setGravity(Gravity.CENTER_VERTICAL);

            HelpArt art = new HelpArt(this);
            art.setKind(it.art);
            LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(dp(54), dp(54));
            alp.setMarginEnd(dp(12));
            art.setLayoutParams(alp);
            card.addView(art);

            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            TextView title = new TextView(this);
            title.setText(it.title);
            title.setTextSize(15);
            title.setTextColor(Color.parseColor("#F2EDEA"));
            title.setTypeface(title.getTypeface(), Typeface.BOLD);
            col.addView(title);
            TextView body = new TextView(this);
            body.setText(it.body);
            body.setTextSize(12);
            body.setTextColor(Color.parseColor("#B3A3A7"));
            body.setLineSpacing(dp(2), 1f);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            blp.topMargin = dp(4);
            body.setLayoutParams(blp);
            col.addView(body);
            card.addView(col, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            card.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    startActivity(new Intent(HelpActivity.this, it.screen));
                }
            });
            cards.addView(card);
        }
    }
}
