package com.moffr77.guardcam;

import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

/** الإشعارات بتستخدم أيقونة التطبيق مش أيقونة النظام. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch63Test {

    @Test
    public void testNotificationUsesOurIcon() {
        Context c = RuntimeEnvironment.getApplication();
        Util.postTestNotification(c);
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        Notification n = Shadows.shadowOf(nm).getNotification(8001);
        assertNotNull("الإشعار موجود", n);
        assertEquals("أيقونة التطبيق", R.drawable.ic_notif, n.icon);
    }
}
