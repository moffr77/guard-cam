package com.moffr77.guardcam;

import android.app.Activity;
import android.view.View;
import android.widget.Button;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** زر الإيقاف المؤقت السريع + تعطيل صف البصمة بدون قفل التطبيق. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch49Test {

    @Test
    public void quickPauseButtonExistsAndHidesWhenOff() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setEnabled(false);
        p.resumeNow();
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Button b = (Button) a.findViewById(R.id.btnPauseQuick);
        assertNotNull("الزر موجود في الشاشة", b);
        assertTrue("مخفي والحماية متوقفة", b.getVisibility() == View.GONE);
    }

    @Test
    public void quickPauseUsesChosenDuration() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setPauseMinutes(15);
        p.resumeNow();
        p.pauseFor(p.pauseMinutes());
        int left = new Prefs(RuntimeEnvironment.getApplication()).pauseMinutesLeft();
        assertTrue("اتوقف ١٥ دقيقة", left >= 14 && left <= 15);
        p.resumeNow();
        p.setPauseMinutes(60);
        assertEquals("رجع شغال", 0, new Prefs(RuntimeEnvironment.getApplication()).pauseMinutesLeft());
    }

    @Test
    public void bioRowIsDimmedWithoutAppGate() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setAppGate(false);
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        View row = a.findViewById(R.id.rowBio);
        assertNotNull(row);
        assertEquals("الصف باهت", 0.45f, row.getAlpha(), 0.01f);
        p.setAppGate(true);
        Activity b = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        assertEquals("الصف واضح لما القفل مفعّل", 1f, b.findViewById(R.id.rowBio).getAlpha(), 0.01f);
        p.setAppGate(false);
    }
}
