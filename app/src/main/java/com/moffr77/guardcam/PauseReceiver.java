package com.moffr77.guardcam;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * إيقاف مؤقت للحماية (ساعة) من إشعار التطبيق أو من الإعدادات،
 * وبيرجع لوحده بعد المدة من غير ما المستخدم يفتكر.
 */
public class PauseReceiver extends BroadcastReceiver {
    public static final String ACTION_PAUSE = "com.moffr77.guardcam.PAUSE";
    public static final String ACTION_RESUME = "com.moffr77.guardcam.RESUME";
    public static final int MINUTES = 60;

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            Prefs p = new Prefs(context);
            String action = intent == null || intent.getAction() == null ? "" : intent.getAction();
            if (ACTION_RESUME.equals(action)) p.resumeNow();
            else p.pauseFor(p.pauseMinutes());
            Store.logBoot(context, ACTION_RESUME.equals(action) ? "resume" : "pause-" + p.pauseMinutes());
            try {
                // بس لو الخدمة شغالة — عشان ما نبدأهاش من غير ما المستخدم يطلب
                if (GuardService.RUNNING) {
                    Intent refresh = new Intent(context, GuardService.class);
                    refresh.setAction(GuardService.ACTION_REFRESH_NOTIF);
                    context.startService(refresh);
                }
            } catch (Throwable t) { }
        } catch (Throwable t) { }
    }
}
