package com.moffr77.guardcam;

import android.app.admin.DevicePolicyManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;

/** «اقفل الجهاز الآن» من إشعار التطبيق (محتاج صلاحية مدير الجهاز). */
public class LockNowReceiver extends BroadcastReceiver {
    public static final String ACTION = "com.moffr77.guardcam.LOCK_NOW";

    /** لو مدير الجهاز مش مفعّل: إشعار يشرح ويودّي للتطبيق بدل ما الزرار يبقى من غير نتيجة. */
    private void notifyNeedAdmin(Context context) {
        try {
            android.app.NotificationManager nm =
                    (android.app.NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                nm.createNotificationChannel(new android.app.NotificationChannel(
                        GuardService.CHANNEL_ID, "كاشف اللصوص", android.app.NotificationManager.IMPORTANCE_HIGH));
            }
            Intent open = new Intent(context, MainActivity.class);
            int flags = android.app.PendingIntent.FLAG_UPDATE_CURRENT;
            if (android.os.Build.VERSION.SDK_INT >= 23) flags |= android.app.PendingIntent.FLAG_IMMUTABLE;
            android.app.PendingIntent pi = android.app.PendingIntent.getActivity(context, 24, open, flags);
            android.app.Notification.Builder b = android.os.Build.VERSION.SDK_INT >= 26
                    ? new android.app.Notification.Builder(context, GuardService.CHANNEL_ID)
                    : new android.app.Notification.Builder(context);
            b.setContentTitle("مش قادر أقفل الجهاز")
                    .setContentText("محتاج تفعّل «مدير الجهاز» الأول — اضغط وافتح التطبيق والصلاحيات")
                    .setSmallIcon(android.R.drawable.ic_menu_camera)
                    .setContentIntent(pi)
                    .setAutoCancel(true);
            nm.notify(8004, b.build());
        } catch (Throwable t) { }
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            DevicePolicyManager dpm = (DevicePolicyManager) context.getSystemService(Context.DEVICE_POLICY_SERVICE);
            ComponentName cn = new ComponentName(context, AdminReceiver.class);
            if (dpm != null && dpm.isAdminActive(cn)) {
                dpm.lockNow();
            } else {
                notifyNeedAdmin(context);
            }
        } catch (Throwable t) { }
    }
}
