package com.moffr77.guardcam;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.admin.DevicePolicyManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    /** ثريدات قليلة لتحميل الصور المصغرة بعيد عن الواجهة. */
    static final java.util.concurrent.ExecutorService THUMBS =
            java.util.concurrent.Executors.newFixedThreadPool(2);
    public static final String REFRESH_ACTION = "com.moffr77.guardcam.REFRESH";
    private static final int REQ_PERMS = 11;
    private static final int REQ_ONE = 12;
    private boolean binding = false;
    private FeatureSetter pendingSetter = null;

    /** دالة بسيطة لتشغيل/إيقاف ميزة من الكارت. */
    private interface FeatureSetter { void set(boolean on); }

    private Prefs prefs;
    private TextView txtStatus, txtStatusSub, txtEmpty, txtEmail, txtLastLoc, bannerSetup, txtAutoCheck, txtPill, txtPraise;
    private TextView bannerBattery;
    private TextView txtStatLast, txtStatLoc, txtStatBattery, txtStatWifi;
    private ImageView imgShield;
    private ScrollView mainScroll;
    private static boolean autoCheckRanThisProcess = false;
    private Button btnToggle;
    private LinearLayout permContainer, listContainer, filterContainer, featureGrid;
    private BroadcastReceiver receiver;
    private String filter = "all";
    private String query = "";
    private boolean sortOldest = false;
    private int listLimit = 40;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        prefs = new Prefs(this);
        Store.mirror(this);

        // الأيقونة ظاهرة دايمًا (نسخ قديمة كانت بتخفيها).
        Launcher.ensureVisible(this);

        // قفل التطبيق نفسه (اختياري): كلمة المرور قبل ما حد يشوف السجل
        if (prefs.appGate() && prefs.pass() != null && prefs.pass().indexOf(':') > 0
                && System.currentTimeMillis() - prefs.unlockAt() > 120000L) {
            Intent gate = new Intent(this, LockActivity.class);
            gate.putExtra("pkg", getPackageName());
            gate.putExtra("gate", true);
            startActivity(gate);
            finish();
            return;
        }

        filter = prefs.lastFilter();

        txtStatus = (TextView) findViewById(R.id.txtStatus);
        txtStatusSub = (TextView) findViewById(R.id.txtStatusSub);
        txtEmpty = (TextView) findViewById(R.id.txtEmpty);
        txtEmail = (TextView) findViewById(R.id.txtEmail);
        txtLastLoc = (TextView) findViewById(R.id.txtLastLoc);
        bannerSetup = (TextView) findViewById(R.id.bannerSetup);
        bannerBattery = (TextView) findViewById(R.id.bannerBattery);
        txtAutoCheck = (TextView) findViewById(R.id.txtAutoCheck);
        txtPill = (TextView) findViewById(R.id.txtPill);
        txtPraise = (TextView) findViewById(R.id.txtPraise);
        txtStatLast = (TextView) findViewById(R.id.txtStatLast);
        txtStatLoc = (TextView) findViewById(R.id.txtStatLoc);
        txtStatBattery = (TextView) findViewById(R.id.txtStatBattery);
        txtStatWifi = (TextView) findViewById(R.id.txtStatWifi);
        imgShield = (ImageView) findViewById(R.id.imgShield);
        mainScroll = (ScrollView) findViewById(R.id.mainScroll);
        if (txtAutoCheck != null) {
            txtAutoCheck.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    startActivity(new Intent(MainActivity.this, DiagnosticActivity.class));
                }
            });
        }
        btnToggle = (Button) findViewById(R.id.btnToggle);
        permContainer = (LinearLayout) findViewById(R.id.permContainer);
        listContainer = (LinearLayout) findViewById(R.id.listContainer);
        filterContainer = (LinearLayout) findViewById(R.id.filterContainer);

        android.widget.EditText edSearch = (android.widget.EditText) findViewById(R.id.edSearch);
        if (edSearch != null) {
            edSearch.addTextChangedListener(new android.text.TextWatcher() {
                public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
                public void onTextChanged(CharSequence s, int a, int b, int c) { }
                public void afterTextChanged(android.text.Editable e) {
                    query = e == null ? "" : e.toString();
                    listLimit = 40;
                    buildTimeline();
                }
            });
        }

        final Button pauseQuick = (Button) findViewById(R.id.btnPauseQuick);
        if (pauseQuick != null) {
            pauseQuick.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    Prefs q = new Prefs(MainActivity.this);
                    if (q.paused()) {
                        q.resumeNow();
                        Toast.makeText(MainActivity.this, "الحماية رجعت شغالة", Toast.LENGTH_SHORT).show();
                    } else {
                        q.pauseFor(q.pauseMinutes());
                        Toast.makeText(MainActivity.this,
                                "الحماية اتوقفت " + Util.duration(q.pauseMinutes()) + " وهترجع لوحدها", Toast.LENGTH_LONG).show();
                    }
                    refresh();
                }
            });
        }

        findViewById(R.id.btnStats).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { startActivity(new Intent(MainActivity.this, StatsActivity.class)); }
        });

        if (prefs.enabled()) Watchdog.schedule(this);
        // تحديث الإشعار الدائم عشان يعكس الحالة الحالية (آخر تنبيه، إيقاف مؤقت…)
        try {
            if (GuardService.RUNNING) {
                Intent refreshNotif = new Intent(this, GuardService.class);
                refreshNotif.setAction(GuardService.ACTION_REFRESH_NOTIF);
                startService(refreshNotif);
            }
        } catch (Throwable t) { }

        // تنظيف تلقائي في الخلفية (من غير ما يعطّل الشاشة)
        new Thread(new Runnable() {
            public void run() { try { Cleanup.run(MainActivity.this); } catch (Throwable t) { } }
        }).start();

        // فحص «فيه نسخة أحدث» (مرة كل ٦ ساعات على الأكثر)
        try { UpdateCheck.checkAsync(this); } catch (Throwable t) { }

        // تنظيف تلقائي حسب الإعدادات (مرة كل ١٢ ساعة كفاية)
        new Thread(new Runnable() {
            public void run() {
                try { Cleanup.autoRun(MainActivity.this); } catch (Throwable t) { }
            }
        }).start();

        // محاولة إرسال أي حدث معلّق أول ما المستخدم يفتح التطبيق
        new Thread(new Runnable() {
            public void run() { try { Queue.drain(MainActivity.this); } catch (Throwable t) { } }
        }).start();

        // نسخة احتياطية تلقائية كل أسبوع (في الخلفية)
        new Thread(new Runnable() {
            public void run() {
                try {
                    Prefs q = new Prefs(MainActivity.this);
                    int n = AttemptStore.load(MainActivity.this).size();
                    if (Backup.shouldAutoBackup(q, n, System.currentTimeMillis())) Backup.create(MainActivity.this);
                } catch (Throwable t) { }
            }
        }).start();

        String open = getIntent() == null ? null : getIntent().getStringExtra("open");
        if ("stats".equals(open)) startActivity(new Intent(this, StatsActivity.class));
        else if ("settings".equals(open)) startActivity(new Intent(this, SettingsActivity.class));
        else if ("history".equals(open)) startActivity(new Intent(this, NotificationsActivity.class));
        else if ("test".equals(open)) {
            try { startService(new Intent(this, GuardService.class)
                    .setAction(GuardService.ACTION_CAPTURE)
                    .putExtra(GuardService.EXTRA_TEST, true)); } catch (Throwable t) { }
        }
        featureGrid = (LinearLayout) findViewById(R.id.featureGrid);

        btnToggle.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { onToggle(); }
        });
        findViewById(R.id.btnDiag).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, DiagnosticActivity.class));
            }
        });

        findViewById(R.id.btnNavFeatures).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { startActivity(new Intent(MainActivity.this, FeaturesActivity.class)); }
        });
        findViewById(R.id.btnNavMap).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { startActivity(new Intent(MainActivity.this, MapActivity.class)); }
        });
        findViewById(R.id.btnNavNotif).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { startActivity(new Intent(MainActivity.this, NotificationsActivity.class)); }
        });
        findViewById(R.id.btnNavHowTo).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { startActivity(new Intent(MainActivity.this, HowToActivity.class)); }
        });
        findViewById(R.id.btnFullLog).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, NotificationsActivity.class));
            }
        });
        findViewById(R.id.btnGrantAll).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { requestPerms(); }
        });
        // كارتا «آخر محاولة» و«آخر موقع» بيفتحوا الشاشة اللي فيها التفاصيل الكاملة.
        View statLast = findViewById(R.id.txtStatLast);
        if (statLast != null && statLast.getParent() instanceof View) {
            ((View) statLast.getParent()).setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    startActivity(new Intent(MainActivity.this, NotificationsActivity.class));
                }
            });
        }
        View statLoc = findViewById(R.id.txtStatLoc);
        if (statLoc != null && statLoc.getParent() instanceof View) {
            ((View) statLoc.getParent()).setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    startActivity(new Intent(MainActivity.this, MapActivity.class));
                }
            });
        }

        findViewById(R.id.btnSettings).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { startActivity(new Intent(MainActivity.this, SettingsActivity.class)); }
        });
        findViewById(R.id.btnTest).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { runTest(); }
        });
        findViewById(R.id.btnLocate).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { locateMe(); }
        });
        findViewById(R.id.btnFlushQueue).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Toast.makeText(MainActivity.this, "جارٍ إرسال المعلّق...", Toast.LENGTH_SHORT).show();
                new Thread(new Runnable() {
                    public void run() {
                        final String res = Queue.drain(MainActivity.this);
                        runOnUiThread(new Runnable() {
                            public void run() {
                                Toast.makeText(MainActivity.this,
                                        res.length() == 0 ? "مفيش حاجة في الانتظار" : res, Toast.LENGTH_LONG).show();
                                refresh();
                            }
                        });
                    }
                }).start();
            }
        });

        findViewById(R.id.btnClear).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                AttemptStore.clear(MainActivity.this);
                refresh();
                Toast.makeText(MainActivity.this, "تم مسح السجلات", Toast.LENGTH_SHORT).show();
            }
        });
        findViewById(R.id.btnAlbum).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { startActivity(new Intent(MainActivity.this, GalleryActivity.class)); }
        });
        findViewById(R.id.btnExport).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { exportLog(); }
        });
        bannerSetup.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { startActivity(new Intent(MainActivity.this, SetupActivity.class)); }
        });

        receiver = new BroadcastReceiver() {
            public void onReceive(Context context, Intent intent) { refresh(); }
        };

        if (prefs.email() == null || prefs.email().length() == 0) {
            startActivity(new Intent(this, SetupActivity.class));
        }
        animateIn(findViewById(R.id.cardHero), 40);
        maybeAskPermissions();
        syncBoundEmail();
    }

    @Override
    protected void onResume() {
        super.onResume();
        IntentFilter f = new IntentFilter(REFRESH_ACTION);
        try {
            if (Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, f, Context.RECEIVER_NOT_EXPORTED);
            else registerReceiver(receiver, f);
        } catch (Throwable t) { }
        refresh();
        maybeAutoCheck();
    }

    /** فحص تلقائي أول ما التطبيق يفتح (مرة كل ١٠ دقايق على الأكثر). */
    private void maybeAutoCheck() {
        try {
            if (txtAutoCheck == null) return;
            if (autoCheckRanThisProcess) { updateAutoCheckText(); return; }
            long last = prefs.autoCheckAt();
            // بعد أي تحديث للتطبيق بنعيد الفحص حتى لو لسه فاتحين من دقايق
            boolean newVersion = !BuildConfig.VERSION_NAME.equals(AutoCheck.lastVersion(this));
            if (!newVersion && System.currentTimeMillis() - last < 10L * 60L * 1000L) { updateAutoCheckText(); return; }
            autoCheckRanThisProcess = true;
            txtAutoCheck.setText("جارٍ تنفيذ الفحص التلقائي... (الكاميرا، الميكروفون، الموقع، الخادم)");
            new Thread(new Runnable() {
                public void run() {
                    try { AutoCheck.run(MainActivity.this); } catch (Throwable t) { }
                    runOnUiThread(new Runnable() {
                        public void run() { updateAutoCheckText(); }
                    });
                }
            }, "guardcam-autocheck").start();
        } catch (Throwable t) { }
    }

    private void updateAutoCheckText() {
        try {
            String s = AutoCheck.summary(this);
            txtAutoCheck.setText(s.length() == 0
                    ? "الفحص التلقائي: لم يُنفَّذ بعد، اضغط هنا لفتح الفحص الشامل"
                    : ("الفحص التلقائي: " + s + "، اضغط لعرض التفاصيل"));
        } catch (Throwable t) { }
    }

    @Override
    protected void onPause() {
        super.onPause();
        try { unregisterReceiver(receiver); } catch (Throwable t) { }
    }

    private boolean adminActive() {
        try {
            DevicePolicyManager dpm = (DevicePolicyManager) getSystemService(Context.DEVICE_POLICY_SERVICE);
            return dpm.isAdminActive(new ComponentName(this, AdminReceiver.class));
        } catch (Throwable t) { return false; }
    }


    /** أرقام لوحة التحكم: المحاولات والصور والفيديوهات ومستوى الأمان. */
    private void updateDashboard() {
        try {
            java.util.List<Attempt> all = AttemptStore.load(this);
            int attempts = all.size(), photos = 0, videos = 0;
            for (int i = 0; i < all.size(); i++) {
                Attempt a = all.get(i);
                if (a == null) continue;
                if ((a.photoPath != null && a.photoPath.length() > 0)
                        || (a.photoBackPath != null && a.photoBackPath.length() > 0)) photos++;
                if (a.videoPath != null && a.videoPath.length() > 0) videos++;
            }
            setDashNumber(R.id.txtDashAttempts, attempts);
            setDashNumber(R.id.txtDashPhotos, photos);
            setDashNumber(R.id.txtDashVideos, videos);
            TextView level = (TextView) findViewById(R.id.txtDashLevel);
            String lvl = securityLevel();
            if (level != null) level.setText(lvl);
            ImageView lvlIcon = (ImageView) findViewById(R.id.imgDashLevel);
            if (lvlIcon != null) {
                int res = "قوي".equals(lvl) ? R.drawable.ic_v_check
                        : ("جيد".equals(lvl) ? R.drawable.ic_v_shield
                        : ("ناقص".equals(lvl) ? R.drawable.ic_v_warning : R.drawable.ic_v_stop));
                lvlIcon.setImageResource(res);
            }
        } catch (Throwable t) { }
    }

    private void setDashNumber(int id, int n) {
        TextView t = (TextView) findViewById(id);
        if (t != null) t.setText(Util.count(n));
        // التسمية بتتغير مع العدد: «١ محاولة» مش «١ محاولات»
        if (id == R.id.txtDashAttempts) setDashLabel(R.id.txtDashAttemptsLabel,
                Util.label(n, "محاولة", "محاولتين", "محاولات", "محاولة"));
        else if (id == R.id.txtDashPhotos) setDashLabel(R.id.txtDashPhotosLabel,
                Util.label(n, "صورة", "صورتين", "صور", "صورة"));
        else if (id == R.id.txtDashVideos) setDashLabel(R.id.txtDashVideosLabel,
                Util.label(n, "فيديو", "فيديوين", "فيديوهات", "فيديو"));
    }

    private void setDashLabel(int id, String text) {
        TextView t = (TextView) findViewById(id);
        if (t != null) t.setText(text);
    }

    /** مستوى الأمان: بيعد الأساسيات اللي شغالة فعلًا، مش تقدير. */
    String securityLevel() {
        if (!prefs.enabled()) return "متوقف";
        int score = 0;
        if (has(Manifest.permission.CAMERA)) score++;
        if (!Util.notifBlocked(this)) score++;
        if (Util.batteryExempt(this)) score++;
        String ep = prefs.endpoint();
        if (ep != null && ep.toLowerCase(java.util.Locale.US).startsWith("https://")) score++;
        if (score >= 4) return "قوي";
        if (score == 3) return "جيد";
        return "ناقص";
    }

    private boolean has(String perm) {
        return checkSelfPermission(perm) == PackageManager.PERMISSION_GRANTED;
    }

    private boolean cameraOk() { return has(Manifest.permission.CAMERA); }
    private boolean micOk() { return has(Manifest.permission.RECORD_AUDIO); }
    private boolean phoneOk() { return has(Manifest.permission.READ_PHONE_STATE); }
    private boolean locOk() { return has(Manifest.permission.ACCESS_FINE_LOCATION) || has(Manifest.permission.ACCESS_COARSE_LOCATION); }
    private boolean notifOk() {
        if (Build.VERSION.SDK_INT < 33) return true;
        return has("android.permission.POST_NOTIFICATIONS");
    }
    private boolean batteryOk() {
        try {
            PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
            return pm.isIgnoringBatteryOptimizations(getPackageName());
        } catch (Throwable t) { return false; }
    }
    private boolean accessibilityOk() {
        try {
            String s = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            return s != null && s.contains(getPackageName() + "/" + AppLockService.class.getName());
        } catch (Throwable t) { return false; }
    }

    private boolean ready() { return cameraOk() && locOk() && adminActive() && (prefs.email() != null && prefs.email().length() > 0); }

    private void refresh() {
        try {
            if (txtEmail == null) return; // الشاشة بتقفل نفسها (قفل التطبيق) قبل ربط العناصر
            refreshPausedBanner();
            refreshWarnBanner();
            refreshPauseQuick();
            int pend = Queue.pendingCount(this);
            View flush = findViewById(R.id.btnFlushQueue);
            if (flush != null) {
                if (pend > 0) {
                    ((android.widget.TextView) flush).setText(
                            "في الانتظار: " + Util.ar(pend) + "، اضغط للإرسال");
                    flush.setVisibility(View.VISIBLE);
                } else {
                    flush.setVisibility(View.GONE);
                }
            }
        } catch (Throwable t) { }

        String mail = prefs.email();
        boolean noMail = mail == null || mail.length() == 0;
        boolean needVerify = !noMail && !prefs.tokenVerified();
        txtEmail.setText(noMail ? "" : mail);
        // من غير بريد مفيش داعي نعرض سطر فاضي في الهيدر، البانر اللي تحت بيقول كل حاجة
        txtEmail.setVisibility(noMail ? View.GONE : View.VISIBLE);
        if (noMail) {
            bannerSetup.setText("لا يوجد بريد مُسجّل، اضغط هنا لإدخاله وتأكيده");
            bannerSetup.setVisibility(View.VISIBLE);
        } else if (needVerify) {
            bannerSetup.setText("البريد بحاجة إلى تأكيد، اضغط هنا وأدخل الرمز المُرسل إليك");
            bannerSetup.setVisibility(View.VISIBLE);
        } else {
            bannerSetup.setVisibility(View.GONE);
        }

        updateDashboard();

        // مصدر واحد للحقيقة: الخدمة شغالة فعلًا ولا لأ (مش مجرد إن المفتاح متفعّل)
        boolean enabled = prefs.enabled();
        boolean running = enabled && GuardService.RUNNING;
        boolean needsStart = enabled && !GuardService.RUNNING;
        boolean on = running;
        if (imgShield != null) {
            imgShield.setImageResource(running ? R.drawable.shield_ok
                    : (needsStart ? R.drawable.shield_warn : R.drawable.shield_off));
        }
        if (txtStatBattery != null) {
            int bat = Device.batteryPct(this);
            txtStatBattery.setText(bat >= 0 ? (Util.ar(bat) + "%") : "غير متاح");
        }
        if (txtStatWifi != null) txtStatWifi.setText(Device.wifiName(this));
        if (txtStatLast != null || txtStatLoc != null) {
            Attempt last = null;
            java.util.List<Attempt> all = AttemptStore.load(this);
            for (int i = 0; i < all.size(); i++) {
                Attempt a2 = all.get(i);
                if (last == null || a2.ts > last.ts) last = a2;
            }
            if (txtStatLast != null) {
                if (last == null) txtStatLast.setText("لا يوجد");
                else {
                    long mins = Math.max(0, (System.currentTimeMillis() - last.ts) / 60000L);
                    txtStatLast.setText(mins < 1 ? "الآن" : ("منذ " + (mins < 60 ? (mins + " دقيقة") : ((mins / 60) + " ساعة"))));
                }
            }
            if (txtStatLoc != null) {
                long lts = prefs.lastLocTs();
                if (lts <= 0) txtStatLoc.setText("غير متاح");
                else txtStatLoc.setText(Util.ago(lts));
            }
        }
        if (txtPill != null) {
            txtPill.setText(running ? "● نشِطة" : "● متوقفة");
            txtPill.setTextColor(Color.parseColor(running ? "#4ED07A" : "#9A97A6"));
        }
        // زرار أساسي واحد بس: الدهبي بيروح للحاجة اللي المستخدم محتاج يعملها دلوقتي
        Button bLog = (Button) findViewById(R.id.btnFullLog);
        Button bToggle = (Button) findViewById(R.id.btnToggle);
        if (bLog != null && bToggle != null) {
            if (running) {
                bLog.setBackgroundResource(R.drawable.btn_primary);
                bLog.setTextColor(Color.parseColor("#0B0B0E"));
                bToggle.setBackgroundResource(R.drawable.btn_dark);
                bToggle.setTextColor(Color.parseColor("#D4AF37"));
            } else {
                bToggle.setBackgroundResource(R.drawable.btn_primary);
                bToggle.setTextColor(Color.parseColor("#0B0B0E"));
                bLog.setBackgroundResource(R.drawable.btn_dark);
                bLog.setTextColor(Color.parseColor("#D4AF37"));
            }
        }

        if (running) {
            txtStatus.setText("الحماية شغالة");
            txtStatus.setTextColor(Color.parseColor("#4ED07A"));
            txtStatusSub.setText(uptimeLine(prefs, mail, AttemptStore.lastSentAt(this)));
            btnToggle.setText("إيقاف الحماية");
        } else if (needsStart) {
            // المفتاح متفعّل بس الخدمة واقفة — لازم نقولها صريحة
            txtStatus.setText("الحماية متوقفة، الخدمة مش شغالة");
            txtStatus.setTextColor(Color.parseColor("#D4AF37"));
            txtStatusSub.setText("اضغط «تشغيل الحماية» عشان الخدمة ترجع تشتغل وتصوّر من جديد");
            btnToggle.setText("تشغيل الحماية");
        } else {
            txtStatus.setText("الحماية غير مُفعّلة");
            txtStatus.setTextColor(Color.parseColor("#9A97A6"));
            if (mail == null || mail.length() == 0) txtStatusSub.setText("أكمل الإعداد الأولي: البريد الإلكتروني وكلمة المرور");
            else if (!adminActive()) txtStatusSub.setText("يلزم تفعيل صلاحية مدير الجهاز أولاً");
            else if (!cameraOk() || !locOk()) txtStatusSub.setText("ينقص إذن الكاميرا أو الموقع");
            else txtStatusSub.setText("اضغط على تفعيل الحماية ليعمل في الخلفية");
            btnToggle.setText("تشغيل الحماية");
        }

        long ts = prefs.lastLocTs();
        if (ts > 0) {
            SimpleDateFormat f = new SimpleDateFormat("dd/MM HH:mm", Util.AR_LOCALE);
            String addr = prefs.lastAddr();
            String where = addr != null && addr.length() > 0 ? addr
                    : String.format(Locale.US, "%.5f, %.5f", prefs.lastLat(), prefs.lastLon());
            txtLastLoc.setText(f.format(new Date(ts)) + "، " + where);
        } else {
            txtLastLoc.setText("لا يوجد موقع مُسجّل بعد. فعّل الحماية واتركه يُسجّل.");
        }

        showPraise();

        buildFeatures();
        buildPermRows();
        buildFilters();
        buildTimeline();
    }

    /** رسالة ودّية لما آخر صورة تكون اتاخدت من دقايق (طلبها المستخدم بنفسه). */
    private void showPraise() {
        try {
            if (txtPraise == null) return;
            Attempt last = null;
            List<Attempt> all = AttemptStore.load(this);
            for (int i = 0; i < all.size(); i++) {
                Attempt a = all.get(i);
                if (last == null || a.ts > last.ts) last = a;
            }
            boolean fresh = last != null
                    && ((last.photoPath != null && last.photoPath.length() > 0)
                        || (last.photoBackPath != null && last.photoBackPath.length() > 0))
                    && System.currentTimeMillis() - last.ts < 3L * 60L * 1000L;
            txtPraise.setVisibility(fresh ? View.VISIBLE : View.GONE);
        } catch (Throwable t) { }
    }

    private void buildFeatures() {
        featureGrid.removeAllViews();
        LayoutInflater inf = LayoutInflater.from(this);

        addFeature(inf, "video", "فيديو المحاولة", prefs.video(),
                prefs.video() ? ("مُفعّلة • " + videoLabel(prefs.videoSeconds())) : "متوقفة، اضغط للتفعيل",
                Manifest.permission.CAMERA, new FeatureSetter() {
                    public void set(boolean on) { prefs.setVideo(on); }
                });

        addFeature(inf, "mic", "تسجيل الصوت", prefs.audio(),
                prefs.audio() ? (micOk() ? "مُفعّلة" : "يلزم إذن الميكروفون") : "متوقفة، اضغط للتفعيل",
                Manifest.permission.RECORD_AUDIO, new FeatureSetter() {
                    public void set(boolean on) { prefs.setAudio(on); }
                });

        addFeature(inf, "camera", "تصوير المحاولة", prefs.photo(),
                prefs.photo() ? (cameraOk() ? "مُفعّلة" : "يلزم إذن الكاميرا") : "متوقفة، اضغط للتفعيل",
                Manifest.permission.CAMERA, new FeatureSetter() {
                    public void set(boolean on) { prefs.setPhoto(on); }
                });

        addFeature(inf, "location", "تسجيل الموقع", prefs.location(),
                prefs.location() ? (locOk() ? "مُفعّلة" : "يلزم إذن الموقع") : "متوقفة، اضغط للتفعيل",
                Manifest.permission.ACCESS_FINE_LOCATION, new FeatureSetter() {
                    public void set(boolean on) { prefs.setLocation(on); }
                });

        addFeature(inf, "sim", "تغيير الشريحة", prefs.sim(),
                prefs.sim() ? (phoneOk() ? "مُفعّلة" : "يلزم إذن حالة الشريحة") : "متوقفة، اضغط للتفعيل",
                Manifest.permission.READ_PHONE_STATE, new FeatureSetter() {
                    public void set(boolean on) { prefs.setSim(on); }
                });

        addFeature(inf, "motion", "كشف الحركة", prefs.motion(),
                prefs.motion() ? "مُفعّلة، يُنبّه عند تحرّك الجهاز أثناء القفل" : "متوقفة، اضغط للتفعيل",
                null, new FeatureSetter() {
                    public void set(boolean on) { prefs.setMotion(on); }
                });

        addFeature(inf, "sms", "رسالة نصية", prefs.smsFallback(),
                prefs.smsFallback() ? (has(Manifest.permission.SEND_SMS) ? "مُفعّلة" : "يلزم إذن الرسائل") : "متوقفة، اضغط للتفعيل",
                Manifest.permission.SEND_SMS, new FeatureSetter() {
                    public void set(boolean on) { prefs.setSmsFallback(on); }
                });

        addFeature(inf, "bolt", "فصل الشاحن", prefs.chargerAlert(),
                prefs.chargerAlert() ? "مُفعّلة، تنبيه فور فصل الشاحن" : "متوقفة، اضغط للتفعيل",
                null, new FeatureSetter() {
                    public void set(boolean on) { prefs.setChargerAlert(on); }
                });
    }

    /** كارت ميزة بمفتاح حقيقي: ضغطة على الكارت أو على المفتاح بتشغّل/توقف فعليًا. */
    private void addFeature(LayoutInflater inf, String icon, String name, boolean on, String sub,
                            final String perm, final FeatureSetter setter) {
        final View cell = inf.inflate(R.layout.row_feature, featureGrid, false);
        cell.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        TextView featIcon = (TextView) cell.findViewById(R.id.featIcon);
        int iconRes = Util.iconFor(icon);
        if (iconRes != 0) {
            featIcon.setText("");
            featIcon.setCompoundDrawablesWithIntrinsicBounds(iconRes, 0, 0, 0);
            featIcon.setCompoundDrawableTintList(android.content.res.ColorStateList.valueOf(
                    Color.parseColor("#D4AF37")));
        } else {
            featIcon.setText(icon.matches(".*[A-Za-z].*") ? icon : "");
        }
        ((TextView) cell.findViewById(R.id.featName)).setText(name);
        final TextView state = (TextView) cell.findViewById(R.id.featState);
        boolean needsPerm = on && perm != null && !has(perm);
        if (!on) {
            state.setText(sub);
            state.setTextColor(Color.parseColor("#B9B9C6"));
        } else if (needsPerm) {
            state.setText(sub);
            state.setTextColor(Color.parseColor("#E8C86A"));
        } else {
            state.setText(sub);
            state.setTextColor(Color.parseColor("#D4AF37"));
        }

        final Toggle sw = (Toggle) cell.findViewById(R.id.featSwitch);
        binding = true;
        sw.setChecked(on);
        binding = false;

        sw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean checked) {
                if (binding) return;
                if (checked && perm != null && !has(perm)) {
                    binding = true;
                    sw.setChecked(false);
                    binding = false;
                    pendingSetter = setter;
                    Toast.makeText(MainActivity.this, "يلزم منح الإذن أولاً", Toast.LENGTH_LONG).show();
                    requestPermissions(new String[] { perm }, REQ_ONE);
                    return;
                }
                setter.set(checked);
                state.setText(checked ? "مُفعّلة" : "متوقفة");
                state.setTextColor(Color.parseColor(checked ? "#D4AF37" : "#B9B9C6"));
                featureGrid.post(new Runnable() {
                    public void run() { refresh(); }
                });
            }
        });

        cell.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { sw.setChecked(!sw.isChecked()); }
        });

        featureGrid.addView(cell);
    }

    private String videoLabel(int seconds) {
        if (seconds >= 300) return "٥ دقائق";
        if (seconds >= 180) return "٣ دقائق";
        if (seconds >= 60) return "دقيقة";
        return "٣٠ ثانية";
    }

    private void buildPermRows() {
        permContainer.removeAllViews();
        LayoutInflater inf = LayoutInflater.from(this);
        addPerm(inf, "إذن الكاميرا", "التقاط صورة بالكاميرا الأمامية دون معاينة", cameraOk(), new View.OnClickListener() {
            public void onClick(View v) { requestPerms(); }
        });
        addPerm(inf, "إذن الميكروفون", "تسجيل الصوت من أول محاولة خاطئة حتى الفتح الصحيح", micOk(), new View.OnClickListener() {
            public void onClick(View v) { requestPerms(); }
        });
        addPerm(inf, "إذن الموقع", "موقع كل حدث وآخر موقع معروف", locOk(), new View.OnClickListener() {
            public void onClick(View v) { requestPerms(); }
        });
        addPerm(inf, "حالة الشريحة", "تنبيه عند تغيير الشريحة أو إزالتها", phoneOk(), new View.OnClickListener() {
            public void onClick(View v) { requestPerms(); }
        });
        addPerm(inf, "الرسائل النصية", "إرسال رسالة نصية عند انقطاع الإنترنت", has(Manifest.permission.SEND_SMS), new View.OnClickListener() {
            public void onClick(View v) { requestPerms(); }
        });
        addPerm(inf, "الإشعارات", "تنبيه فوري لكل حدث", notifOk(), new View.OnClickListener() {
            public void onClick(View v) { requestPerms(); }
        });
        addPerm(inf, "مدير الجهاز", "يمنع إلغاء التثبيت دون كلمة المرور", adminActive(), new View.OnClickListener() {
            public void onClick(View v) { askAdmin(); }
        });
        addPerm(inf, "استثناء البطارية", "لمنع النظام من إيقافه في الخلفية", batteryOk(), new View.OnClickListener() {
            public void onClick(View v) { askBattery(); }
        });
        if (!BuildConfig.STORE_EDITION && prefs.appLock()) {
            addPerm(inf, "خدمة قفل التطبيقات", "لمعرفة التطبيق المفتوح", accessibilityOk(), new View.OnClickListener() {
                public void onClick(View v) { openAccessibilitySettings(); }
            });
        }
    }

    private void addPerm(LayoutInflater inf, String title, String desc, boolean ok, View.OnClickListener click) {
        View row = inf.inflate(R.layout.row_perm, permContainer, false);
        TextView icon = (TextView) row.findViewById(R.id.permIcon);
        TextView t = (TextView) row.findViewById(R.id.permTitle);
        TextView d = (TextView) row.findViewById(R.id.permDesc);
        Button b = (Button) row.findViewById(R.id.permBtn);
        t.setText(title);
        d.setText(desc);
        if (ok) {
            icon.setText("●");
            icon.setTextColor(Color.parseColor("#4ED07A"));
            b.setVisibility(View.GONE);
        } else {
            icon.setText("●");
            icon.setTextColor(Color.parseColor("#E8C86A"));
            b.setVisibility(View.VISIBLE);
            b.setOnClickListener(click);
        }
        permContainer.addView(row);
    }

    /** عنوان المجموعة في السجل: اليوم / أمس / التاريخ. */
    private String dayGroup(long ts) {
        java.util.Calendar today = java.util.Calendar.getInstance();
        java.util.Calendar day = java.util.Calendar.getInstance();
        day.setTimeInMillis(ts);
        boolean sameDay = today.get(java.util.Calendar.YEAR) == day.get(java.util.Calendar.YEAR)
                && today.get(java.util.Calendar.DAY_OF_YEAR) == day.get(java.util.Calendar.DAY_OF_YEAR);
        if (sameDay) return "اليوم";
        today.add(java.util.Calendar.DAY_OF_YEAR, -1);
        boolean yesterday = today.get(java.util.Calendar.YEAR) == day.get(java.util.Calendar.YEAR)
                && today.get(java.util.Calendar.DAY_OF_YEAR) == day.get(java.util.Calendar.DAY_OF_YEAR);
        if (yesterday) return "أمس";
        return new SimpleDateFormat("dd/MM/yyyy", Util.AR_LOCALE).format(new java.util.Date(ts));
    }

    /** «التنبيهات تصل إلى بريدك • شغالة من ٣ ساعات». */
    static String uptimeLine(Prefs prefs, String mail) {
        return uptimeLine(prefs, mail, 0L);
    }

    /** سطر الحالة تحت «الحماية مُفعّلة» — وقت التشغيل + آخر إرسال ناجح. */
    static String uptimeLine(Prefs prefs, String mail, long lastSentAt) {
        String base = "التنبيهات تصل إلى " + mail;
        if (lastSentAt > 0L) base += " \u2022 آخر إرسال ناجح " + Util.ago(lastSentAt);
        try {
            long at = prefs.enabledAt();
            if (at <= 0L) return base;
            long mins = (System.currentTimeMillis() - at) / 60000L;
            if (mins < 1) return base;
            return base + " • شغالة من " + Util.duration((int) mins);
        } catch (Throwable t) {
            return base;
        }
    }

    private void refreshPausedBanner() {
        try {
            final TextView b = (TextView) findViewById(R.id.bannerPaused);
            if (b == null) return;
            Prefs p = new Prefs(this);
            if (p.paused()) {
                b.setVisibility(View.VISIBLE);
                b.setBackgroundResource(R.drawable.card_warn);
                b.setTextColor(Color.parseColor("#D4AF37"));
                b.setText("الحماية موقوفة مؤقتًا، فاضل " + Util.duration(p.pauseMinutesLeft()) + ". اضغط للرجوع الآن.");
                b.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        new Prefs(MainActivity.this).resumeNow();
                        refresh();
                    }
                });
            } else if (p.enabled() && !GuardService.RUNNING) {
                // الكارت الكبير فوق بيقول نفس الحالة بالتفصيل وفيه زرار التشغيل،
                // فمفيش داعي لتكرارها في بانر تاني بلون مختلف.
                b.setVisibility(View.GONE);
                b.setOnClickListener(null);
            } else {
                b.setVisibility(View.GONE);
                b.setOnClickListener(null);
            }
        } catch (Throwable t) { }
    }

    /** بانر واحد لأهم تنبيه: الإشعارات المقفولة أهم من استثناء البطارية. */
    /** زر الإيقاف المؤقت السريع: يظهر بس لو الحماية شغالة فعلًا. */
    private void refreshPauseQuick() {
        try {
            Button b = (Button) findViewById(R.id.btnPauseQuick);
            if (b == null) return;
            Prefs p = new Prefs(this);
            boolean show = p.enabled();
            b.setVisibility(show ? View.VISIBLE : View.GONE);
            if (!show) return;
            b.setText(p.paused()
                    ? ("\u25b6 رجوع فورًا، فاضل " + Util.duration(p.pauseMinutesLeft()))
                    : ("إيقاف مؤقت (" + Util.duration(p.pauseMinutes()) + ")"));
        } catch (Throwable t) { }
    }

    private void refreshWarnBanner() {
        try {
            final TextView bb = bannerBattery;
            if (bb == null) return;
            Prefs p = new Prefs(this);
            boolean on = p.enabled() && !p.paused();
            if (on && Util.notifBlocked(this)) {
                bb.setVisibility(View.VISIBLE);
                bb.setBackgroundResource(R.drawable.card_warn);
                bb.setTextColor(Color.parseColor("#D4AF37"));
                bb.setText("الإشعارات مقفولة، التنبيهات مش هتوصلك. اضغط للسماح.");
                bb.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) { Util.openNotifSettings(MainActivity.this); }
                });
            } else if (on && !Util.batteryExempt(this)) {
                bb.setVisibility(View.VISIBLE);
                bb.setBackgroundResource(R.drawable.card_warn);
                bb.setTextColor(Color.parseColor("#D4AF37"));
                bb.setText("النظام ممكن يوقف الحماية لتوفير البطارية. اضغط للسماح بالتشغيل الدائم.");
                bb.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        if (Util.requestBatteryExemption(MainActivity.this)) {
                            Toast.makeText(MainActivity.this, "من الشاشة اللي فتحت: اختار «السماح» وارجع للتطبيق", Toast.LENGTH_LONG).show();
                        } else {
                            Toast.makeText(MainActivity.this, "مش قادر أفتح شاشة البطارية، افتحها من إعدادات الجهاز", Toast.LENGTH_LONG).show();
                        }
                    }
                });
            } else if (on && UpdateCheck.isNewer(p.updateTag(), BuildConfig.VERSION_NAME)
                    && p.updateUrl().length() > 0) {
                bb.setVisibility(View.VISIBLE);
                bb.setText("فيه نسخة أحدث " + p.updateTag() + "، اضغط للتحميل");
                bb.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        try {
                            String url = UpdateCheck.safeUrl(new Prefs(MainActivity.this).updateUrl());
                            if (url == null) return;
                            startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)));
                        } catch (Throwable t) {
                            Toast.makeText(MainActivity.this, "مش قادر أفتح المتصفح", Toast.LENGTH_LONG).show();
                        }
                    }
                });
            } else {
                bb.setVisibility(View.GONE);
                bb.setOnClickListener(null);
            }
        } catch (Throwable t) { }
    }

    private void buildFilters() {
        filterContainer.removeAllViews();
        String[][] items = new String[][] {
                { "all", "الكل" }, { "photo", "صور" }, { "audio", "صوت" }, { "alert", "تنبيهات" }
        };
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
            lp.setMarginEnd(8);
            chip.setLayoutParams(lp);
            chip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    filter = key;
                    listLimit = 40;
                    new Prefs(MainActivity.this).setLastFilter(key);
                    buildFilters();
                    buildTimeline();
                }
            });
            filterContainer.addView(chip);
        }

        TextView sort = new TextView(this);
        sort.setText(sortOldest ? "الأقدم أولًا" : "الأحدث أولًا");
        sort.setTextSize(13);
        sort.setGravity(Gravity.CENTER);
        sort.setPadding(26, 12, 26, 12);
        sort.setBackgroundResource(R.drawable.chip_off);
        sort.setTextColor(Color.parseColor("#FF2E3F"));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.setMarginEnd(8);
        sort.setLayoutParams(slp);
        sort.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                sortOldest = !sortOldest;
                buildFilters();
                buildTimeline();
            }
        });
        filterContainer.addView(sort);
    }

    private boolean matches(Attempt a) {
        if (!AttemptFilter.matches(a, query)) return false;
        if ("all".equals(filter)) return true;
        if ("photo".equals(filter)) return a.photoPath != null && a.photoPath.length() > 0;
        if ("audio".equals(filter)) return a.audioPath != null && a.audioPath.length() > 0;
        return "sim".equals(a.type) || "motion".equals(a.type) || "charger".equals(a.type) || "locate".equals(a.type);
    }

    private void buildTimeline() {
        listContainer.removeAllViews();
        List<Attempt> list = AttemptStore.load(this);
        List<Attempt> shown = new ArrayList<Attempt>();
        for (int i = 0; i < list.size() && shown.size() < listLimit; i++) {
            if (matches(list.get(i))) shown.add(list.get(i));
        }
        if (sortOldest) java.util.Collections.reverse(shown);
        View more = findViewById(R.id.btnMoreEvents);
        if (more != null) {
            boolean hasMore = shown.size() >= listLimit && list.size() > listLimit;
            more.setVisibility(hasMore ? View.VISIBLE : View.GONE);
            more.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    listLimit += 40;
                    buildTimeline();
                }
            });
        }

        TextView count = (TextView) findViewById(R.id.txtResultCount);
        if (count != null) {
            boolean filtered = (query != null && query.trim().length() > 0) || !"all".equals(filter);
            count.setVisibility(filtered && !shown.isEmpty() ? View.VISIBLE : View.GONE);
            if (!shown.isEmpty()) count.setText(Util.count(shown.size()) + " نتيجة");
        }
        if (shown.isEmpty()) {
            txtEmpty.setVisibility(View.VISIBLE);
            final boolean searching = query != null && query.trim().length() > 0;
            txtEmpty.setText(searching
                    ? "مفيش نتائج للبحث، اضغط هنا لمسح البحث"
                    : "لا توجد أحداث بعد، اضغط هنا لتحديث القائمة");
            txtEmpty.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (searching) {
                        query = "";
                        android.widget.EditText ed = (android.widget.EditText) findViewById(R.id.edSearch);
                        if (ed != null) ed.setText("");
                    } else {
                        android.widget.Toast.makeText(MainActivity.this,
                                "بنحدّث القائمة…", android.widget.Toast.LENGTH_SHORT).show();
                    }
                    buildTimeline();
                }
            });
            return;
        }
        txtEmpty.setVisibility(View.GONE);
        LayoutInflater inf = LayoutInflater.from(this);
        SimpleDateFormat fmt = new SimpleDateFormat("dd/MM  HH:mm", Util.AR_LOCALE);
        String lastGroup = "";
        for (int i = 0; i < shown.size(); i++) {
            final Attempt a = shown.get(i);
            String group = dayGroup(a.ts);
            if (!group.equals(lastGroup)) {
                lastGroup = group;
                TextView head = new TextView(this);
                head.setText(group);
                head.setTextSize(12);
                head.setTextColor(Color.parseColor("#FF8A95"));
                head.setGravity(Gravity.RIGHT);
                head.setPadding(6, 14, 6, 6);
                listContainer.addView(head);
            }
            View row = inf.inflate(R.layout.item_attempt, listContainer, false);
            TextView time = (TextView) row.findViewById(R.id.itemTime);
            TextView place = (TextView) row.findViewById(R.id.itemPlace);
            TextView status = (TextView) row.findViewById(R.id.itemStatus);
            ImageView thumb = (ImageView) row.findViewById(R.id.imgThumb);

            time.setText(typeLabel(a.type) + "، " + fmt.format(new Date(a.ts)));
            if (a.address != null && a.address.length() > 0) place.setText(a.address);
            else if (a.hasLoc) place.setText(String.format(Locale.US, "%.5f, %.5f", a.lat, a.lon));
            else place.setText(a.note != null && a.note.length() > 0 ? a.note : "مكان غير معروف");

            if ("sent".equals(a.status)) {
                status.setText("أُرسلت إلى البريد");
                status.setTextColor(Color.parseColor("#4ED07A"));
            } else if ("sms".equals(a.status)) {
                status.setText("أُرسلت رسالة نصية (لا يوجد إنترنت)");
                status.setTextColor(Color.parseColor("#E8C86A"));
            } else if ("failed".equals(a.status)) {
                status.setText("فشل الإرسال: " + (a.error == null ? "" : a.error));
                status.setTextColor(Color.parseColor("#E5484D"));
            } else {
                status.setText("جارٍ الإرسال...");
                status.setTextColor(Color.parseColor("#E8C86A"));
            }
            if (a.audioPath != null && a.audioPath.length() > 0) {
                status.setText(status.getText() + " • مع تسجيل صوتي");
            }
            if (a.error != null && a.error.length() > 0) {
                status.setText(status.getText() + "، " + a.error);
                status.setTextColor(Color.parseColor("#E8C86A"));
            }

            final String thumbPath = a.photoPath;
            thumb.setImageBitmap(null);
            thumb.setTag(thumbPath);
            if (thumbPath != null && thumbPath.length() > 0) {
                THUMBS.execute(new Runnable() {
                    public void run() {
                        final Bitmap bmp = decode(thumbPath, 200);
                        if (bmp == null) return;
                        thumb.post(new Runnable() {
                            public void run() {
                                if (thumbPath.equals(thumb.getTag())) thumb.setImageBitmap(bmp);
                            }
                        });
                    }
                });
            }

            row.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    Intent i = new Intent(MainActivity.this, DetailActivity.class);
                    i.putExtra("id", a.id);
                    startActivity(i);
                }
            });
            listContainer.addView(row);
        }
    }

    public static String typeLabel(String type) {
        if ("sim".equals(type)) return "تغيير شريحة";
        if ("motion".equals(type)) return "حركة";
        if ("charger".equals(type)) return "فصل شاحن";
        if ("locate".equals(type)) return "موقع مطلوب";
        if ("repeat".equals(type)) return "محاولة فتح متكررة";
        if ("shutdown".equals(type)) return "إطفاء التليفون";
        if ("battery".equals(type)) return "بطارية منخفضة";
        return "محاولة فتح";
    }

    public static Bitmap decode(String path, int maxSize) {
        try {
            if (path == null || path.length() == 0) return null;
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, o);
            int scale = 1;
            while (o.outWidth / (scale * 2) >= maxSize) scale *= 2;
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = scale;
            return BitmapFactory.decodeFile(path, o2);
        } catch (Throwable t) {
            return null;
        }
    }

    /** إشعار تأكيد إن الحماية اتوقفت — عشان محدش يوقفها ويخبّي. */
    private void notifyProtectionOff() {
        try {
            android.app.NotificationManager nm =
                    (android.app.NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            GuardService.ensureChannel(this);
            android.app.Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new android.app.Notification.Builder(this, GuardService.CHANNEL_ID)
                    : new android.app.Notification.Builder(this);
            b.setContentTitle("الحماية اتوقفت")
                    .setContentText("اضغط لتشغيلها تاني")
                    .setSmallIcon(R.drawable.ic_notif)
                    .setAutoCancel(true);
            nm.notify(6000, b.build());
        } catch (Throwable t) { }
    }

    private void onToggle() {
        if (prefs.email() == null || prefs.email().length() == 0) {
            startActivity(new Intent(this, SetupActivity.class));
            return;
        }
        if (prefs.enabled()) {
            new android.app.AlertDialog.Builder(this)
                    .setTitle("إيقاف الحماية؟")
                    .setMessage("مش هيحصل أي تصوير أو تنبيه لحد ما تشغّلها تاني. لو محتاج توقفها شوية بس، استخدم «إيقاف مؤقت» من الإعدادات.")
                    .setPositiveButton("إيقاف", new android.content.DialogInterface.OnClickListener() {
                        public void onClick(android.content.DialogInterface d, int w) {
                            prefs.setEnabled(false);
                            stopService(new Intent(MainActivity.this, GuardService.class));
                            Watchdog.cancel(MainActivity.this);
                            notifyProtectionOff();
                            refresh();
                        }
                    })
                    .setNegativeButton("رجوع", null)
                    .show();
            return;
        }
        if (!adminActive()) { askAdmin(); return; }
        if (!cameraOk() || !locOk()) { requestPerms(); return; }
        prefs.setEnabled(true);
        prefs.setEnabledAt(System.currentTimeMillis());
        prefs.setNotifWindow(0L, 0);
        Intent svc = new Intent(this, GuardService.class);
        svc.setAction(GuardService.ACTION_START);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(svc);
        else startService(svc);
        Watchdog.schedule(this);
        prefs.setEnabledAt(System.currentTimeMillis());
        if (!batteryOk()) askBattery();
        refresh();
        Toast.makeText(this, "الحماية مُفعّلة", Toast.LENGTH_SHORT).show();
    }

    private void runTest() {
        if (!ready()) {
            if (!adminActive()) askAdmin();
            else requestPerms();
            return;
        }
        prefs.setEnabled(true);
        Intent svc = new Intent(this, GuardService.class);
        svc.setAction(GuardService.ACTION_CAPTURE);
        svc.putExtra(GuardService.EXTRA_TEST, true);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(svc);
        else startService(svc);
        Toast.makeText(this, "جارٍ التصوير والإرسال... انتظر قليلاً", Toast.LENGTH_LONG).show();
    }

    private void locateMe() {
        if (prefs.email() == null || prefs.email().length() == 0) {
            startActivity(new Intent(this, SetupActivity.class));
            return;
        }
        if (!locOk()) { requestPerms(); return; }
        Intent svc = new Intent(this, GuardService.class);
        svc.setAction(GuardService.ACTION_LOCATE);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(svc);
        else startService(svc);
        Toast.makeText(this, "جارٍ تحديد موقعك وإرساله... انتظر قليلاً", Toast.LENGTH_LONG).show();
    }

    private void exportLog() {
        try {
            List<Attempt> list = AttemptStore.load(this);
            JSONArray arr = new JSONArray();
            for (int i = 0; i < list.size(); i++) arr.put(list.get(i).toJson());
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_SUBJECT, "كاشف اللصوص، تصدير السجل");
            send.putExtra(Intent.EXTRA_TEXT, arr.toString(2));
            startActivity(Intent.createChooser(send, "تصدير السجل"));
        } catch (Throwable t) {
            Toast.makeText(this, "فشل التصدير", Toast.LENGTH_SHORT).show();
        }
    }

    /** لو التوكن متحقق وإحنا مش عارفين إيميله: نسأل السيرفر ونظبّط الإيميل عليه. */
    private void syncBoundEmail() {
        try {
            if (!prefs.tokenVerified()) return;
            String te = prefs.tokenEmail();
            if (te != null && te.length() > 0) return;
            new Thread(new Runnable() {
                public void run() {
                    try { Uploader.whoami(MainActivity.this); } catch (Throwable t) { }
                    runOnUiThread(new Runnable() {
                        public void run() { refresh(); }
                    });
                }
            }, "guardcam-whoami").start();
        } catch (Throwable t) { }
    }

    /** أول فتح للتطبيق: يطلب كل الصلاحيات المطلوبة مرة واحدة بترتيب واضح. */
    private void maybeAskPermissions() {
        try {
            if (prefs.permAsked()) return;
            if (corePermsOk()) return;
            prefs.setPermAsked(true);
            final View root = findViewById(android.R.id.content);
            if (root == null) return;
            root.post(new Runnable() {
                public void run() { requestPerms(); }
            });
        } catch (Throwable t) { }
    }

    private boolean corePermsOk() {
        return cameraOk() && micOk() && locOk() && phoneOk() && notifOk()
                && has(Manifest.permission.SEND_SMS);
    }

    /** حركة دخول ناعمة — بتتوقف في بيئة الاختبار عشان الصور تطلع ثابتة. */
    private void animateIn(View v, int delayMs) {
        if (v == null) return;
        if ("robolectric".equals(Build.FINGERPRINT)) return;
        v.setAlpha(0f);
        v.setTranslationY(20f);
        v.animate().alpha(1f).translationY(0f).setStartDelay(delayMs).setDuration(340L).start();
    }

    /** لو الإذن مرفوض نهائيًا، النظام مش هيعرض نافذة تاني — بنفتح إعدادات التطبيق على طول. */
    private void openAppSettings() {
        try {
            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            i.setData(Uri.parse("package:" + getPackageName()));
            startActivity(i);
        } catch (Throwable t) {
            try { startActivity(new Intent(Settings.ACTION_SETTINGS)); } catch (Throwable t2) { }
        }
    }

    private boolean permanentlyDenied(String perm) {
        try {
            return checkSelfPermission(perm) != PackageManager.PERMISSION_GRANTED
                    && !shouldShowRequestPermissionRationale(perm);
        } catch (Throwable t) {
            return false;
        }
    }

    private void requestPerms() {
        List<String> perms = new ArrayList<String>();
        perms.add(Manifest.permission.CAMERA);
        perms.add(Manifest.permission.RECORD_AUDIO);
        perms.add(Manifest.permission.ACCESS_FINE_LOCATION);
        perms.add(Manifest.permission.ACCESS_COARSE_LOCATION);
        perms.add(Manifest.permission.READ_PHONE_STATE);
        perms.add(Manifest.permission.SEND_SMS);
        if (Build.VERSION.SDK_INT >= 33) perms.add("android.permission.POST_NOTIFICATIONS");
        // لو كله مرفوض نهائيًا، نافذة النظام مش هتظهر — نوديه لإعدادات التطبيق
        boolean anyAskable = false;
        for (int i = 0; i < perms.size(); i++) {
            String pm = perms.get(i);
            if (checkSelfPermission(pm) == PackageManager.PERMISSION_GRANTED) continue;
            if (!permanentlyDenied(pm)) { anyAskable = true; break; }
        }
        if (!anyAskable) {
            new AlertDialog.Builder(this)
                    .setTitle("الصلاحيات مرفوضة نهائيًا")
                    .setMessage("أندرويد مش هيعرض نافذة الطلب تاني. افتح إعدادات التطبيق ← الصلاحيات ← اسمح بكل الصلاحيات.")
                    .setPositiveButton("فتح إعدادات التطبيق", new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, int w) { openAppSettings(); }
                    })
                    .setNegativeButton("إغلاق", null)
                    .show();
            return;
        }
        requestPermissions(perms.toArray(new String[perms.size()]), REQ_PERMS);
    }

    private void askAdmin() {
        AdminPrompt.show(this);
    }

    private void askBattery() {
        try {
            Intent i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
            i.setData(Uri.parse("package:" + getPackageName()));
            startActivity(i);
        } catch (Throwable t) { }
    }

    private void openAccessibilitySettings() {
        try {
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        } catch (Throwable t) { }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_ONE) {
            boolean granted = grantResults != null && grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            if (granted && pendingSetter != null) {
                pendingSetter.set(true);
                Toast.makeText(this, "تم تفعيل الميزة", Toast.LENGTH_SHORT).show();
            } else if (!granted) {
                Toast.makeText(this, "لن تعمل الميزة دون منح الإذن", Toast.LENGTH_LONG).show();
            }
            pendingSetter = null;
        }
        if (requestCode == REQ_PERMS) {
            boolean stuck = false;
            List<String> all = new ArrayList<String>();
            all.add(Manifest.permission.CAMERA);
            all.add(Manifest.permission.RECORD_AUDIO);
            all.add(Manifest.permission.ACCESS_FINE_LOCATION);
            all.add(Manifest.permission.READ_PHONE_STATE);
            all.add(Manifest.permission.SEND_SMS);
            for (int i = 0; i < all.size(); i++) {
                if (permanentlyDenied(all.get(i))) { stuck = true; break; }
            }
            if (stuck) {
                Toast.makeText(this, "فيه صلاحيات مرفوضة نهائيًا، افتح إعدادات التطبيق واسمح بها", Toast.LENGTH_LONG).show();
            }
        }
        refresh();
    }
}
