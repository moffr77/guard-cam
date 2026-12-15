package com.moffr77.guardcam;

import android.Manifest;
import android.app.Activity;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.CompoundButton;
import android.widget.NumberPicker;
import android.widget.Switch;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class SettingsActivity extends Activity {
    private Prefs prefs;
    private Switch swEnabled, swVideo, swMotion, swCharger, swAppLock, swAutoStart;
    private Switch swShutdown, swRepeat, swSms, swHideIcon;
    private TextView txtSecretCode;
    private EditText edSmsNumber;
    private TextView txtBootInfo;
    private NumberPicker num;
    private TextView txtAppLock, txtVideoHint;
    private LinearLayout videoDurations;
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
        swAutoStart = (Switch) findViewById(R.id.swAutoStart);
        swShutdown = (Switch) findViewById(R.id.swShutdown);
        swRepeat = (Switch) findViewById(R.id.swRepeat);
        swSms = (Switch) findViewById(R.id.swSms);
        swHideIcon = (Switch) findViewById(R.id.swHideIcon);
        txtSecretCode = (TextView) findViewById(R.id.txtSecretCode);
        edSmsNumber = (EditText) findViewById(R.id.edSmsNumber);
        txtBootInfo = (TextView) findViewById(R.id.txtBootInfo);
        txtAppLock = (TextView) findViewById(R.id.txtAppLock);
        txtVideoHint = (TextView) findViewById(R.id.txtVideoHint);
        videoDurations = (LinearLayout) findViewById(R.id.videoDurations);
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
        swAutoStart.setChecked(prefs.autoStart());
        swShutdown.setChecked(prefs.shutdownAlert());
        swRepeat.setChecked(prefs.repeatAlert());
        swSms.setChecked(prefs.smsFallback());
        swHideIcon.setChecked(prefs.iconHidden());
        edSmsNumber.setText(prefs.smsNumber());
        num.setValue(Math.max(1, Math.min(10, prefs.threshold())));
        binding = false;
        updateAppLockText();
        updateBootInfo();
        buildDurations();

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
                buildDurations();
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
        swHideIcon.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean checked) {
                if (binding) return;
                if (!checked) {
                    setLauncherVisible(true);
                    return;
                }
                boolean hasPass = prefs.pass() != null && prefs.pass().indexOf(':') > 0;
                if (!hasPass) {
                    Toast.makeText(SettingsActivity.this, "لازم تحدد كلمة سر الأول (من الإعداد الأولي)", Toast.LENGTH_LONG).show();
                    binding = true;
                    swHideIcon.setChecked(false);
                    binding = false;
                    return;
                }
                new android.app.AlertDialog.Builder(SettingsActivity.this)
                        .setTitle("إخفاء الأيقونة؟")
                        .setMessage("الأيقونة هتختفي من الشاشة. للدخول:\n\n١) اتصل بالكود ده من لوحة الاتصال:\n*#*#4827369#*#*\n\n٢) أو اضغط على إشعار «كاشف اللصوص شغال»\n\nوبعدها هتطلب منك كلمة السر.")
                        .setPositiveButton("اخفيها", new android.content.DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface d, int w) {
                                setLauncherVisible(false);
                            }
                        })
                        .setNegativeButton("إلغاء", new android.content.DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface d, int w) {
                                binding = true;
                                swHideIcon.setChecked(false);
                                binding = false;
                            }
                        })
                        .show();
            }
        });

        swShutdown.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean checked) {
                if (!binding) prefs.setShutdownAlert(checked);
            }
        });
        swRepeat.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean checked) {
                if (!binding) prefs.setRepeatAlert(checked);
            }
        });
        swSms.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean checked) {
                if (binding) return;
                if (!checked) {
                    prefs.setSmsFallback(false);
                    return;
                }
                String num = edSmsNumber.getText().toString().trim();
                if (num.length() < 7) {
                    Toast.makeText(SettingsActivity.this, "اكتب رقم الأمان الأول واحفظه", Toast.LENGTH_LONG).show();
                    prefs.setSmsFallback(false);
                    binding = true;
                    swSms.setChecked(false);
                    binding = false;
                    return;
                }
                prefs.setSmsNumber(num);
                if (checkSelfPermission(Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(new String[] { Manifest.permission.SEND_SMS }, 21);
                } else {
                    prefs.setSmsFallback(true);
                }
            }
        });

        findViewById(R.id.btnSaveSms).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String num = edSmsNumber.getText().toString().trim();
                String digits = num.replace("+", "").replace(" ", "").replace("-", "");
                if (digits.length() < 7 || digits.length() > 15 || !digits.matches("[0-9]+")) {
                    Toast.makeText(SettingsActivity.this, "رقم غير صحيح — اكتبه أرقام بس", Toast.LENGTH_LONG).show();
                    return;
                }
                prefs.setSmsNumber(num);
                Toast.makeText(SettingsActivity.this, "اتحفظ رقم الأمان", Toast.LENGTH_SHORT).show();
            }
        });

        swAutoStart.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean checked) {
                if (binding) return;
                prefs.setAutoStart(checked);
                Toast.makeText(SettingsActivity.this,
                        checked ? "هيرجع يشتغل لوحده بعد إعادة التشغيل"
                                : "مش هيرجع يشتغل لوحده بعد إعادة التشغيل",
                        Toast.LENGTH_SHORT).show();
                updateBootInfo();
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
                        Intent i = new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
                        i.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, cn);
                        i.putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "كاشف اللصوص محتاج مدير الجهاز عشان يعرف المحاولات الغلط ويمنع إلغاء التثبيت من غير كلمة السر.");
                        startActivity(i);
                        return;
                    }
                    Intent i = new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
                    i.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, cn);
                    i.putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "متأكد إنك عايز تلغي الحماية؟");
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
        swAutoStart.setChecked(prefs.autoStart());
        binding = false;
        updateAppLockText();
        updateBootInfo();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != 21) return;
        boolean ok = grantResults != null && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED;
        prefs.setSmsFallback(ok);
        binding = true;
        swSms.setChecked(ok);
        binding = false;
        Toast.makeText(this, ok ? "SMS اتفعّل" : "من غير صلاحية SMS مينفعش نبعت رسالة", Toast.LENGTH_LONG).show();
    }

    private void buildDurations() {
        videoDurations.removeAllViews();
        int current = prefs.videoSeconds();
        int[] values = new int[] { 30, 60, 180, 300 };
        String[] labels = new String[] { "٣٠ ثانية", "دقيقة", "٣ دقايق", "٥ دقايق" };
        boolean enabled = prefs.video();
        for (int i = 0; i < values.length; i++) {
            final int seconds = values[i];
            TextView chip = new TextView(this);
            chip.setText(labels[i]);
            chip.setTextSize(12);
            chip.setGravity(android.view.Gravity.CENTER);
            chip.setPadding(4, 12, 4, 12);
            chip.setSingleLine(true);
            boolean active = current == seconds && enabled;
            chip.setBackgroundResource(active ? R.drawable.chip_on : R.drawable.chip_off);
            chip.setTextColor(active ? android.graphics.Color.parseColor("#1A0303") : android.graphics.Color.parseColor("#B0A4A4"));
            chip.setAlpha(enabled ? 1f : 0.45f);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMarginEnd(6);
            chip.setLayoutParams(lp);
            chip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    prefs.setVideoSeconds(seconds);
                    if (!prefs.video()) {
                        prefs.setVideo(true);
                        binding = true;
                        swVideo.setChecked(true);
                        binding = false;
                    }
                    buildDurations();
                }
            });
            videoDurations.addView(chip);
        }
        txtVideoHint.setText(enabled
                ? "مدة الفيديو: " + durationLabel(current) + " — بيقف لوحده لما الباسورد الصح يتكتب"
                : "الفيديو متوقف — هيتسجل صوت بس");
    }

    private String durationLabel(int seconds) {
        if (seconds >= 300) return "٥ دقايق";
        if (seconds >= 180) return "٣ دقايق";
        if (seconds >= 60) return "دقيقة";
        return "٣٠ ثانية";
    }

    private void updateAppLockText() {
        String locked = prefs.lockedApps();
        int n = 0;
        if (locked != null && locked.length() > 0) n = locked.split(",").length;
        txtAppLock.setText(n == 0 ? "مفيش تطبيقات مختارة" : ("مقفول: " + n + " تطبيق"));
    }

    /** بيخفي/بيرجّع أيقونة التطبيق، وبيتأكد من حالة الـcomponent بعد التغيير. */
    private void setLauncherVisible(boolean visible) {
        try {
            PackageManager pm = getPackageManager();
            ComponentName cn = new ComponentName(this, Launcher.NAME);
            pm.setComponentEnabledSetting(cn,
                    visible ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                            : PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP);
            int state = pm.getComponentEnabledSetting(cn);
            boolean hiddenNow = state == PackageManager.COMPONENT_ENABLED_STATE_DISABLED;
            boolean ok = visible ? !hiddenNow : hiddenNow;
            prefs.setIconHidden(hiddenNow);
            binding = true;
            swHideIcon.setChecked(hiddenNow);
            binding = false;
            if (!ok) {
                Toast.makeText(this, "مقدرتش أغيّر حالة الأيقونة على الجهاز ده", Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this, hiddenNow
                        ? "الأيقونة اختفت — افتح بالكود السري أو من الإشعار"
                        : "الأيقونة رجعت للشاشة", Toast.LENGTH_LONG).show();
            }
        } catch (Throwable t) {
            Toast.makeText(this, "حصل خطأ: " + t.getClass().getSimpleName(), Toast.LENGTH_LONG).show();
        }
    }

    private void updateBootInfo() {
        try {
            String last = Store.lastBoot(this);
            boolean unl = Store.unlocked(this);
            String state = prefs.autoStart() ? "مفعّل" : "مقفول";
            String when = last;
            String how = "";
            int bar = last.indexOf('|');
            if (bar > 0) {
                when = last.substring(0, bar).trim();
                String rest = last.substring(bar + 1);
                if (rest.contains("LOCKED_BOOT_COMPLETED")) how = " — قام قبل فتح الشاشة (Direct Boot)";
                else if (rest.contains("BOOT_COMPLETED")) how = " — قام بعد فتح الشاشة";
                else if (rest.contains("USER_UNLOCKED")) how = " — اتزامن بعد فتح الشاشة";
                else if (rest.contains("MY_PACKAGE_REPLACED")) how = " — بعد تحديث التطبيق";
                else if (rest.contains("secret-code")) how = " — فتح بالكود السري";
            }
            txtBootInfo.setText(last.length() == 0
                    ? "آخر تشغيل تلقائي: لسه محصلش — الحالة: " + state
                    : "آخر تشغيل تلقائي: " + when + how + "\nالحالة: " + state
                      + (unl ? "" : " • التليفون مقفول دلوقتي"));
        } catch (Throwable t) { }
    }
}
