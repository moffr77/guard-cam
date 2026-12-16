package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** سياسة الإشعارات المجمّعة + معلومات التشخيص. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch19Test {

    private static final long MIN = 60L * 1000L;

    private Context ctx() {
        return RuntimeEnvironment.getApplication();
    }

    @Test
    public void notificationPolicyGroupsRepeats() {
        long now = System.currentTimeMillis();
        assertEquals("أول محاولة", Notify.Kind.POST, Notify.decide(1, 0L, now));
        assertEquals("التانية", Notify.Kind.POST, Notify.decide(2, now - MIN, now));
        assertEquals("التالتة = ملخص", Notify.Kind.SUMMARY, Notify.decide(3, now - MIN, now));
        assertEquals("بعد كده سكوت", Notify.Kind.SILENT, Notify.decide(4, now - MIN, now));
        assertEquals("نافذة جديدة", Notify.Kind.POST, Notify.decide(1, now - 20 * MIN, now));
    }

    @Test
    public void windowCountersPersist() {
        Prefs p = new Prefs(ctx());
        long now = System.currentTimeMillis();
        p.setNotifWindow(now, 2);
        assertEquals(2, p.notifWindowCount());
        assertEquals(now, p.notifWindowStart());
        p.setNotifWindow(0L, 0);
    }

    @Test
    public void diagnosticsContainTheBasics() {
        Activity a = Robolectric.buildActivity(AboutActivity.class).setup().get();
        String d = AboutActivity.diag(a);
        assertTrue("فيها النسخة", d.contains(BuildConfig.VERSION_NAME));
        assertTrue("فيها الأندرويد", d.contains("أندرويد"));
        assertTrue("فيها الكاميرا", d.contains("الكاميرا"));
        assertTrue("فيها عدد الأحداث", d.contains("عدد الأحداث"));
    }

    @Test
    public void aboutHasCopyDiagButton() {
        Activity a = Robolectric.buildActivity(AboutActivity.class).setup().get();
        assertNotNull("زر نسخ التشخيص", a.findViewById(R.id.btnCopyDiag));
    }
}
