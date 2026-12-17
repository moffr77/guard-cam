package com.moffr77.guardcam;

import android.app.Activity;
import android.graphics.Color;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Calendar;
import java.util.List;

/** شاشة الإحصائيات: كام محاولة، إمتى، وكام واحد لسه مااتبعتش. */
public class StatsActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_stats);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        List<Attempt> list = AttemptStore.load(this);
        Stats s = Stats.of(list, System.currentTimeMillis());

        ((TextView) findViewById(R.id.txtStatTotal)).setText(Util.count(s.total));
        ((TextView) findViewById(R.id.txtStatMonth)).setText(Util.count(s.thisMonth));
        ((TextView) findViewById(R.id.txtStatWeek)).setText(Util.count(s.last7));
        ((TextView) findViewById(R.id.txtStatSent)).setText("اتبعتت: " + Util.ar(s.sent));
        ((TextView) findViewById(R.id.txtStatWaiting)).setText("مش متبعتة: " + Util.ar(s.waiting));
        ((TextView) findViewById(R.id.txtStatPrev)).setText("الشهر اللي فات: " + Util.ar(s.prevMonth)
                + " • المتوسط اليومي: " + Util.ar(String.format(java.util.Locale.US, "%.1f", s.perDay)));
        ((TextView) findViewById(R.id.txtStatToday)).setText("النهاردة: " + Util.ar(s.days[6])
                + " • آخر ٧ أيام: " + Util.ar(s.last7));
        ((TextView) findViewById(R.id.txtStatHour)).setText(s.busiestHour < 0
                ? "مفيش ساعة أغلب من غيرها لسه"
                : "أكتر ساعة فيها محاولات: " + Util.ar(two(s.busiestHour)) + ":00");

        if (s.total == 0) {
            TextView hour = (TextView) findViewById(R.id.txtStatHour);
            hour.setText("لسه مفيش أحداث، أول ما حد يحاول يفتح الجهاز غلط، هتلاقي الأرقام هنا");
        }

        buildBars(s);
        final Stats stats = s;
        findViewById(R.id.btnShareStats).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    Intent i = new Intent(Intent.ACTION_SEND);
                    i.setType("text/plain");
                    i.putExtra(Intent.EXTRA_SUBJECT, "إحصائيات كاشف اللصوص");
                    i.putExtra(Intent.EXTRA_TEXT, summary(stats));
                    startActivity(Intent.createChooser(i, "ابعت الملخص"));
                } catch (Throwable t) { }
            }
        });

        findViewById(R.id.btnStatsBack).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });
    }

    /** ملخص نصي للمشاركة. */
    public static String summary(Stats s) {
        String hour = s.busiestHour < 0 ? "مفيش"
                : Util.ar(String.format(java.util.Locale.US, "%02d:00", s.busiestHour));
        return "إحصائيات كاشف اللصوص\n"
                + "كل الأحداث: " + Util.ar(s.total) + "\n"
                + "هذا الشهر: " + Util.ar(s.thisMonth) + "\n"
                + "الشهر اللي فات: " + Util.ar(s.prevMonth) + "\n"
                + "النهاردة: " + Util.ar(s.days[6]) + "\n"
                + "آخر ٧ أيام: " + Util.ar(s.last7) + "\n"
                + "المتوسط اليومي: " + Util.ar(String.format(java.util.Locale.US, "%.1f", s.perDay)) + "\n"
                + "أكتر ساعة: " + hour + "\n"
                + "اتبعتت: " + Util.ar(s.sent) + " • في الانتظار: " + Util.ar(s.waiting);
    }

    private void buildBars(Stats s) {
        LinearLayout bars = (LinearLayout) findViewById(R.id.statsBars);
        bars.removeAllViews();
        int dp = (int) getResources().getDisplayMetrics().density;
        int max = Math.max(1, s.maxDay());
        int maxH = 96 * dp;

        String[] names = { "س", "ح", "ن", "ث", "ر", "خ", "ج" };
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, -6);

        for (int i = 0; i < 7; i++) {
            int dow = cal.get(Calendar.DAY_OF_WEEK); // 7 = السبت
            String label = names[dow % 7];

            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            col.setLayoutParams(new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.MATCH_PARENT, 1f));

            View bar = new View(this);
            int h = (int) (((float) s.days[i] / (float) max) * maxH);
            if (s.days[i] > 0 && h < 6 * dp) h = 6 * dp;
            bar.setLayoutParams(new LinearLayout.LayoutParams(16 * dp, h));
            bar.setBackgroundColor(Color.parseColor(s.days[i] > 0 ? "#FF2E3F" : "#2A1A1D"));
            col.addView(bar);

            TextView t = new TextView(this);
            t.setText(label);
            t.setTextSize(10);
            t.setTextColor(Color.parseColor("#B9A9AD"));
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, 4 * dp, 0, 0);
            col.addView(t);

            TextView n = new TextView(this);
            n.setText(Util.count(s.days[i]));
            n.setTextSize(9);
            n.setTextColor(Color.parseColor("#F7F2F3"));
            n.setGravity(Gravity.CENTER);
            col.addView(n);

            bars.addView(col);
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }
    }

    private String two(int h) {
        return (h < 10 ? "0" : "") + h;
    }
}
