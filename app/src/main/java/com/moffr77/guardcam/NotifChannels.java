package com.moffr77.guardcam;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.os.Build;

/**
 * نوع التنبيه (صوت/اهتزاز/صامت) — أندرويد بيثبّت إعدادات القناة أول مرة بتتعمل،
 * فبنستخدم قناة مختلفة لكل نوع عشان تغيير الإعداد يشتغل فعلًا من غير ما نروح لإعدادات النظام.
 */
public final class NotifChannels {

    public static final int SOUND = 0;
    public static final int VIBRATE = 1;
    public static final int SILENT = 2;

    private NotifChannels() { }

    public static String idFor(String base, int mode) {
        if (mode == VIBRATE) return base + "_v";
        if (mode == SILENT) return base + "_m";
        return base;
    }

    public static String label(int mode) {
        if (mode == VIBRATE) return "اهتزاز";
        if (mode == SILENT) return "صامت";
        return "صوت";
    }

    /** بيتأكد إن قناة النوع الحالي موجودة، وبيرجع الـid بتاعها. */
    public static String ensure(Context c, String base, String name, int mode) {
        String id = idFor(base, mode);
        if (Build.VERSION.SDK_INT < 26) return id;
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return id;
            if (nm.getNotificationChannel(id) != null) return id;
            int importance = mode == SILENT ? NotificationManager.IMPORTANCE_LOW : NotificationManager.IMPORTANCE_HIGH;
            NotificationChannel ch = new NotificationChannel(id, name + " (" + label(mode) + ")", importance);
            ch.setDescription("تنبيهات الحماية واللصوص");
            if (mode == SILENT) {
                ch.setSound(null, null);
                ch.enableVibration(false);
                ch.setShowBadge(true);
            } else if (mode == VIBRATE) {
                ch.setSound(null, null);
                ch.enableVibration(true);
            }
            nm.createNotificationChannel(ch);
        } catch (Throwable t) { }
        return id;
    }

    /** تحت أندرويد ٨: نفس الاختيار بيتطبق على الإشعار نفسه. */
    public static void applyDefaults(Notification.Builder b, int mode) {
        try {
            if (mode == SILENT) {
                // القناة الصامتة (أهمية منخفضة) هي اللي بتخلي الإشعار من غير صوت،
                // وده احتياط للنسخ القديمة اللي مفيهاش قنوات.
                b.setDefaults(0);
                b.setVibrate(new long[] { 0 });
            } else if (mode == VIBRATE) {
                b.setDefaults(Notification.DEFAULT_VIBRATE);
            } else {
                b.setDefaults(Notification.DEFAULT_SOUND | Notification.DEFAULT_VIBRATE);
            }
        } catch (Throwable t) { }
    }
}
