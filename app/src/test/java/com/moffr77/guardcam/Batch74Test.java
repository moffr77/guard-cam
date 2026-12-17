package com.moffr77.guardcam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

/** الدفعة ٧٤: ترتيب سجل الأحداث (الأحدث/الأقدم) من شريط الفلاتر. */
@RunWith(RobolectricTestRunner.class)
public class Batch74Test {

    private void seed(String id, long ts) {
        Attempt a = new Attempt();
        a.id = id;
        a.ts = ts;
        a.type = "unlock";
        a.status = "sent";
        AttemptStore.add(RuntimeEnvironment.getApplication(), a);
    }

    @Test
    public void logCanBeSortedOldestFirst() {
        AttemptStore.clear(RuntimeEnvironment.getApplication());
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setNotifFilter("all");
        p.setNotifOldest(false);
        seed("old", 1000L);
        seed("new", 5000L);

        NotificationsActivity act = Robolectric.buildActivity(NotificationsActivity.class).setup().get();
        LinearLayout bar = (LinearLayout) act.findViewById(R.id.notifSort);
        assertNotNull(bar);
        View sortChip = bar.getChildAt(0);
        assertEquals("الأحدث أولًا", String.valueOf(((TextView) sortChip).getText()));
        sortChip.performClick();
        assertTrue("بقى الأقدم أولًا", p.notifOldest());
        assertEquals("الأقدم أولًا", String.valueOf(((TextView) ((LinearLayout) act.findViewById(R.id.notifSort)).getChildAt(0)).getText()));
        p.setNotifOldest(false);
        AttemptStore.clear(RuntimeEnvironment.getApplication());
    }
    @Test
    public void securityReportHasNumbersAndNoLatinDigits() {
        AttemptStore.clear(RuntimeEnvironment.getApplication());
        seed("r1", 1000L);
        seed("r2", 5000L);
        String txt = SecurityReport.build(AttemptStore.load(RuntimeEnvironment.getApplication()),
                System.currentTimeMillis());
        assertTrue("فيه العنوان: " + txt, txt.contains("تقرير أمني"));
        assertTrue("فيه الإجمالي: " + txt, txt.contains("إجمالي الأحداث: ٢"));
        assertTrue("فيه قسم الأنواع", txt.contains("حسب النوع"));
        assertTrue("فيه آخر الأحداث", txt.contains("آخر الأحداث"));
        assertFalse("مفيش أرقام إنجليزية: " + txt, txt.matches("(?s).*[0-9].*"));
        AttemptStore.clear(RuntimeEnvironment.getApplication());
    }

    @Test
    public void securityReportHandlesEmptyLog() {
        AttemptStore.clear(RuntimeEnvironment.getApplication());
        String txt = SecurityReport.build(AttemptStore.load(RuntimeEnvironment.getApplication()),
                System.currentTimeMillis());
        assertTrue("بيقول مفيش أحداث: " + txt, txt.contains("مفيش أحداث"));
    }
}
