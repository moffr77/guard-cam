package com.moffr77.guardcam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Notification;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import java.lang.reflect.Method;

/** الدفعة ٦٥: إشعار الخدمة المطوي بيوري آخر تنبيه من غير ما يفتح الإشعار. */
@RunWith(RobolectricTestRunner.class)
public class Batch65Test {

    @Test
    public void ongoingNotificationShowsLastAlert() throws Exception {
        Attempt a = new Attempt();
        a.id = "last-1";
        a.ts = System.currentTimeMillis() - 5 * 60 * 1000L;
        a.type = "unlock";
        a.status = "sent";
        AttemptStore.add(RuntimeEnvironment.getApplication(), a);

        GuardService svc = Robolectric.buildService(GuardService.class).create().get();
        Method m = GuardService.class.getDeclaredMethod("ongoingNotification");
        m.setAccessible(true);
        Notification n = (Notification) m.invoke(svc);
        assertTrue("لازم يبان آخر تنبيه",
                String.valueOf(n.extras.getCharSequence(Notification.EXTRA_TEXT)).contains("آخر تنبيه"));
        assertEquals("أيقونة التطبيق", R.drawable.ic_notif, n.icon);
        AttemptStore.clear(RuntimeEnvironment.getApplication());
    }
}
