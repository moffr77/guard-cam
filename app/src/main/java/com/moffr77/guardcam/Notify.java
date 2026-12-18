package com.moffr77.guardcam;

import android.content.Context;

/** سياسة الإشعارات: لما المحاولات تتكرر بسرعة، بنبعت إشعار واحد مجمّع بدل زحمة إشعارات. */
public final class Notify {

    public static final int MAX_PER_WINDOW = 3;
    public static final long WINDOW_MS = 10L * 60L * 1000L;

    /** post: إشعار عادي، summary: إشعار مجمّع (بيتحدّث مكانه)، silent: محفوظ للتوافق بس مش بنستخدمه. */
    public enum Kind { POST, SUMMARY, SILENT }

    private Notify() { }

    /** صورة التطبيق الكاملة بالألوان: هي اللي بتظهر جوه جسم الإشعار. */
    public static android.graphics.Bitmap large(Context c) {
        try {
            return android.graphics.BitmapFactory.decodeResource(c.getResources(), R.drawable.notif_large);
        } catch (Throwable t) {
            return null;
        }
    }

    /**
     * @param count       عدد المحاولات في النافذة الحالية
     * @param windowStart بداية النافذة (0 يعني مفيش نافذة)
     * @param now         الوقت الحالي
     */
    public static Kind decide(int count, long windowStart, long now) {
        boolean fresh = windowStart <= 0L || now - windowStart > WINDOW_MS;
        if (fresh) return Kind.POST;
        if (count < MAX_PER_WINDOW) return Kind.POST;
        // أبدًا مش بنسكت: الملخص بيتحدّث في نفس مكانه، عشان محاولة سرقة حقيقية توصل دايمًا
        return Kind.SUMMARY;
    }
}
