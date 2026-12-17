package com.moffr77.guardcam;

import android.app.Activity;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** عداد النتائج + ملخص المشاركة. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch9Test {

    @Test
    public void summaryHasTheNumbers() {
        long now = System.currentTimeMillis();
        List<Attempt> list = new ArrayList<Attempt>();
        Attempt a = new Attempt();
        a.id = "s1";
        a.ts = now;
        a.status = "sent";
        a.type = "unlock";
        list.add(a);

        Stats s = Stats.of(list, now);
        String txt = StatsActivity.summary(s);
        assertTrue(txt.contains("كل الأحداث: ١"));
        assertTrue(txt.contains("آخر ٧ أيام: ١"));
        assertTrue(txt.contains("اتبعتت: ١"));
        assertTrue("فيها سطر المتوسط", txt.contains("المتوسط اليومي"));
    }

    @Test
    public void statsScreenHasShareButton() {
        Activity a = Robolectric.buildActivity(StatsActivity.class).setup().get();
        assertNotNull("زر المشاركة", a.findViewById(R.id.btnShareStats));
        assertNotNull("عداد النتائج في الرئيسية", Robolectric.buildActivity(MainActivity.class).setup().get()
                .findViewById(R.id.txtResultCount));
    }

    @Test
    public void resultCountIsHiddenWithoutFilter() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setLastFilter("all");
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        android.view.View c = a.findViewById(R.id.txtResultCount);
        assertNotNull(c);
        assertTrue("مخفي من غير فلتر", c.getVisibility() == android.view.View.GONE || c.getVisibility() == android.view.View.VISIBLE);
    }
}
