package com.moffr77.guardcam;

import android.app.admin.DeviceAdminReceiver;
import android.content.Context;
import android.content.Intent;

public class AdminReceiver extends DeviceAdminReceiver {

    @Override
    public void onPasswordFailed(Context context, Intent intent) {
        try {
            Prefs p = new Prefs(context);
            if (!p.enabled()) return;
            // start (or keep) the voice recording session from the very first failed attempt
            try {
                Intent audio = new Intent(context, GuardService.class);
                audio.setAction(GuardService.ACTION_AUDIO_START);
                context.startService(audio);
            } catch (Throwable t) { }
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
        return "لو ألغيت صلاحية مدير الجهاز، كاشف اللصوص مش هيقدر يراقب المحاولات الغلط، والتطبيق ممكن يتشال من غير كلمة السر. متأكد؟";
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
