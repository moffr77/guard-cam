package com.moffr77.guardcam;

import android.app.Activity;
import android.widget.LinearLayout;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** فلتر شاشة التنبيهات + سطر النهاردة في الإحصائيات. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch46Test {

    private Attempt mk(String id, String type) {
        Attempt a = new Attempt();
        a.id = id;
        a.type = type;
        a.ts = System.currentTimeMillis();
        a.status = "sent";
        return a;
    }

    @Test
    public void filterSplitsAttemptsFromAlerts() {
        Attempt unlock = mk("u", "unlock");
        Attempt sim = mk("s", "sim");
        Attempt locate = mk("l", "locate");
        Attempt battery = mk("b", "battery");

        assertTrue(NotificationsActivity.matches("all", unlock));
        assertTrue(NotificationsActivity.matches("attempts", unlock));
        assertTrue(NotificationsActivity.matches("attempts", sim));
        assertFalse(NotificationsActivity.matches("attempts", locate));
        assertTrue(NotificationsActivity.matches("alerts", locate));
        assertTrue(NotificationsActivity.matches("alerts", battery));
        assertFalse(NotificationsActivity.matches("alerts", unlock));
    }

    @Test
    public void screenBuildsFiltersAndList() {
        AttemptStore.clear(RuntimeEnvironment.getApplication());
        AttemptStore.add(RuntimeEnvironment.getApplication(), mk("x1", "unlock"));
        Activity a = Robolectric.buildActivity(NotificationsActivity.class).setup().get();
        LinearLayout filters = (LinearLayout) a.findViewById(R.id.notifFilters);
        assertNotNull(filters);
        assertEquals("3 شرائح فرز", 3, filters.getChildCount());
        LinearLayout sortBox = (LinearLayout) a.findViewById(R.id.notifSort);
        assertNotNull(sortBox);
        assertEquals("شريحة ترتيب واحدة", 1, sortBox.getChildCount());
        assertEquals("الأحدث أولًا", ((android.widget.TextView) sortBox.getChildAt(0)).getText().toString());
        LinearLayout list = (LinearLayout) a.findViewById(R.id.notifList);
        assertEquals("الحدث ظاهر", 1, list.getChildCount());
        AttemptStore.clear(RuntimeEnvironment.getApplication());
    }

    @Test
    public void statsScreenShowsTodayLine() {
        Activity a = Robolectric.buildActivity(StatsActivity.class).setup().get();
        android.widget.TextView t = (android.widget.TextView) a.findViewById(R.id.txtStatToday);
        assertNotNull(t);
        assertTrue("فيه النهاردة", t.getText().toString().contains("النهاردة"));
    }
}
