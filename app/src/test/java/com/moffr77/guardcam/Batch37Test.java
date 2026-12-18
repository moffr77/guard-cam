package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Context;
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

/** صف الإرسال المعلّق في الفحص. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch37Test {

    private String detailFor(Activity a, String titlePart) {
        LinearLayout box = (LinearLayout) a.findViewById(R.id.diagBox);
        assertNotNull(box);
        for (int i = 0; i < box.getChildCount(); i++) {
            View card = box.getChildAt(i);
            if (!(card instanceof LinearLayout)) continue;
            LinearLayout ll = (LinearLayout) card;
            if (ll.getChildCount() < 2) continue;
            View top = ll.getChildAt(0);
            if (!(top instanceof LinearLayout)) continue;
            LinearLayout topRow = (LinearLayout) top;
            if (topRow.getChildCount() == 0) continue;
            View t0 = topRow.getChildAt(0);
            if (!(t0 instanceof TextView)) continue;
            if (((TextView) t0).getText().toString().contains(titlePart)) {
                View d = ll.getChildAt(1);
                return d instanceof TextView ? ((TextView) d).getText().toString() : null;
            }
        }
        return null;
    }

    @Test
    public void pendingQueueRowShowsTheCount() {
        Context c = RuntimeEnvironment.getApplication();
        AttemptStore.clear(c);

        Attempt a = new Attempt();
        a.id = "q1";
        a.ts = System.currentTimeMillis();
        a.status = "failed";
        a.nextAt = System.currentTimeMillis() + 600000L;
        AttemptStore.add(c, a);

        Activity act = Robolectric.buildActivity(DiagnosticActivity.class).setup().get();
        String d = detailFor(act, "الإرسال المعلّق");
        assertNotNull("الصف موجود", d);
        assertTrue("بيقول فيه واحد مستني بالعربي: " + d, d.contains("١"));

        AttemptStore.clear(c);
    }
}
