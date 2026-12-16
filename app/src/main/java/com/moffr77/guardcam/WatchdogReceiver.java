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
        Watchdog.runNow(context);
    }
}
