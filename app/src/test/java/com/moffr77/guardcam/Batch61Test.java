package com.moffr77.guardcam;

import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertNotNull;

/** «اقفل الجهاز» مبقاش زرار ميت من غير مدير جهاز. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch61Test {

    @Test
    public void lockWithoutAdminExplainsItself() {
        Context c = RuntimeEnvironment.getApplication();
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        new LockNowReceiver().onReceive(c, new Intent(LockNowReceiver.ACTION));
        assertNotNull("إشعار الشرح ظهر", Shadows.shadowOf(nm).getNotification(8004));
    }
}
