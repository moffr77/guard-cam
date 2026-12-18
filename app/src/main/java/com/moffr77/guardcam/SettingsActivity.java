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

import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.List;

public class SettingsActivity extends Activity {

    private static final int REQ_RESTORE = 2001;
    private Prefs prefs;
    private Toggle swEnabled, swVideo, swMotion, swCharger, swAppLock, swAutoStart;
    private Toggle swShutdown, swRepeat, swSms, swEntry, swWeekly;
    private EditText edSmsNumber;
    private TextView txtBootInfo;
    private TextView txtAppLock, txtVideoHint;
    private LinearLayout videoDurations;
    private LinearLayout thresholdChips, videoQualityChips, photoQualityChips, modeChips, maxPhotosChips, autoCleanChips, storageCapChips;
    private Toggle swBack, swClip, swAmbient, swBattery;
    private boolean binding = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        View backbtnBackSettings = findViewById(R.id.btnBackSettings);
        if (backbtnBackSettings != null) backbtnBackSettings.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        // نسخة المتجر: مفيش قفل تطبيقات (خدمة إمكانية الوصول) ومفيش تحكم عن بُعد بالرسائل
        if (BuildConfig.STORE_EDITION) {
            hide(R.id.boxAppLockTitle);
            hide(R.id.boxAppLock);
            hide(R.id.txtRemoteHelp);
            new Prefs(this).setAppLock(false);
        }

        wireStorage();
        prefs = new Prefs(this);

        swEnabled = (Toggle) findViewById(R.id.swEnabled);
        swVideo = (Toggle) findViewById(R.id.swVideo);
        swMotion = (Toggle) findViewById(R.id.swMotion);
        swCharger = (Toggle) findViewById(R.id.swCharger);
        swAppLock = (Toggle) findViewById(R.id.swAppLock);
        swAutoStart = (Toggle) findViewById(R.id.swAutoStart);
        swShutdown = (Toggle) findViewById(R.id.swShutdown);
        swRepeat = (Toggle) findViewById(R.id.swRepeat);
        swEntry = (Toggle) findViewById(R.id.swEntry);
        swWeekly = (Toggle) findViewById(R.id.swWeekly);
        swSms = (Toggle) findViewById(R.id.swSms);
        edSmsNumber = (EditText) findViewById(R.id.edSmsNumber);
        txtBootInfo = (TextView) findViewById(R.id.txtBootInfo);
        txtAppLock = (TextView) findViewById(R.id.txtAppLock);
        txtVideoHint = (TextView) findViewById(R.id.txtVideoHint);
        videoDurations = (LinearLayout) findViewById(R.id.videoDurations);
        thresholdChips = (LinearLayout) findViewById(R.id.thresholdChips);
        videoQualityChips = (LinearLayout) findViewById(R.id.videoQualityChips);
        photoQualityChips = (LinearLayout) findViewById(R.id.photoQualityChips);
        modeChips = (LinearLayout) findViewById(R.id.modeChips);
        maxPhotosChips = (LinearLayout) findViewById(R.id.maxPhotosChips);
        autoCleanChips = (LinearLayout) findViewById(R.id.autoCleanChips);
        storageCapChips = (LinearLayout) findViewById(R.id.storageCapChips);
        swBack = (Toggle) findViewById(R.id.swBack);
        swClip = (Toggle) findViewById(R.id.swClip);
        swAmbient = (Toggle) findViewById(R.id.swAmbient);
        swBattery = (Toggle) findViewById(R.id.swBattery);
        TextView endpoint = (TextView) findViewById(R.id.txtEndpoint);

        endpoint.setText("خادم الإرسال: " + prefs.endpoint());

