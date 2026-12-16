package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** الحد الأقصى مايحذفش أحداث لسه مااتبعتتش + CSV عربي + «عرض المزيد». */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch15Test {

    private Context ctx() {
        return RuntimeEnvironment.getApplication();
    }

    @Test
    public void trimmingKeepsUnsentEvents() {
        Context c = ctx();
        AttemptStore.clear(c);

        // حدث قديم لسه مااتبعتش — لازم يفضل
        Attempt pending = new Attempt();
        pending.id = "old-pending";
        pending.ts = System.currentTimeMillis() - 100000L;
        pending.status = "pending";
        pending.type = "unlock";
        AttemptStore.add(c, pending);

        for (int i = 0; i < Cleanup.MAX_EVENTS + 5; i++) {
            Attempt a = new Attempt();
            a.id = "f" + i;
            a.ts = System.currentTimeMillis() + i;
            a.status = "sent";
            a.type = "unlock";
            AttemptStore.add(c, a);
        }

        List<Attempt> list = AttemptStore.load(c);
        boolean kept = false;
        for (Attempt a : list) if ("old-pending".equals(a.id)) kept = true;
        assertTrue("الحدث اللي لسه مااتبعتش فضل", kept);
        assertTrue("العدد اتقصّر", list.size() <= Cleanup.MAX_EVENTS + 1);
    }

    @Test
    public void csvStatusIsArabic() {
        Attempt a = new Attempt();
        a.id = "c1";
        a.ts = System.currentTimeMillis();
        a.type = "unlock";
        a.status = "sent";
        List<Attempt> list = new java.util.ArrayList<Attempt>();
        list.add(a);
        String csv = Csv.build(list);
        assertTrue("الحالة بالعربي", csv.contains("اتبعت"));
        assertTrue("مفيش sent", !csv.contains(",sent,"));
    }

    @Test
    public void logHasShowMoreButton() {
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        assertNotNull("زر عرض المزيد", a.findViewById(R.id.btnMoreEvents));
        assertEquals("مخفي لما مفيش أحداث كتير", android.view.View.GONE, a.findViewById(R.id.btnMoreEvents).getVisibility());
    }
}
