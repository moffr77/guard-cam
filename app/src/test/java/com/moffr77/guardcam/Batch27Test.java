package com.moffr77.guardcam;

import android.content.Context;
import android.content.Intent;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** إشعار الرجوع بعد إعادة التشغيل + تصفير عدّاد الإشعارات. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch27Test {

    private Context ctx() {
        return RuntimeEnvironment.getApplication();
    }

    @Test
    public void bootReceiverSurvivesWithProtectionOn() {
        Prefs p = new Prefs(ctx());
        p.setEnabled(true);
        p.setConsent(true);
        p.setAutoStart(true);
        GuardService.RUNNING = false;

        BootReceiver r = new BootReceiver();
        r.onReceive(ctx(), new Intent(ctx(), BootReceiver.class).setAction(Intent.ACTION_BOOT_COMPLETED));
        assertTrue("الحماية لسه مفعّلة بعد إعادة التشغيل", new Prefs(ctx()).enabled());
        p.setEnabled(false);
    }

    @Test
    public void notificationWindowCanBeReset() {
        Prefs p = new Prefs(ctx());
        p.setNotifWindow(System.currentTimeMillis(), 3);
        assertTrue(p.notifWindowCount() > 0);
        p.setNotifWindow(0L, 0);
        assertFalse("اتصفّر", p.notifWindowCount() > 0);
    }
}
