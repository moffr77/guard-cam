package com.moffr77.guardcam;

import android.app.admin.DeviceAdminReceiver;
import android.content.Context;
import android.content.Intent;

public class AdminReceiver extends DeviceAdminReceiver {
    private static final long REPEAT_WINDOW_MS = 10L * 60L * 1000L;
    private static final int REPEAT_LIMIT = 10;

    /** يسجّل المحاولة الفاشلة ويرجّع عدد المحاولات في آخر ١٠ دقايق. */
    private int bumpFails(Prefs p) {
        long now = System.currentTimeMillis();
        StringBuilder sb = new StringBuilder();
        int n = 0;
        String old = p.failsLog();
        if (old != null && old.length() > 0) {
            String[] parts = old.split(",");
            for (int i = 0; i < parts.length; i++) {
                try {
                    long t = Long.parseLong(parts[i].trim());
                    if (now - t > REPEAT_WINDOW_MS || t > now) continue;
                    if (n > 0) sb.append(",");
                    sb.append(t);
                    n++;
                } catch (Throwable t) { }
            }
        }
        if (n > 0) sb.append(",");
        sb.append(now);
        n++;
        p.setFailsLog(sb.toString());
        return n;
    }

    @Override
    public void onPasswordFailed(Context context, Intent intent) {
        try {
            Prefs p = new Prefs(context);
            if (!p.enabled()) return;
            // start (or keep) the voice/video session from the very first failed attempt — بس لو الميزة مفعّلة
            if (Rules.recordSession(p)) {
                try {
                    Intent audio = new Intent(context, GuardService.class);
                    audio.setAction(GuardService.ACTION_AUDIO_START);
                    context.startService(audio);
                } catch (Throwable t) { }
            }
            int repeats = bumpFails(p);
            if (Rules.repeatAlert(p) && repeats >= REPEAT_LIMIT) {
                p.setFailsLog("");
                p.setFailCount(0);
                Intent rep = new Intent(context, GuardService.class);
                rep.setAction(GuardService.ACTION_CAPTURE);
                rep.putExtra("kind", "repeat");
                rep.putExtra("note", "محاولة فتح متكررة: " + Util.ar(repeats) + " محاولة في ١٠ دقائق");
                context.startService(rep);
                return;
            }

            int n = p.failCount() + 1;
            int threshold = Math.max(1, p.threshold());
            if (n < threshold) {
                p.setFailCount(n);
                return;
            }
            p.setFailCount(0);
            Intent svc = new Intent(context, GuardService.class);
            svc.setAction(GuardService.ACTION_CAPTURE);
            context.startService(svc);
        } catch (Throwable t) {
            try {
                Intent svc = new Intent(context, GuardService.class);
                svc.setAction(GuardService.ACTION_START);
                context.startForegroundService(svc);
            } catch (Throwable t2) { }
        }
    }

    @Override
    public void onPasswordSucceeded(Context context, Intent intent) {
        try { new Prefs(context).setFailCount(0); } catch (Throwable t) { }
        try {
            Intent audio = new Intent(context, GuardService.class);
            audio.setAction(GuardService.ACTION_AUDIO_STOP);
            context.startService(audio);
        } catch (Throwable t) { }
    }

    @Override
    public CharSequence onDisableRequested(Context context, Intent intent) {
        return "إذا ألغيت صلاحية مدير الجهاز فلن يتمكن كاشف اللصوص من رصد المحاولات الخاطئة، ويمكن إزالة التطبيق دون كلمة المرور. هل أنت متأكد؟";
    }

    @Override
    public void onDisabled(Context context, Intent intent) {
        try {
            Prefs p = new Prefs(context);
            p.setEnabled(false);
            context.stopService(new Intent(context, GuardService.class));
        } catch (Throwable t) { }
    }
}
