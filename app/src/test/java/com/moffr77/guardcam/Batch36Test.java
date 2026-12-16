package com.moffr77.guardcam;

import android.app.NotificationManager;
import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** إشعار التجربة: لازم يظهر فعلًا في شريط الإشعارات. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch36Test {

    @Test
    public void testNotificationIsPosted() {
        Context c = RuntimeEnvironment.getApplication();
        assertTrue("العملية نجحت", Util.postTestNotification(c));
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        assertNotNull("فيه مدير إشعارات", nm);
        assertNotNull("الإشعار التجريبي ظاهر", Shadows.shadowOf(nm).getNotification(8001));
    }
}
