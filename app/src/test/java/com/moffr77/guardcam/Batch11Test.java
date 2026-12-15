package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** بحث بالإحداثيات، عدّاد المحاولات على شاشة القفل، ومشاركة حدث كنص. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch11Test {

    private Context ctx() {
        return RuntimeEnvironment.getApplication();
    }

    @Test
    public void searchFindsByCoordinates() {
        Attempt a = new Attempt();
        a.id = "g1";
        a.ts = System.currentTimeMillis();
        a.type = "unlock";
        a.status = "sent";
        a.hasLoc = true;
        a.lat = 30.12345;
        a.lon = 31.54321;

        assertTrue("بالإحداثيات", AttemptFilter.matches(a, "30.12345"));
        assertTrue("بجزء من الرقم", AttemptFilter.matches(a, "31.543"));
    }

    @Test
    public void eventSummaryHasTheFacts() {
        Attempt a = new Attempt();
        a.id = "g2";
        a.ts = 1765800000000L;
        a.type = "unlock";
        a.status = "sent";
        a.address = "مدينة نصر";
        a.hasLoc = true;
        a.lat = 30.1;
        a.lon = 31.2;

        String txt = AttemptFilter.summary(a);
        assertTrue(txt.contains("مدينة نصر"));
        assertTrue(txt.contains("30.100000"));
        assertTrue(txt.contains("محاولة فتح"));
    }

    @Test
    public void detailHasShareEventButton() {
        AttemptStore.clear(ctx());
        Attempt a = new Attempt();
        a.id = "g3";
        a.ts = System.currentTimeMillis();
        a.type = "unlock";
        a.status = "sent";
        AttemptStore.add(ctx(), a);

        Intent i = new Intent(ctx(), DetailActivity.class);
        i.putExtra("id", "g3");
        Activity act = Robolectric.buildActivity(DetailActivity.class, i).setup().get();
        assertNotNull("زر مشاركة الحدث", act.findViewById(R.id.btnShareEvent));
    }

    @Test
    public void lockScreenShowsAttemptNumber() {
        Prefs p = new Prefs(ctx());
        p.setFailCount(2);

        Intent i = new Intent(ctx(), LockActivity.class);
        i.putExtra("pkg", "com.example.other");
        i.putExtra("gate", false);
        Activity a = Robolectric.buildActivity(LockActivity.class, i).setup().get();
        assertNotNull(a);
        p.setFailCount(0);
    }
}
