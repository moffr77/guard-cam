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
import static org.junit.Assert.assertNotNull;

/** الفلتر بيفضل محفوظ زي ما اختاره المستخدم. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch47Test {

    @Test
    public void chosenFilterIsRemembered() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setNotifFilter("alerts");
        assertEquals("alerts", new Prefs(RuntimeEnvironment.getApplication()).notifFilter());
        Activity a = Robolectric.buildActivity(NotificationsActivity.class).setup().get();
        LinearLayout filters = (LinearLayout) a.findViewById(R.id.notifFilters);
        assertNotNull(filters);
        assertEquals(3, filters.getChildCount());
        LinearLayout sortBox = (LinearLayout) a.findViewById(R.id.notifSort);
        assertEquals("الأحدث أولًا", ((android.widget.TextView) sortBox.getChildAt(0)).getText().toString());
        p.setNotifFilter("all");
    }
}
