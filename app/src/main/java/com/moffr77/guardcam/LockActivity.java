package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;

/**
 * شاشة قفل التطبيق. لو كلمة المرور غلط: التطبيق بيصوّر اللي واقف قدام الجهاز
 * بالكاميرا الأمامية، وبيعرض صورته على الشاشة ٤ ثواني بالظبط (عشان يشوف نفسه ويعرف إنه اتصوّر)،
 * والصورة بتتحفظ وبتتبعت في نفس مسار صور الاختراق.
 */
public class LockActivity extends Activity {

    /** مدة عرض الصورة على الشاشة. */
    public static final long SHOW_MS = 4000;

    private View overlay;
    private ImageView shot;
    private TextView shotMsg;
    private int gateFails = 0;
    private long lockUntil = 0L;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private boolean capturing = false;
    private boolean bioRunning = false;
    private long lastShotAt = 0;

    private final Runnable hideOverlay = new Runnable() {
        public void run() {
            try {
                if (overlay != null) overlay.setVisibility(View.GONE);
                if (shot != null) shot.setImageDrawable(null);
            } catch (Throwable t) { }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lock);
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        final Prefs prefs = new Prefs(this);
        final String pkg = getIntent().getStringExtra("pkg");
        final EditText pass = (EditText) findViewById(R.id.edLockPass);
        TextView title = (TextView) findViewById(R.id.txtLockApp);

        buildOverlay();

        final boolean gate = getIntent().getBooleanExtra("gate", false);
        String name = pkg;
        try {
            name = getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(pkg, 0)).toString();
        } catch (Throwable t) { }
        title.setText(gate ? "كاشف اللصوص مقفل" : (name + " مقفل"));
        try {
            int fails = prefs.failCount();
            if (!gate && fails > 0) {
                TextView sub = new TextView(this);
                sub.setText("محاولة فاشلة رقم " + (fails + 1));
                sub.setTextSize(12);
                sub.setTextColor(0xFFFF8A95);
                sub.setGravity(android.view.Gravity.CENTER);
                sub.setPadding(0, 6, 0, 0);
                if (title.getParent() instanceof android.widget.LinearLayout) {
                    ((android.widget.LinearLayout) title.getParent()).addView(sub);
                }
            }
        } catch (Throwable t) { }

