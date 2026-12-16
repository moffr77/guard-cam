package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** الإشعارات والتنبيهات: كل حدث بنوعه ووقته وحالته. */
public class NotificationsActivity extends Activity {

    /** نص الشاشة وهي فاضية — بيقول آخر إرسال ناجح إمتى. */
    static String emptyLine(long lastSentAt) {
        if (lastSentAt > 0L) return "لسه مفيش تنبيهات هنا. آخر إرسال ناجح " + Util.ago(lastSentAt) + ".";
        return "لسه مفيش تنبيهات. أول ما يحصل حدث على الجهاز هيظهر هنا على طول.";
    }

    private static String iconFor(String type) {
        if ("sim".equals(type)) return "📶";
        if ("motion".equals(type)) return "↔";
        if ("charger".equals(type)) return "⚡";
        if ("locate".equals(type)) return "📍";
        if ("repeat".equals(type)) return "🔁";
        if ("shutdown".equals(type)) return "⏻";
        if ("battery".equals(type)) return "🔋";
        return "🔓";
    }

    private static String titleFor(String type) {
        if ("sim".equals(type)) return "تم تغيير الشريحة";
        if ("motion".equals(type)) return "تم تحرّك الجهاز أثناء القفل";
        if ("charger".equals(type)) return "تم فصل الشاحن";
        if ("locate".equals(type)) return "طلب موقع الجهاز";
        if ("repeat".equals(type)) return "محاولات فتح متكررة";
        if ("shutdown".equals(type)) return "إيقاف تشغيل الجهاز";
        if ("battery".equals(type)) return "البطارية على وشك النفاد — آخر موقع";
        return "محاولة فتح غير مصرّح بها";
    }

    private static String detailFor(Attempt a) {
        StringBuilder sb = new StringBuilder();
        if (a.photoPath != null && a.photoPath.length() > 0) sb.append("صورة الوجه ✓ ");
        if (a.photoBackPath != null && a.photoBackPath.length() > 0) sb.append("صورة المحيط ✓ ");
        if (a.videoPath != null && a.videoPath.length() > 0) sb.append("فيديو ✓ ");
        if (a.audioPath != null && a.audioPath.length() > 0) sb.append("صوت ✓ ");
        if (a.hasLoc) sb.append("موقع ✓ ");
        if ("sent".equals(a.status)) sb.append("• تم الإرسال للبريد");
        else if ("sms".equals(a.status)) sb.append("• أُرسل بـSMS");
        else if ("failed".equals(a.status)) sb.append("• الإرسال فشل");
        else sb.append("• جارٍ الإرسال");
        if (a.battery >= 0) sb.append(" • البطارية ").append(a.battery).append("%");
        return sb.toString();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notifications);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout list = (LinearLayout) findViewById(R.id.notifList);
        TextView empty = (TextView) findViewById(R.id.txtNotifEmpty);
        LayoutInflater inf = LayoutInflater.from(this);
        SimpleDateFormat fmt = new SimpleDateFormat("dd/MM  HH:mm", Locale.US);
        int dp = (int) getResources().getDisplayMetrics().density;

        List<Attempt> all = AttemptStore.load(this);
        TextView sub = (TextView) findViewById(R.id.txtNotifSub);
        if (sub != null) {
            int n = all.size();
            sub.setText(n == 0 ? "كل ما رصده التطبيق، بالوقت والحالة"
                    : ("كل ما رصده التطبيق • " + Util.span(n, "تنبيه واحد", "تنبيهين", "تنبيهات", "تنبيه")));
        }
        if (all.isEmpty()) {
            empty.setText(emptyLine(AttemptStore.lastSentAt(this)));
            empty.setVisibility(View.VISIBLE);
        } else {
            empty.setVisibility(View.GONE);
            for (int i = 0; i < all.size(); i++) {
                final Attempt a = all.get(i);
                LinearLayout card = new LinearLayout(this);
                card.setOrientation(LinearLayout.HORIZONTAL);
                card.setBackgroundResource(R.drawable.card);
                card.setPadding(12 * dp, 12 * dp, 12 * dp, 12 * dp);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.topMargin = 8 * dp;
                card.setLayoutParams(lp);
                card.setClickable(true);

                TextView icon = new TextView(this);
                icon.setText(iconFor(a.type));
                icon.setTextSize(18);
                icon.setGravity(Gravity.CENTER);
                card.addView(icon);

                LinearLayout col = new LinearLayout(this);
                col.setOrientation(LinearLayout.VERTICAL);
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                clp.setMarginStart(10 * dp);
                col.setLayoutParams(clp);

                TextView title = new TextView(this);
                title.setText(titleFor(a.type));
                title.setTextSize(14);
                title.setTextColor(Color.parseColor("#F7F2F3"));
                title.setGravity(Gravity.RIGHT);
                col.addView(title);

                TextView detail = new TextView(this);
                detail.setText(detailFor(a));
                detail.setTextSize(11);
                detail.setTextColor(Color.parseColor("#B3A3A7"));
                detail.setGravity(Gravity.RIGHT);
                LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                dlp.topMargin = 4 * dp;
                detail.setLayoutParams(dlp);
                col.addView(detail);

                TextView when = new TextView(this);
                when.setText(fmt.format(new Date(a.ts)));
                when.setTextSize(10);
                when.setTextColor(Color.parseColor("#7A6A6E"));
                when.setGravity(Gravity.RIGHT);
                col.addView(when);

                card.addView(col);
                card.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        Intent i = new Intent(NotificationsActivity.this, DetailActivity.class);
                        i.putExtra("id", a.id);
                        startActivity(i);
                    }
                });
                list.addView(card);
            }
        }

        findViewById(R.id.btnNotifBack).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });
    }
}
