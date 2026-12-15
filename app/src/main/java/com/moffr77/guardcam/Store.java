package com.moffr77.guardcam;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.UserManager;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Map;

/**
 * كل التخزين (الإعدادات والصور والصوت والفيديو) في device-protected storage،
 * عشان التطبيق يشتغل بعد إعادة التشغيل قبل ما حد يفتح الشاشة (Direct Boot).
 */
public final class Store {
    public static final String ATTEMPTS_DIR = "attempts";
    public static final String ATTEMPTS_JSON = "attempts.json";
    public static final String PREFS_NAME = "guardcam";
    private static final String MIGRATED_KEY = "storageMigratedV3";
    private static final Object LOCK = new Object();

    private Store() { }

    /** الكونتكست المتاح قبل فتح الشاشة (API 24+)، وإلا الكونتكست العادي. */
    public static Context ctx(Context c) {
        if (c == null) return null;
        if (Build.VERSION.SDK_INT >= 24) {
            try {
                Context de = c.createDeviceProtectedStorageContext();
                if (de != null) return de;
            } catch (Throwable t) { }
        }
        return c;
    }

    public static File filesDir(Context c) {
        return ctx(c).getFilesDir();
    }

    public static File attemptsDir(Context c) {
        File d = new File(filesDir(c), ATTEMPTS_DIR);
        try { d.mkdirs(); } catch (Throwable t) { }
        return d;
    }

