package com.moffr77.guardcam;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/** بيتنادى كل ربع ساعة من الـAlarmManager ويحاول يرجّع الحماية لو واقعة. */
public class WatchdogReceiver extends BroadcastReceiver {
    public static final String ACTION = "com.moffr77.guardcam.WATCHDOG";

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            Prefs p = new Prefs(context);
            p.setWatchdogAt(System.currentTimeMillis());
            try { Watchdog.schedule(context); } catch (Throwable t) { }
            if (!Watchdog.shouldRestart(p, GuardService.isAlive(context))) return;
            Intent svc = new Intent(context, GuardService.class);
            svc.setAction(GuardService.ACTION_START);
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(svc);
            else context.startService(svc);
            Store.logBoot(context, "watchdog-restart");
        } catch (Throwable t) {
            // مش قادرين نرجّعها من الخلفية — هنبلّغ المستخدم لما يفتح التطبيق (بانر الرئيسية)
        }
    }
}
