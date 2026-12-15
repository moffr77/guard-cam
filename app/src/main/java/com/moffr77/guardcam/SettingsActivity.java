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
    private Switch swEnabled, swVideo;
    private NumberPicker num;
    private boolean binding = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        prefs = new Prefs(this);

        swEnabled = (Switch) findViewById(R.id.swEnabled);
        swVideo = (Switch) findViewById(R.id.swVideo);
        num = (NumberPicker) findViewById(R.id.numThreshold);
        TextView endpoint = (TextView) findViewById(R.id.txtEndpoint);

        num.setMinValue(1);
        num.setMaxValue(10);
        num.setWrapSelectorWheel(false);

        endpoint.setText("سيرفر الإرسال: " + prefs.endpoint());

        binding = true;
        swEnabled.setChecked(prefs.enabled());
        swVideo.setChecked(prefs.video());
        num.setValue(Math.max(1, Math.min(10, prefs.threshold())));
        binding = false;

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
                if (binding) return;
                prefs.setVideo(checked);
            }
        });

        num.setOnValueChangedListener(new NumberPicker.OnValueChangeListener() {
            public void onValueChange(NumberPicker picker, int oldV, int newV) {
                prefs.setThreshold(newV);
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
                    if (dpm.isAdminActive(cn)) {
                        dpm.removeActiveAdmin(cn);
                        prefs.setEnabled(false);
                        stopService(new Intent(SettingsActivity.this, GuardService.class));
                        Toast.makeText(SettingsActivity.this, "تم إلغاء صلاحية مدير الجهاز", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(SettingsActivity.this, "الصلاحية مش مفعّلة أصلاً", Toast.LENGTH_SHORT).show();
                    }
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
}
