package com.moffr77.guardcam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

/** الدفعة ٦٩: أرقام عربية (٠١٢٣٤٥٦٧٨٩) في كل النصوص الظاهرة. */
@RunWith(RobolectricTestRunner.class)
public class Batch69Test {

    @Test
    public void digitsHelperWorks() {
        assertEquals("٢.٩.٧٤", Util.ar("2.9.74"));
        assertEquals("٣٤%", Util.ar("34%"));
        assertEquals("١٢٣٤٥٦٧٨٩٠", Util.ar("1234567890"));
        assertEquals("", Util.ar(null));
    }

    @Test
    public void datesShowArabicDigits() {
        String d = AttemptFilter.dateText(1766000000000L);
        assertFalse("التاريخ لازم بأرقام عربية: " + d, d.matches(".*[0-9].*"));
        assertTrue(d, d.matches(".*[٠-٩].*"));
    }

    @Test
    public void searchStillFindsByNumber() {
        Attempt a = new Attempt();
        a.id = "n-1";
        a.ts = 1766000000000L;
        a.type = "unlock";
        a.status = "sent";
        assertTrue("البحث بالرقم الإنجليزي يلاقي التاريخ العربي", AttemptFilter.matches(a, "2025"));
        assertTrue("والبحث بالرقم العربي كمان", AttemptFilter.matches(a, "٢٠٢٥"));
    }

    @Test
    public void statsScreenUsesArabicDigits() {
        Attempt a = new Attempt();
        a.id = "st-1";
        a.ts = System.currentTimeMillis();
        a.type = "unlock";
        a.status = "sent";
        AttemptStore.add(RuntimeEnvironment.getApplication(), a);
        StatsActivity act = Robolectric.buildActivity(StatsActivity.class).setup().get();
        TextView total = (TextView) act.findViewById(R.id.txtStatTotal);
        assertFalse("إجمالي الأحداث بأرقام عربية: " + total.getText(), String.valueOf(total.getText()).matches(".*[0-9].*"));
        AttemptStore.clear(RuntimeEnvironment.getApplication());
    }
}
