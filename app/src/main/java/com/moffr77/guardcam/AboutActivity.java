package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.List;

/** حول التطبيق: النسخة، التخزين المستخدم، سياسة الخصوصية، والتواصل. */
public class AboutActivity extends Activity {

    public static final String PRIVACY_URL = "https://github.com/moffr77/guard-cam/blob/main/docs/privacy.md";
    public static final String CONTACT_EMAIL = "moffr77@gmail.com";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_about);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        ((TextView) findViewById(R.id.txtAboutVersion)).setText("النسخة " + Util.ar(BuildConfig.VERSION_NAME));
        ((TextView) findViewById(R.id.txtAboutStorage)).setText(storageText(this) + "\nآخر نشاط للحماية: " + lastActivity(this));

        findViewById(R.id.btnPrivacy).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                open(PRIVACY_URL);
            }
        });
        findViewById(R.id.btnCopyDiag).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    android.content.ClipboardManager cm =
                            (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                    cm.setPrimaryClip(android.content.ClipData.newPlainText("diag", diag(AboutActivity.this)));
                    Toast.makeText(AboutActivity.this, "اتنسخت معلومات التشخيص", Toast.LENGTH_SHORT).show();
                } catch (Throwable t) { }
            }
        });

        findViewById(R.id.btnContact).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                open("mailto:" + CONTACT_EMAIL + "?subject=" + Uri.encode("كاشف اللصوص، " + BuildConfig.VERSION_NAME));
            }
        });
        findViewById(R.id.btnReleases).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW,
                            android.net.Uri.parse("https://github.com/moffr77/guard-cam/releases")));
                } catch (Throwable t) {
                    Toast.makeText(AboutActivity.this, "مش قادر أفتح المتصفح", Toast.LENGTH_LONG).show();
                }
            }
        });

        findViewById(R.id.btnAboutBack).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });
    }

    /** ملخص تشخيصي نصي (نسخة التطبيق، الجهاز، الأندرويد، الأذونات، عدد الأحداث). */
    public static String diag(Activity a) {
        StringBuilder sb = new StringBuilder();
        sb.append("كاشف اللصوص ").append(Util.ar(BuildConfig.VERSION_NAME)).append('\n');
        sb.append("الجهاز: ").append(android.os.Build.MANUFACTURER).append(' ')
                .append(android.os.Build.MODEL).append('\n');
        sb.append("أندرويد: ").append(android.os.Build.VERSION.RELEASE)
                .append(" (SDK ").append(android.os.Build.VERSION.SDK_INT).append(")\n");
        sb.append("الحماية مفعّلة: ").append(new Prefs(a).enabled() ? "نعم" : "لا").append('\n');
        sb.append("الموافقة: ").append(new Prefs(a).consent() ? "نعم" : "لا").append('\n');
        String[] perms = { android.Manifest.permission.CAMERA,
                android.Manifest.permission.RECORD_AUDIO,
                android.Manifest.permission.ACCESS_FINE_LOCATION };
        String[] names = { "الكاميرا", "الميكروفون", "الموقع" };
        for (int i = 0; i < perms.length; i++) {
            boolean ok = a.checkSelfPermission(perms[i]) == android.content.pm.PackageManager.PERMISSION_GRANTED;
            sb.append(names[i]).append(": ").append(ok ? "ممنوحة" : "مرفوضة").append('\n');
        }
        sb.append("عدد الأحداث: ").append(AttemptStore.load(a).size()).append('\n');
        sb.append("التخزين: ").append(storageText(a));
        return sb.toString();
    }

    /** آخر نشاط مسجّل للحماية (تشغيل/إيقاف/إعادة تشغيل). */
    public static String lastActivity(Activity a) {
        try {
            String last = Store.lastBoot(a);
            if (last == null || last.trim().length() == 0) return "مفيش سجل بعد";
            return last.trim();
        } catch (Throwable t) {
            return "مفيش سجل بعد";
        }
    }

    /** «١٢ حدث • ٣.٤ ميجابايت على الجهاز». */
    public static String storageText(Activity a) {
        List<Attempt> list = AttemptStore.load(a);
        long bytes = 0L;
        for (Attempt x : list) bytes += size(x.photoPath) + size(x.photoBackPath)
                + size(x.videoPath) + size(x.audioPath);
        double mb = bytes / (1024.0 * 1024.0);
        return Util.ar(list.size()) + " حدث • " + Util.ar(String.format(java.util.Locale.US, "%.1f", mb)) + " ميجابايت على الجهاز";
    }

    private static long size(String path) {
        try {
            if (path == null || path.length() == 0) return 0L;
            File f = new File(path);
            return f.exists() ? f.length() : 0L;
        } catch (Throwable t) { return 0L; }
    }

    private void open(String url) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            Toast.makeText(this, "مفيش تطبيق يقدر يفتح اللينك ده", Toast.LENGTH_LONG).show();
        }
    }
}
