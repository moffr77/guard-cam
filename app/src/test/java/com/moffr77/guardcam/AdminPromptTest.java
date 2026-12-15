package com.moffr77.guardcam;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.admin.DevicePolicyManager;
import android.content.Intent;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlertDialog;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** قبل شاشة النظام لازم ديالوج يشرح ليه محتاجين مدير الجهاز. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class AdminPromptTest {

    @Test
    public void explainsWhyBeforeSystemScreen() {
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        AdminPrompt.show(a);

        AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
        assertNotNull("الديالوج لازم يظهر", d);
        String msg = String.valueOf(Shadows.shadowOf(d).getMessage());
        assertTrue("السبب مكتوب", msg.contains("محدش يقدر يلغي تثبيت التطبيق"));
        assertNotNull("زر موافق", d.getButton(AlertDialog.BUTTON_POSITIVE));
        assertNotNull("زر مش دلوقتي", d.getButton(AlertDialog.BUTTON_NEGATIVE));

        d.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        Intent started = Shadows.shadowOf(a).getNextStartedActivity();
        assertNotNull("شاشة مدير الجهاز بتفتح بعد الموافقة", started);
        assertEquals(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN, started.getAction());
    }
}
