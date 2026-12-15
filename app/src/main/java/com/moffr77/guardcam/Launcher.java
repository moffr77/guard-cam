package com.moffr77.guardcam;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;

/** أيقونة التطبيق على الـactivity-alias، وبنضمن إنها ظاهرة دايمًا. */
public final class Launcher {
    public static final String NAME = "com.moffr77.guardcam.LauncherAlias";
    private Launcher() { }

    public static void ensureVisible(Context context) {
        try {
            context.getPackageManager().setComponentEnabledSetting(
                    new ComponentName(context, NAME),
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP);
        } catch (Throwable t) { }
    }
}
