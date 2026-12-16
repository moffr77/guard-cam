package com.moffr77.guardcam;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** تنبيه «الطابور واقف»: متى ينبّه ومتى يسكت. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch44Test {

    private static final long MIN = 60000L;

    @Test
    public void warnsOnlyAfterAnHour() {
        long now = 1000000000L;
        assertFalse("لسه جديد", Queue.shouldWarnStuck(3, now - 10 * MIN, 0L, now));
        assertTrue("فات ساعة", Queue.shouldWarnStuck(3, now - 61 * MIN, 0L, now));
    }

    @Test
    public void staysQuietForSixHoursAfterWarning() {
        long now = 1000000000L;
        long oldest = now - 5 * 60 * MIN;
        assertFalse("نبّهنا قبل ساعة", Queue.shouldWarnStuck(2, oldest, now - 60 * MIN, now));
        assertTrue("فات ٦ ساعات", Queue.shouldWarnStuck(2, oldest, now - 7 * 60 * MIN, now));
    }

    @Test
    public void silentWhenQueueIsEmpty() {
        long now = 1000000000L;
        assertFalse(Queue.shouldWarnStuck(0, now - 10 * 60 * MIN, 0L, now));
        assertFalse(Queue.shouldWarnStuck(2, 0L, 0L, now));
    }

    @Test
    public void oldestPendingIsTracked() {
        Context c = RuntimeEnvironment.getApplication();
        AttemptStore.clear(c);
        assertEquals(0L, Queue.oldestPendingTs(c));

        Attempt old = new Attempt();
        old.id = "o1"; old.ts = 1000L; old.status = "failed"; old.nextAt = Long.MAX_VALUE;
        AttemptStore.add(c, old);
        Attempt done = new Attempt();
        done.id = "o2"; done.ts = 500L; done.status = "sent";
        AttemptStore.add(c, done);

        assertEquals("بيتجاهل اللي اتبعت", 1000L, Queue.oldestPendingTs(c));
        AttemptStore.clear(c);
    }
}
