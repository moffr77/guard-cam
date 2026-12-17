package com.moffr77.guardcam;

import android.content.Context;

import org.json.JSONArray;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/** نسخة احتياطية: ZIP فيه events.json وكل الصور والفيديوهات والصوتيات، واسترجاعها. */
public final class Backup {
    private Backup() { }

    public static File create(Context c) throws Exception {
        return create(c, null);
    }

    /** نفس النسخة، ولو فيه كلمة سر بتتشفّر AES-256-GCM قبل ما تتكتب على القرص. */
    public static File create(Context c, String password) throws Exception {
        boolean enc = password != null && password.length() > 0;
        List<Attempt> list = AttemptStore.load(c);
        String stamp = new SimpleDateFormat("yyyy-MM-dd-HHmmss", Locale.US).format(new Date());
        File dir0 = Store.attemptsDir(c);
        String ext = enc ? BackupCrypto.EXT : ".zip";
        File out = new File(dir0, "guardcam-backup-" + stamp + ext);
        // نسختين في نفس الثانية: مانكتبش فوق بعض
        int n = 2;
        while (out.exists()) {
            out = new File(dir0, "guardcam-backup-" + stamp + "-" + n + ext);
            n++;
        }
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        FileOutputStream target = enc ? null : new FileOutputStream(out);
        java.io.OutputStream sink = enc ? (java.io.OutputStream) buffer : target;
        ZipOutputStream zip = new ZipOutputStream(sink);
        try {
            JSONArray arr = new JSONArray();
            for (Attempt a : list) arr.put(a.toJson());
            zip.putNextEntry(new ZipEntry("events.json"));
            zip.write(arr.toString().getBytes("UTF-8"));
            zip.closeEntry();

            for (Attempt a : list) {
                add(zip, a.photoPath);
                add(zip, a.photoBackPath);
                add(zip, a.photoPath2);
                add(zip, a.photoPath3);
                add(zip, a.videoPath);
                add(zip, a.audioPath);
            }
        } finally {
            zip.close();
        }
        if (enc) {
            byte[] plain = buffer.toByteArray();
            byte[] sealed = BackupCrypto.encrypt(plain, password);
            FileOutputStream fos = new FileOutputStream(out);
            fos.write(sealed);
            fos.flush();
            fos.close();
        }
        try { new Prefs(c).setLastBackupAt(System.currentTimeMillis()); } catch (Throwable t) { }
        return out;
    }


    /** سطر حالة النسخ لشاشة الإعدادات: آخر نسخة امتى، حجمها، ومشفرة ولا لأ. */
    public static String statusText(Context c) {
        File f = latest(c);
        if (f == null) {
            return "مفيش نسخة احتياطية لسه، اعمل واحدة عشان تقدر ترجع الأدلة لو الجهاز ضاع أو اتغير.";
        }
        String when = new SimpleDateFormat("dd/MM  HH:mm", Util.AR_LOCALE).format(new Date(f.lastModified()));
        long kb = Math.max(1L, f.length() / 1024L);
        String size = kb >= 1024 ? Util.ar(Math.round(kb / 1024f)) + " ميجا" : Util.ar(kb) + " كيلوبايت";
        String kind = f.getName().endsWith(BackupCrypto.EXT) ? "مشفرة بكلمة سر" : "عادية (من غير تشفير)";
        return "آخر نسخة: " + when + "، " + size + "، " + kind;
    }

    public static final long AUTO_EVERY_MS = 7L * 24L * 60L * 60L * 1000L;

    /** نسخة تلقائية كل أسبوع، بس لو فيه أحداث ومعملهاش قبل كده. */
    public static boolean shouldAutoBackup(Prefs p, int events, long now) {
        if (events <= 0) return false;
        long last = p.lastBackupAt();
        return last <= 0L || now - last > AUTO_EVERY_MS;
    }

