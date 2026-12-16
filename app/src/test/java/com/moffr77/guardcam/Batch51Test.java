package com.moffr77.guardcam;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** فحص التحديث: فشل المحاولة مايقفلش الباب ٦ ساعات. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch51Test {

    private Context ctx() { return RuntimeEnvironment.getApplication(); }

    @Test
    public void failedCheckRetriesSoonerThanSuccess() {
        assertTrue("إعادة المحاولة بعد نص ساعة أقل من ٦ ساعات",
                UpdateCheck.RETRY_AFTER_FAIL_MS < UpdateCheck.EVERY_MS);
        assertEquals(30L * 60L * 1000L, UpdateCheck.RETRY_AFTER_FAIL_MS);
    }

    @Test
    public void storedVersionIsUsedForTheBanner() {
        Prefs p = new Prefs(ctx());
        p.setUpdate("v9.9.9", "https://github.com/moffr77/guard-cam/releases/tag/v9.9.9");
        assertTrue("بانر النسخة الأحدث", UpdateCheck.isNewer(new Prefs(ctx()).updateTag(), BuildConfig.VERSION_NAME));
        p.setUpdate("", "");
        assertEquals("", new Prefs(ctx()).updateTag());
    }
}
