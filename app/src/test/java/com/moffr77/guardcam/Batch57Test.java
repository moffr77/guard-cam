package com.moffr77.guardcam;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** «امسح الأقدم من أسبوع»: بيمسح القديم المتبعت، ويسيب اللي لسه مااتبعتش. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch57Test {

    private Context ctx() { return RuntimeEnvironment.getApplication(); }

    private Attempt mk(String id, long ts, String status) {
        Attempt a = new Attempt();
        a.id = id;
        a.ts = ts;
        a.status = status;
        return a;
    }

    @Test
    public void oldSentEventsAreRemovedButUnsentStay() {
        AttemptStore.clear(ctx());
        long now = System.currentTimeMillis();
        long day = 24L * 60L * 60L * 1000L;

        AttemptStore.add(ctx(), mk("old-sent", now - 10 * day, "sent"));
        AttemptStore.add(ctx(), mk("old-unsent", now - 10 * day, "failed"));
        AttemptStore.add(ctx(), mk("new-sent", now - 1 * day, "sent"));

        int[] r = Cleanup.olderThan(ctx(), 7);
        assertEquals("اتمسح واحد", 1, r[0]);

        List<Attempt> left = AttemptStore.load(ctx());
        assertEquals("فاضل اتنين", 2, left.size());
        boolean hasUnsent = false, hasNew = false;
        for (Attempt a : left) {
            if ("old-unsent".equals(a.id)) hasUnsent = true;
            if ("new-sent".equals(a.id)) hasNew = true;
        }
        assertTrue("اللي مااتبعتش فضل", hasUnsent);
        assertTrue("الجديد فضل", hasNew);
        AttemptStore.clear(ctx());
    }

    @Test
    public void nothingOldMeansNoChange() {
        AttemptStore.clear(ctx());
        AttemptStore.add(ctx(), mk("fresh", System.currentTimeMillis(), "sent"));
        int[] r = Cleanup.olderThan(ctx(), 7);
        assertEquals(0, r[0]);
        AttemptStore.clear(ctx());
    }
}
