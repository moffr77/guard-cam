package com.moffr77.guardcam;

import android.content.Context;

import org.json.JSONArray;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** نسخة احتياطية: ZIP فيه events.json وكل الصور والفيديوهات والصوتيات. */
public final class Backup {
    private Backup() { }

    public static File create(Context c) throws Exception {
        List<Attempt> list = AttemptStore.load(c);
        String stamp = new SimpleDateFormat("yyyy-MM-dd-HHmm", Locale.US).format(new Date());
        File out = new File(Store.attemptsDir(c), "guardcam-backup-" + stamp + ".zip");
        ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(out));
        try {
            JSONArray arr = new JSONArray();
            for (Attempt a : list) arr.put(a.toJson());
            zip.putNextEntry(new ZipEntry("events.json"));
            zip.write(arr.toString().getBytes("UTF-8"));
            zip.closeEntry();

            for (Attempt a : list) {
                add(zip, a.photoPath);
                add(zip, a.photoBackPath);
                add(zip, a.videoPath);
                add(zip, a.audioPath);
            }
        } finally {
            zip.close();
        }
        return out;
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
