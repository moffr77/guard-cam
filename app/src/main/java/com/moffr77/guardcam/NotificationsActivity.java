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
import android.widget.Toast;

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

    /** أيقونة الحدث من الـdrawables (مفيش أي حرف رمزي على الشاشة). */
    private static int iconRes(String type) {
        if ("unlock".equals(type)) return R.drawable.ic_v_lock;
        if ("sim".equals(type)) return R.drawable.ic_v_sim;
        if ("motion".equals(type)) return R.drawable.ic_v_motion;
        if ("charger".equals(type)) return R.drawable.ic_v_bolt;
        if ("locate".equals(type)) return R.drawable.ic_v_pin;
        if ("repeat".equals(type)) return R.drawable.ic_v_arrow;
        if ("shutdown".equals(type)) return R.drawable.ic_v_stop;
        if ("battery".equals(type)) return R.drawable.ic_v_battery;
        return R.drawable.ic_v_bell;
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


    /** وقت الحدث: ١٧/١٢ ٦:٠٠ ص — بالعربي وبص/م عشان مفيش لبس بين الفجر والعصر. */
    static String whenText(long ts) {
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTimeInMillis(ts);
        int h24 = c.get(java.util.Calendar.HOUR_OF_DAY);
        int h12 = h24 % 12;
        if (h12 == 0) h12 = 12;
        int m = c.get(java.util.Calendar.MINUTE);
        String mm = m < 10 ? "0" + m : String.valueOf(m);
        return Util.ar(c.get(java.util.Calendar.DAY_OF_MONTH)) + "/" + Util.ar(c.get(java.util.Calendar.MONTH) + 1)
                + "\u00A0" + Util.ar(h12) + ":" + Util.ar(mm) + "\u00A0" + (h24 < 12 ? "ص" : "م");
    }

    /** للاختبارات: نفس سطر التفاصيل اللي بيتعرض. */
    static String detailForPublic(Attempt a) { return detailFor(a); }

    private static String detailFor(Attempt a) {
        java.util.List<String> parts = new java.util.ArrayList<String>();
        if (a.photoPath != null && a.photoPath.length() > 0) parts.add("صورة الوجه");
        if (a.photoBackPath != null && a.photoBackPath.length() > 0) parts.add("صورة المحيط");
        if (a.videoPath != null && a.videoPath.length() > 0) parts.add("فيديو");
        if (a.audioPath != null && a.audioPath.length() > 0) parts.add("صوت");
        if (a.hasLoc) parts.add("موقع");
        else if (a.locMissing) parts.add("الموقع مش متاح");
        if ("sent".equals(a.status)) parts.add("تم الإرسال للبريد");
        else if ("sms".equals(a.status)) parts.add("أُرسل برسالة نصية");
        else if ("failed".equals(a.status)) parts.add("الإرسال فشل");
        else parts.add("جارٍ الإرسال");
        if (a.battery >= 0) parts.add("البطارية\u00A0" + Util.ar(a.battery) + "\u066A");
        StringBuilder sb = new StringBuilder();
        return detailLine(parts);
    }

    /** يبني سطر التفاصيل: كل جزء وحدة واحدة، والفاصل « • » ملك الجزء اللي قبله. */
    static String detailLine(java.util.List<String> parts) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.size(); i++) {
            if (i > 0) sb.append("\u00A0\u2022 ");
            sb.append(parts.get(i).replace(' ', '\u00A0'));
        }
        return sb.toString();
    }

    /** فلتر الشاشة: الكل / محاولات / تنبيهات. */
    private String filter = "all";

    /** هل الحدث ده محاولة فتح ولا تنبيه نظام؟ */
    static boolean isAttempt(Attempt a) {
        if (a == null || a.type == null) return false;
        String t = a.type;
        return "unlock".equals(t) || "sim".equals(t) || "motion".equals(t) || "charger".equals(t);
    }

    static boolean matches(String filter, Attempt a) {
        if ("all".equals(filter)) return true;
        if ("attempts".equals(filter)) return isAttempt(a);
        if ("alerts".equals(filter)) return !isAttempt(a);
        return true;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notifications);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        filter = new Prefs(this).notifFilter();
        buildFilters();
        buildReportPeriods();
        rebuild();

        findViewById(R.id.btnNotifBack).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });

        findViewById(R.id.btnReport).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { shareReport(); }
        });
        findViewById(R.id.btnFlushNotif).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                android.widget.Toast.makeText(NotificationsActivity.this, "بنحاول نبعت المعلّق…", android.widget.Toast.LENGTH_SHORT).show();
                final NotificationsActivity self = NotificationsActivity.this;
                new Thread(new Runnable() {
                    public void run() {
                        String res = "";
                        try { res = Queue.drain(self); } catch (Throwable t) { res = ""; }
                        final String out = res;
                        runOnUiThread(new Runnable() {
                            public void run() {
                                android.widget.Toast.makeText(self,
                                        out != null && out.length() > 0 ? out : "خلصنا المحاولة",
                                        android.widget.Toast.LENGTH_LONG).show();
                                rebuild();
                            }
                        });
                    }
                }).start();
            }
        });

        findViewById(R.id.btnCleanOld).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                new android.app.AlertDialog.Builder(NotificationsActivity.this)
                        .setTitle("امسح الأقدم من أسبوع؟")
                        .setMessage("هتمسح كل الأحداث الأقدم من أسبوع وملفاتها (صور/فيديو/صوت) — مش هينفع ترجع. متأكد؟")
                        .setPositiveButton("امسح", new android.content.DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface d, int w) {
                                final int[] r = Cleanup.olderThan(NotificationsActivity.this, 7);
                                buildFilters();
                                rebuild();
                                android.widget.Toast.makeText(NotificationsActivity.this,
                                        r[0] == 0 ? "مفيش حاجة أقدم من أسبوع"
                                                : ("اتمسح " + Util.span(r[0], "حدث واحد", "حدثين", "أحداث", "حدث")
                                                   + " واتحرر " + r[1] + " كيلوبايت"),
                                        android.widget.Toast.LENGTH_LONG).show();
                            }
                        })
                        .setNegativeButton("إلغاء", null)
                        .show();
            }
        });
    }


    /** تصدير تقرير أمني من السجل الحالي. */
    private void shareReport() {
        try {
            java.util.List<Attempt> list = AttemptStore.load(this);
            long now = System.currentTimeMillis();
            int days = new Prefs(this).reportDays();
            Prefs pf = new Prefs(this);
            String protection = SecurityReport.protectionLine(pf.enabled(), pf.paused(), pf.enabledAt(), now, modeText(pf));
            String text = SecurityReport.build(list, now, days, protection);
            Intent i = new Intent(Intent.ACTION_SEND);
            i.putExtra(Intent.EXTRA_SUBJECT, "تقرير أمني — كاشف اللصوص");
            i.putExtra(Intent.EXTRA_TEXT, text);
            try {
                java.io.File pdf = ReportPdf.build(this, list, now, days);
                i.setType("application/pdf");
                i.putExtra(Intent.EXTRA_STREAM, MediaProvider.uriFor(pdf));
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Throwable t) {
                i.setType("text/plain");   // لو الـPDF فشل لأي سبب، النص يكفي
            }
            startActivity(Intent.createChooser(i, "ابعت التقرير"));
        } catch (Throwable t) {
            Toast.makeText(this, "مش قادر أجهّز التقرير دلوقتي", Toast.LENGTH_LONG).show();
        }
    }

    private void buildFilters() {
        LinearLayout box = (LinearLayout) findViewById(R.id.notifFilters);
        if (box == null) return;
        box.removeAllViews();
        int dp = (int) getResources().getDisplayMetrics().density;
        String[][] items = new String[][] { { "all", "الكل" }, { "attempts", "محاولات" }, { "alerts", "تنبيهات" } };
        for (int i = 0; i < items.length; i++) {
            final String key = items[i][0];
            TextView chip = new TextView(this);
            chip.setText(items[i][1]);
            chip.setTextSize(13);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(26, 12, 26, 12);
            boolean active = key.equals(filter);
            chip.setBackgroundResource(active ? R.drawable.chip_on : R.drawable.chip_off);
            chip.setTextColor(active ? Color.parseColor("#1A0303") : Color.parseColor("#B0A4A4"));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(8 * dp);
            chip.setLayoutParams(lp);
            chip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    filter = key;
                    new Prefs(NotificationsActivity.this).setNotifFilter(key);
                    buildFilters();
                    rebuild();
                }
            });
            box.addView(chip);
        }

        // ترتيب السجل في صف لوحده عشان ما يتلخبطش مع الفلاتر
        LinearLayout sortBox = (LinearLayout) findViewById(R.id.notifSort);
        if (sortBox == null) return;
        sortBox.removeAllViews();
        final Prefs np = new Prefs(this);
        TextView sort = new TextView(this);
        sort.setText(np.notifOldest() ? "الأقدم أولًا" : "الأحدث أولًا");
        sort.setTextSize(12);
        sort.setGravity(Gravity.CENTER);
        sort.setPadding(24, 10, 24, 10);
        sort.setBackgroundResource(R.drawable.chip_off);
        sort.setTextColor(Color.parseColor("#D4AF37"));
        sort.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                np.setNotifOldest(!np.notifOldest());
                buildFilters();
                rebuild();
            }
        });
        sortBox.addView(sort);
    }

    /** فترة التقرير: كل الوقت / آخر يوم / أسبوع / شهر. */
    private void buildReportPeriods() {
        LinearLayout box = (LinearLayout) findViewById(R.id.reportPeriodChips);
        if (box == null) return;
        box.removeAllViews();
        final Prefs p = new Prefs(this);
        final int[] values = new int[] { 0, 1, 7, 30 };
        int current = p.reportDays();
        int dp = (int) getResources().getDisplayMetrics().density;
        for (int i = 0; i < values.length; i++) {
            final int days = values[i];
            TextView chip = new TextView(this);
            chip.setText(SecurityReport.periodLabel(days));
            chip.setTextSize(12);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(20, 10, 20, 10);
            boolean active = current == days;
            chip.setBackgroundResource(active ? R.drawable.chip_on : R.drawable.chip_off);
            chip.setTextColor(active ? Color.parseColor("#1A0303") : Color.parseColor("#B0A4A4"));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(6 * dp);
            chip.setLayoutParams(lp);
            chip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    p.setReportDays(days);
                    buildReportPeriods();
                }
            });
            box.addView(chip);
        }
    }

    private void rebuild() {
        LinearLayout list = (LinearLayout) findViewById(R.id.notifList);
        TextView empty = (TextView) findViewById(R.id.txtNotifEmpty);
        if (list == null || empty == null) return;
        list.removeAllViews();
        SimpleDateFormat fmt = new SimpleDateFormat("dd/MM  HH:mm", Util.AR_LOCALE);
        int dp = (int) getResources().getDisplayMetrics().density;

        List<Attempt> all = AttemptStore.load(this);
        // الترتيب حسب اختيار المستخدم (الأحدث افتراضيًا)
        final boolean oldest = new Prefs(this).notifOldest();
        java.util.Collections.sort(all, new java.util.Comparator<Attempt>() {
            public int compare(Attempt a, Attempt b) {
                if (a.ts == b.ts) return 0;
                return oldest ? (a.ts < b.ts ? -1 : 1) : (a.ts > b.ts ? -1 : 1);
            }
        });
        TextView sub = (TextView) findViewById(R.id.txtNotifSub);
        if (sub != null) {
            int n = all.size();
            int pending = Queue.pendingCount(this);
            String line = n == 0 ? "كل ما رصده التطبيق، بالوقت والحالة"
                    : ("كل ما رصده التطبيق، " + Util.span(n, "تنبيه واحد", "تنبيهين", "تنبيهات", "تنبيه"));
            if (n > 0 && pending > 0) line += "، " + Util.ar(pending) + "\u00A0مستني الإرسال";
            sub.setText(line);
        }

        View flush = findViewById(R.id.btnFlushNotif);
        if (flush != null) {
            int pend = Queue.pendingCount(this);
            flush.setVisibility(pend > 0 ? View.VISIBLE : View.GONE);
            if (pend > 0) ((TextView) flush).setText("ابعت المعلّق الآن (" + Util.ar(pend) + ")");
        }

        int shown = 0;
        for (int i = 0; i < all.size(); i++) {
            final Attempt a = all.get(i);
            if (!matches(filter, a)) continue;
            shown++;
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setBackgroundResource(R.drawable.card);
            card.setPadding(12 * dp, 12 * dp, 12 * dp, 12 * dp);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = 8 * dp;
            card.setLayoutParams(lp);
            card.setClickable(true);

            android.widget.ImageView icon = new android.widget.ImageView(this);
            icon.setImageResource(iconRes(a.type));
            icon.setColorFilter(android.graphics.Color.parseColor("#D4AF37"));
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(34 * dp, 34 * dp);
            ilp.topMargin = 2 * dp;
            icon.setLayoutParams(ilp);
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
            detail.setTextSize(12);
            detail.setTextColor(Color.parseColor("#B3A3A7"));
            detail.setGravity(Gravity.RIGHT);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            dlp.topMargin = 4 * dp;
            detail.setLayoutParams(dlp);
            col.addView(detail);

            TextView when = new TextView(this);
            when.setText(whenText(a.ts));
            when.setTextSize(12);
            when.setTextColor(Color.parseColor("#A08F93"));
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

        if (shown == 0) {
            empty.setText(all.isEmpty() ? emptyLine(AttemptStore.lastSentAt(this))
                    : "مفيش حاجة في القسم ده — دوس «اعرض الكل» تشوف كل حاجة");
            empty.setVisibility(View.VISIBLE);
            empty.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (!all.isEmpty() && !"all".equals(filter)) {
                        filter = "all";
                        new Prefs(NotificationsActivity.this).setNotifFilter("all");
                        buildFilters();
                    } else {
                        android.widget.Toast.makeText(NotificationsActivity.this,
                                "بنحدّث القائمة…", android.widget.Toast.LENGTH_SHORT).show();
                    }
                    rebuild();
                }
            });
        } else {
            empty.setVisibility(View.GONE);
            empty.setOnClickListener(null);
        }
    }

    /** وصف الوضع الشغال زي ما بيظهر في التقرير. */
    private String modeText(Prefs p) {
        int m = ProtectionModes.active(p);
        String src = Schedule.statusText(p, System.currentTimeMillis());
        if (m == ProtectionModes.STRICT) return "الوضع: مشدّد (" + src + ") — صور أمامية وخلفية ولحد ٣ صور";
        if (m == ProtectionModes.SAVER) return "الوضع: موفّر (" + src + ") — بدون فيديو ولا صوت، جودة أقل، موقع تقريبي";
        return "الوضع: أساسي (" + src + ")";
    }

}
