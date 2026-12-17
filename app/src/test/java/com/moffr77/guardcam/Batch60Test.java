package com.moffr77.guardcam;

import android.app.Activity;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** زر «ابعت المعلّق الآن» بيظهر بس لما فيه معلّق. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch60Test {

    @Test
    public void flushButtonAppearsOnlyWithPending() {
        AttemptStore.clear(RuntimeEnvironment.getApplication());
        Activity a = Robolectric.buildActivity(NotificationsActivity.class).setup().get();
        View btn = a.findViewById(R.id.btnFlushNotif);
        assertNotNull(btn);
        assertTrue("مخفي ومفيش معلّق", btn.getVisibility() == View.GONE);

        Attempt wait = new Attempt();
        wait.id = "w1";
        wait.ts = System.currentTimeMillis();
        wait.status = "failed";
        wait.nextAt = Long.MAX_VALUE;
        AttemptStore.add(RuntimeEnvironment.getApplication(), wait);

        Activity b = Robolectric.buildActivity(NotificationsActivity.class).setup().get();
        View btn2 = b.findViewById(R.id.btnFlushNotif);
        assertTrue("ظاهر وفيه معلّق", btn2.getVisibility() == View.VISIBLE);
        String t = ((android.widget.Button) btn2).getText().toString();
        assertTrue("بيقول العدد بالأرقام العربية: " + t, t.contains("\u0661") && !t.matches(".*[0-9].*"));
        AttemptStore.clear(RuntimeEnvironment.getApplication());
    }
}
