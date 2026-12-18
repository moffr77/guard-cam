package com.moffr77.guardcam;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;

import java.io.ByteArrayOutputStream;

/**
 * تحسين الصور المنخفضة الإضاءة من غير فلاش:
 * بنقيس متوسط السطوع، ولو الصورة ضلمة بنرفع الإضاءة والتباين شوية ونعيد الترميز.
 * الصورة الأصلية بتفضل زي ما هي لو التحسين فشل أو الصورة منوّرة أصلاً.
 */
public final class Light {

    private Light() { }

    /** متوسط السطوع 0..255. */
    public static int luma(byte[] jpeg) {
        Bitmap b = null;
        try {
            b = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.length);
            if (b == null) return -1;
            int stepX = Math.max(1, b.getWidth() / 24);
            int stepY = Math.max(1, b.getHeight() / 24);
            long sum = 0;
            int n = 0;
            for (int y = 0; y < b.getHeight(); y += stepY) {
                for (int x = 0; x < b.getWidth(); x += stepX) {
                    int p = b.getPixel(x, y);
                    int r = (p >> 16) & 0xFF, g = (p >> 8) & 0xFF, bl = p & 0xFF;
                    sum += (r * 299 + g * 587 + bl * 114) / 1000;
                    n++;
                }
            }
            return n == 0 ? -1 : (int) (sum / n);
        } catch (Throwable t) {
            return -1;
        } finally {
            try { if (b != null) b.recycle(); } catch (Throwable t) { }
        }
    }

    /** أوضح لقطة من مجموعة: أعلى سطوع. بيرجّع ٠ لو كلهم فشلوا في القياس. */
    public static int bestIndex(int[] lumas) {
        if (lumas == null || lumas.length == 0) return 0;
        int best = -1, idx = 0;
        for (int i = 0; i < lumas.length; i++) {
            if (lumas[i] > best) { best = lumas[i]; idx = i; }
        }
        return best < 0 ? 0 : idx;
    }

    /** لو الصورة ضلمة، بترجع نسخة أوضح. غير كده بترجع الأصل. */
    public static byte[] boost(byte[] jpeg) {
        int l = luma(jpeg);
        if (l < 0 || l >= 95) return jpeg;
        Bitmap src = null;
        Bitmap out = null;
        try {
            src = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.length);
            if (src == null) return jpeg;
            out = Bitmap.createBitmap(src.getWidth(), src.getHeight(), Bitmap.Config.ARGB_8888);
            // كل ما الصورة أضلم، كل ما الزيادة أكبر
            float gain = l < 45 ? 1.85f : (l < 70 ? 1.5f : 1.3f);
            float offset = l < 45 ? 34f : 18f;
            ColorMatrix cm = new ColorMatrix(new float[] {
                    gain, 0, 0, 0, offset,
                    0, gain, 0, 0, offset,
                    0, 0, gain, 0, offset,
                    0, 0, 0, 1, 0
            });
            Paint p = new Paint();
            p.setColorFilter(new ColorMatrixColorFilter(cm));
            new Canvas(out).drawBitmap(src, 0, 0, p);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            out.compress(Bitmap.CompressFormat.JPEG, 88, bos);
            byte[] res = bos.toByteArray();
            return res.length > 1000 ? res : jpeg;
        } catch (Throwable t) {
            return jpeg;
        } finally {
            try { if (src != null) src.recycle(); } catch (Throwable t) { }
            try { if (out != null) out.recycle(); } catch (Throwable t) { }
        }
    }
}
