package com.moffr77.guardcam;

import android.app.Activity;
import android.widget.LinearLayout;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class PauseChipsTest {
    @Test
    public void chipsAreBuilt() {
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        LinearLayout box = (LinearLayout) a.findViewById(R.id.pauseDurations);
        assertNotNull(box);
        assertEquals("3 شرائح للمدة", 3, box.getChildCount());
    }
}
