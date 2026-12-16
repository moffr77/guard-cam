package com.moffr77.guardcam;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** «آخر إرسال ناجح»: الحساب والصياغة. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch30Test {

    private Context ctx() { return RuntimeEnvironment.getApplication(); }

    @Test
    public void agoSpeaksArabic() {
        assertEquals("", Util.ago(0L));
        assertEquals("دلوقتي", Util.ago(System.currentTimeMillis()));
        assertTrue(Util.ago(System.currentTimeMillis() - 5 * 60000L).contains("دقايق"));
        assertTrue(Util.ago(System.currentTimeMillis() - 3 * 3600000L).contains("ساعات"));
        assertTrue(Util.ago(System.currentTimeMillis() - 2 * 86400000L).contains("يومين"));
    }

    @Test
    public void lastSentIgnoresPendingAndFailed() {
        AttemptStore.clear(ctx());
        long now = System.currentTimeMillis();

        Attempt failed = new Attempt();
        failed.id = "t1"; failed.ts = now - 1000; failed.status = "failed";
        AttemptStore.add(ctx(), failed);

        assertEquals("مفيش إرسال ناجح", 0L, AttemptStore.lastSentAt(ctx()));

        Attempt ok = new Attempt();
        ok.id = "t2"; ok.ts = now - 60000; ok.status = "sent";
        AttemptStore.add(ctx(), ok);
        assertEquals(ok.ts, AttemptStore.lastSentAt(ctx()));

        Attempt sms = new Attempt();
        sms.id = "t3"; sms.ts = now - 30000; sms.status = "sms";
        AttemptStore.add(ctx(), sms);
        assertEquals("الأحدث هو اللي بيظهر", sms.ts, AttemptStore.lastSentAt(ctx()));

        AttemptStore.clear(ctx());
    }
}
