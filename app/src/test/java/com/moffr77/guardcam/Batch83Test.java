package com.moffr77.guardcam;

import android.app.Activity;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;

/** التقرير الأمني بفترة: يوم / أسبوع / شهر / كل الوقت. */
@RunWith(RobolectricTestRunner.class)
public class Batch83Test {

    private Attempt at(String id, long ts) {
        Attempt a = new Attempt();
        a.id = id;
        a.ts = ts;
        a.type = "unlock";
        a.status = "sent";
        return a;
    }

    @Test
    public void periodFiltersTheEvents() {
        long now = System.currentTimeMillis();
        long day = 24L * 60L * 60L * 1000L;
        List<Attempt> list = new ArrayList<Attempt>();
        list.add(at("today", now - 3600_000L));
        list.add(at("week", now - 3 * day));
        list.add(at("month", now - 20 * day));
        list.add(at("old", now - 200 * day));

        assertTrue(SecurityReport.build(list, now, 1).contains("إجمالي الأحداث: \u0661"));
        assertTrue(SecurityReport.build(list, now, 7).contains("إجمالي الأحداث: \u0662"));
        assertTrue(SecurityReport.build(list, now, 30).contains("إجمالي الأحداث: \u0663"));
        assertTrue(SecurityReport.build(list, now, 0).contains("إجمالي الأحداث: \u0664"));
    }

    @Test
    public void periodIsNamedInTheReport() {
        long now = System.currentTimeMillis();
        List<Attempt> list = new ArrayList<Attempt>();
        list.add(at("today", now - 3600_000L));
        assertTrue(SecurityReport.build(list, now, 1).contains("الفترة: آخر يوم"));
        assertTrue(SecurityReport.build(list, now, 7).contains("الفترة: آخر أسبوع"));
        assertTrue(SecurityReport.build(list, now, 30).contains("الفترة: آخر شهر"));
        assertFalse("كل الوقت مش بياخد سطر فترة",
                SecurityReport.build(list, now, 0).contains("الفترة:"));
        assertEquals("كل الوقت", SecurityReport.periodLabel(0));
    }

    @Test
    public void screenShowsFourPeriodsAndSaves() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setReportDays(7);
        Activity a = Robolectric.buildActivity(NotificationsActivity.class).setup().get();
        LinearLayout chips = (LinearLayout) a.findViewById(R.id.reportPeriodChips);
        assertNotNull(chips);
        assertEquals(4, chips.getChildCount());
        assertEquals("كل الوقت", ((TextView) chips.getChildAt(0)).getText().toString());
        assertEquals("آخر يوم", ((TextView) chips.getChildAt(1)).getText().toString());
        chips.getChildAt(3).performClick();
        assertEquals(30, new Prefs(RuntimeEnvironment.getApplication()).reportDays());
        p.setReportDays(0);
    }
}
