package com.moffr77.guardcam;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import static org.junit.Assert.*;

/** تنبيه «الموقع مش متاح» لما الإعدادات بتطلب موقع ومفيش إحداثيات. */
@RunWith(RobolectricTestRunner.class)
public class Batch79Test {

    @Test
    public void locMissingSurvivesStore() throws Exception {
        Attempt a = new Attempt();
        a.id = "lm1";
        a.ts = 1000L;
        a.locMissing = true;
        Attempt back = Attempt.fromJson(a.toJson());
        assertTrue("العلم بيتحفظ", back.locMissing);
        assertFalse("ومش بيقلب hasLoc", back.hasLoc);
    }

    @Test
    public void eventLineSaysLocationMissing() {
        Attempt a = new Attempt();
        a.id = "lm2";
        a.ts = 1000L;
        a.type = "unlock";
        a.status = "sent";
        a.photoPath = "/tmp/x.jpg";
        a.locMissing = true;
        String line = NotificationsActivity.detailForPublic(a).replace('\u00A0', ' ');
        assertTrue("السطر بيقول الموقع مش متاح: " + line, line.contains("الموقع مش متاح"));
        a.locMissing = false;
        a.hasLoc = true;
        String line2 = NotificationsActivity.detailForPublic(a).replace('\u00A0', ' ');
        assertFalse("لما فيه موقع مفيش التنبيه", line2.contains("الموقع مش متاح"));
        assertTrue(line2.contains("موقع"));
    }

    @Test
    public void securityReportCallsOutEventsWithoutLocation() {
        Attempt a = new Attempt();
        a.id = "lm3";
        a.ts = System.currentTimeMillis();
        a.type = "unlock";
        a.status = "sent";
        a.locMissing = true;
        java.util.List<Attempt> list = new java.util.ArrayList<Attempt>();
        list.add(a);
        String txt = SecurityReport.build(list, System.currentTimeMillis());
        assertTrue("التقرير بيذكر الأحداث من غير موقع: " + txt, txt.contains("أحداث من غير موقع: \u0661"));
    }
}
