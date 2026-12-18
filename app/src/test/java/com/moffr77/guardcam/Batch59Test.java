package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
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

/** صف الإرسال المعلّق بيتحدّث على نفسه + صف إعدادات التطبيق. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch59Test {

    private Context ctx() { return RuntimeEnvironment.getApplication(); }

    private String detailFor(Activity a, String titlePart) {
        LinearLayout box = (LinearLayout) a.findViewById(R.id.diagBox);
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
    public void queueRowKeepsItsOwnText() {
        AttemptStore.clear(ctx());
        Attempt a = new Attempt();
        a.id = "q9";
        a.ts = System.currentTimeMillis();
        a.status = "failed";
        a.nextAt = Long.MAX_VALUE;
        AttemptStore.add(ctx(), a);

        Activity act = Robolectric.buildActivity(DiagnosticActivity.class).setup().get();
        String queue = detailFor(act, "الإرسال المعلّق");
        assertNotNull(queue);
        assertTrue("الصف بيقول فيه واحد مستني بالعربي: " + queue, queue.contains("١"));
        String appSettings = detailFor(act, "إعدادات التطبيق");
        assertNotNull(appSettings);
        assertTrue("صف الإعدادات محتفظ بشرحه: " + appSettings, appSettings.contains("الصلاحيات"));
        AttemptStore.clear(ctx());
    }

    @Test
    public void updateIntentIsHandledWithoutCrash() {
        Prefs p = new Prefs(ctx());
        p.setEnabled(false);
        new BootReceiver().onReceive(ctx(), new Intent(Intent.ACTION_MY_PACKAGE_REPLACED));
        assertTrue(true);
    }
}
