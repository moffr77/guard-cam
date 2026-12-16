package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Intent;
import android.provider.Settings;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** زر صفحة الإصدارات في «حول» + زر رجوع شاشة المميزات. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch52Test {

    @Test
    public void releasesButtonOpensGithub() {
        Activity a = Robolectric.buildActivity(AboutActivity.class).setup().get();
        a.findViewById(R.id.btnReleases).performClick();
        Intent started = Shadows.shadowOf(a).getNextStartedActivity();
        assertNotNull("فيه شاشة اتفتحت", started);
        assertEquals(Intent.ACTION_VIEW, started.getAction());
        assertTrue("لينك الإصدارات", started.getDataString().startsWith("https://github.com/moffr77/guard-cam/releases"));
    }

    @Test
    public void featuresBackButtonClosesTheScreen() {
        Activity a = Robolectric.buildActivity(FeaturesActivity.class).setup().get();
        a.findViewById(R.id.btnFeaturesBack).performClick();
        assertTrue("الشاشة اتقفلت", a.isFinishing());
    }
}
