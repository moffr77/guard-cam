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
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    public static final String REFRESH_ACTION = "com.moffr77.guardcam.REFRESH";
    private static final int REQ_PERMS = 11;

    private Prefs prefs;
    private TextView txtStatus, txtStatusSub, txtEmpty;
    private Button btnToggle;
    private LinearLayout permContainer, listContainer;
    private BroadcastReceiver receiver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        prefs = new Prefs(this);

        txtStatus = (TextView) findViewById(R.id.txtStatus);
        txtStatusSub = (TextView) findViewById(R.id.txtStatusSub);
        txtEmpty = (TextView) findViewById(R.id.txtEmpty);
        btnToggle = (Button) findViewById(R.id.btnToggle);
        permContainer = (LinearLayout) findViewById(R.id.permContainer);
        listContainer = (LinearLayout) findViewById(R.id.listContainer);

        btnToggle.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { onToggle(); }
        });
        findViewById(R.id.btnSettings).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { startActivity(new Intent(MainActivity.this, SettingsActivity.class)); }
        });
        findViewById(R.id.btnTest).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { runTest(); }
        });
        findViewById(R.id.btnClear).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                AttemptStore.clear(MainActivity.this);
                refresh();
                Toast.makeText(MainActivity.this, "تم مسح السجلات", Toast.LENGTH_SHORT).show();
            }
        });

        receiver = new BroadcastReceiver() {
            public void onReceive(Context context, Intent intent) { refresh(); }
        };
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
    private boolean locOk() { return has(Manifest.permission.ACCESS_FINE_LOCATION) || has(Manifest.permission.ACCESS_COARSE_LOCATION); }
    private boolean micOk() { return has(Manifest.permission.RECORD_AUDIO); }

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

    private boolean ready() { return cameraOk() && locOk() && adminActive(); }

    private void refresh() {
        boolean on = prefs.enabled() && ready();
        if (on) {
            txtStatus.setText("الحماية شغالة");
            txtStatus.setTextColor(Color.parseColor("#D4AF37"));
            txtStatusSub.setText("أي محاولة فتح غلط هتتصور وتوصلك على إيميلك");
            btnToggle.setText("إيقاف الحماية");
        } else {
            txtStatus.setText("الحماية متوقفة");
            txtStatus.setTextColor(Color.parseColor("#F5F1E6"));
            if (!adminActive()) txtStatusSub.setText("محتاج تفعّل صلاحية مدير الجهاز الأول");
            else if (!cameraOk() || !locOk()) txtStatusSub.setText("ناقص إذن كاميرا أو موقع");
            else txtStatusSub.setText("دوس تشغيل الحماية عشان يشتغل في الخلفية");
            btnToggle.setText("تشغيل الحماية");
        }
        buildPermRows();
        buildTimeline();
    }

    private void buildPermRows() {
        permContainer.removeAllViews();
        LayoutInflater inf = LayoutInflater.from(this);
        addPerm(inf, "إذن الكاميرا", "بيصوّر من الكاميرا الأمامية من غير معاينة", cameraOk(), new View.OnClickListener() {
            public void onClick(View v) { requestPerms(); }
        });
        addPerm(inf, "إذن الموقع", "بيسجل مكان المحاولة مع الصورة", locOk(), new View.OnClickListener() {
            public void onClick(View v) { requestPerms(); }
        });
        addPerm(inf, "إذن الميكروفون", "بيسجل صوت من أول محاولة غلط لحد ما الباسورد الصح يتكتب", micOk(), new View.OnClickListener() {
            public void onClick(View v) { requestPerms(); }
        });
        addPerm(inf, "الإشعارات", "تنبيه فوري بكل محاولة", notifOk(), new View.OnClickListener() {
            public void onClick(View v) { requestPerms(); }
        });
        addPerm(inf, "مدير الجهاز", "عشان يعرف إن الباسورد اتغلط", adminActive(), new View.OnClickListener() {
            public void onClick(View v) { askAdmin(); }
        });
        addPerm(inf, "استثناء البطارية", "عشان النظام ميقفلوش في الخلفية", batteryOk(), new View.OnClickListener() {
            public void onClick(View v) { askBattery(); }
        });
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

    private void buildTimeline() {
        listContainer.removeAllViews();
        List<Attempt> list = AttemptStore.load(this);
        if (list.isEmpty()) {
            txtEmpty.setVisibility(View.VISIBLE);
            return;
        }
        txtEmpty.setVisibility(View.GONE);
        LayoutInflater inf = LayoutInflater.from(this);
        SimpleDateFormat fmt = new SimpleDateFormat("dd/MM  HH:mm", Locale.US);
        int shown = 0;
        for (int i = 0; i < list.size() && shown < 30; i++, shown++) {
            final Attempt a = list.get(i);
            View row = inf.inflate(R.layout.item_attempt, listContainer, false);
            TextView time = (TextView) row.findViewById(R.id.itemTime);
            TextView place = (TextView) row.findViewById(R.id.itemPlace);
            TextView status = (TextView) row.findViewById(R.id.itemStatus);
            ImageView thumb = (ImageView) row.findViewById(R.id.imgThumb);

            time.setText(fmt.format(new Date(a.ts)));
            if (a.address != null && a.address.length() > 0) place.setText(a.address);
            else if (a.hasLoc) place.setText(String.format(Locale.US, "%.5f, %.5f", a.lat, a.lon));
            else place.setText("مكان غير معروف");

            if ("sent".equals(a.status)) {
                status.setText("اتبعتها على الإيميل");
                status.setTextColor(Color.parseColor("#3FB950"));
            } else if ("failed".equals(a.status)) {
                status.setText("الإرسال فشل: " + (a.error == null ? "" : a.error));
                status.setTextColor(Color.parseColor("#E05353"));
            } else {
                status.setText("جاري الإرسال...");
                status.setTextColor(Color.parseColor("#D4AF37"));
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
        if (!prefs.enabled()) {
            prefs.setEnabled(true);
        }
        Intent svc = new Intent(this, GuardService.class);
        svc.setAction(GuardService.ACTION_CAPTURE);
        svc.putExtra(GuardService.EXTRA_TEST, true);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(svc);
        else startService(svc);
        Toast.makeText(this, "بيصور ويبعت... استنى شوية", Toast.LENGTH_LONG).show();
    }

    private void requestPerms() {
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(new String[] {
                    Manifest.permission.CAMERA,
                    Manifest.permission.RECORD_AUDIO,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    "android.permission.POST_NOTIFICATIONS" }, REQ_PERMS);
        } else {
            requestPermissions(new String[] {
                    Manifest.permission.CAMERA,
                    Manifest.permission.RECORD_AUDIO,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION }, REQ_PERMS);
        }
    }

    private void askAdmin() {
        try {
            ComponentName cn = new ComponentName(this, AdminReceiver.class);
            Intent i = new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
            i.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, cn);
            i.putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                    "التطبيق محتاج يعرف إن الباسورد اتغلط عشان يصوّر. مش بيشوف الباسورد نفسه.");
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

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        refresh();
    }
}
