package com.moffr77.guardcam;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** فحص التحديث: فشل المحاولة مايقفلش الباب، ومفيش رقم إصدار قديم بيتعرض كأنه الأحدث. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch51Test {

    private Context ctx() { return RuntimeEnvironment.getApplication(); }

    @Test
    public void failedCheckRetriesSoonerThanSuccess() {
        assertTrue("إعادة المحاولة بعد نص ساعة أقل من فاصل الفحص الناجح",
                UpdateCheck.RETRY_AFTER_FAIL_MS < UpdateCheck.EVERY_MS);
        assertEquals(30L * 60L * 1000L, UpdateCheck.RETRY_AFTER_FAIL_MS);
    }

    @Test
    public void neverCheckedSaysSo() {
        Prefs p = new Prefs(ctx());
        p.setUpdateAt(0L);
        p.setUpdateTry(0L);
        assertEquals("لسه ما اتعملش", UpdateCheck.statusLine(new Prefs(ctx())));
    }

    @Test
    public void staleOldVersionIsNotShownAsLatest() {
        // ده اللي حصل على تليفون محمد: رقم إصدار قديم متخزّن من فحص قديم
        Prefs p = new Prefs(ctx());
        p.setUpdate("v2.9.102", "https://github.com/moffr77/guard-cam/releases/tag/v2.9.102");
        p.setUpdateAt(System.currentTimeMillis() - 60L * 60L * 1000L);
        String line = UpdateCheck.statusLine(new Prefs(ctx()));
        assertTrue("مش بنعرض رقم قديم كأنه الأحدث: " + line, line.contains("إنت على أحدث نسخة"));
        assertTrue("بنعرض الإصدار المثبّت: " + line, line.contains(Util.ar(BuildConfig.VERSION_NAME)));
        assertTrue("من غير الرقم القديم: " + line, !line.contains("2.9.102") && !line.contains("٢٫٩٫١٠٢"));
        assertTrue("فيه وقت آخر فحص: " + line, line.contains("آخر فحص"));
    }

    @Test
    public void newerStoredVersionIsShownAsUpdate() {
        Prefs p = new Prefs(ctx());
        p.setUpdate("v99.0.0", "https://github.com/moffr77/guard-cam/releases/tag/v99.0.0");
        p.setUpdateAt(System.currentTimeMillis() - 5L * 60L * 1000L);
        String line = UpdateCheck.statusLine(new Prefs(ctx()));
        assertTrue("لازم يقول فيه نسخة أحدث: " + line, line.contains("فيه نسخة أحدث"));
        assertTrue("بالأرقام العربية-الهندية: " + line, line.contains(Util.ar("v99.0.0")));
    }

    @Test
    public void failedAttemptDoesNotFakeTheCheckTime() {
        Prefs p = new Prefs(ctx());
        long real = System.currentTimeMillis() - 3L * 60L * 60L * 1000L;
        p.setUpdateAt(real);
        p.setUpdateTry(System.currentTimeMillis());
        assertEquals("updateAt بتاع آخر فحص ناجح مايتغيّرش", real, new Prefs(ctx()).updateAt());
        assertTrue("محاولة فاشلة مسجّلة", new Prefs(ctx()).updateTry() > 0L);
        assertTrue("الفاصل بعد الفشل نص ساعة", UpdateCheck.RETRY_AFTER_FAIL_MS < UpdateCheck.EVERY_MS);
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