        findViewById(R.id.btnUnlock).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (Util.checkPassword(prefs, pass.getText().toString())) {
                    unlocked(prefs, gate);
                } else {
                    pass.setText("");
                    if (gate) {
                        // محاولة فتح التطبيق نفسه: مفيش تصوير ولا إرسال — بس عدّاد وقفل مؤقت
                        gateFails++;
                        if (gateFails >= 3) {
                            lockUntil = System.currentTimeMillis() + 30000L;
                            gateFails = 0;
                            Toast.makeText(LockActivity.this, "٣ محاولات غلط — استنى ٣٠ ثانية", Toast.LENGTH_LONG).show();
                            lockBtnFor(30000L);
                        } else {
                            Toast.makeText(LockActivity.this, "كلمة المرور غير صحيحة — فاضل "
                                    + Util.span(3 - gateFails, "محاولة", "محاولتين", "محاولات", "محاولة"),
                                    Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Toast.makeText(LockActivity.this, "كلمة المرور غير صحيحة", Toast.LENGTH_SHORT).show();
                        onWrongPassword();
                    }
                }
            }
        });
        Button bioBtn = (Button) findViewById(R.id.btnBio);
        boolean bioOn = prefs.bioUnlock() && Biometrics.available(this);
        if (bioBtn != null) {
            bioBtn.setVisibility(bioOn ? View.VISIBLE : View.GONE);
            bioBtn.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { startBiometric(prefs, gate); }
            });
        }
        if (bioOn) startBiometric(prefs, gate);

        findViewById(R.id.btnLockBack).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                goHome();
            }
        });
    }

    /** قفل زر الفتح مؤقتًا بعد محاولات غلط متكررة. */
    private void lockBtnFor(final long ms) {
        try {
            final View b = findViewById(R.id.btnUnlock);
            if (b == null) return;
            b.setEnabled(false);
            b.postDelayed(new Runnable() {
                public void run() {
                    try { b.setEnabled(true); } catch (Throwable t) { }
                }
            }, ms);
        } catch (Throwable t) { }
    }

    /** تصوير + عرض الصورة ٤ ثواني + حفظ وإرسال في نفس مسار صور الاختراق. */
    private void onWrongPassword() {
        long now = System.currentTimeMillis();
        if (capturing || now - lastShotAt < 1500) return;
        capturing = true;
        lastShotAt = now;
        new Thread(new Runnable() {
            public void run() {
                byte[] jpeg = null;
                try {
                    jpeg = CameraCapture.captureFront(LockActivity.this, 9000);
                } catch (Throwable t) {
                    jpeg = null;
                }
                if (jpeg == null) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            capturing = false;
                            if (shotMsg != null) shotMsg.setText("تعذّر تشغيل الكاميرا");
                        }
                    });
                    return;
                }
                final Bitmap bmp = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.length);
                saveAndSend(jpeg);
                runOnUiThread(new Runnable() {
                    public void run() {
                        capturing = false;
                        if (bmp == null || overlay == null) return;
                        if (shot != null) shot.setImageBitmap(bmp);
                        if (shotMsg != null) shotMsg.setText("📸 تم التصوير");
                        overlay.setVisibility(View.VISIBLE);
                        ui.removeCallbacks(hideOverlay);
                        ui.postDelayed(hideOverlay, new Prefs(LockActivity.this).overlayMs());
                    }
                });
            }
        }).start();
    }

    /** نفس مسار صور الاختراق: نفس المجلد ونفس السجل ونفس الإرسال. */
    private void saveAndSend(byte[] jpeg) {
        try {
            Attempt a = new Attempt();
            a.id = "a" + System.currentTimeMillis();
            a.ts = System.currentTimeMillis();
            a.type = "unlock";
            a.note = "كلمة مرور التطبيق غلط";
            a.status = "pending";
            File dir = Store.attemptsDir(this);
            File f = new File(dir, a.id + ".jpg");
            FileOutputStream out = new FileOutputStream(f);
            try { out.write(jpeg); } finally { out.close(); }
            a.photoPath = f.getAbsolutePath();
            try {
                a.battery = Device.batteryPct(this);
                a.wifi = Device.wifiName(this);
            } catch (Throwable t) { }
            AttemptStore.add(this, a);
            String err = Uploader.send(this, a);
            a.status = err == null ? "sent" : "failed";
            if (err != null) a.error = err;
            AttemptStore.update(this, a);
        } catch (Throwable t) { }
    }

    /** شاشة العرض بتتبني بالكود وبتتضاف فوق المحتوى، عشان مانلمسش تخطيط شاشة القفل. */
    private void buildOverlay() {
        try {
            FrameLayout box = new FrameLayout(this);
            box.setBackgroundColor(0xF2050506);
            shot = new ImageView(this);
            shot.setScaleType(ImageView.ScaleType.CENTER_CROP);
            box.addView(shot, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            shotMsg = new TextView(this);
            shotMsg.setText("📸 تم التصوير");
            shotMsg.setTextSize(16);
            shotMsg.setTextColor(0xFF1A0303);
            shotMsg.setTypeface(null, android.graphics.Typeface.BOLD);
            shotMsg.setPadding(40, 24, 40, 24);
            try { shotMsg.setBackgroundResource(R.drawable.chip_on); } catch (Throwable t) { }
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
            lp.gravity = android.view.Gravity.BOTTOM | android.view.Gravity.CENTER_HORIZONTAL;
            lp.bottomMargin = 110;
            box.addView(shotMsg, lp);
            box.setVisibility(View.GONE);
            addContentView(box, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            overlay = box;
        } catch (Throwable t) {
            overlay = null;
        }
    }

    private void goHome() {
        try {
            Intent home = new Intent(Intent.ACTION_MAIN);
            home.addCategory(Intent.CATEGORY_HOME);
            home.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(home);
        } catch (Throwable t) { }
        finish();
    }

    /** فتح ناجح — بالبصمة أو بكلمة المرور. */
    private void unlocked(Prefs prefs, boolean gate) {
        gateFails = 0;
        prefs.setUnlockAt(System.currentTimeMillis());
        if (gate) {
            Intent back = new Intent(this, MainActivity.class);
            back.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(back);
        }
        finish();
    }

    /** طلب البصمة. لو الجهاز مش داعم أو المستخدم لغى، كلمة المرور بديل. */
    private void startBiometric(final Prefs prefs, final boolean gate) {
        if (bioRunning) return;
        bioRunning = true;
        Biometrics.prompt(this, "فتح كاشف اللصوص", new Biometrics.Callback() {
            public void onSuccess() {
                bioRunning = false;
                unlocked(prefs, gate);
            }

            public void onFailed() {
                bioRunning = false;
            }
        });
    }

    @Override
    public void onBackPressed() {
        goHome();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        ui.removeCallbacks(hideOverlay);
    }
}
