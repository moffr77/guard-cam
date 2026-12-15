package com.moffr77.guardcam;

import android.app.admin.DevicePolicyManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;

/** «اقفل الجهاز الآن» من إشعار التطبيق (محتاج صلاحية مدير الجهاز). */
public class LockNowReceiver extends BroadcastReceiver {
    public static final String ACTION = "com.moffr77.guardcam.LOCK_NOW";

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            DevicePolicyManager dpm = (DevicePolicyManager) context.getSystemService(Context.DEVICE_POLICY_SERVICE);
            ComponentName cn = new ComponentName(context, AdminReceiver.class);
            if (dpm != null && dpm.isAdminActive(cn)) dpm.lockNow();
        } catch (Throwable t) { }
    }
}
