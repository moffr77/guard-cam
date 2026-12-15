package com.moffr77.guardcam;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            Prefs p = new Prefs(context);
            if (!p.enabled()) return;
            Intent svc = new Intent(context, GuardService.class);
            svc.setAction(GuardService.ACTION_START);
            try {
                if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(svc);
                else context.startService(svc);
            } catch (Throwable t) {
                notifyOpenApp(context);
            }
        } catch (Throwable t) { }
    }

    private void notifyOpenApp(Context context) {
        try {
            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (Build.VERSION.SDK_INT >= 26) {
                nm.createNotificationChannel(new NotificationChannel(GuardService.CHANNEL_ID, "حارس الكاميرا", NotificationManager.IMPORTANCE_HIGH));
            }
            Intent open = new Intent(context, MainActivity.class);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
            PendingIntent pi = PendingIntent.getActivity(context, 3, open, flags);
            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(context, GuardService.CHANNEL_ID)
                    : new Notification.Builder(context);
            b.setContentTitle("حارس الكاميرا محتاج يشتغل")
                .setContentText("افتح التطبيق مرة واحدة بعد تشغيل التليفون")
                .setSmallIcon(android.R.drawable.ic_menu_camera)
                .setContentIntent(pi)
                .setAutoCancel(true);
            nm.notify(1003, b.build());
        } catch (Throwable t) { }
    }
}
