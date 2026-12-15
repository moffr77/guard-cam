package com.moffr77.guardcam;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.view.Surface;
import android.view.WindowManager;

import java.io.ByteArrayOutputStream;

/**
 * دوران الصور: الكاميرا بترجّع الصورة بدوران المستشعر، فلازم نلفّها
 * للوضع اللي التليفون ماسك بيه عشان تطلع مظبوطة مش مايلة ٩٠ درجة.
 */
public final class Rotation {
    private Rotation() { }

    /** الزاوية المطلوبة بالدرجات (0/90/180/270). */
    public static int degrees(int sensorOrientation, int deviceRotationDegrees, boolean front) {
        int d;
        if (front) d = (sensorOrientation + deviceRotationDegrees) % 360;
        else d = (sensorOrientation - deviceRotationDegrees + 360) % 360;
        d = ((d % 360) + 360) % 360;
        return (d / 90) * 90;
    }

    /** دوران الشاشة الحالي بالدرجات. */
    public static int deviceDegrees(Context ctx) {
        try {
            WindowManager wm = (WindowManager) ctx.getSystemService(Context.WINDOW_SERVICE);
            switch (wm.getDefaultDisplay().getRotation()) {
                case Surface.ROTATION_90: return 90;
                case Surface.ROTATION_180: return 180;
                case Surface.ROTATION_270: return 270;
                default: return 0;
            }
        } catch (Throwable t) {
            return 0;
        }
    }

    /** بيلفّ صورة JPEG ويرجّعها JPEG تاني. لو الزاوية صفر بيرجّع الأصل. */
    public static byte[] fixJpeg(byte[] jpeg, int degrees) {
        if (jpeg == null || jpeg.length == 0 || degrees % 360 == 0) return jpeg;
        try {
            Bitmap src = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.length);
            if (src == null) return jpeg;
            Matrix m = new Matrix();
            m.postRotate(degrees);
            Bitmap out = Bitmap.createBitmap(src, 0, 0, src.getWidth(), src.getHeight(), m, true);
            if (out != src) src.recycle();
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            out.compress(Bitmap.CompressFormat.JPEG, 88, bos);
            out.recycle();
            byte[] res = bos.toByteArray();
            return res.length > 1000 ? res : jpeg;
        } catch (Throwable t) {
            return jpeg;
        }
    }
}
