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
import static org.junit.Assert.assertTrue;

/** استثناء البطارية: الفحص وفتح شاشة النظام. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch28Test {

    @Test
    public void batteryExemptReturnsBooleanWithoutThrowing() {
        Context c = RuntimeEnvironment.getApplication();
        boolean a = Util.batteryExempt(c);
        boolean b = Util.batteryExempt(c);
        assertEquals("نفس النتيجة في القراءتين", a, b);
    }

    @Test
    public void exemptionRequestOpensSystemScreen() {
        Activity act = Robolectric.buildActivity(Activity.class).setup().get();
        assertTrue("العملية نجحت", Util.requestBatteryExemption(act));
        Intent started = Shadows.shadowOf(act).getNextStartedActivity();
        assertNotNull("فيه شاشة اتفتحت", started);
        assertEquals(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, started.getAction());
        assertTrue("الشاشة خاصة بالتطبيق نفسه", started.getDataString() != null
                && started.getDataString().contains(act.getPackageName()));
    }
}
