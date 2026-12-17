package com.moffr77.guardcam;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import java.io.ByteArrayOutputStream;

/**
 * جودة صور الأدلة: ٠ عالية (زي ما الكاميرا طلّعتها)، ١ متوسطة (إعادة ضغط ٧٨)،
 * ٢ موفّرة (نص الأبعاد + ضغط ٦٥). لو أي خطوة فشلت بيرجّع الأصل.
 */
public final class ImageQuality {

    public static final int HIGH = 0;
    public static final int MEDIUM = 1;
    public static final int SAVER = 2;

    private ImageQuality() { }

    public static String label(int level) {
        if (level == MEDIUM) return "متوسطة";
        if (level == SAVER) return "موفّرة";
        return "عالية";
    }

    public static byte[] apply(byte[] jpeg, int level) {
        if (jpeg == null || jpeg.length == 0 || level <= HIGH) return jpeg;
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            if (level >= SAVER) o.inSampleSize = 2;
            Bitmap b = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.length, o);
            if (b == null) return jpeg;
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            b.compress(Bitmap.CompressFormat.JPEG, level >= SAVER ? 65 : 78, out);
            b.recycle();
            byte[] res = out.toByteArray();
            return (res.length > 0 && res.length < jpeg.length) ? res : jpeg;
        } catch (Throwable t) {
            return jpeg;
        }
    }
}
