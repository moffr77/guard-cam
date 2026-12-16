package com.moffr77.guardcam;

import android.app.Activity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** «اعرض الكل» لما الفلتر يفضي + عدد المميزات + رسالة الإحصائيات الفاضية. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch56Test {

    @Test
    public void emptyFilterOffersShowAll() {
        AttemptStore.clear(RuntimeEnvironment.getApplication());
        Attempt a = new Attempt();
        a.id = "f1";
        a.type = "unlock";
        a.ts = System.currentTimeMillis();
        a.status = "sent";
        AttemptStore.add(RuntimeEnvironment.getApplication(), a);

        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setNotifFilter("alerts"); // مفيش تنبيهات نظام — القائمة هتفضى
        Activity act = Robolectric.buildActivity(NotificationsActivity.class).setup().get();
        TextView empty = (TextView) act.findViewById(R.id.txtNotifEmpty);
        assertNotNull(empty);
        assertTrue("الرسالة ظاهرة", empty.getVisibility() == View.VISIBLE);
        assertTrue("بتقول اعرض الكل: " + empty.getText(), empty.getText().toString().contains("اعرض الكل"));

        empty.performClick();
        LinearLayout list = (LinearLayout) act.findViewById(R.id.notifList);
        assertTrue("بعد الضغط بقى فيه حدث", list.getChildCount() >= 1);
        p.setNotifFilter("all");
        AttemptStore.clear(RuntimeEnvironment.getApplication());
    }

    @Test
    public void featuresScreenShowsCount() {
        Activity a = Robolectric.buildActivity(FeaturesActivity.class).setup().get();
        TextView t = (TextView) a.findViewById(R.id.txtFeaturesCount);
        assertNotNull(t);
        assertTrue("فيه عدد: " + t.getText(), t.getText().toString().contains("مميز"));
    }

    @Test
    public void emptyStatsShowsFriendlyLine() {
        AttemptStore.clear(RuntimeEnvironment.getApplication());
        Activity a = Robolectric.buildActivity(StatsActivity.class).setup().get();
        TextView t = (TextView) a.findViewById(R.id.txtStatHour);
        assertTrue("رسالة ودّية: " + t.getText(), t.getText().toString().contains("مفيش أحداث"));
    }
}