        binding = true;
        swEnabled.setChecked(prefs.enabled());
        swVideo.setChecked(prefs.video());
        swBack.setChecked(prefs.backCamera());
        swClip.setChecked(prefs.clipMode());
        swAmbient.setChecked(prefs.ambientAudio());
        swBattery.setChecked(prefs.batteryAlert());
        swMotion.setChecked(prefs.motion());
        swCharger.setChecked(prefs.chargerAlert());
        swAppLock.setChecked(prefs.appLock());
        swAutoStart.setChecked(prefs.autoStart());
        swShutdown.setChecked(prefs.shutdownAlert());
        swRepeat.setChecked(prefs.repeatAlert());
        swEntry.setChecked(prefs.entryAlert());
        swWeekly.setChecked(prefs.weeklySummary());
        swSms.setChecked(prefs.smsFallback());
        edSmsNumber.setText(prefs.smsNumber());
        binding = false;
        updateAppLockText();
        updateBootInfo();
        updateBackupStatus();
        buildDurations();
        buildModes();
        buildVideoQuality();
        buildPhotoQuality();
        buildMaxPhotos();
        buildAutoClean();
        buildStorageCap();
        buildNotifMode();
        wireFrontCamera();
        buildThresholds();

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
                buildModes();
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
        swEntry.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean checked) {
                if (!binding) prefs.setEntryAlert(checked);
            }
        });
        swWeekly.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean checked) {
                if (!binding) prefs.setWeeklySummary(checked);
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
                    Toast.makeText(SettingsActivity.this, "أدخل رقم الأمان أولاً ثم احفظه", Toast.LENGTH_LONG).show();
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

        findViewById(R.id.btnTestSms).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                final String typed = SmsFallback.normalizeNumber(edSmsNumber.getText().toString());
                if (typed.length() >= 7) prefs.setSmsNumber(typed);
                Toast.makeText(SettingsActivity.this, "جارٍ الإرسال...", Toast.LENGTH_SHORT).show();
                new Thread(new Runnable() {
                    public void run() {
                        final String err = SmsFallback.sendTest(SettingsActivity.this);
                        runOnUiThread(new Runnable() {
                            public void run() {
                                Toast.makeText(SettingsActivity.this,
                                        err == null ? "الرسالة اتبعتت، بص على تليفونك" : ("فشل: " + err),
                                        Toast.LENGTH_LONG).show();
                            }
                        });
                    }
                }).start();
            }
        });

        findViewById(R.id.btnSaveSms).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String num = edSmsNumber.getText().toString().trim();
                String digits = num.replace("+", "").replace(" ", "").replace("-", "");
                if (digits.length() < 7 || digits.length() > 15 || !digits.matches("[0-9]+")) {
                    Toast.makeText(SettingsActivity.this, "رقم غير صحيح، أدخل أرقاماً فقط", Toast.LENGTH_LONG).show();
                    return;
                }
                prefs.setSmsNumber(num);
                Toast.makeText(SettingsActivity.this, "رقم الأمان اتحفظ", Toast.LENGTH_SHORT).show();
            }
        });

        swAutoStart.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean checked) {
                if (binding) return;
                prefs.setAutoStart(checked);
                Toast.makeText(SettingsActivity.this,
                        checked ? "سيعمل تلقائياً بعد إعادة التشغيل"
                                : "لن يعمل تلقائياً بعد إعادة التشغيل",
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


        swBattery.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean checked) {
                if (binding) return;
                prefs.setBatteryAlert(checked);
                if (checked) prefs.setBatteryAlertSent(false);
            }
        });

        swBack.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean checked) {
                if (binding) return;
                prefs.setBackCamera(checked);
                refreshControlStates();
            }
        });

        swClip.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean checked) {
                if (binding) return;
                prefs.setClipMode(checked);
                refreshControlStates();
            }
        });

        swAmbient.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean checked) {
                if (binding) return;
                prefs.setAmbientAudio(checked);
            }
        });

        try {
            boolean smsOk = checkSelfPermission(android.Manifest.permission.SEND_SMS) == android.content.pm.PackageManager.PERMISSION_GRANTED;
            findViewById(R.id.boxSmsBlocked).setVisibility(smsOk ? View.GONE : View.VISIBLE);
            findViewById(R.id.btnAppInfo).setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    try {
                        android.content.Intent i = new android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                        i.setData(android.net.Uri.parse("package:" + getPackageName()));
                        startActivity(i);
                    } catch (Throwable t) { }
                }
            });
        } catch (Throwable t) { }

        findViewById(R.id.btnHowTo).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this, HowToActivity.class));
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
                        AdminPrompt.show(SettingsActivity.this);
                        return;
                    }
                    Intent i = new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
                    i.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, cn);
                    i.putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "هل تريد إلغاء الحماية؟");
                    startActivity(i);
                } catch (Throwable t) { }
            }
        });

        findViewById(R.id.btnModes).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                startActivity(new android.content.Intent(SettingsActivity.this, ModesActivity.class));
            }
        });
        sectionizeSettings();

        findViewById(R.id.btnBackupScreen).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                startActivity(new android.content.Intent(SettingsActivity.this, BackupActivity.class));
            }
        });
        findViewById(R.id.btnHealth).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                startActivity(new android.content.Intent(SettingsActivity.this, HealthActivity.class));
            }
        });
        findViewById(R.id.btnHelp).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                startActivity(new android.content.Intent(SettingsActivity.this, HelpActivity.class));
            }
        });
        findViewById(R.id.btnReports).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                startActivity(new android.content.Intent(SettingsActivity.this, ReportsActivity.class));
            }
        });
        findViewById(R.id.btnTrusted).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                startActivity(new android.content.Intent(SettingsActivity.this, TrustedDevicesActivity.class));
            }
        });
        findViewById(R.id.btnPrivacy).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                startActivity(new android.content.Intent(SettingsActivity.this, PrivacyActivity.class));
            }
        });
        findViewById(R.id.btnClearAll).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                AttemptStore.clear(SettingsActivity.this);
                Toast.makeText(SettingsActivity.this, "كل السجلات والصور اتمسحت", Toast.LENGTH_SHORT).show();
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
        Toast.makeText(this, ok ? "الرسائل النصية اتفعّلت" : "لا يمكن إرسال رسالة دون صلاحية الرسائل النصية", Toast.LENGTH_LONG).show();
    }

    /** اختيار عدد المحاولات قبل التنبيه بشرائح واضحة بدل العجلة. */
    private void buildThresholds() {
        thresholdChips.removeAllViews();
        int current = Math.max(1, Math.min(5, prefs.threshold()));
        for (int i = 1; i <= 5; i++) {
            final int value = i;
            TextView chip = new TextView(this);
            chip.setText(String.valueOf("١٢٣٤٥".charAt(i - 1)));
            chip.setTextSize(13);
            chip.setGravity(android.view.Gravity.CENTER);
            chip.setPadding(4, 12, 4, 12);
            boolean active = current == i;
            chip.setBackgroundResource(active ? R.drawable.chip_on : R.drawable.chip_off);
            chip.setTextColor(active ? android.graphics.Color.parseColor("#14110A") : android.graphics.Color.parseColor("#9A97A6"));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMarginEnd(6);
            chip.setLayoutParams(lp);
            chip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    prefs.setThreshold(value);
                    buildThresholds();
                }
            });
            thresholdChips.addView(chip);
        }
    }

    private void buildDurations() {
        videoDurations.removeAllViews();
        int current = prefs.videoSeconds();
        int[] values = new int[] { 30, 60, 180, 300 };
        String[] labels = new String[] { "٣٠ ثانية", "دقيقة", "٣ دقائق", "٥ دقائق" };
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
            chip.setEnabled(enabled);
            chip.setBackgroundResource(active ? R.drawable.chip_on : R.drawable.chip_off);
            chip.setTextColor(active ? android.graphics.Color.parseColor("#1A0303") : android.graphics.Color.parseColor("#B0A4A4"));
            chip.setAlpha(enabled ? 1f : 0.45f);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMarginEnd(6);
            chip.setLayoutParams(lp);
            chip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (!prefs.video()) return; // المدة مش مؤثرة من غير فيديو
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
        refreshControlStates();
        if (enabled) {
            txtVideoHint.setText("يتوقف التسجيل تلقائياً عند إدخال كلمة المرور الصحيحة");
        } else {
            // ما نوعدش بصوت احنا مش بنسجّله: الجزء التاني مربوط بمفتاح الصوت المحيطي
            txtVideoHint.setText(prefs.ambientAudio()
                    ? "الفيديو متوقف، هيتسجّل صوت محيطي"
                    : "الفيديو متوقف");
        }
    }

    /** أي تحكم مش مؤثر في النمط الحالي بيبهت — الصف كله: العنوان والوصف والمفتاح. */
    private void refreshControlStates() {
        if (prefs == null) return;
        boolean photo = prefs.photo();
        boolean video = prefs.video();

        // مفاتيح الصورة: مالهاش لازمة من غير صورة
        dimRow(findViewById(R.id.swClip), photo, "بديل للصورة، محتاج نمط فيه صورة");
        dimRow(findViewById(R.id.swBack), photo, "صورة المحيط بتتسجّل مع الصورة الأمامية");
        dimRow(findViewById(R.id.swFront), photo, "صورة الوش بتتسجّل في أنماط الصورة");

        // مجموعات نص + شرائح
        dimGroup(video, R.id.txtDurationTitle, R.id.videoDurations, R.id.txtVideoHint);
        dimGroup(video, R.id.txtVideoQualityTitle, R.id.txtVideoQualityHint, R.id.videoQualityChips);
        dimGroup(photo, R.id.txtPhotoQualityTitle, R.id.txtPhotoQualityHint, R.id.photoQualityChips);
        dimGroup(photo, R.id.txtMaxPhotosTitle, R.id.txtMaxPhotosHint, R.id.maxPhotosChips);
    }

    private void dimGroup(boolean active, int... ids) {
        for (int id : ids) {
            View v = findViewById(id);
            if (v == null) continue;
            v.setAlpha(active ? 1f : 0.38f);
            v.setEnabled(active);
            if (v instanceof LinearLayout) {
                LinearLayout box = (LinearLayout) v;
                for (int i = 0; i < box.getChildCount(); i++) box.getChildAt(i).setEnabled(active);
            }
        }
    }

    private void dimRow(View control, boolean active, String why) {
        if (control == null) return;
        View row = (View) control.getParent();
        if (row != null) {
            row.setAlpha(active ? 1f : 0.4f);
            row.setContentDescription(active ? null : why);
        }
        control.setEnabled(active);
    }

    private void dimChips(LinearLayout box, boolean active) {
        if (box == null) return;
        box.setAlpha(active ? 1f : 0.4f);
        for (int i = 0; i < box.getChildCount(); i++) box.getChildAt(i).setEnabled(active);
    }

    /** أنماط التسجيل الخمسة + سطر بيوصف النمط الحالي. */
    private void buildModes() {
        if (modeChips == null) return;
        modeChips.removeAllViews();
        final int current = CaptureMode.of(prefs);
        for (int i = 0; i < CaptureMode.LABELS.length; i++) {
            final int mode = i;
            TextView chip = new TextView(this);
            chip.setText(CaptureMode.LABELS[i]);
            chip.setTextSize(12);
            chip.setGravity(android.view.Gravity.CENTER);
            chip.setPadding(2, 12, 2, 12);
            chip.setSingleLine(true);
            boolean active = current == i;
            chip.setBackgroundResource(active ? R.drawable.chip_on : R.drawable.chip_off);
            chip.setTextColor(active ? android.graphics.Color.parseColor("#1A0303")
                    : android.graphics.Color.parseColor("#B0A4A4"));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMarginEnd(5);
            chip.setLayoutParams(lp);
            chip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    CaptureMode.apply(prefs, mode);
                    binding = true;
                    if (swVideo != null) swVideo.setChecked(prefs.video());
                    binding = false;
                    buildModes();
                    buildDurations();
                }
            });
            modeChips.addView(chip);
        }
        TextView now = (TextView) findViewById(R.id.txtModeNow);
        if (now != null) {
            // الشريحة المختارة بتقول النمط، فالسطر ده بيظهر بس لما التركيبة مخصصة
            boolean custom = current == CaptureMode.CUSTOM;
            now.setVisibility(custom ? View.VISIBLE : View.GONE);
            if (custom) now.setText("النمط الحالي: مخصص، ظبطت المفاتيح بنفسك تحت");
        }
        refreshControlStates();
    }

    /** شرائح جودة الفيديو: عالية ٧٢٠p / متوسطة ٤٨٠p / موفّرة ٣٦٠p. */
    private void buildVideoQuality() {
        if (videoQualityChips == null) return;
        videoQualityChips.removeAllViews();
        int current = prefs.videoQuality();
        for (int i = 0; i < 3; i++) {
            final int level = i;
            TextView chip = new TextView(this);
            chip.setText(VideoSession.label(i));
            chip.setTextSize(12);
            chip.setGravity(android.view.Gravity.CENTER);
            chip.setPadding(4, 12, 4, 12);
            chip.setSingleLine(true);
            boolean active = current == i;
            chip.setBackgroundResource(active ? R.drawable.chip_on : R.drawable.chip_off);
            chip.setTextColor(active ? android.graphics.Color.parseColor("#1A0303")
                    : android.graphics.Color.parseColor("#B0A4A4"));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMarginEnd(6);
            chip.setLayoutParams(lp);
            chip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    prefs.setVideoQuality(level);
                    buildVideoQuality();
                }
            });
            videoQualityChips.addView(chip);
        }
        refreshControlStates();
    }

    /** شرائح جودة الصور: عالية / متوسطة / موفّرة. */
    private void buildPhotoQuality() {
        if (photoQualityChips == null) return;
        photoQualityChips.removeAllViews();
        int current = prefs.photoQuality();
        for (int i = 0; i < 3; i++) {
            final int level = i;
            TextView chip = new TextView(this);
            chip.setText(ImageQuality.label(i));
            chip.setTextSize(12);
            chip.setGravity(android.view.Gravity.CENTER);
            chip.setPadding(4, 12, 4, 12);
            chip.setSingleLine(true);
            boolean active = current == i;
            chip.setBackgroundResource(active ? R.drawable.chip_on : R.drawable.chip_off);
            chip.setTextColor(active ? android.graphics.Color.parseColor("#1A0303")
                    : android.graphics.Color.parseColor("#B0A4A4"));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMarginEnd(6);
            chip.setLayoutParams(lp);
            chip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    prefs.setPhotoQuality(level);
                    buildPhotoQuality();
                }
            });
            photoQualityChips.addView(chip);
        }
    }

    /** أقصى عدد صور لكل حدث: ١ / ٢ / ٣. */
    private void buildMaxPhotos() {
        if (maxPhotosChips == null) return;
        maxPhotosChips.removeAllViews();
        int current = prefs.maxPhotos();
        String[] labels = new String[] { "صورة واحدة", "صورتان", "٣ صور" };
        for (int i = 0; i < 3; i++) {
            final int value = i + 1;
            TextView chip = new TextView(this);
            chip.setText(labels[i]);
            chip.setTextSize(12);
            chip.setGravity(android.view.Gravity.CENTER);
            chip.setPadding(4, 12, 4, 12);
            chip.setSingleLine(true);
            boolean active = current == value;
            chip.setBackgroundResource(active ? R.drawable.chip_on : R.drawable.chip_off);
            chip.setTextColor(active ? android.graphics.Color.parseColor("#1A0303")
                    : android.graphics.Color.parseColor("#B0A4A4"));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMarginEnd(6);
            chip.setLayoutParams(lp);
            chip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    prefs.setMaxPhotos(value);
                    buildMaxPhotos();
                }
            });
            maxPhotosChips.addView(chip);
        }
    }

    /** تنظيف تلقائي: مش تلقائي / أسبوع / شهر / ٣ شهور. */
    private void buildAutoClean() {
        if (autoCleanChips == null) return;
        autoCleanChips.removeAllViews();
        final int[] days = new int[] { 0, 7, 30, 90 };
        String[] labels = new String[] { "مش تلقائي", "أسبوع", "شهر", "٣ شهور" };
        int current = prefs.autoCleanDays();
        for (int i = 0; i < days.length; i++) {
            final int value = days[i];
            TextView chip = new TextView(this);
            chip.setText(labels[i]);
            chip.setTextSize(12);
            chip.setGravity(android.view.Gravity.CENTER);
            chip.setPadding(2, 12, 2, 12);
            chip.setSingleLine(true);
            boolean active = current == value;
            chip.setBackgroundResource(active ? R.drawable.chip_on : R.drawable.chip_off);
            chip.setTextColor(active ? android.graphics.Color.parseColor("#1A0303")
                    : android.graphics.Color.parseColor("#B0A4A4"));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMarginEnd(6);
            chip.setLayoutParams(lp);
            chip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    prefs.setAutoCleanDays(value);
                    prefs.setAutoCleanAt(0L); // عشان يشتغل في أول فتح
                    buildAutoClean();
                }
            });
            autoCleanChips.addView(chip);
        }
    }

    /** حد مساحة الأدلة: مش محدود / ٢٠٠ ميجا / ٥٠٠ ميجا / جيجا. */

    /** نوع التنبيه: صوت / اهتزاز / صامت — بيطبّق على تنبيه الحدث وتنبيهات الأجهزة المرتبطة. */
    private void buildNotifMode() {
        LinearLayout box = (LinearLayout) findViewById(R.id.notifModeChips);
        if (box == null) return;
        box.removeAllViews();
        final int[] values = new int[] { NotifChannels.SOUND, NotifChannels.VIBRATE, NotifChannels.SILENT };
        int current = prefs.notifMode();
        for (int i = 0; i < values.length; i++) {
            final int mode = values[i];
            TextView chip = new TextView(this);
            chip.setText(NotifChannels.label(mode));
            chip.setTextSize(12);
            chip.setGravity(android.view.Gravity.CENTER);
            chip.setPadding(2, 12, 2, 12);
            chip.setSingleLine(true);
            boolean active = current == mode;
            chip.setBackgroundResource(active ? R.drawable.chip_on : R.drawable.chip_off);
            chip.setTextColor(active ? android.graphics.Color.parseColor("#1A0303")
                    : android.graphics.Color.parseColor("#B0A4A4"));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMarginEnd(6);
            chip.setLayoutParams(lp);
            chip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    prefs.setNotifMode(mode);
                    buildNotifMode();
                }
            });
            box.addView(chip);
        }
    }

    private void buildStorageCap() {
        if (storageCapChips == null) return;
        storageCapChips.removeAllViews();
        final int[] values = new int[] { 0, 200, 500, 1024 };
        String[] labels = new String[] { "مش محدود", "٢٠٠ ميجا", "٥٠٠ ميجا", "جيجا" };
        int current = prefs.maxStorageMb();
        for (int i = 0; i < values.length; i++) {
            final int value = values[i];
            TextView chip = new TextView(this);
            chip.setText(labels[i]);
            chip.setTextSize(12);
            chip.setGravity(android.view.Gravity.CENTER);
            chip.setPadding(2, 12, 2, 12);
            chip.setSingleLine(true);
            boolean active = current == value;
            chip.setBackgroundResource(active ? R.drawable.chip_on : R.drawable.chip_off);
            chip.setTextColor(active ? android.graphics.Color.parseColor("#1A0303")
                    : android.graphics.Color.parseColor("#B0A4A4"));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMarginEnd(6);
            chip.setLayoutParams(lp);
            chip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    prefs.setMaxStorageMb(value);
                    prefs.setAutoCleanAt(0L);
                    buildStorageCap();
                }
            });
            storageCapChips.addView(chip);
        }
    }

    /** مفتاح صورة الكاميرا الأمامية. */
    private void wireFrontCamera() {
        final Toggle swFront = (Toggle) findViewById(R.id.swFront);
        if (swFront == null) return;
        binding = true;
        swFront.setChecked(prefs.frontCamera());
        binding = false;
        swFront.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(android.widget.CompoundButton b, boolean checked) {
                if (binding) return;
                prefs.setFrontCamera(checked);
                refreshControlStates();
            }
        });
    }

    private String durationLabel(int seconds) {
        if (seconds >= 300) return "٥ دقائق";
        if (seconds >= 180) return "٣ دقائق";
        if (seconds >= 60) return "دقيقة";
        return "٣٠ ثانية";
    }

    /** سطر معلومات التخزين: الحجم، آخر نسخة احتياطية، آخر إرسال ناجح. */
    private void refreshStorageInfo() {
        try {
            TextView t = (TextView) findViewById(R.id.txtStorageInfo);
            if (t == null) return;
            Prefs p = new Prefs(this);
            List<Attempt> list = AttemptStore.load(this);
            long bytes = 0L, lastSent = 0L;
            for (Attempt a : list) {
                bytes += size(a.photoPath) + size(a.photoBackPath) + size(a.videoPath) + size(a.audioPath);
                if (("sent".equals(a.status) || "sms".equals(a.status)) && a.ts > lastSent) lastSent = a.ts;
            }
            String backup = p.lastBackupAt() > 0
                    ? new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", Util.AR_LOCALE).format(new java.util.Date(p.lastBackupAt()))
                    : "مفيش نسخة احتياطية بعد";
            String sent = lastSent > 0
                    ? new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", Util.AR_LOCALE).format(new java.util.Date(lastSent))
                    : "مفيش إرسال ناجح بعد";
            t.setText(Util.ar(list.size()) + " حدث • " + Util.ar(String.format(java.util.Locale.US, "%.1f", bytes / (1024.0 * 1024.0)))
                    + " ميجابايت\nآخر نسخة احتياطية: " + backup + "\nآخر إرسال ناجح: " + sent);
        } catch (Throwable t) { }
    }

    private static long size(String path) {
        try {
            if (path == null || path.length() == 0) return 0L;
            File f = new File(path);
            return f.exists() ? f.length() : 0L;
        } catch (Throwable t) { return 0L; }
    }

    /** سطر حالة فحص التحديث تحت الزر. */
    private void refreshUpdateState() {
        try {
            TextView t = (TextView) findViewById(R.id.txtUpdateState);
            if (t == null) return;
            Prefs p = new Prefs(this);
            long at = p.updateAt();
            if (at <= 0L) { t.setText("آخر فحص: لسه ما اتعملش"); return; }
            String tag = p.updateTag();
            String res = tag.length() == 0 ? "مفيش إصدار أحدث معروف"
                    : (UpdateCheck.isNewer(tag, BuildConfig.VERSION_NAME) ? ("فيه نسخة أحدث " + tag) : "إنت على أحدث نسخة");
            t.setText(res + " • آخر فحص " + Util.ago(at));
        } catch (Throwable t) { }
    }

    /** صف البصمة بيتعطّل لو «كلمة المرور عند فتح التطبيق» مقفولة. */
    private void updateBioRow() {
        try {
            View row = findViewById(R.id.rowBio);
            Toggle bio = (Toggle) findViewById(R.id.swBio);
            if (row == null || bio == null) return;
            boolean gateOn = new Prefs(this).appGate();
            row.setAlpha(gateOn ? 1f : 0.45f);
            bio.setEnabled(gateOn);
        } catch (Throwable t) { }
    }

    private void refreshPause() {
        try {
            Prefs p = new Prefs(this);
            TextView t = (TextView) findViewById(R.id.txtPauseState);
            Button b = (Button) findViewById(R.id.btnPauseToggle);
            if (p.paused()) {
                t.setText("الحماية موقوفة مؤقتًا، فاضل " + Util.duration(p.pauseMinutesLeft()) + " وهترجع لوحدها.");
                b.setText("▶ رجوع فورًا");
            } else {
                t.setText("الحماية شغالة.");
                b.setText("إيقاف الحماية مؤقتًا (" + Util.duration(p.pauseMinutes()) + ")");
            }
            buildPauseDurations();
        } catch (Throwable t) { }
    }

    /** شرائح اختيار مدة الإيقاف المؤقت. */
    private void buildPauseDurations() {
        LinearLayout box = (LinearLayout) findViewById(R.id.pauseDurations);
        if (box == null) return;
        box.removeAllViews();
        final Prefs local = new Prefs(this);
        final int current = local.pauseMinutes();
        int[] values = new int[] { 15, 60, 240 };
        String[] labels = new String[] { "١٥ دقيقة", "ساعة", "٤ ساعات" };
        for (int i = 0; i < values.length; i++) {
            final int mins = values[i];
            TextView chip = new TextView(this);
            chip.setText(labels[i]);
            chip.setTextSize(12);
            chip.setGravity(android.view.Gravity.CENTER);
            chip.setPadding(4, 12, 4, 12);
            chip.setSingleLine(true);
            boolean active = current == mins;
            chip.setBackgroundResource(active ? R.drawable.chip_on : R.drawable.chip_off);
            chip.setTextColor(active ? android.graphics.Color.parseColor("#1A0303") : android.graphics.Color.parseColor("#B0A4A4"));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMarginEnd(6);
            chip.setLayoutParams(lp);
            chip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    new Prefs(SettingsActivity.this).setPauseMinutes(mins);
                    refreshPause();
                }
            });
            box.addView(chip);
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != REQ_RESTORE || res != RESULT_OK || data == null || data.getData() == null) return;
        final android.net.Uri uri = data.getData();
        Toast.makeText(this, "بسترجع النسخة…", Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            public void run() {
                int[] r;
                byte[] raw = null;
                try {
                    java.io.InputStream in = getContentResolver().openInputStream(uri);
                    java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
                    byte[] buf = new byte[16384];
                    int n;
                    while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
                    if (in != null) in.close();
                    raw = bo.toByteArray();
                } catch (Throwable t) {
                    raw = null;
                }
                final byte[] bytes = raw;
                if (bytes != null && BackupCrypto.looksEncrypted(bytes)) {
                    runOnUiThread(new Runnable() {
                        public void run() { askRestorePassword(bytes); }
                    });
                    return;
                }
                try {
                    r = bytes == null ? null : Backup.restore(SettingsActivity.this, new java.io.ByteArrayInputStream(bytes), null);
                } catch (Throwable t) {
                    r = null;
                }
                final int[] rr = r;
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (rr == null) {
                            Toast.makeText(SettingsActivity.this, "الملف مش نسخة احتياطية صالحة", Toast.LENGTH_LONG).show();
                        } else {
                            Toast.makeText(SettingsActivity.this,
                                    "اتسترجع " + Util.ar(rr[0]) + " حدث و" + Util.ar(rr[1]) + " ملف", Toast.LENGTH_LONG).show();
                        }
                    }
                });
            }
        }).start();
    }

    /** النسخة مشفرة: بنطلب كلمة السر وبعدها بنسترجع. */
    private void askRestorePassword(final byte[] bytes) {
        final EditText ed = new EditText(this);
        ed.setHint("كلمة سر النسخة");
        ed.setSingleLine(true);
        ed.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        new android.app.AlertDialog.Builder(this)
                .setTitle("النسخة دي مشفرة")
                .setMessage("اكتب كلمة السر اللي عملت بيها النسخة.")
                .setView(passwordBox(ed))
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("استرجع", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        final String pass = String.valueOf(ed.getText()).trim();
                        new Thread(new Runnable() {
                            public void run() {
                                int[] r;
                                try {
                                    r = Backup.restore(SettingsActivity.this, new java.io.ByteArrayInputStream(bytes), pass);
                                } catch (Throwable t) {
                                    r = null;
                                }
                                final int[] rr = r;
                                runOnUiThread(new Runnable() {
                                    public void run() {
                                        if (rr == null) {
                                            Toast.makeText(SettingsActivity.this, "كلمة السر غلط أو الملف تالف، مفيش حاجة اتغيرت", Toast.LENGTH_LONG).show();
                                        } else {
                                            Toast.makeText(SettingsActivity.this,
                                                    "اتسترجع " + Util.ar(rr[0]) + " حدث و" + Util.ar(rr[1]) + " ملف", Toast.LENGTH_LONG).show();
                                        }
                                    }
                                });
                            }
                        }).start();
                    }
                })
                .show();
    }

    /** بيحفظ كل صور الأحداث في معرض الجهاز. بيرجع {نجح، فشل}. */
    public static int[] saveAllPhotos(android.content.Context c) {
        int ok = 0, bad = 0;
        try {
            for (Attempt a : AttemptStore.load(c)) {
                int[] r1 = saveOneCounted(c, a.photoPath);
                ok += r1[0];
                bad += r1[1];
                int[] r2 = saveOneCounted(c, a.photoBackPath);
                ok += r2[0];
                bad += r2[1];
            }
        } catch (Throwable t) { }
        return new int[] { ok, bad };
    }

    /** بيرجع {اتحفظ، فشل} لملف واحد. */
    private static int[] saveOneCounted(android.content.Context c, String path) {
        try {
            if (path == null || path.length() == 0) return new int[] { 0, 0 };
            File f = new File(path);
            if (!f.exists() || f.length() == 0) return new int[] { 0, 1 };
            return new int[] { MediaSaver.save(c, f) ? 1 : 0, 0 };
        } catch (Throwable t) {
            return new int[] { 0, 1 };
        }
    }

    /** التخزين: تنظيف تلقائي + تنظيف الآن + تصدير نسخة احتياطية. */
    private void wireStorage() {
        final Prefs p = new Prefs(this);

        Toggle auto = (Toggle) findViewById(R.id.swAutoClean);
        if (auto != null) {
            auto.setChecked(p.autoCleanup());
            auto.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                public void onCheckedChanged(CompoundButton b, boolean checked) {
                    p.setAutoCleanup(checked);
                }
            });
        }

        View.OnClickListener keep = new View.OnClickListener() {
            public void onClick(View v) {
                int d = v.getId() == R.id.btnKeep30 ? 30 : (v.getId() == R.id.btnKeep180 ? 180 : 90);
                p.setRetentionDays(d);
                Toast.makeText(SettingsActivity.this, "بنحتفظ بالأحداث " + Util.ar(d) + " يوم", Toast.LENGTH_SHORT).show();
            }
        };
        findViewById(R.id.btnKeep30).setOnClickListener(keep);
        findViewById(R.id.btnKeep90).setOnClickListener(keep);
        findViewById(R.id.btnKeep180).setOnClickListener(keep);

        View.OnClickListener overlay = new View.OnClickListener() {
            public void onClick(View v) {
                int ms = v.getId() == R.id.btnOverlay2 ? 2000 : (v.getId() == R.id.btnOverlay6 ? 6000 : 4000);
                p.setOverlayMs(ms);
                Toast.makeText(SettingsActivity.this, "صورة المتطفل هتظهر " + Util.ar(ms / 1000) + " ثانية", Toast.LENGTH_SHORT).show();
            }
        };
        findViewById(R.id.btnOverlay2).setOnClickListener(overlay);
        findViewById(R.id.btnOverlay4).setOnClickListener(overlay);
        findViewById(R.id.btnOverlay6).setOnClickListener(overlay);

        findViewById(R.id.btnShareBackup).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                File zip = Backup.latest(SettingsActivity.this);
                if (zip == null) {
                    Toast.makeText(SettingsActivity.this, "مفيش نسخة احتياطية بعد، اعمل تصدير الأول", Toast.LENGTH_LONG).show();
                    return;
                }
                try {
                    Intent i = new Intent(Intent.ACTION_SEND);
                    i.setType(zip.getName().endsWith(BackupCrypto.EXT) ? "application/octet-stream" : "application/zip");
                    i.putExtra(Intent.EXTRA_STREAM, MediaProvider.uriFor(zip));
                    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(Intent.createChooser(i, "ابعت النسخة الاحتياطية"));
                } catch (Throwable t) {
                    Toast.makeText(SettingsActivity.this, "مفيش تطبيق يقدر يستقبل الملف", Toast.LENGTH_LONG).show();
                }
            }
        });

        findViewById(R.id.btnRestore).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    i.addCategory(Intent.CATEGORY_OPENABLE);
                    i.setType("*/*");
                    startActivityForResult(i, REQ_RESTORE);
                } catch (Throwable t) {
                    Toast.makeText(SettingsActivity.this, "مفيش تطبيق ملفات متاح", Toast.LENGTH_LONG).show();
                }
            }
        });

        findViewById(R.id.btnPauseToggle).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Prefs q = new Prefs(SettingsActivity.this);
                if (q.paused()) q.resumeNow();
                else q.pauseFor(q.pauseMinutes());
                refreshPause();
            }
        });
        refreshPause();
        refreshStorageInfo();

        findViewById(R.id.btnSaveAllPhotos).setOnClickListener(new View.OnClickListener() {
            public void onClick(final View v) {
                v.setEnabled(false);
                Toast.makeText(SettingsActivity.this, "بنسخ الصور للمعرض…", Toast.LENGTH_SHORT).show();
                new Thread(new Runnable() {
                    public void run() {
                        final int[] res = saveAllPhotos(SettingsActivity.this);
                        runOnUiThread(new Runnable() {
                            public void run() {
                                v.setEnabled(true);
                                Toast.makeText(SettingsActivity.this,
                                        res[0] == 0 ? "مفيش صور تتحفظ" : ("اتحفظ " + Util.ar(res[0]) + " صورة" + (res[1] > 0 ? " • فشل " + Util.ar(res[1]) : "")),
                                        Toast.LENGTH_LONG).show();
                            }
                        });
                    }
                }).start();
            }
        });

        findViewById(R.id.btnExportCsv).setOnClickListener(new View.OnClickListener() {
            public void onClick(final View v) {
                v.setEnabled(false);
                new Thread(new Runnable() {
                    public void run() {
                        final File out;
                        try {
                            String stamp = new java.text.SimpleDateFormat("yyyy-MM-dd-HHmm", java.util.Locale.US)
                                    .format(new java.util.Date());
                            out = new File(Store.attemptsDir(SettingsActivity.this), "guardcam-events-" + stamp + ".csv");
                            java.io.FileOutputStream fos = new java.io.FileOutputStream(out);
                            fos.write(Csv.build(AttemptStore.load(SettingsActivity.this)).getBytes("UTF-8"));
                            fos.close();
                        } catch (Throwable t) {
                            runOnUiThread(new Runnable() {
                                public void run() {
                                    v.setEnabled(true);
                                    Toast.makeText(SettingsActivity.this, "مش قادر أعمل الجدول", Toast.LENGTH_LONG).show();
                                }
                            });
                            return;
                        }
                        runOnUiThread(new Runnable() {
                            public void run() {
                                v.setEnabled(true);
                                try {
                                    Intent i = new Intent(Intent.ACTION_SEND);
                                    i.setType("text/csv");
                                    i.putExtra(Intent.EXTRA_STREAM, MediaProvider.uriFor(out));
                                    i.putExtra(Intent.EXTRA_SUBJECT, "جدول أحداث كاشف اللصوص");
                                    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                                    startActivity(Intent.createChooser(i, "ابعت الجدول"));
                                } catch (Throwable t) {
                                    Toast.makeText(SettingsActivity.this, "مفيش تطبيق يقدر يستقبل الملف", Toast.LENGTH_LONG).show();
                                }
                            }
                        });
                    }
                }).start();
            }
        });

        Toggle gate = (Toggle) findViewById(R.id.swAppGate);
        if (gate != null) {
            gate.setChecked(p.appGate());
            gate.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                public void onCheckedChanged(CompoundButton b, boolean checked) {
                    if (binding) return;
                    if (checked) {
                        Prefs q = new Prefs(SettingsActivity.this);
                        boolean hasPass = q.pass() != null && q.pass().indexOf(':') > 0;
                        if (!hasPass) {
                            Toast.makeText(SettingsActivity.this, "عيّن كلمة المرور الأول من الإعداد الأولي", Toast.LENGTH_LONG).show();
                            binding = true;
                            gate.setChecked(false);
                            binding = false;
                            return;
                        }
                    }
                    new Prefs(SettingsActivity.this).setAppGate(checked);
                    updateBioRow();
                }
            });
        }

        Toggle bio = (Toggle) findViewById(R.id.swBio);
        View bioRow = findViewById(R.id.rowBio);
        if (bio != null && bioRow != null) {
            bioRow.setVisibility(Biometrics.available(this) ? View.VISIBLE : View.GONE);
            bio.setChecked(p.bioUnlock());
            updateBioRow();
            bio.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                public void onCheckedChanged(CompoundButton b, boolean checked) {
                    if (binding) return;
                    Prefs q = new Prefs(SettingsActivity.this);
                    if (checked && !q.appGate()) {
                        Toast.makeText(SettingsActivity.this, "فعّل «كلمة المرور عند فتح التطبيق» الأول", Toast.LENGTH_LONG).show();
                        binding = true;
                        bio.setChecked(false);
                        binding = false;
                        return;
                    }
                    q.setBioUnlock(checked);
                }
            });
        }

        updateBioRow();
        refreshUpdateState();

        findViewById(R.id.btnCheckUpdate).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Toast.makeText(SettingsActivity.this, "بندوّر على تحديث…", Toast.LENGTH_SHORT).show();
                UpdateCheck.forceCheckAsync(SettingsActivity.this);
                new Thread(new Runnable() {
                    public void run() {
                        try { Thread.sleep(6000L); } catch (Throwable t) { }
                        final String msg;
                        Prefs q = new Prefs(SettingsActivity.this);
                        if (UpdateCheck.isNewer(q.updateTag(), BuildConfig.VERSION_NAME)) msg = "فيه نسخة أحدث " + q.updateTag();
                        else if (q.updateTag().length() == 0) msg = "مش قادر أوصل للصفحة، جرّب تاني لما النت يبقى تمام";
                        else msg = "إنت على أحدث نسخة (" + Util.ar(BuildConfig.VERSION_NAME) + ")";
                        runOnUiThread(new Runnable() {
                            public void run() {
                                Toast.makeText(SettingsActivity.this, msg, Toast.LENGTH_LONG).show();
                                refreshUpdateState();
                            }
                        });
                    }
                }, "guardcam-update-check").start();
            }
        });

        findViewById(R.id.btnAbout).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { startActivity(new Intent(SettingsActivity.this, AboutActivity.class)); }
        });

        findViewById(R.id.btnCleanup).setOnClickListener(new View.OnClickListener() {
            public void onClick(final View v) {
                v.setEnabled(false);
                new Thread(new Runnable() {
                    public void run() {
                        final int[] r = Cleanup.runNow(SettingsActivity.this, p.retentionDays(), Cleanup.MAX_EVENTS);
                        runOnUiThread(new Runnable() {
                            public void run() {
                                v.setEnabled(true);
                                Toast.makeText(SettingsActivity.this,
                                        r[0] == 0 ? "مفيش حاجة قديمة تتحذف"
                                                : ("اتمسح " + r[0] + " حدث • " + Util.ar(r[1]) + " كيلوبايت"),
                                        Toast.LENGTH_LONG).show();
                            }
                        });
                    }
                }).start();
            }
        });

        findViewById(R.id.btnBackup).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                askBackupPassword();
            }
        });
    }


    /** حقل كلمة سر بحدود واضحة وزر إظهار/إخفاء — عشان المستخدم يشوف اللي بيكتبه لو حب. */
    private android.view.View passwordBox(final EditText ed) {
        int dp = (int) getResources().getDisplayMetrics().density;
        android.widget.LinearLayout box = new android.widget.LinearLayout(this);
        box.setOrientation(android.widget.LinearLayout.HORIZONTAL);
        box.setGravity(android.view.Gravity.CENTER_VERTICAL);
        box.setBackgroundResource(R.drawable.field);
        box.setPadding(12 * dp, 2 * dp, 12 * dp, 2 * dp);
        android.widget.LinearLayout.LayoutParams blp = new android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
        blp.topMargin = 10 * dp;
        box.setLayoutParams(blp);

        ed.setBackground(null);
        ed.setTextColor(0xFFF2EDEA);
        ed.setTextSize(15);
        ed.setPadding(0, 12 * dp, 0, 12 * dp);
        box.addView(ed, new android.widget.LinearLayout.LayoutParams(
                0, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        final android.widget.TextView toggle = new android.widget.TextView(this);
        toggle.setText("إظهار");
        toggle.setTextColor(0xFFD4AF37);
        toggle.setTextSize(13);
        toggle.setPadding(10 * dp, 10 * dp, 4 * dp, 10 * dp);
        toggle.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                boolean hidden = (ed.getInputType() & android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD) != 0;
                if (hidden) {
                    ed.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
                    toggle.setText("إخفاء");
                } else {
                    ed.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
                    toggle.setText("إظهار");
                }
                ed.setSelection(ed.getText().length());
            }
        });
        box.addView(toggle);
        return box;
    }


    /** حالة النسخة الاحتياطية: آخر نسخة امتى، وحجمها، ولو مفيش نسخة زر المشاركة بيبهت. */
    private void updateBackupStatus() {
        android.widget.TextView t = (android.widget.TextView) findViewById(R.id.txtBackupStatus);
        if (t != null) t.setText(Backup.statusText(this));
        View share = findViewById(R.id.btnShareBackup);
        if (share != null) {
            boolean has = Backup.latest(this) != null;
            share.setEnabled(has);
            share.setAlpha(has ? 1f : 0.38f);
        }
    }

    /** كلمة سر اختيارية للنسخة الاحتياطية: فاضية = نسخة عادية، ٦ حروف أو أكتر = مشفرة. */
    private void askBackupPassword() {
        final EditText ed = new EditText(this);
        ed.setHint("كلمة السر (اختياري)");
        ed.setSingleLine(true);
        ed.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        new android.app.AlertDialog.Builder(this)
                .setTitle("نسخة احتياطية")
                .setMessage("لو كتبت كلمة سر (٦ حروف على الأقل) الملف بيتشفر AES-256 قبل ما يتكتب. لو سبتها فاضية النسخة عادية.\nكلمة السر مش بتتخزن في أي مكان، من غيرها النسخة المشفرة مش بتتفتح.")
                .setView(passwordBox(ed))
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("اعمل النسخة", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        String pass = String.valueOf(ed.getText()).trim();
                        if (pass.length() > 0 && pass.length() < 6) {
                            Toast.makeText(SettingsActivity.this, "كلمة السر ٦ حروف على الأقل", Toast.LENGTH_LONG).show();
                            return;
                        }
                        exportBackup(pass);
                    }
                })
                .show();
    }

    private void exportBackup(final String password) {
        Toast.makeText(SettingsActivity.this, "بنجهّز النسخة الاحتياطية…", Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            public void run() {
                File zip = null;
                try { zip = Backup.create(SettingsActivity.this, password); } catch (Throwable t) { zip = null; }
                        final File f = zip;
                        runOnUiThread(new Runnable() {
                            public void run() {
                                if (f == null) {
                                    Toast.makeText(SettingsActivity.this, "مش قادر أعمل النسخة دلوقتي", Toast.LENGTH_LONG).show();
                                    return;
                                }
                                try {
                                    Intent i = new Intent(Intent.ACTION_SEND);
                                    i.setType(f.getName().endsWith(BackupCrypto.EXT) ? "application/octet-stream" : "application/zip");
                                    i.putExtra(Intent.EXTRA_STREAM, MediaProvider.uriFor(f));
                                    i.putExtra(Intent.EXTRA_SUBJECT, "نسخة احتياطية، كاشف اللصوص");
                                    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                                    startActivity(Intent.createChooser(i, "ابعت النسخة الاحتياطية"));
                                } catch (Throwable t) {
                                    Toast.makeText(SettingsActivity.this, "مفيش تطبيق يقدر يستقبل الملف", Toast.LENGTH_LONG).show();
                                }
                            }
                        });
                    }
                }).start();
    }

    private void hide(int id) {
        try {
            View v = findViewById(id);
            if (v != null) v.setVisibility(View.GONE);
        } catch (Throwable t) { }
    }

    private void updateAppLockText() {
        String locked = prefs.lockedApps();
        int n = 0;
        if (locked != null && locked.length() > 0) n = locked.split(",").length;
        txtAppLock.setText(n == 0 ? "لا توجد تطبيقات مختارة" : ("مقفل: " + Util.ar(n) + " تطبيق"));
    }

    private void updateBootInfo() {
        try {
            String last = Store.lastBoot(this);
            boolean unl = Store.unlocked(this);
            String state = prefs.autoStart() ? "مفعّل" : "مقفل";
            String when = last;
            String how = "";
            int bar = last.indexOf('|');
            if (bar > 0) {
                when = last.substring(0, bar).trim();
                String rest = last.substring(bar + 1);
                if (rest.contains("LOCKED_BOOT_COMPLETED")) how = "، أقلع قبل فتح الشاشة (Direct Boot)";
                else if (rest.contains("BOOT_COMPLETED")) how = "، أقلع بعد فتح الشاشة";
                else if (rest.contains("USER_UNLOCKED")) how = "، تزامن بعد فتح الشاشة";
                else if (rest.contains("MY_PACKAGE_REPLACED")) how = "، بعد تحديث التطبيق";
                else if (rest.contains("secret-code")) how = "، فُتح بالرمز السري";
            }
            txtBootInfo.setText(last.length() == 0
                    ? "آخر تشغيل تلقائي: لسه ما حصلش، الحالة: " + state
                    : "آخر تشغيل تلقائي: " + when + how + "\nالحالة: " + state
                      + (unl ? "" : " • الجهاز مقفل الآن"));
        } catch (Throwable t) { }
    }

    /** قسم في شاشة الإعدادات: عنوان + مجموعات عناصر (من، إلى). */
    private static final class Section {
        final String title; final int[][] ranges; boolean open;
        Section(String title, boolean open, int[]... ranges) {
            this.title = title; this.ranges = ranges; this.open = open;
        }
    }

    /**
     * تجميع الإعدادات في أقسام قابلة للفتح. الترتيب مبني على ترتيب العناصر في
     * التخطيط؛ لو التخطيط اتغيّر والعدد مش متوقع، بنسيب الشاشة زي ما هي بدل ما نكسرها.
     */
    private void sectionizeSettings() {
        android.view.ViewGroup root = (android.view.ViewGroup) findViewById(android.R.id.content);
        if (root == null || root.getChildCount() == 0) return;
        android.view.ViewGroup container = null;
        java.util.ArrayList<android.view.View> flat = new java.util.ArrayList<android.view.View>();
        collectSettingsChildren(root, flat);
        for (int i = 0; i < flat.size(); i++) {
            android.view.View v = flat.get(i);
            if (v instanceof android.widget.LinearLayout && ((android.view.ViewGroup) v).getChildCount() >= 39) {
                container = (android.view.ViewGroup) v;
                break;
            }
        }
        if (container == null) return;
        if (container.getChildCount() != 39) return;   // التخطيط اتغيّر: منلمسش حاجة

        final Section[] sections = new Section[] {
                new Section("الحماية والتسجيل", true, new int[]{2, 7}),
                new Section("الأمان والقفل", false, new int[]{8, 15}),
                new Section("التخزين والسجل", false, new int[]{16, 17}, new int[]{24, 26}),
                new Section("الخصوصية والشفافية", false, new int[]{18, 23}),
                new Section("الأدوات والتنبيهات", false, new int[]{27, 37})
        };

        for (int i = sections.length - 1; i >= 0; i--) {
            final Section sec = sections[i];
            int first = sec.ranges[0][0];
            TextView head = new TextView(this);
            head.setText((sec.open ? "▾ " : "▸ ") + sec.title);
            head.setTextSize(14);
            head.setTypeface(head.getTypeface(), android.graphics.Typeface.BOLD);
            head.setTextColor(android.graphics.Color.parseColor("#D4AF37"));
            head.setBackgroundResource(R.drawable.card);
            int pad = (int) (12 * getResources().getDisplayMetrics().density);
            head.setPadding(pad, pad, pad, pad);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = (int) (10 * getResources().getDisplayMetrics().density);
            head.setLayoutParams(lp);
            head.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    sec.open = !sec.open;
                    applySection(sec, (TextView) v);
                }
            });
            container.addView(head, first);
            // الفهرس اتزح، فبنعدّل كل الأقسام اللي بعده
            for (int k = 0; k < sections.length; k++) {
                if (k == i) continue;
                for (int r = 0; r < sections[k].ranges.length; r++) {
                    if (sections[k].ranges[r][0] >= first) {
                        sections[k].ranges[r][0]++;
                        sections[k].ranges[r][1]++;
                    }
                }
            }
            sec.ranges[0][0] = first;
            for (int r = 0; r < sec.ranges.length; r++) {
                if (r > 0) { sec.ranges[r][0]++; sec.ranges[r][1]++; }
            }
            applySection(sec, head);
        }
    }

    private void collectSettingsChildren(android.view.View v, java.util.List<android.view.View> out) {
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                android.view.View c = g.getChildAt(i);
                if (c instanceof android.widget.LinearLayout) {
                    android.view.ViewGroup cg = (android.view.ViewGroup) c;
                    if (cg.getChildCount() >= 39) { out.add(c); return; }
                }
                collectSettingsChildren(c, out);
            }
        }
    }

    private void applySection(Section sec, TextView head) {
        android.view.ViewGroup container = (android.view.ViewGroup) head.getParent();
        if (container == null) return;
        head.setText((sec.open ? "▾ " : "▸ ") + sec.title);
        for (int r = 0; r < sec.ranges.length; r++) {
            int from = sec.ranges[r][0], to = sec.ranges[r][1];
            for (int i = from; i <= to && i < container.getChildCount(); i++) {
                android.view.View c = container.getChildAt(i);
                if (c == head) continue;
                c.setVisibility(sec.open ? android.view.View.VISIBLE : android.view.View.GONE);
            }
        }
    }
}
