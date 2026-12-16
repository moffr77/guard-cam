package com.moffr77.guardcam;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/**
 * بيقوم التطبيق بعد إعادة تشغيل التليفون، سواء المستخدم فتح الشاشة أو لسه
 * على شاشة القفل (LOCKED_BOOT_COMPLETED في وضع Direct Boot).
 */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent == null || intent.getAction() == null ? "" : intent.getAction();
        try {
            // لو المستخدم فتح الشاشة: ننقل أي بيانات قديمة ونزامن، ونشغّل الخدمة.
            if (Intent.ACTION_USER_UNLOCKED.equals(action)
                    || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
                try { Store.migrate(context); } catch (Throwable t) { }
                try { Launcher.ensureVisible(context); } catch (Throwable t) { }
                try { Store.mirror(context); } catch (Throwable t) { }
            }

            Prefs p = new Prefs(context);
            boolean directBoot = Intent.ACTION_LOCKED_BOOT_COMPLETED.equals(action);
            Store.logBoot(context, action + (p.enabled() ? "" : " (الحماية غير مُفعّلة)"));

            if (!Rules.bootStart(p)) return;

            try { Watchdog.schedule(context); } catch (Throwable t) { }

            Intent svc = new Intent(context, GuardService.class);
            svc.setAction(GuardService.ACTION_START);
            try {
                if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(svc);
                else context.startService(svc);
                if (Intent.ACTION_BOOT_COMPLETED.equals(action)
                        || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) notifyBackOn(context);
            } catch (Throwable t) {
                // بعض الأجهزة بتمنع تشغيل خدمة الكاميرا/المايك من الخلفية قبل الفتح
                notifyOpenApp(context, directBoot);
            }
        } catch (Throwable t) { }
    }

    /** «الحماية رجعت شغالة بعد إعادة التشغيل» — تطمين إن كل حاجة تمام. */
    private void notifyBackOn(Context context) {
        try {
            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (Build.VERSION.SDK_INT >= 26) {
                nm.createNotificationChannel(new NotificationChannel(GuardService.CHANNEL_ID, "كاشف اللصوص", NotificationManager.IMPORTANCE_DEFAULT));
            }
            Intent open = new Intent(context, MainActivity.class);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
            PendingIntent pi = PendingIntent.getActivity(context, 12, open, flags);
            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(context, GuardService.CHANNEL_ID)
                    : new Notification.Builder(context);
            b.setContentTitle("الحماية رجعت شغالة")
                .setContentText("التطبيق شغال بعد إعادة تشغيل الجهاز")
                .setSmallIcon(android.R.drawable.ic_menu_camera)
                .setContentIntent(pi)
                .setAutoCancel(true);
            nm.notify(8000, b.build());
        } catch (Throwable t) { }
    }

    private void notifyOpenApp(Context context, boolean directBoot) {
        try {
            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (Build.VERSION.SDK_INT >= 26) {
                nm.createNotificationChannel(new NotificationChannel(GuardService.CHANNEL_ID, "كاشف اللصوص", NotificationManager.IMPORTANCE_HIGH));
            }
            Intent open = new Intent(context, MainActivity.class);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
            PendingIntent pi = PendingIntent.getActivity(context, 3, open, flags);
            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(context, GuardService.CHANNEL_ID)
                    : new Notification.Builder(context);
            b.setContentTitle("كاشف اللصوص مستني فتح الشاشة")
                .setContentText(directBoot
                        ? "التليفون اتقفل قبل ما الخدمة تقوم — افتح التطبيق مرة واحدة"
                        : "افتح التطبيق مرة واحدة بعد تشغيل التليفون")
                .setSmallIcon(android.R.drawable.ic_menu_camera)
                .setContentIntent(pi)
                .setAutoCancel(true);
            nm.notify(1003, b.build());
        } catch (Throwable t) { }
    }
}
