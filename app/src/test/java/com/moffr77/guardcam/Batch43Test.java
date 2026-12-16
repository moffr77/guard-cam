package com.moffr77.guardcam;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** سطر الإيقاف المؤقت + وقت آخر تنظيف. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch43Test {

    private Context ctx() { return RuntimeEnvironment.getApplication(); }

    @Test
    public void pauseLineReadsNaturally() {
        assertEquals("الحماية شغالة", Util.pauseLine(0));
        assertEquals("موقوفة مؤقتًا — فاضل دقيقتين", Util.pauseLine(2));
        assertEquals("موقوفة مؤقتًا — فاضل 15 دقيقة", Util.pauseLine(15));
        assertEquals("موقوفة مؤقتًا — فاضل 4 ساعات", Util.pauseLine(240));
    }

    @Test
    public void cleanupStampsItsTime() {
        Prefs p = new Prefs(ctx());
        p.setCleanupAt(0L);
        assertEquals(0L, p.cleanupAt());
        p.setAutoCleanup(true);
        Cleanup.run(ctx());
        assertTrue("وقت التنظيف اتسجّل", new Prefs(ctx()).cleanupAt() > 0L);
    }
}
