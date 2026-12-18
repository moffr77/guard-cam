package com.moffr77.guardcam;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationManager;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyManager;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * فحص شامل: بيجرّب الكاميرا والمايك والموقع والشريحة والإرسال فعليًا
 * (نفس الكود اللي بيشتغل وقت الحدث) وبيقيس الصلاحيات وحالة الخدمة.
 */
public class DiagnosticActivity extends Activity {
    private LinearLayout box;
    private TextView summary;
    private Prefs prefs;
    private final List<Row> rows = new ArrayList<Row>();
    private int statusStart = 0;
    private int tailStart = 0;
    private Row queueRow;
    private File lastPhoto = null;

    private static class Row {
        String title;
        TextView mark;
        TextView detail;
        Boolean state;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_diagnostic);

        View backbtnBackDiag = findViewById(R.id.btnBackDiag);
        if (backbtnBackDiag != null) backbtnBackDiag.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        prefs = new Prefs(this);
        box = (LinearLayout) findViewById(R.id.diagBox);
        summary = (TextView) findViewById(R.id.txtDiagSummary);
        buildStatic();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStates();
    }

    // ---------------- بناء الصفوف ----------------

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private Row addRow(String title, String detail, Boolean state, String btnText, View.OnClickListener action) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.card);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(8);
        card.setLayoutParams(lp);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(15);
        t.setTextColor(getResources().getColor(R.color.text_primary));
        top.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView mark = new TextView(this);
        mark.setTextSize(12);
        mark.setPadding(dp(8), 0, 0, 0);
        top.addView(mark);
        card.addView(top);

        TextView d = new TextView(this);
        d.setText(detail);
        d.setTextSize(12);
        d.setTextColor(getResources().getColor(R.color.text_secondary));
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        dlp.topMargin = dp(2);
        d.setLayoutParams(dlp);
        card.addView(d);

        if (btnText != null) {
            Button b = new Button(this);
            b.setText(btnText);
            b.setTextSize(14);
            b.setBackgroundResource(R.drawable.btn_dark);
            b.setTextColor(getResources().getColor(R.color.text_primary));
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
            blp.topMargin = dp(10);
            b.setLayoutParams(blp);
            card.addView(b);
            b.setOnClickListener(action);
        }

        box.addView(card);
        Row r = new Row();
        r.title = title;
        r.mark = mark;
        r.detail = d;
        r.state = state;
        rows.add(r);
        paint(r, state);
        return r;
    }

    private void paint(Row r, Boolean state) {
        r.state = state;
        // مؤشر حالة مقروء في كل صف: كلمة ملوّنة، مش نقطة
        r.mark.setTextSize(12);
        if (state == null) {
            r.mark.setText("");
        } else if (state) {
            r.mark.setText("تمام");
            r.mark.setTextColor(0xFF3FB950);
        } else if (isBlocking(r)) {
            r.mark.setText("محتاج ضبط");
            r.mark.setTextColor(0xFFE05353);
        } else {
            r.mark.setText("مستحسن");
            r.mark.setTextColor(0xFFD4AF37);
        }
        recount();
    }

    private void recount() {
        int ok = 0, bad = 0, soft = 0;
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            if (r.state == null) continue;
            if (r.state) ok++;
            else if (isBlocking(r)) bad++;
            else soft++;
        }
        if (bad == 0) {
            summary.setText("كل الفحوصات سليمة (" + Util.ar(ok) + " فحص)");
            summary.setTextColor(0xFF3FB950);
        } else {
            StringBuilder line = new StringBuilder();
            line.append(Util.ar(bad)).append(bad == 1 ? " بند محتاج ضبط" : " بنود محتاجة ضبط");
            if (soft > 0) {
                line.append("، و").append(Util.ar(soft)).append(soft == 1 ? " بند مستحسن" : " بنود مستحسنة");
            }
            summary.setText(line.toString());
            summary.setTextColor(0xFFE05353);
            if (soft > 0) {
                summary.append("\n");
                android.text.SpannableString gold = new android.text.SpannableString(
                        "إجمالي " + Util.ar(ok + bad + soft) + " فحوصات، المستحسن مش بيمنع الحماية");
                gold.setSpan(new android.text.style.ForegroundColorSpan(0xFFD4AF37), 0, gold.length(), 0);
                summary.append(gold);
            }
        }
    }

    /** البنود اللي فعلاً بتمنع الحماية من الشغل — دي بس اللي بتتحسب «محتاجة ضبط». */
    private static final String[] BLOCKING = {
            "توكن الجهاز", "صلاحية الكاميرا", "صلاحية المايك", "صلاحية الموقع",
            "صلاحية الإشعارات", "الخدمة تعمل"
    };

    private boolean isBlocking(Row r) {
        if (r == null || r.title == null) return false;
        for (int i = 0; i < BLOCKING.length; i++) if (BLOCKING[i].equals(r.title)) return true;
        return false;
    }

    private boolean has(String perm) {
        return checkSelfPermission(perm) == PackageManager.PERMISSION_GRANTED;
    }

    private void buildStatic() {
        // نتايج الفحص التلقائي اللي اشتغل أول ما التطبيق فتح
        List<AutoCheck.Item> auto = AutoCheck.last(this);
        if (!auto.isEmpty()) {
            addRow("الفحص التلقائي", "نُفِّذ تلقائياً عند فتح التطبيق، النتائج أدناه", null, "أعد الفحص التلقائي", new View.OnClickListener() {
                public void onClick(View v) { rerunAutoCheck(); }
            });
            for (int i = 0; i < auto.size(); i++) {
                AutoCheck.Item it = auto.get(i);
                addRow(it.name, it.detail, Boolean.valueOf(it.ok), null, null);
            }
        }
        String mediaErr = prefs.mediaError();
        if (mediaErr != null && mediaErr.length() > 0) {
            addRow("آخر خطأ تسجيل", mediaErr, Boolean.FALSE, null, null);
        }
        addRow("توكن الجهاز",
                prefs.tokenVerified()
                        ? ("مؤكَّد على " + prefs.tokenEmail() + "، تُرسَل الأحداث إليه فقط")
                        : "لم يُؤكَّد بعد، من الإعدادات ← الإعداد الأولي، أدخل رمز التأكيد",
                prefs.tokenVerified() ? Boolean.TRUE : null, null, null);

        statusStart = rows.size();
        addRow("صلاحية الكاميرا", "تلتقط صورة لمن يفتح الجهاز بالكاميرا الأمامية", has(Manifest.permission.CAMERA), null, null);
        addRow("صلاحية المايك", "تسجّل الصوت أثناء المحاولات", has(Manifest.permission.RECORD_AUDIO), null, null);
        addRow("صلاحية الموقع", "ترفع موقع الجهاز عند وقوع الحدث",
                has(Manifest.permission.ACCESS_FINE_LOCATION) || has(Manifest.permission.ACCESS_COARSE_LOCATION), null, null);
        addRow("صلاحية الإشعارات", "الإشعار الذي يصلك عند وقوع الحدث", Boolean.TRUE, "إعدادات الإشعارات", new View.OnClickListener() {
            public void onClick(View v) { Util.openNotifSettings(DiagnosticActivity.this); }
        });
        addRow("صلاحية الشريحة", "لمعرفة تغيّر الشريحة", has(Manifest.permission.READ_PHONE_STATE), null, null);
        addRow("صلاحية مدير الجهاز", "لمعرفة المحاولات الخاطئة ومنع إلغاء التثبيت", adminActive(), null, null);
        addRow("الخدمة تعمل", "خدمة الحماية في الخلفية", serviceRunning(), "شغّل الحرس الآن", new View.OnClickListener() {
            public void onClick(View v) {
                boolean started = Watchdog.runNow(DiagnosticActivity.this);
                Toast.makeText(DiagnosticActivity.this,
                        started ? "بنجهّز الحماية…" : "الحماية شغالة أو متوقفة عمدًا، مفيش حاجة محتاجة إعادة تشغيل",
                        Toast.LENGTH_LONG).show();
                refreshStates();
            }
        });
        addRow("استثناء البطارية", "لمنع النظام من إيقاف الخدمة", batteryOk(), "السماح بالتشغيل الدائم", new View.OnClickListener() {
            public void onClick(View v) {
                if (Util.requestBatteryExemption(DiagnosticActivity.this)) {
                    Toast.makeText(DiagnosticActivity.this, "من الشاشة اللي فتحت: اختار «السماح» وارجع هنا تاني", Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(DiagnosticActivity.this, "مش قادر أفتح شاشة البطارية، افتحها من إعدادات الجهاز", Toast.LENGTH_LONG).show();
                }
            }
        });
        addRow("رسالة نصية عند انقطاع الإنترنت",
                prefs.smsFallback()
                        ? (SmsFallback.canSend(this) ? "مفعّل ورقم الأمان مسجّل" : "مفعّل لكن الرقم أو الصلاحية ناقصة")
                        : "مقفل (اختياري)، يُفعَّل من الإعدادات",
                prefs.smsFallback() ? Boolean.valueOf(SmsFallback.canSend(this)) : null, null, null);

        addRow("تجربة الكاميرا", "تلتقط صورة فعلية الآن", null, "تجربة الكاميرا", new View.OnClickListener() {
            public void onClick(View v) { testCamera(); }
        });
        addRow("تجربة المايك", "تسجّل ٣ ثوانٍ ثم تُشغّلها لك", null, "تجربة الميكروفون", new View.OnClickListener() {
            public void onClick(View v) { testMic(); }
        });
        addRow("تجربة الموقع", "تجلب قراءة حقيقية وتذكر مصدرها", null, "تجربة الموقع", new View.OnClickListener() {
            public void onClick(View v) { testLocation(); }
        });
        addRow("تجربة السيرفر", "تتحقق من استجابة خادم الإرسال", null, "اختبار الخادم", new View.OnClickListener() {
            public void onClick(View v) { testServer(); }
        });
        addRow("تجربة الإرسال الكامل", "يرسل بريداً تجريبياً مع صورة إن التُقطت", null, "إرسال تجربة", new View.OnClickListener() {
            public void onClick(View v) { testSend(); }
        });
        addRow("شكل الإيميل اللي بيوصلك", "معاينة حقيقية لشكل التنبيه على المتصفح، من غير ما يتبعت أي إيميل", null, "اعرض المعاينة", new View.OnClickListener() {
            public void onClick(View v) { openPreview(); }
        });
        addRow("تجربة الإشعار", "يتأكد إن التنبيه بيظهر على الجهاز فعلًا", null, "ابعت إشعار تجريبي", new View.OnClickListener() {
            public void onClick(View v) {
                boolean ok = Util.postTestNotification(DiagnosticActivity.this);
                Toast.makeText(DiagnosticActivity.this,
                        ok ? "بعتنا إشعار تجريبي، بص على شريط الإشعارات" : "مش قادر أبعت إشعار دلوقتي",
                        Toast.LENGTH_LONG).show();
                refreshStates();
            }
        });
        queueRow = addRow("الإرسال المعلّق", "الأحداث اللي مستنية الشبكة", null, "ابعت المعلّق الآن", new View.OnClickListener() {
            public void onClick(View v) {
                final int before = Queue.pendingCount(DiagnosticActivity.this);
                if (before <= 0) {
                    Toast.makeText(DiagnosticActivity.this, "مفيش حاجة معلّقة، كل حاجة اتبعتت", Toast.LENGTH_SHORT).show();
                    return;
                }
                Toast.makeText(DiagnosticActivity.this, "بنحاول نبعت " + Util.ar(before) + " حدث…", Toast.LENGTH_SHORT).show();
                final DiagnosticActivity self = DiagnosticActivity.this;
                new Thread(new Runnable() {
                    public void run() {
                        String res = "";
                        try { res = Queue.drain(self); } catch (Throwable t) { res = ""; }
                        final String out = res;
                        runOnUiThread(new Runnable() {
                            public void run() {
                                Toast.makeText(self, out != null && out.length() > 0 ? out : "خلصنا المحاولة", Toast.LENGTH_LONG).show();
                                try {
                                    box.removeAllViews();
                                    rows.clear();
                                    buildStatic();
                                } catch (Throwable t) { }
                            }
                        });
                    }
                }).start();
            }
        });
        addRow("إعدادات التطبيق", "الصلاحيات والإشعارات والتخزين من شاشة النظام", null, "افتح الإعدادات", new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    Intent i = new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            android.net.Uri.parse("package:" + getPackageName()));
                    startActivity(i);
                } catch (Throwable t) {
                    Toast.makeText(DiagnosticActivity.this, "مش قادر أفتح الإعدادات", Toast.LENGTH_LONG).show();
                }
            }
        });
        tailStart = rows.size();
        addRow("بيانات الشريحة", "المشغّل والرقم الذي يقرأه التطبيق", null, null, null);
        addRow("التخزين", "عدد الأحداث وحجم الملفات على الجهاز", null, null, null);
        addRow("الشبكة", "نوع الاتصال الحالي", null, null, null);
        addRow("إصدار التطبيق", "الإصدار المثبّت على الجهاز", null, null, null);
        addRow("فحص التحديث", "آخر مرة التطبيق سأل عن نسخة أحدث", null, null, null);

        refreshStates();
    }

    /** بيعيد الفحص التلقائي (الكاميرا والمايك والموقع والإرسال) ويحدّث الشاشة. */
    private void rerunAutoCheck() {
        Toast.makeText(this, "بنجرّب الكاميرا والمايك والموقع… ممكن ياخد ثواني", Toast.LENGTH_SHORT).show();
        final DiagnosticActivity self = this;
        new Thread(new Runnable() {
            public void run() {
                try { AutoCheck.run(self); } catch (Throwable t) { }
                runOnUiThread(new Runnable() {
                    public void run() {
                        try {
                            box.removeAllViews();
                            rows.clear();
                            buildStatic();
                        } catch (Throwable t) { }
                    }
                });
            }
        }).start();
    }

    /** بيفتح صفحة معاينة شكل الإيميل على المتصفح (نفس الـHTML اللي بيتبعت). */
    private void openPreview() {
        try {
            String base = new Prefs(this).endpoint();
            if (base == null || base.trim().length() == 0 || base.startsWith("__")) {
                Toast.makeText(this, "مفيش عنوان خادم مضبوط لسه", Toast.LENGTH_LONG).show();
                return;
            }
            base = base.trim();
            while (base.endsWith("/")) base = base.substring(0, base.length() - 1);
            Intent i = new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(base + "/preview"));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            Toast.makeText(this, "مش قادر أفتح المتصفح", Toast.LENGTH_LONG).show();
        }
    }

    /** بيحدّث الصفوف اللي بتتغير من غير تجربة يدوية. */
    private void refreshStates() {
        try {
            int i = statusStart;
            if (rows.size() < i + 9) return;
            paint(rows.get(i++), has(Manifest.permission.CAMERA));
            paint(rows.get(i++), has(Manifest.permission.RECORD_AUDIO));
            paint(rows.get(i++), has(Manifest.permission.ACCESS_FINE_LOCATION) || has(Manifest.permission.ACCESS_COARSE_LOCATION));
            Row notifRow = rows.get(i++);
            boolean blocked = Util.notifBlocked(this);
            paint(notifRow, blocked ? Boolean.FALSE : Boolean.TRUE);
            notifRow.detail.setText(blocked
                    ? "الإشعارات مقفولة، التنبيهات مش هتوصلك. اضغط الزرار تحت واسمح"
                    : "الإشعار الذي يصلك عند وقوع الحدث");
            paint(rows.get(i++), has(Manifest.permission.READ_PHONE_STATE));
            paint(rows.get(i++), adminActive());
            Row svcRow = rows.get(i++);
            paint(svcRow, serviceRunning());
            svcRow.detail.setText("خدمة الحماية في الخلفية" + watchdogLine());
            paint(rows.get(i++), batteryOk());
            paint(rows.get(i++), prefs.smsFallback() ? Boolean.valueOf(SmsFallback.canSend(this)) : null);

            int t = tailStart;
            if (rows.size() < t + 4) return;
            Row sim = rows.get(t++);
            sim.detail.setText(simInfo());
            Row store = rows.get(t++);
            store.detail.setText(storageInfo());
            Row net = rows.get(t++);
            boolean online = Net.online(this);
            net.detail.setText(online ? ("متصل • " + Net.describe(this)) : "لا يوجد إنترنت الآن");
            paint(net, online);
            Row ver = rows.get(t);
            ver.detail.setText(versionInfo());
            if (rows.size() > tailStart + 4) {
                Prefs pp = new Prefs(this);
                long ua = pp.updateAt();
                String ut = pp.updateTag();
                rows.get(tailStart + 4).detail.setText(ua <= 0L ? "لسه ما اتعملش"
                        : ((ut.length() == 0 ? "مفيش إصدار أحدث معروف" : ("آخر إصدار معروف " + ut)) + "، " + Util.ago(ua)));
            }
            int qc = Queue.pendingCount(this);
            if (queueRow != null) {
                queueRow.detail.setText(qc <= 0 ? "مفيش حاجة معلّقة، كل حاجة اتبعتت"
                        : (Util.ar(qc) + " حدث مستني الإرسال، اضغط الزرار تحت"));
            }
        } catch (Throwable t) { }
    }

    /** الإصدار المثبّت فعلًا على الجهاز. */
    private String versionInfo() {
        String ed = BuildConfig.STORE_EDITION ? "نسخة المتجر" : "النسخة الكاملة";
        String s = "الإصدار " + Util.ar(BuildConfig.VERSION_NAME) + "، بناء " + Util.ar(BuildConfig.VERSION_CODE) + "، " + ed;
        long bk = prefs.lastBackupAt();
        s += bk > 0L ? (" • آخر نسخة احتياطية " + Util.ago(bk)) : " • مفيش نسخة احتياطية بعد";
        return s;
    }

    private Boolean adminActive() {
        try {
            DevicePolicyManager dpm = (DevicePolicyManager) getSystemService(Context.DEVICE_POLICY_SERVICE);
            return Boolean.valueOf(dpm != null && dpm.isAdminActive(new ComponentName(this, AdminReceiver.class)));
        } catch (Throwable t) {
            return Boolean.FALSE;
        }
    }

    private Boolean serviceRunning() {
        return Boolean.valueOf(GuardService.isAlive(this));
    }

    /** آخر مرة الحرس أكّد إن الحماية شغالة. */
    private String watchdogLine() {
        long at = prefs.watchdogAt();
        if (at <= 0L) return " • الحرس لسه ما اشتغلش";
        return " • آخر تأكيد من الحرس " + Util.ago(at);
    }

    private Boolean batteryOk() {
        return Boolean.valueOf(Util.batteryExempt(this));
    }

    private String simInfo() {
        try {
            SubscriptionManager sm = (SubscriptionManager) getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE);
            if (sm != null && has(Manifest.permission.READ_PHONE_STATE)) {
                List<SubscriptionInfo> subs = sm.getActiveSubscriptionInfoList();
                if (subs != null && !subs.isEmpty()) {
                    SubscriptionInfo si = subs.get(0);
                    String carrier = si.getCarrierName() == null ? "" : si.getCarrierName().toString();
                    String icc = "";
                    try { icc = si.getIccId(); } catch (Throwable t) { }
                    if (icc != null && icc.length() > 6) icc = icc.substring(icc.length() - 6);
                    return carrier + " • آخر ٦ أرقام من الشريحة: " + (icc == null ? "" : icc);
                }
            }
            TelephonyManager tm = (TelephonyManager) getSystemService(Context.TELEPHONY_SERVICE);
            return tm == null ? "تعذّرت قراءة الشريحة" : String.valueOf(tm.getNetworkOperatorName());
        } catch (Throwable t) {
            return "تعذّرت قراءة الشريحة";
        }
    }

    private String storageInfo() {
        try {
            List<Attempt> list = AttemptStore.load(this);
            File dir = Store.attemptsDir(this);
            long bytes = 0;
            File[] files = dir.listFiles();
            if (files != null) for (int i = 0; i < files.length; i++) bytes += files[i].length();
            String base = Util.count(list.size()) + " حدث محفوظ، " + Util.ar(String.format(Locale.US, "%.1f", bytes / 1048576.0)) + " ميجا";
            long sentAt = AttemptStore.lastSentAt(this);
            base += sentAt > 0L ? (" • آخر إرسال ناجح " + Util.ago(sentAt)) : " • لسه مفيش إرسال ناجح";
            long freeBytes = 0L;
            try { freeBytes = dir.getUsableSpace(); } catch (Throwable t) { }
            String space = Util.spaceLine(freeBytes);
            if (space.length() > 0) base += "، " + space;
            long cleaned = new Prefs(this).cleanupAt();
            base += cleaned > 0L ? (" • آخر تنظيف " + Util.ago(cleaned)) : " • لسه مفيش تنظيف";
            return base;
        } catch (Throwable t) {
            return "تعذّرت قراءة التخزين";
        }
    }

    // ---------------- تجارب فعلية ----------------

    private void testCamera() {
        final Row row = rows.get(9);
        row.detail.setText("جارٍ التصوير...");
        new Thread(new Runnable() {
            public void run() {
                try {
                    final byte[] jpeg = CameraCapture.captureFront(DiagnosticActivity.this, 9000);
                    runOnUiThread(new Runnable() {
                        public void run() {
                            if (jpeg == null || jpeg.length < 1000) {
                                row.detail.setText("الكاميرا أعادت صورة فارغة، ربما الكاميرا مشغولة");
                                paint(row, Boolean.FALSE);
                                return;
                            }
                            try {
                                File f = new File(Store.attemptsDir(DiagnosticActivity.this), "diag-" + System.currentTimeMillis() + ".jpg");
                                java.io.FileOutputStream fos = new java.io.FileOutputStream(f);
                                fos.write(jpeg);
                                fos.close();
                                lastPhoto = f;
                                Bitmap bmp = MainActivity.decode(f.getAbsolutePath(), 600);
                                showPhoto(bmp);
                            } catch (Throwable t) { }
                            row.detail.setText("تعمل، الصورة " + Util.ar(jpeg.length / 1024) + " كيلوبايت (معروضة أدناه)");
                            paint(row, Boolean.TRUE);
                        }
                    });
                } catch (final Throwable t) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            row.detail.setText("فشلت: " + t.getClass().getSimpleName() + " " + (t.getMessage() == null ? "" : t.getMessage()));
                            paint(row, Boolean.FALSE);
                        }
                    });
                }
            }
        }, "diag-camera").start();
    }

    private void showPhoto(Bitmap bmp) {
        if (bmp == null) return;
        ImageView iv = new ImageView(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(150), dp(150));
        lp.topMargin = dp(8);
        iv.setLayoutParams(lp);
        iv.setImageBitmap(bmp);
        box.addView(iv, box.getChildCount());
    }

    private void testMic() {
        final Row row = rows.get(10);
        row.detail.setText("جارٍ التسجيل ٣ ثوانٍ...");
        new Thread(new Runnable() {
            public void run() {
                try {
                    AudioRecorder rec = new AudioRecorder();
                    File f = rec.start(DiagnosticActivity.this);
                    Thread.sleep(3000);
                    File out = rec.stop();
                    final long size = out == null ? 0 : out.length();
                    runOnUiThread(new Runnable() {
                        public void run() {
                            if (size < 2000) {
                                row.detail.setText("التسجيل فارغ، الميكروفون لا يعمل أو مستخدم في تطبيق آخر");
                                paint(row, Boolean.FALSE);
                                return;
                            }
                            row.detail.setText("تعمل، سجّلت " + Util.ar(size / 1024) + " كيلوبايت، يتم تشغيله الآن");
                            paint(row, Boolean.TRUE);
                        }
                    });
                    if (out != null && size > 2000) {
                        try {
                            MediaPlayer mp = MediaPlayer.create(DiagnosticActivity.this, Uri.fromFile(out));
                            if (mp != null) {
                                mp.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                                    public void onCompletion(MediaPlayer m) { try { m.release(); } catch (Throwable t) { } }
                                });
                                mp.start();
                            }
                        } catch (Throwable t) { }
                    }
                } catch (final Throwable t) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            row.detail.setText("فشلت: " + t.getClass().getSimpleName());
                            paint(row, Boolean.FALSE);
                        }
                    });
                }
            }
        }, "diag-mic").start();
    }

    private void testLocation() {
        final Row row = rows.get(11);
        row.detail.setText("جارٍ البحث عن إشارة...");
        new Thread(new Runnable() {
            public void run() {
                final LocationCapture.Loc loc = LocationCapture.get(DiagnosticActivity.this, 15000);
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (loc == null || !loc.hasFix) {
                            row.detail.setText("لا توجد قراءة، تأكد من تفعيل الموقع في الجهاز");
                            paint(row, Boolean.FALSE);
                            return;
                        }
                        String acc = loc.accuracyM > 0 ? (" • دقة " + Util.ar(Math.round(loc.accuracyM)) + " متر") : "";
                        String age = loc.ageMs > 60000L ? (" • منذ " + Util.ar(loc.ageMs / 60000L) + " دقيقة") : "";
                        row.detail.setText(String.format(Locale.US, "%.5f, %.5f", loc.lat, loc.lon)
                                + " • المصدر: " + loc.sourceText() + acc + age
                                + (loc.address != null && loc.address.length() > 0 ? "\n" + loc.address : ""));
                        paint(row, Boolean.TRUE);
                    }
                });
            }
        }, "diag-loc").start();
    }

    private void testServer() {
        final Row row = rows.get(12);
        row.detail.setText("جارٍ الاتصال بالخادم...");
        new Thread(new Runnable() {
            public void run() {
                final String res = Uploader.ping(DiagnosticActivity.this);
                runOnUiThread(new Runnable() {
                    public void run() {
                        boolean ok = res == null;
                        row.detail.setText(ok ? "الخادم استجاب بنجاح، الإرسال يعمل" : ("مشكلة: " + res));
                        paint(row, Boolean.valueOf(ok));
                    }
                });
            }
        }, "diag-server").start();
    }

    private void testSend() {
        final Row row = rows.get(13);
        row.detail.setText("جارٍ إرسال حدث تجريبي...");
        new Thread(new Runnable() {
            public void run() {
                Attempt a = new Attempt();
                a.id = "diag" + System.currentTimeMillis();
                a.ts = System.currentTimeMillis();
                a.type = "locate";
                a.note = "فحص شامل من التطبيق";
                a.status = "pending";
                LocationCapture.Loc loc = LocationCapture.get(DiagnosticActivity.this, 10000);
                if (loc != null && loc.hasFix) {
                    a.hasLoc = true;
                    a.lat = loc.lat;
                    a.lon = loc.lon;
                    a.address = loc.address;
                    a.locSource = loc.sourceText();
                    a.locAgeMs = loc.ageMs;
                }
                if (lastPhoto != null && lastPhoto.exists()) a.photoPath = lastPhoto.getAbsolutePath();
                final String err = Uploader.send(DiagnosticActivity.this, a);
                runOnUiThread(new Runnable() {
                    public void run() {
                        boolean ok = err == null;
                        row.detail.setText(ok
                                ? "أُرسل، تفقّد بريدك، يُفترض أن تجد رسالة «موقع مطلوب» تحتوي «فحص شامل من التطبيق»"
                                : ("فشل: " + err));
                        paint(row, Boolean.valueOf(ok));
                    }
                });
            }
        }, "diag-send").start();
    }
}
