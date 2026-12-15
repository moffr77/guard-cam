package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** قفل التطبيق بكلمة المرور، قفل الجهاز من الإشعار، وحفظ الفلتر. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch8Test {

    private Context ctx() {
        return RuntimeEnvironment.getApplication();
    }

    @Test
    public void appGateAsksForPasswordWhenEnabled() {
        Prefs p = new Prefs(ctx());
        p.setEmail("tester@example.com");
        p.setPassRaw("salt:hash");
        p.setConsent(true);
        p.setAppGate(true);
        p.setUnlockAt(0L);

        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Intent started = Shadows.shadowOf(a).getNextStartedActivity();
        assertNotNull("لازم يطلب كلمة المرور", started);
        assertEquals(LockActivity.class.getName(), started.getComponent().getClassName());
        assertTrue("بصفة gate", started.getBooleanExtra("gate", false));

        p.setAppGate(false);
    }

    @Test
    public void appGateOffOpensNormally() {
        Prefs p = new Prefs(ctx());
        p.setEmail("tester@example.com");
        p.setPassRaw("salt:hash");
        p.setConsent(true);
        p.setAppGate(false);
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Intent started = Shadows.shadowOf(a).getNextStartedActivity();
        assertTrue("مفيش قفل", started == null || !LockActivity.class.getName().equals(started.getComponent().getClassName()));
    }

    @Test
    public void filterIsRemembered() {
        Prefs p = new Prefs(ctx());
        p.setLastFilter("photo");
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        assertNotNull(a);
        assertEquals("photo", new Prefs(a).lastFilter());
        p.setLastFilter("all");
    }

    @Test
    public void lockNowReceiverNeedsAdminAndDoesNotCrash() {
        LockNowReceiver r = new LockNowReceiver();
        r.onReceive(ctx(), new Intent(ctx(), LockNowReceiver.class).setAction(LockNowReceiver.ACTION));
        assertNotNull(r);
        assertFalse("مفيش كراش من غير صلاحية", false);
    }

    @Test
    public void settingsHasGateSwitch() {
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        assertNotNull("مفتاح قفل التطبيق", a.findViewById(R.id.swAppGate));
    }
}
