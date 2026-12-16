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

/** حرس الحماية: إمتى يعيد التشغيل وإمتى يسيب. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch25Test {

    private Context ctx() {
        return RuntimeEnvironment.getApplication();
    }

    @Test
    public void restartsOnlyWhenNeeded() {
        Prefs p = new Prefs(ctx());
        p.setConsent(true);
        p.setEnabled(true);
        p.resumeNow();

        assertTrue("مفعّلة والخدمة واقعة", Watchdog.shouldRestart(p, false));
        assertFalse("الخدمة شغالة", Watchdog.shouldRestart(p, true));

        p.pauseFor(30);
        assertFalse("موقوفة مؤقتًا", Watchdog.shouldRestart(p, false));
        p.resumeNow();

        p.setConsent(false);
        assertFalse("من غير موافقة", Watchdog.shouldRestart(p, false));
        p.setConsent(true);

        p.setEnabled(false);
        assertFalse("الحماية مقفولة", Watchdog.shouldRestart(p, false));
    }

    @Test
    public void scheduleAndCancelDoNotCrash() {
        Watchdog.schedule(ctx());
        Watchdog.cancel(ctx());
    }

    @Test
    public void receiverDoesNothingWhenProtectionIsOff() {
        Prefs p = new Prefs(ctx());
        p.setEnabled(false);
        GuardService.RUNNING = false;
        WatchdogReceiver r = new WatchdogReceiver();
        r.onReceive(ctx(), new Intent(ctx(), WatchdogReceiver.class).setAction(WatchdogReceiver.ACTION));
        assertFalse("لسه مقفولة", new Prefs(ctx()).enabled());
    }
}
