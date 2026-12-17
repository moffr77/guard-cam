package com.moffr77.guardcam;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

/**
 * إشعارات الأجهزة المرتبطة: بتتجمّع في إشعار واحد (نفس الـid) بدل ما تتكرر،
 * والضغط عليه بيفتح قايمة الأحداث.
 */
public final class PairNotifier {

    public static final String CHANNEL = "guardcam-pair";
    public static final int ID = 7101;

    private PairNotifier() { }

    public static boolean notificationsAllowed(Context c) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return false;
            if (Build.VERSION.SDK_INT >= 24) return nm.areNotificationsEnabled();
            return true;
        } catch (Throwable t) {
            return true;
        }
    }

    /** نص الإشعار: عدد المحاولات + وقت آخرها. */
    public static String text(List<Long> times, long now) {
        if (times == null || times.isEmpty()) return "";
        long last = times.get(times.size() - 1);
        String when = new SimpleDateFormat("HH:mm", Util.AR_LOCALE).format(new Date(last));
        if (times.size() == 1) return "محاولة فتح على جهازك التاني — آخرها " + when;
        return Util.ar(times.size()) + " محاولات على جهازك التاني — آخرها " + when;
    }

    /** بيعرض إشعار واحد مجمّع. بيرجع true لو اتعرض. */
    public static boolean show(Context c, List<Long> times) {
        if (times == null || times.isEmpty()) return false;
        if (!notificationsAllowed(c)) return false;
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return false;
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel ch = new NotificationChannel(CHANNEL, "أجهزة موثوقة", NotificationManager.IMPORTANCE_DEFAULT);
                ch.setDescription("تنبيهات المحاولات اللي بتحصل على الأجهزة المرتبطة");
                nm.createNotificationChannel(ch);
            }
            Intent open = new Intent(c, NotificationsActivity.class);
            open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
            PendingIntent pi = PendingIntent.getActivity(c, ID, open, flags);

            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(c, CHANNEL)
                    : new Notification.Builder(c);
            b.setSmallIcon(R.drawable.ic_notif)
                    .setContentTitle("كاشف اللصوص")
                    .setContentText(text(times, System.currentTimeMillis()))
                    .setContentIntent(pi)
                    .setAutoCancel(true)
                    .setOnlyAlertOnce(true);
            if (Build.VERSION.SDK_INT >= 21) b.setColor(0xFFD4AF37);
            nm.notify(ID, b.build());   // نفس الـid = بيستبدل نفسه
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static void clear(Context c) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.cancel(ID);
        } catch (Throwable t) { }
    }
}
