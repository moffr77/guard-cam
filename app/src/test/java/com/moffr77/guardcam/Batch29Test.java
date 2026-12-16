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

/** علامة الخدمة الداخلية + وقت آخر تأكيد من الحرس. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch29Test {

    private Context ctx() { return RuntimeEnvironment.getApplication(); }

    @Test
    public void isAliveFollowsTheRunningFlag() {
        boolean was = GuardService.RUNNING;
        try {
            GuardService.RUNNING = false;
            assertFalse("مش شغالة", GuardService.isAlive(ctx()));
            GuardService.RUNNING = true;
            assertTrue("شغالة — العلامة الداخلية كفاية حتى لو الإشعار مش ظاهر", GuardService.isAlive(ctx()));
        } finally {
            GuardService.RUNNING = was;
        }
    }

    @Test
    public void watchdogStampsItsLastCheck() {
        Prefs p = new Prefs(ctx());
        p.setEnabled(false);
        p.setWatchdogAt(0L);
        new WatchdogReceiver().onReceive(ctx(), new Intent(WatchdogReceiver.ACTION));
        assertTrue("الوقت اتسجّل حتى لو الخدمة مش محتاجة إعادة تشغيل", new Prefs(ctx()).watchdogAt() > 0L);
    }
}
