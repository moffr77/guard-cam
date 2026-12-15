package com.moffr77.guardcam;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** التنظيف التلقائي: بيحذف القديم وبيسيب اللي لسه في الطابور. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class CleanupTest {

    private static final long DAY = 24L * 60L * 60L * 1000L;

    private Attempt seed(Context c, long ageMs, String status) throws Exception {
        Attempt a = new Attempt();
        a.id = "a" + ageMs + status;
        a.ts = System.currentTimeMillis() - ageMs;
        a.type = "unlock";
        a.status = status;
        File f = new File(Store.attemptsDir(c), a.id + ".jpg");
        FileOutputStream fos = new FileOutputStream(f);
        fos.write(new byte[2048]);
        fos.close();
        a.photoPath = f.getAbsolutePath();
        AttemptStore.add(c, a);
        return a;
    }

    @Test
    public void removesOldButKeepsQueuedAndRecent() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        AttemptStore.clear(c);

        Attempt oldSent = seed(c, 60 * DAY, "sent");
        Attempt oldPending = seed(c, 40 * DAY, "pending");
        seed(c, 2 * DAY, "pending");
        seed(c, 1 * DAY, "sent");

        int[] r = Cleanup.runNow(c, 30, 300);
        assertEquals("اتنين قديمين", 2, r[0]);
        assertTrue("الكيلوبايت اتحسبت", r[1] >= 0);

        List<Attempt> left = AttemptStore.load(c);
        assertEquals("فضل حدثين", 2, left.size());
        for (Attempt a : left) {
            assertFalse("القديم البعيد اتشال", oldSent.id.equals(a.id));
            assertFalse("المعلّق القديم (أكتر من ٧ أيام) اتشال", oldPending.id.equals(a.id));
        }
        assertFalse("ملف الصورة القديمة اتمسح", new File(oldSent.photoPath).exists());
    }

    @Test
    public void respectsTheEventCap() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        AttemptStore.clear(c);
        for (int i = 0; i < 6; i++) seed(c, (long) i * 1000L, "sent");

        int[] r = Cleanup.runNow(c, 90, 3);
        assertEquals("اتمسح ٣", 3, r[0]);
        assertEquals("فضل ٣", 3, AttemptStore.load(c).size());
    }

    @Test
    public void doesNothingWhenAutoCleanupIsOff() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        AttemptStore.clear(c);
        seed(c, 400 * DAY, "sent");
        Prefs p = new Prefs(c);
        p.setAutoCleanup(false);
        int[] r = Cleanup.run(c);
        assertEquals(0, r[0]);
        assertEquals(1, AttemptStore.load(c).size());
        p.setAutoCleanup(true);
    }
}
