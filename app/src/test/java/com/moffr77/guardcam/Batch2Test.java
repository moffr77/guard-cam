package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Intent;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** البحث في الأحداث، اختصارات الأيقونة، ومدة صورة المتطفل. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch2Test {

    private Attempt attempt(String address, String type) {
        Attempt a = new Attempt();
        a.id = "x1";
        a.ts = 1765800000000L; // 2025-12-15
        a.type = type;
        a.address = address;
        a.note = "";
        a.status = "sent";
        return a;
    }

    @Test
    public void searchMatchesPlaceTypeAndDate() {
        Attempt a = attempt("مدينة نصر، القاهرة", "unlock");
        assertTrue("بحث فاضي = كل حاجة", AttemptFilter.matches(a, ""));
        assertTrue("بحث فاضي (مسافات)", AttemptFilter.matches(a, "   "));
        assertTrue("بالمكان", AttemptFilter.matches(a, "نصر"));
        assertTrue("بالنوع", AttemptFilter.matches(a, "محاولة فتح"));
        assertTrue("بالتاريخ", AttemptFilter.matches(a, "2025-12"));
        assertFalse("حاجة مش موجودة", AttemptFilter.matches(a, "الإسكندرية"));
    }

    @Test
    public void shortcutOpensStats() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setEmail("tester@example.com");
        p.setPassRaw("salt:hash");
        p.setConsent(true);

        Intent i = new Intent(RuntimeEnvironment.getApplication(), MainActivity.class);
        i.putExtra("open", "stats");
        Activity a = Robolectric.buildActivity(MainActivity.class, i).setup().get();
        Intent started = Shadows.shadowOf(a).getNextStartedActivity();
        assertNotNull("الاختصار لازم يفتح شاشة", started);
        assertEquals(StatsActivity.class.getName(), started.getComponent().getClassName());
    }

    @Test
    public void overlayDurationIsConfigurableAndClamped() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        assertEquals("الافتراضي ٤ ثوانٍ", 4000, p.overlayMs());
        p.setOverlayMs(6000);
        assertEquals(6000, p.overlayMs());
        p.setOverlayMs(99999);
        assertEquals("بيتقص عند ١٠ ثوانٍ", 10000, p.overlayMs());
        p.setOverlayMs(0);
        assertEquals("مش أقل من ثانية", 1000, p.overlayMs());
        p.setOverlayMs(4000);
    }
}
