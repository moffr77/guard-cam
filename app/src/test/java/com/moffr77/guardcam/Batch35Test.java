package com.moffr77.guardcam;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** «شغّل الحرس الآن»: نفس مسار الإصلاح الذاتي. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch35Test {

    private Context ctx() { return RuntimeEnvironment.getApplication(); }

    @Test
    public void runNowDoesNothingWhenProtectionOff() {
        Prefs p = new Prefs(ctx());
        p.setEnabled(false);
        p.resumeNow();
        p.setWatchdogAt(0L);
        boolean was = GuardService.RUNNING;
        GuardService.RUNNING = false;
        try {
            assertFalse("الحماية متوقفة — مفيش إعادة تشغيل", Watchdog.runNow(ctx()));
            assertTrue("الوقت بيتسجّل برضه", new Prefs(ctx()).watchdogAt() > 0L);
        } finally {
            GuardService.RUNNING = was;
            p.setEnabled(false);
        }
    }

    @Test
    public void runNowRestartsWhenEnabledAndDown() {
        Prefs p = new Prefs(ctx());
        p.setConsent(true);
        p.setEnabled(true);
        p.resumeNow();
        boolean was = GuardService.RUNNING;
        GuardService.RUNNING = false;
        try {
            assertTrue("لازم يحاول يشغّلها", Watchdog.runNow(ctx()));
        } finally {
            GuardService.RUNNING = was;
            p.setEnabled(false);
        }
    }

    @Test
    public void runNowSkipsWhenAlreadyAlive() {
        Prefs p = new Prefs(ctx());
        p.setConsent(true);
        p.setEnabled(true);
        p.resumeNow();
        boolean was = GuardService.RUNNING;
        GuardService.RUNNING = true;
        try {
            assertFalse("شغالة — مفيش داعي لإعادة تشغيل", Watchdog.runNow(ctx()));
        } finally {
            GuardService.RUNNING = was;
            p.setEnabled(false);
        }
    }
}
