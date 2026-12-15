package com.moffr77.guardcam;

import android.app.Activity;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** إحصائيات الشهر اللي فات + بانر الإيقاف المؤقت. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch6Test {

    private Attempt at(long ts) {
        Attempt a = new Attempt();
        a.id = "b" + ts;
        a.ts = ts;
        a.status = "sent";
        a.type = "unlock";
        return a;
    }

    @Test
    public void countsPreviousMonthAndAverage() {
        long now = System.currentTimeMillis();
        long day = 24L * 60L * 60L * 1000L;
        List<Attempt> list = new ArrayList<Attempt>();
        list.add(at(now - 1 * day));
        list.add(at(now - 40 * day));
        list.add(at(now - 35 * day));

        Stats s = Stats.of(list, now);
        assertEquals(3, s.total);
        assertEquals("اتنين الشهر اللي فات", 2, s.prevMonth);
        assertTrue("المتوسط اليومي محسوب", s.perDay > 0);
    }

    @Test
    public void pausedBannerAppearsAndResumes() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.resumeNow();
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        View banner = a.findViewById(R.id.bannerPaused);
        assertNotNull("بانر الإيقاف", banner);
        assertEquals("مخفي وهو شغال", View.GONE, banner.getVisibility());

        p.pauseFor(30);
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        banner = a.findViewById(R.id.bannerPaused);
        assertEquals("ظاهر وقت الإيقاف", View.VISIBLE, banner.getVisibility());
        assertTrue("مكتوب فيه الوقت", ((android.widget.TextView) banner).getText().toString().contains("دقيقة"));

        banner.performClick();
        assertTrue("الدوس بيرجّع الحماية", !new Prefs(a).paused());
        p.resumeNow();
    }

    @Test
    public void statsScreenShowsTheNewLine() {
        Activity a = Robolectric.buildActivity(StatsActivity.class).setup().get();
        android.widget.TextView t = (android.widget.TextView) a.findViewById(R.id.txtStatPrev);
        assertNotNull(t);
        assertTrue(t.getText().toString().contains("الشهر اللي فات"));
    }
}
