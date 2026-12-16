package com.moffr77.guardcam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;

import org.robolectric.RuntimeEnvironment;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.shadows.ShadowNotificationManager;

import java.lang.reflect.Method;

/** الدفعة ٦٤: أيقونة التنبيهات في كل الإشعارات + زرار «افتح السجل» جوه تنبيه المحاولة. */
@RunWith(RobolectricTestRunner.class)
public class Batch64Test {

    @Test
    public void alertNotificationHasIconAndLogAction() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        GuardService svc = Robolectric.buildService(GuardService.class).create().get();
        Attempt a = new Attempt();
        a.id = "alert-1";
        a.ts = System.currentTimeMillis();
        a.type = "unlock";
        a.hasLoc = false;
        Method m = GuardService.class.getDeclaredMethod("notifyAlert", Attempt.class, boolean.class);
        m.setAccessible(true);
        m.invoke(svc, a, true);

        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        ShadowNotificationManager snm = Shadows.shadowOf(nm);
        java.lang.reflect.Field f = GuardService.class.getDeclaredField("NOTIF_ALERT");
        f.setAccessible(true);
        int id = f.getInt(null);
        Notification n = snm.getNotification(id);
        assertTrue("الإشعار لازم يطلع", n != null);
        assertEquals("أيقونة التطبيق مش أيقونة النظام", R.drawable.ic_notif, n.icon);
        assertTrue("لازم يكون فيه زرار يفتح السجل", n.actions != null && n.actions.length >= 1);
        assertEquals("افتح السجل", String.valueOf(n.actions[0].title));
    }
}
