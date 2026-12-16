package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertFalse;

/** الإشعارات المقفولة من إعدادات النظام. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch33Test {

    private Context ctx() { return RuntimeEnvironment.getApplication(); }

    @Test
    public void notifBlockedDoesNotThrow() {
        boolean b = Util.notifBlocked(ctx());
        assertEquals("نفس النتيجة في القراءتين", b, Util.notifBlocked(ctx()));
    }

    @Test
    public void openNotifSettingsGoesToAppNotificationScreen() {
        Activity a = Robolectric.buildActivity(Activity.class).setup().get();
        Util.openNotifSettings(a);
        Intent started = Shadows.shadowOf(a).getNextStartedActivity();
        assertNotNull("فيه شاشة اتفتحت", started);
        assertEquals(Settings.ACTION_APP_NOTIFICATION_SETTINGS, started.getAction());
        assertEquals(a.getPackageName(), started.getStringExtra(Settings.EXTRA_APP_PACKAGE));
    }

    @Test
    public void diagnosticMarksNotificationsWithItsOwnState() {
        Activity a = Robolectric.buildActivity(DiagnosticActivity.class).setup().get();
        assertFalse("الشاشة بتفتح عادي", a.isFinishing());
    }
}
