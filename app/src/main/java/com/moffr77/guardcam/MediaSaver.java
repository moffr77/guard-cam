package com.moffr77.guardcam;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.OutputStream;

/** Saves a captured file into the phone gallery (Pictures / Movies / Music). */
public final class MediaSaver {
    private MediaSaver() { }

    public static boolean save(Context ctx, File file) {
        if (file == null || !file.exists()) return false;
        String name = file.getName();
        boolean image = name.endsWith(".jpg");
        boolean video = name.endsWith(".mp4");
        String mime = image ? "image/jpeg" : video ? "video/mp4" : "audio/mp4";
        try {
            ContentResolver cr = ctx.getContentResolver();
            ContentValues v = new ContentValues();
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, "kashef-" + name);
            v.put(MediaStore.MediaColumns.MIME_TYPE, mime);
            Uri collection;
            if (Build.VERSION.SDK_INT >= 29) {
                String rel = image ? Environment.DIRECTORY_PICTURES : video ? Environment.DIRECTORY_MOVIES : Environment.DIRECTORY_MUSIC;
                v.put(MediaStore.MediaColumns.RELATIVE_PATH, rel + "/كاشف اللصوص");
                collection = image ? MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                        : video ? MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                        : MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
                v.put(MediaStore.MediaColumns.IS_PENDING, 1);
                Uri uri = cr.insert(collection, v);
                if (uri == null) return false;
                OutputStream os = cr.openOutputStream(uri);
                copy(file, os);
                v.clear();
                v.put(MediaStore.MediaColumns.IS_PENDING, 0);
                cr.update(uri, v, null, null);
                return true;
            }
            File dir = new File(Environment.getExternalStoragePublicDirectory(
                    image ? Environment.DIRECTORY_PICTURES : video ? Environment.DIRECTORY_MOVIES : Environment.DIRECTORY_MUSIC), "كاشف اللصوص");
            if (!dir.exists()) dir.mkdirs();
            File out = new File(dir, name);
            FileOutputStream fos = new FileOutputStream(out);
            copy(file, fos);
            android.media.MediaScannerConnection.scanFile(ctx, new String[] { out.getAbsolutePath() }, new String[] { mime }, null);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private static void copy(File in, OutputStream os) throws Exception {
        FileInputStream fis = new FileInputStream(in);
        byte[] buf = new byte[8192];
        int n;
        while ((n = fis.read(buf)) > 0) os.write(buf, 0, n);
        fis.close();
        os.flush();
        os.close();
    }
}
