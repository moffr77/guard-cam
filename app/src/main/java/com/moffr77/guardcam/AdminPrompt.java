package com.moffr77.guardcam;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.DialogInterface;
import android.content.Intent;

/** ديالوج توضيحي قبل طلب صلاحية مدير الجهاز: ليه محتاجينها بالظبط. */
public final class AdminPrompt {
    public static final String WHY = "عشان محدش يقدر يلغي تثبيت التطبيق ويوقف الحماية.";

    private AdminPrompt() { }

    public static void show(final Activity a) {
        try {
            new AlertDialog.Builder(a)
                    .setTitle("مدير الجهاز — ليه؟")
                    .setMessage(WHY)
                    .setPositiveButton("موافق", new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, int w) { launch(a); }
                    })
                    .setNegativeButton("مش دلوقتي", null)
                    .show();
        } catch (Throwable t) { }
    }

    private static void launch(Activity a) {
        try {
            ComponentName cn = new ComponentName(a, AdminReceiver.class);
            Intent i = new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
            i.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, cn);
            i.putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, WHY);
            a.startActivity(i);
        } catch (Throwable t) { }
    }
}