    /** بيرجع أحدث ملف نسخة احتياطية موجود، أو null. */
    public static File latest(Context c) {
        try {
            File dir = Store.attemptsDir(c);
            File[] files = dir.listFiles();
            if (files == null) return null;
            File best = null;
            for (File f : files) {
                if (f == null || !f.isFile()) continue;
                String n = f.getName();
                if (!n.startsWith("guardcam-backup-")) continue;
                if (!n.endsWith(".zip") && !n.endsWith(BackupCrypto.EXT)) continue;
                if (best == null || f.lastModified() > best.lastModified()) best = f;
            }
            return best;
        } catch (Throwable t) {
            return null;
        }
    }

    /** استرجاع: بيقرا events.json ويرجّع الملفات، وبيتجاهل الأحداث المكررة. */
    public static int[] restore(Context c, InputStream in) throws Exception {
        return restore(c, in, null);
    }

    /** استرجاع بيدعم النسخة المشفرة: بيفك التشفير الأول لو الملف عليه علامة GCBK1. */
    public static int[] restore(Context c, InputStream in, String password) throws Exception {
        ByteArrayOutputStream all = new ByteArrayOutputStream();
        byte[] buf = new byte[16384];
        int n;
        while ((n = in.read(buf)) > 0) all.write(buf, 0, n);
        byte[] data = all.toByteArray();
        if (BackupCrypto.looksEncrypted(data)) {
            if (password == null || password.length() == 0) throw new IllegalStateException("النسخة دي محتاجة كلمة سر");
            data = BackupCrypto.decrypt(data, password);
        }
        return restoreZip(c, new java.io.ByteArrayInputStream(data));
    }

    private static int[] restoreZip(Context c, InputStream in) throws Exception {
        List<Attempt> existing = AttemptStore.load(c);
        Set<String> ids = new HashSet<String>();
        for (Attempt a : existing) ids.add(a.id);

        List<Attempt> added = new ArrayList<Attempt>();
        int files = 0;
        File dir = Store.attemptsDir(c);
        ZipInputStream zin = new ZipInputStream(in);
        ZipEntry e;
        while ((e = zin.getNextEntry()) != null) {
            if (e.isDirectory()) continue;
            String name = e.getName();
            if ("events.json".equals(name)) {
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                byte[] buf = new byte[16384];
                int n;
                while ((n = zin.read(buf)) > 0) bos.write(buf, 0, n);
                JSONArray arr = new JSONArray(new String(bos.toByteArray(), "UTF-8"));
                for (int i = 0; i < arr.length(); i++) {
                    Attempt a = Attempt.fromJson(arr.getJSONObject(i));
                    if (a == null || a.id == null || a.id.length() == 0) continue;
                    if (ids.contains(a.id)) continue;
                    ids.add(a.id);
                    added.add(a);
                }
            } else if (name.startsWith("media/")) {
                String base = name.substring(6);
                if (base.length() == 0 || base.contains("/") || base.contains("..")) continue;
                FileOutputStream fos = new FileOutputStream(new File(dir, base));
                byte[] buf = new byte[16384];
                int n;
                while ((n = zin.read(buf)) > 0) fos.write(buf, 0, n);
                fos.close();
                files++;
            }
        }
        zin.close();

        if (!added.isEmpty()) {
            List<Attempt> all = new ArrayList<Attempt>();
            all.addAll(added);
            all.addAll(existing);
            AttemptStore.replace(c, all);
        }
        return new int[] { added.size(), files };
    }

    private static void add(ZipOutputStream zip, String path) {
        if (path == null || path.length() == 0) return;
        try {
            File f = new File(path);
            if (!f.exists() || f.length() == 0) return;
            zip.putNextEntry(new ZipEntry("media/" + f.getName()));
            FileInputStream in = new FileInputStream(f);
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) zip.write(buf, 0, n);
            in.close();
            zip.closeEntry();
        } catch (Throwable t) { }
    }
}
