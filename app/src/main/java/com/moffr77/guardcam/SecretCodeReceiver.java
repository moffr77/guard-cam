package com.moffr77.guardcam;

import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.widget.Toast;

/**
 * الكود السري: لو الأيقونة مخفية، المستخدم بيتصل بـ *#*#4827369#*#*
 * فالأيقونة ترجع وتفتح شاشة كلمة السر.
 */
public class SecretCodeReceiver extends BroadcastReceiver {
    public static final String CODE = "4827369";

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            PackageManager pm = context.getPackageManager();
            pm.setComponentEnabledSetting(new ComponentName(context, Launcher.NAME),
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP);
            new Prefs(context).setIconHidden(false);
            Store.logBoot(context, "secret-code");

            Intent open = new Intent(context, MainActivity.class);
            open.putExtra("gate", true);
            open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(open);
            Toast.makeText(context, "عادت الأيقونة — أدخل كلمة المرور", Toast.LENGTH_LONG).show();
        } catch (Throwable t) { }
    }
}