    public static SharedPreferences prefs(Context c) {
        return ctx(c).getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /** هل المستخدم فتح الشاشة بعد البوت؟ (لو لأ، إحنا في Direct Boot). */
    public static boolean unlocked(Context c) {
        try {
            if (Build.VERSION.SDK_INT < 24) return true;
            UserManager um = (UserManager) c.getSystemService(Context.USER_SERVICE);
            return um == null || um.isUserUnlocked();
        } catch (Throwable t) {
            return true;
        }
    }

    /**
     * نقل بيانات النسخ القديمة (2.2 وأقل) من التخزين المشفّر بمفتاح المستخدم
     * إلى التخزين المتاح قبل فتح الشاشة، عشان محدش يفقد إعداداته أو تسجيلاته.
     */
    public static void migrate(Context c) {
        if (c == null || Build.VERSION.SDK_INT < 24 || !unlocked(c)) return;
        synchronized (LOCK) {
            try {
                SharedPreferences de = prefs(c);
                if (de.getBoolean(MIGRATED_KEY, false)) return;

                File ceFiles = null;
                File deFiles = null;
                try { ceFiles = c.getFilesDir(); } catch (Throwable t) { }
                try { deFiles = ctx(c).getFilesDir(); } catch (Throwable t) { }

                if (ceFiles == null || deFiles == null
                        || ceFiles.getAbsolutePath().equals(deFiles.getAbsolutePath())) {
                    de.edit().putBoolean(MIGRATED_KEY, true).apply();
                    return;
                }

                // 1) ملفات التسجيلات (صور/صوت/فيديو)
                File deAtt = new File(deFiles, ATTEMPTS_DIR);
                deAtt.mkdirs();
                File[] old = new File(ceFiles, ATTEMPTS_DIR).listFiles();
                if (old != null) {
                    for (File f : old) {
                        File to = new File(deAtt, f.getName());
                        if (to.exists()) { f.delete(); continue; }
                        if (!f.renameTo(to)) {
                            copy(f, to);
                            f.delete();
                        }
                    }
                }

                // 2) فهرس التسجيلات، مع تصحيح المسارات
                File ceJson = new File(ceFiles, ATTEMPTS_JSON);
                File deJson = new File(deFiles, ATTEMPTS_JSON);
                if (ceJson.exists() && !deJson.exists()) {
                    String s = read(ceJson);
                    if (s != null) {
                        s = s.replace(ceFiles.getAbsolutePath(), deFiles.getAbsolutePath());
                        write(deJson, s);
                        ceJson.delete();
                    }
                }

                // 3) الإعدادات والإيميل وبصمة الشريحة وكلمة السر
                boolean copied = false;
                try {
                    SharedPreferences ce = c.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                    SharedPreferences.Editor ed = de.edit();
                    for (Map.Entry<String, ?> e : ce.getAll().entrySet()) {
                        String k = e.getKey();
                        if (k == null || de.contains(k)) continue;
                        Object v = e.getValue();
                        if (v instanceof Boolean) { ed.putBoolean(k, (Boolean) v); copied = true; }
                        else if (v instanceof String) { ed.putString(k, (String) v); copied = true; }
                        else if (v instanceof Integer) { ed.putInt(k, (Integer) v); copied = true; }
                        else if (v instanceof Long) { ed.putLong(k, (Long) v); copied = true; }
                        else if (v instanceof Float) { ed.putFloat(k, (Float) v); copied = true; }
                    }
                    ed.putBoolean(MIGRATED_KEY, true).apply();

                    if (copied) {
                        String want = ce.getString("email", null);
                        String got = de.getString("email", null);
                        if (want == null || want.equals(got)) ce.edit().clear().apply();
                    }
                } catch (Throwable t) {
                    de.edit().putBoolean(MIGRATED_KEY, true).apply();
                }
            } catch (Throwable t) { }
        }
    }

    private static void copy(File from, File to) {
        InputStream in = null;
        OutputStream out = null;
        try {
            in = new FileInputStream(from);
            out = new FileOutputStream(to);
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        } catch (Throwable t) {
        } finally {
            try { if (in != null) in.close(); } catch (Throwable t) { }
            try { if (out != null) out.close(); } catch (Throwable t) { }
        }
    }

    private static String read(File f) {
        try {
            byte[] buf = new byte[(int) f.length()];
            FileInputStream in = new FileInputStream(f);
            int n = in.read(buf);
            in.close();
            return new String(buf, 0, Math.max(n, 0), "UTF-8");
        } catch (Throwable t) {
            return null;
        }
    }

    private static void write(File f, String s) {
        try {
            FileOutputStream fos = new FileOutputStream(f);
            fos.write(s.getBytes("UTF-8"));
            fos.close();
        } catch (Throwable t) { }
    }

    /** نسجّل كل مرة التطبيق يقوم لوحده، عشان المستخدم يتأكد إنه شغال. */
    public static void logBoot(Context c, String action) {
        try {
            java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("dd/MM HH:mm", java.util.Locale.US);
            String line = f.format(new java.util.Date()) + " | " + action + " | unlocked=" + (unlocked(c) ? "1" : "0") + "\n";
            File log = new File(filesDir(c), "boot.log");
            String old = log.exists() ? read(log) : "";
            if (old == null) old = "";
            if (old.length() > 4000) old = old.substring(old.length() - 2000);
            write(log, old + line);
        } catch (Throwable t) { }
    }

    public static String lastBoot(Context c) {
        try {
            File log = new File(filesDir(c), "boot.log");
            if (!log.exists()) return "";
            String s = read(log);
            if (s == null) return "";
            String[] parts = s.split("\n");
            for (int i = parts.length - 1; i >= 0; i--) {
                if (parts[i].trim().length() > 0) return parts[i].trim();
            }
        } catch (Throwable t) { }
        return "";
    }

    /**
     * بعد أول فتح للشاشة: نعمل نسخة من الإعدادات في التخزين المشفّر العادي
     * (نسخة احتياطية للقراءة فقط؛ المصدر الأساسي يفضل في device-protected
     * عشان التطبيق يفضل شغال قبل فتح الشاشة).
     */
    public static void mirror(Context c) {
        if (c == null || Build.VERSION.SDK_INT < 24 || !unlocked(c)) return;
        try {
            Context de = ctx(c);
            String dePath = de.getFilesDir().getAbsolutePath();
            String cePath = c.getFilesDir().getAbsolutePath();
            if (dePath.equals(cePath)) return;
            SharedPreferences src = prefs(c);
            SharedPreferences dst = c.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            SharedPreferences.Editor ed = dst.edit();
            for (Map.Entry<String, ?> e : src.getAll().entrySet()) {
                String k = e.getKey();
                if (k == null) continue;
                Object v = e.getValue();
                if (v instanceof Boolean) ed.putBoolean(k, (Boolean) v);
                else if (v instanceof String) ed.putString(k, (String) v);
                else if (v instanceof Integer) ed.putInt(k, (Integer) v);
                else if (v instanceof Long) ed.putLong(k, (Long) v);
                else if (v instanceof Float) ed.putFloat(k, (Float) v);
            }
            ed.putBoolean("mirrorOfDeviceProtected", true).apply();
        } catch (Throwable t) { }
    }
}
