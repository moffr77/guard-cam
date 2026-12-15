package com.moffr77.guardcam;

import android.Manifest;
import android.app.Activity;
import android.app.admin.DevicePolicyManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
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
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    public static final String REFRESH_ACTION = "com.moffr77.guardcam.REFRESH";
    private static final int REQ_PERMS = 11;

    private Prefs prefs;
    private TextView txtStatus, txtStatusSub, txtEmpty, txtEmail, txtLastLoc, bannerSetup;
    private Button btnToggle;
    private LinearLayout permContainer, listContainer, filterContainer, featureGrid;
    private BroadcastReceiver receiver;
    private String filter = "all";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        prefs = new Prefs(this);
        Store.mirror(this);

        // لو الأيقونة مخفية: لازم كلمة السر الأول (إلا لو دخل من الكود السري حالًا)
        if (prefs.iconHidden() && System.currentTimeMillis() - prefs.unlockAt() > 300000L) {
            Intent gate = new Intent(this, LockActivity.class);
            gate.putExtra("pkg", getPackageName());
            gate.putExtra("gate", true);
            startActivity(gate);
            finish();
            return;
        }

        txtStatus = (TextView) findViewById(R.id.txtStatus);
        txtStatusSub = (TextView) findViewById(R.id.txtStatusSub);
        txtEmpty = (TextView) findViewById(R.id.txtEmpty);
        txtEmail = (TextView) findViewById(R.id.txtEmail);
        txtLastLoc = (TextView) findViewById(R.id.txtLastLoc);
        bannerSetup = (TextView) findViewById(R.id.bannerSetup);
        btnToggle = (Button) findViewById(R.id.btnToggle);
        permContainer = (LinearLayout) findViewById(R.id.permContainer);
        listContainer = (LinearLayout) findViewById(R.id.listContainer);
        filterContainer = (LinearLayout) findViewById(R.id.filterContainer);
        featureGrid = (LinearLayout) findViewById(R.id.featureGrid);

        btnToggle.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { onToggle(); }
        });
        findViewById(R.id.btnDiag).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, DiagnosticActivity.class));
            }
        });

        findViewById(R.id.btnSettings).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { startActivity(new Intent(MainActivity.this, SettingsActivity.class)); }
        });
        findViewById(R.id.btnTest).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { runTest(); }
        });
        findViewById(R.id.btnLocate).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { locateMe(); }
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
        String mail = prefs.email();
        txtEmail.setText(mail == null || mail.length() == 0 ? "مفيش إيميل مسجل — اضغط للإعداد" : mail);
        bannerSetup.setVisibility(mail == null || mail.length() == 0 ? View.VISIBLE : View.GONE);

        boolean on = prefs.enabled() && ready();
        if (on) {
            txtStatus.setText("الحماية شغالة");
            txtStatus.setTextColor(Color.parseColor("#E01B1B"));
            txtStatusSub.setText("التنبيهات بتوصلك على " + mail);
            btnToggle.setText("إيقاف الحماية");
        } else {
            txtStatus.setText("الحماية مقفولة");
            txtStatus.setTextColor(Color.parseColor("#F5F1E6"));
            if (mail == null || mail.length() == 0) txtStatusSub.setText("كمّل الإعداد الأول: إيميلك وكلمة السر");
            else if (!adminActive()) txtStatusSub.setText("محتاج تفعّل صلاحية مدير الجهاز الأول");
            else if (!cameraOk() || !locOk()) txtStatusSub.setText("ناقص إذن كاميرا أو موقع");
            else txtStatusSub.setText("دوس تشغيل الحماية عشان يشتغل في الخلفية");
            btnToggle.setText("تشغيل الحماية");
        }

        long ts = prefs.lastLocTs();
        if (ts > 0) {
            SimpleDateFormat f = new SimpleDateFormat("dd/MM HH:mm", Locale.US);
            String addr = prefs.lastAddr();
            String where = addr != null && addr.length() > 0 ? addr
                    : String.format(Locale.US, "%.5f, %.5f", prefs.lastLat(), prefs.lastLon());
            txtLastLoc.setText(f.format(new Date(ts)) + " — " + where);
        } else {
            txtLastLoc.setText("لسه مفيش موقع مسجل. شغّل الحماية وسيبه يسجل.");
        }

        buildFeatures();
        buildPermRows();
        buildFilters();
        buildTimeline();
    }

    private void buildFeatures() {
        featureGrid.removeAllViews();
        LayoutInflater inf = LayoutInflater.from(this);
        List<String[]> rows = new ArrayList<String[]>();
        rows.add(new String[] { "▶", "فيديو المحاولة", prefs.video() ? ("مفعّل • " + videoLabel(prefs.videoSeconds())) : "متوقف", prefs.video() ? "1" : "0" });
        rows.add(new String[] { "♪", "تسجيل الصوت", micOk() ? "مفعّل" : "محتاج إذن الميكروفون", micOk() ? "1" : "0" });
        rows.add(new String[] { "📷", "تصوير المحاولة", cameraOk() ? "مفعّل" : "محتاج إذن الكاميرا", cameraOk() ? "1" : "0" });
        rows.add(new String[] { "⌖", "تسجيل الموقع", locOk() ? "مفعّل" : "محتاج إذن الموقع", locOk() ? "1" : "0" });
        rows.add(new String[] { "▣", "تغيير الشريحة", phoneOk() ? "مفعّل" : "محتاج إذن حالة الشريحة", phoneOk() ? "1" : "0" });
        rows.add(new String[] { "⇄", "كشف الحركة", prefs.motion() ? "مفعّل" : "متوقف", prefs.motion() ? "1" : "0" });
        rows.add(new String[] { "⚡", "فصل الشاحن", prefs.chargerAlert() ? "مفعّل" : "متوقف", prefs.chargerAlert() ? "1" : "0" });

        LinearLayout row = null;
        for (int i = 0; i < rows.size(); i++) {
            if (i % 2 == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setLayoutParams(new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
                featureGrid.addView(row);
            }
            String[] f = rows.get(i);
            View cell = inf.inflate(R.layout.row_feature, row, false);
            ((TextView) cell.findViewById(R.id.featIcon)).setText(f[0]);
            ((TextView) cell.findViewById(R.id.featName)).setText(f[1]);
            TextView state = (TextView) cell.findViewById(R.id.featState);
            state.setText(("1".equals(f[3]) ? "✓ " : "✕ ") + f[2]);
            state.setTextColor(Color.parseColor("1".equals(f[3]) ? "#35C759" : "#E05353"));
            row.addView(cell);
        }
        if (row != null && row.getChildCount() < 2) {
            View filler = new View(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, 1, 1f);
            lp.setMargins(4, 4, 4, 4);
            filler.setLayoutParams(lp);
            row.addView(filler);
        }
    }

    private String videoLabel(int seconds) {
        if (seconds >= 300) return "٥ دقايق";
        if (seconds >= 180) return "٣ دقايق";
        if (seconds >= 60) return "دقيقة";
        return "٣٠ ثانية";
    }

    private void buildPermRows() {
        permContainer.removeAllViews();
        LayoutInflater inf = LayoutInflater.from(this);
        addPerm(inf, "إذن الكاميرا", "بيصوّر من الكاميرا الأمامية من غير معاينة", cameraOk(), new View.OnClickListener() {
            public void onClick(View v) { requestPerms(); }
        });
        addPerm(inf, "إذن الميكروفون", "تسجيل صوت من أول محاولة غلط لحد الفتح الصح", micOk(), new View.OnClickListener() {
            public void onClick(View v) { requestPerms(); }
        });
        addPerm(inf, "إذن الموقع", "مكان كل حدث + آخر موقع معروف", locOk(), new View.OnClickListener() {
            public void onClick(View v) { requestPerms(); }
        });
        addPerm(inf, "حالة الشريحة", "تنبيه لو الشريحة اتغيرت أو اتشالت", phoneOk(), new View.OnClickListener() {
            public void onClick(View v) { requestPerms(); }
        });
        addPerm(inf, "الإشعارات", "تنبيه فوري بكل حدث", notifOk(), new View.OnClickListener() {
            public void onClick(View v) { requestPerms(); }
        });
        addPerm(inf, "مدير الجهاز", "يمنع إلغاء التثبيت من غير كلمة السر", adminActive(), new View.OnClickListener() {
            public void onClick(View v) { askAdmin(); }
        });
        addPerm(inf, "استثناء البطارية", "عشان النظام ميقفلوش في الخلفية", batteryOk(), new View.OnClickListener() {
            public void onClick(View v) { askBattery(); }
        });
        if (prefs.appLock()) {
            addPerm(inf, "خدمة قفل التطبيقات", "عشان يعرف التطبيق اللي بيفتح", accessibilityOk(), new View.OnClickListener() {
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
            icon.setText("✓");
            icon.setTextColor(Color.parseColor("#3FB950"));
            b.setVisibility(View.GONE);
        } else {
            icon.setText("✕");
            icon.setTextColor(Color.parseColor("#E05353"));
            b.setVisibility(View.VISIBLE);
            b.setOnClickListener(click);
        }
        permContainer.addView(row);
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
                    buildFilters();
                    buildTimeline();
                }
            });
            filterContainer.addView(chip);
        }
    }

    private boolean matches(Attempt a) {
        if ("all".equals(filter)) return true;
        if ("photo".equals(filter)) return a.photoPath != null && a.photoPath.length() > 0;
        if ("audio".equals(filter)) return a.audioPath != null && a.audioPath.length() > 0;
        return "sim".equals(a.type) || "motion".equals(a.type) || "charger".equals(a.type) || "locate".equals(a.type);
    }

    private void buildTimeline() {
        listContainer.removeAllViews();
        List<Attempt> list = AttemptStore.load(this);
        List<Attempt> shown = new ArrayList<Attempt>();
        for (int i = 0; i < list.size() && shown.size() < 40; i++) {
            if (matches(list.get(i))) shown.add(list.get(i));
        }
        if (shown.isEmpty()) {
            txtEmpty.setVisibility(View.VISIBLE);
            return;
        }
        txtEmpty.setVisibility(View.GONE);
        LayoutInflater inf = LayoutInflater.from(this);
        SimpleDateFormat fmt = new SimpleDateFormat("dd/MM  HH:mm", Locale.US);
        for (int i = 0; i < shown.size(); i++) {
            final Attempt a = shown.get(i);
            View row = inf.inflate(R.layout.item_attempt, listContainer, false);
            TextView time = (TextView) row.findViewById(R.id.itemTime);
            TextView place = (TextView) row.findViewById(R.id.itemPlace);
            TextView status = (TextView) row.findViewById(R.id.itemStatus);
            ImageView thumb = (ImageView) row.findViewById(R.id.imgThumb);

            time.setText(typeLabel(a.type) + " • " + fmt.format(new Date(a.ts)));
            if (a.address != null && a.address.length() > 0) place.setText(a.address);
            else if (a.hasLoc) place.setText(String.format(Locale.US, "%.5f, %.5f", a.lat, a.lon));
            else place.setText(a.note != null && a.note.length() > 0 ? a.note : "مكان غير معروف");

            if ("sent".equals(a.status)) {
                status.setText("اتبعتها على الإيميل");
                status.setTextColor(Color.parseColor("#3FB950"));
            } else if ("sms".equals(a.status)) {
                status.setText("اتبعتت SMS (مفيش إنترنت)");
                status.setTextColor(Color.parseColor("#D29922"));
            } else if ("failed".equals(a.status)) {
                status.setText("الإرسال فشل: " + (a.error == null ? "" : a.error));
                status.setTextColor(Color.parseColor("#E05353"));
            } else {
                status.setText("جاري الإرسال...");
                status.setTextColor(Color.parseColor("#E01B1B"));
            }
            if (a.audioPath != null && a.audioPath.length() > 0) {
                status.setText(status.getText() + " • مع تسجيل صوتي");
            }

            Bitmap bmp = decode(a.photoPath, 200);
            if (bmp != null) thumb.setImageBitmap(bmp);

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

    private void onToggle() {
        if (prefs.email() == null || prefs.email().length() == 0) {
            startActivity(new Intent(this, SetupActivity.class));
            return;
        }
        if (prefs.enabled()) {
            prefs.setEnabled(false);
            stopService(new Intent(this, GuardService.class));
            refresh();
            return;
        }
        if (!adminActive()) { askAdmin(); return; }
        if (!cameraOk() || !locOk()) { requestPerms(); return; }
        prefs.setEnabled(true);
        Intent svc = new Intent(this, GuardService.class);
        svc.setAction(GuardService.ACTION_START);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(svc);
        else startService(svc);
        if (!batteryOk()) askBattery();
        refresh();
        Toast.makeText(this, "الحماية شغالة", Toast.LENGTH_SHORT).show();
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
        Toast.makeText(this, "بيصور ويبعت... استنى شوية", Toast.LENGTH_LONG).show();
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
        Toast.makeText(this, "بيدوّر على موقعك ويبعته... استنى شوية", Toast.LENGTH_LONG).show();
    }

    private void exportLog() {
        try {
            List<Attempt> list = AttemptStore.load(this);
            JSONArray arr = new JSONArray();
            for (int i = 0; i < list.size(); i++) arr.put(list.get(i).toJson());
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_SUBJECT, "كاشف اللصوص — تصدير السجل");
            send.putExtra(Intent.EXTRA_TEXT, arr.toString(2));
            startActivity(Intent.createChooser(send, "تصدير السجل"));
        } catch (Throwable t) {
            Toast.makeText(this, "التصدير فشل", Toast.LENGTH_SHORT).show();
        }
    }

    private void requestPerms() {
        List<String> perms = new ArrayList<String>();
        perms.add(Manifest.permission.CAMERA);
        perms.add(Manifest.permission.RECORD_AUDIO);
        perms.add(Manifest.permission.ACCESS_FINE_LOCATION);
        perms.add(Manifest.permission.ACCESS_COARSE_LOCATION);
        perms.add(Manifest.permission.READ_PHONE_STATE);
        if (Build.VERSION.SDK_INT >= 26) perms.add(Manifest.permission.READ_PHONE_NUMBERS);
        if (Build.VERSION.SDK_INT >= 33) perms.add("android.permission.POST_NOTIFICATIONS");
        requestPermissions(perms.toArray(new String[perms.size()]), REQ_PERMS);
    }

    private void askAdmin() {
        try {
            ComponentName cn = new ComponentName(this, AdminReceiver.class);
            Intent i = new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
            i.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, cn);
            i.putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                    "كاشف اللصوص محتاج مدير الجهاز عشان يعرف المحاولات الغلط ويمنع إلغاء التثبيت من غير كلمة السر.");
            startActivity(i);
        } catch (Throwable t) { }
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
        refresh();
    }
}
