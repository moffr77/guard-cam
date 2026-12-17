package com.moffr77.guardcam;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.SystemClock;

/**
 * حرس الحماية: كل ربع ساعة بيفحص إذا الخدمة واقعة والحماية مفعّلة،
 * وبيحاول يشغّلها تاني. مهم على أجهزة سامسونج اللي بتقفل الخدمات في الخلفية.
 */
public final class Watchdog {
    public static final long INTERVAL_MS = 15L * 60L * 1000L;
    private static final int REQ = 77;

    private Watchdog() { }

    /** هل خدمة الحماية شغالة دلوقتي؟ */
    public static boolean isRunning(Context c) {
        try { return GuardService.isAlive(c); } catch (Throwable t) { return false; }
    }

    /** هل لازم نحاول نشغّل الحماية تاني؟ */
    public static boolean shouldRestart(Prefs p, boolean running) {
        return p.enabled() && p.consent() && !p.paused() && !running;
    }

    /** بيحاول يرجّع الحماية لو واقعة، وبيسجّل وقت التأكيد. بيرجّع true لو حاول يشغّلها. */
    public static boolean runNow(Context c) {
        try {
            Prefs p = new Prefs(c);
            p.setWatchdogAt(System.currentTimeMillis());
            try { schedule(c); } catch (Throwable t) { }
            // فحص المساحة مع كل دورة حراسة
            try { Health.storageAlert(c); } catch (Throwable t) { }
            if (!shouldRestart(p, GuardService.isAlive(c))) return false;
            Intent svc = new Intent(c, GuardService.class);
            svc.setAction(GuardService.ACTION_START);
            if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(svc);
            else c.startService(svc);
            Store.logBoot(c, "watchdog-restart");
            // الخدمة كانت واقفة ولازم المستخدم يعرف
            try { Health.serviceStoppedAlert(c); } catch (Throwable t) { }
            return true;
        } catch (Throwable t) {
            // مش قادرين نرجّعها من الخلفية — بانر الرئيسية بيبلّغ المستخدم
            return false;
        }
    }

    public static void schedule(Context c) {
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            am.setInexactRepeating(AlarmManager.ELAPSED_REALTIME,
                    SystemClock.elapsedRealtime() + INTERVAL_MS, INTERVAL_MS, pending(c));
        } catch (Throwable t) { }
    }

    public static void cancel(Context c) {
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am != null) am.cancel(pending(c));
        } catch (Throwable t) { }
    }

    private static PendingIntent pending(Context c) {
        Intent i = new Intent(c, WatchdogReceiver.class);
        i.setAction(WatchdogReceiver.ACTION);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(c, REQ, i, flags);
    }
}
