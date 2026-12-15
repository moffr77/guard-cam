package com.moffr77.guardcam;

import android.app.Activity;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.NumberPicker;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public class SettingsActivity extends Activity {
    private Prefs prefs;
    private Switch swEnabled, swVideo, swMotion, swCharger, swAppLock;
    private NumberPicker num;
    private TextView txtAppLock;
    private boolean binding = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        prefs = new Prefs(this);

        swEnabled = (Switch) findViewById(R.id.swEnabled);
        swVideo = (Switch) findViewById(R.id.swVideo);
        swMotion = (Switch) findViewById(R.id.swMotion);
        swCharger = (Switch) findViewById(R.id.swCharger);
        swAppLock = (Switch) findViewById(R.id.swAppLock);
        txtAppLock = (TextView) findViewById(R.id.txtAppLock);
        num = (NumberPicker) findViewById(R.id.numThreshold);
        TextView endpoint = (TextView) findViewById(R.id.txtEndpoint);

        num.setMinValue(1);
        num.setMaxValue(10);
        num.setWrapSelectorWheel(false);
        endpoint.setText("سيرفر الإرسال: " + prefs.endpoint());

        binding = true;
        swEnabled.setChecked(prefs.enabled());
        swVideo.setChecked(prefs.video());
        swMotion.setChecked(prefs.motion());
        swCharger.setChecked(prefs.chargerAlert());
        swAppLock.setChecked(prefs.appLock());
        num.setValue(Math.max(1, Math.min(10, prefs.threshold())));
        binding = false;
        updateAppLockText();

        swEnabled.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean checked) {
                if (binding) return;
                prefs.setEnabled(checked);
                Intent svc = new Intent(SettingsActivity.this, GuardService.class);
                if (checked) {
                    svc.setAction(GuardService.ACTION_START);
                    if (Build.VERSION.SDK_INT >= 26) startForegroundService(svc);
                    else startService(svc);
                } else {
                    svc.setAction(GuardService.ACTION_STOP);
                    startService(svc);
                    stopService(new Intent(SettingsActivity.this, GuardService.class));
                }
            }
        });

        swVideo.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean checked) {
                if (!binding) prefs.setVideo(checked);
            }
        });
        swMotion.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean checked) {
                if (!binding) prefs.setMotion(checked);
            }
        });
        swCharger.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean checked) {
                if (!binding) prefs.setChargerAlert(checked);
            }
        });
        swAppLock.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean checked) {
                if (binding) return;
                if (checked && (prefs.lockedApps() == null || prefs.lockedApps().length() == 0)) {
                    startActivity(new Intent(SettingsActivity.this, AppLockPickerActivity.class));
                    return;
                }
                prefs.setAppLock(checked);
            }
        });

        num.setOnValueChangedListener(new NumberPicker.OnValueChangeListener() {
            public void onValueChange(NumberPicker picker, int oldV, int newV) {
                prefs.setThreshold(newV);
            }
        });

        findViewById(R.id.btnPickApps).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this, AppLockPickerActivity.class));
            }
        });

        findViewById(R.id.btnEmail).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this, SetupActivity.class));
            }
        });

        findViewById(R.id.btnBattery).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    Intent i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                    i.setData(Uri.parse("package:" + getPackageName()));
                    startActivity(i);
                } catch (Throwable t) { }
            }
        });

        findViewById(R.id.btnAdmin).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    DevicePolicyManager dpm = (DevicePolicyManager) getSystemService(Context.DEVICE_POLICY_SERVICE);
                    ComponentName cn = new ComponentName(SettingsActivity.this, AdminReceiver.class);
                    if (!dpm.isAdminActive(cn)) {
                        Toast.makeText(SettingsActivity.this, "الصلاحية مش مفعّلة أصلاً", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    Intent i = new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
                    i.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, cn);
                    i.putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "اكتب كلمة السر بعدين عشان تلغي الحماية");
                    startActivity(i);
                } catch (Throwable t) { }
            }
        });

        findViewById(R.id.btnClearAll).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                AttemptStore.clear(SettingsActivity.this);
                Toast.makeText(SettingsActivity.this, "تم مسح كل السجلات والصور", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        binding = true;
        swAppLock.setChecked(prefs.appLock());
        binding = false;
        updateAppLockText();
    }

    private void updateAppLockText() {
        String locked = prefs.lockedApps();
        int n = 0;
        if (locked != null && locked.length() > 0) n = locked.split(",").length;
        txtAppLock.setText(n == 0 ? "مفيش تطبيقات مختارة" : ("مقفول: " + n + " تطبيق"));
    }
}
