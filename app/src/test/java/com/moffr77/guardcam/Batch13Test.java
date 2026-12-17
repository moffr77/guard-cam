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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** الخدمة بتعلّم إنها شغالة، وبانر «الخدمة مش شغالة» في الرئيسية. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch13Test {

    private Context ctx() {
        return RuntimeEnvironment.getApplication();
    }

    @Test
    public void serviceFlagsRunningWhileAlive() {
        GuardService.RUNNING = false;
        Intent i = new Intent(ctx(), GuardService.class);
        i.setAction(GuardService.ACTION_REFRESH_NOTIF);
        GuardService svc = Robolectric.buildService(GuardService.class, i).create().get();
        assertTrue("الخدمة علمت إنها شغالة", GuardService.RUNNING);
        svc.onDestroy();
        assertFalse("وبعد الإيقاف بترجع false", GuardService.RUNNING);
    }

    @Test
    public void bannerWarnsWhenServiceIsDown() {
        Prefs p = new Prefs(ctx());
        p.setEnabled(true);
        p.resumeNow();
        GuardService.RUNNING = false;

        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        // من ١٧ ديسمبر: الحالة بتتقال في الكارت الكبير (بالتفاصيل والزرار)،
        // والباند المكرر بيتشال عشان الشاشة متقولش نفس الحاجة بلونين.
        android.widget.TextView b = (android.widget.TextView) a.findViewById(R.id.bannerPaused);
        assertNotNull(b);
        assertEquals("مفيش بانر مكرر", android.view.View.GONE, b.getVisibility());
        android.widget.TextView status = (android.widget.TextView) a.findViewById(R.id.txtStatus);
        assertTrue("الكارت بيقول إن الخدمة مش شغالة: " + status.getText(),
                status.getText().toString().contains("مش شغالة"));

        p.setEnabled(false);
    }

    @Test
    public void bannerHiddenWhenEverythingIsFine() {
        Prefs p = new Prefs(ctx());
        p.setEnabled(true);
        p.resumeNow();
        GuardService.RUNNING = true;

        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        android.widget.TextView b = (android.widget.TextView) a.findViewById(R.id.bannerPaused);
        assertEquals("مخفي", android.view.View.GONE, b.getVisibility());

        GuardService.RUNNING = false;
        p.setEnabled(false);
    }
}
