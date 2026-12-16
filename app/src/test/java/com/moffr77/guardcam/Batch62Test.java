package com.moffr77.guardcam;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

/** قناة الإشعارات بتتعمل بأهمية عالية من مكان واحد. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch62Test {

    @Test
    public void channelIsHighImportance() {
        Context c = RuntimeEnvironment.getApplication();
        GuardService.ensureChannel(c);
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        NotificationChannel ch = nm.getNotificationChannel(GuardService.CHANNEL_ID);
        assertNotNull("القناة اتعملت", ch);
        assertEquals("أهمية عالية", NotificationManager.IMPORTANCE_HIGH, ch.getImportance());
    }

    @Test
    public void repeatedCallsAreSafe() {
        Context c = RuntimeEnvironment.getApplication();
        GuardService.ensureChannel(c);
        GuardService.ensureChannel(c);
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        assertEquals(NotificationManager.IMPORTANCE_HIGH,
                nm.getNotificationChannel(GuardService.CHANNEL_ID).getImportance());
    }
}
