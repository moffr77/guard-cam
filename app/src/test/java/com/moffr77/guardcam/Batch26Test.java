package com.moffr77.guardcam;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** «شغالة من كام ساعة» في الشاشة الرئيسية. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch26Test {

    private Context ctx() {
        return RuntimeEnvironment.getApplication();
    }

    @Test
    public void enabledAtIsStored() {
        Prefs p = new Prefs(ctx());
        p.setEnabledAt(System.currentTimeMillis());
        assertTrue("الوقت اتسجل", new Prefs(ctx()).enabledAt() > 0);
        p.setEnabledAt(0L);
    }

    @Test
    public void uptimeLineShowsTheMailAndHowLong() {
        Prefs p = new Prefs(ctx());
        p.setEnabledAt(System.currentTimeMillis() - 3L * 60L * 60L * 1000L);
        String txt = MainActivity.uptimeLine(p, "tester@example.com");
        assertTrue("فيها البريد", txt.contains("tester@example.com"));
        assertTrue("وفيها المدة بصياغة عربية صح: " + txt, txt.contains("شغالة من ٣ ساعات"));
        p.setEnabledAt(0L);
    }

    @Test
    public void uptimeLineFallsBackToMailOnly() {
        Prefs p = new Prefs(ctx());
        p.setEnabledAt(0L);
        String txt = MainActivity.uptimeLine(p, "a@b.c");
        assertTrue(txt.contains("a@b.c"));
        assertFalse("مفيش مدة لو مفيش وقت", txt.contains("شغالة من"));
    }
}
