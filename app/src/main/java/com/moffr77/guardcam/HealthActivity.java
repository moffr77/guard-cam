package com.moffr77.guardcam;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** صحة الحماية: مساحة التخزين، خدمة الحماية، وآخر فشل حفظ — وكل واحدة ليها تنبيه. */
public class HealthActivity extends Activity {

    private LinearLayout rows;
    private TextView summary;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_health);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        rows = (LinearLayout) findViewById(R.id.healthRows);
        summary = (TextView) findViewById(R.id.txtHealthSummary);
        findViewById(R.id.btnHealthBack).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });
        render();
    }

    private int dp(float v) { return (int) (v * getResources().getDisplayMetrics().density); }

    private void render() {
        rows.removeAllViews();
        Prefs prefs = new Prefs(this);

        long free = Health.freeBytes(this);
        boolean low = Health.lowStorage(this);
        int problems = 0;
        if (low) problems++;
        if (!Watchdog.isRunning(this)) problems++;

        summary.setText(problems == 0
                ? "كل حاجة تمام: المساحة كافية وخدمة الحماية شغالة."
                : "فيه " + Util.ar(problems) + (problems == 1 ? " حاجة محتاجة نظرة" : " حاجات محتاجة نظرة"));

        // ١) مساحة التخزين
        LinearLayout storageRow = row("مساحة التخزين",
                free < 0 ? "مش معروف" : "فاضل " + Health.storageText(free),
                !low,
                low ? "المساحة قرّبت تخلص، التطبيق مش هيقدر يحفظ أدلة جديدة"
                        : "فيه مساحة كافية لحفظ الأدلة");
        Button testStorage = action(storageRow, "جرّب تنبيه المساحة");
        testStorage.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Health.post(HealthActivity.this, Health.ID_STORAGE, "مساحة التخزين قرّبت تخلص",
                        "ده تنبيه تجريبي، المساحة الفاضية " + Health.storageText(Health.freeBytes(HealthActivity.this)),
                        HealthActivity.class);
            }
        });

        // ٢) خدمة الحماية
        boolean running = Watchdog.isRunning(this);
        LinearLayout serviceRow = row("خدمة الحماية",
                running ? "شغالة في الخلفية" : "واقفة",
                running,
                running ? "التطبيق بيراقب المحاولات دلوقتي"
                        : "مفيش مراقبة دلوقتي. دوس على زر شغّل الحرس الآن تحت.");
        Button runNow = action(serviceRow, "شغّل الحرس الآن");
        runNow.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                boolean started = Watchdog.runNow(HealthActivity.this);
                android.widget.Toast.makeText(HealthActivity.this,
                        started ? "بنجهّز الحماية…" : "الحماية شغالة بالفعل أو متوقفة عمدًا",
                        android.widget.Toast.LENGTH_SHORT).show();
                render();
            }
        });

        // ٣) آخر حفظ: تاريخ وسبب، زي سجل مش حالة حالية
        String err = prefs.lastSaveError();
        long errAt = prefs.lastSaveErrorAt();
        boolean okSave = err == null || err.length() == 0;
        java.text.SimpleDateFormat fmt = new java.text.SimpleDateFormat("dd/MM HH:mm", Util.AR_LOCALE);
        String when = errAt > 0 ? fmt.format(new java.util.Date(errAt)) : "لسه محصلش";
        LinearLayout saveRow = row("آخر حفظ للأدلة",
                when,
                okSave,
                okSave
                        ? "كل المحاولات الأخيرة اتحفظت على الجهاز"
                        : "آخر محاولة " + when + "، فشلت لأن " + err);
        Button testSave = action(saveRow, "جرّب تنبيه فشل الحفظ");
        testSave.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Health.post(HealthActivity.this, Health.ID_SAVE, "دليل ماتحفظش",
                        "ده تنبيه تجريبي، كده هيوصلك لو حصلت مشكلة حقيقية", HealthActivity.class);
            }
        });

        // ٤) تنبيه تجريبي لتوقف الخدمة
        LinearLayout stopRow = row("تنبيه توقف الخدمة",
                "بيتبعت لو النظام وقّف خدمة الحماية",
                true,
                "لما الخدمة تتوقف، التطبيق بيشغّلها تاني وبيبعتلك تنبيه");
        Button testStop = action(stopRow, "جرّب التنبيه");
        testStop.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Health.post(HealthActivity.this, Health.ID_SERVICE, "خدمة الحماية كانت واقفة",
                        "ده تنبيه تجريبي، الخدمة الحقيقية شغالة", HealthActivity.class);
            }
        });
    }

    /** صف حالة: عنوان + قيمة + شرح + زر واحد. */
    private LinearLayout row(String title, String value, boolean good, String note) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.card);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(8);
        card.setLayoutParams(lp);
        int pad = dp(14);
        card.setPadding(pad, pad, pad, pad);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(15);
        t.setTextColor(Color.parseColor("#F2EDEA"));
        t.setTypeface(t.getTypeface(), Typeface.BOLD);
        top.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView mark = new TextView(this);
        mark.setText(value);
        mark.setTextSize(12);
        mark.setTextColor(good ? 0xFF3FB950 : 0xFFE05353);
        top.addView(mark);
        card.addView(top);

        TextView n = new TextView(this);
        n.setText(note);
        n.setTextSize(12);
        n.setTextColor(Color.parseColor("#B3A3A7"));
        n.setLineSpacing(dp(2), 1f);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = dp(6);
        n.setLayoutParams(nlp);
        card.addView(n);

        rows.addView(card);
        return card;
    }

    private Button action(LinearLayout card, String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(13);
        b.setAllCaps(false);
        b.setBackgroundResource(R.drawable.btn_outline);
        b.setTextColor(Color.parseColor("#F7F2F3"));
        b.setStateListAnimator(null);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(44));
        lp.topMargin = dp(8);
        b.setLayoutParams(lp);
        card.addView(b);
        return b;
    }
}
