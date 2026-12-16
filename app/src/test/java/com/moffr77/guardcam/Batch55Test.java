package com.moffr77.guardcam;

import android.app.Activity;
import android.view.View;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** المعرض: الرسالة الفاضية لازم تظهر فعلًا + سطر العدد. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch55Test {

    @Test
    public void emptyGalleryShowsItsMessage() {
        AttemptStore.clear(RuntimeEnvironment.getApplication());
        Activity a = Robolectric.buildActivity(GalleryActivity.class).setup().get();
        View empty = a.findViewById(R.id.txtGalleryEmpty);
        assertNotNull(empty);
        assertTrue("رسالة «مفيش صور» ظاهرة", empty.getVisibility() == View.VISIBLE);
        TextView count = (TextView) a.findViewById(R.id.txtGalleryCount);
        assertNotNull(count);
        assertTrue("سطر العدد مخفي وهو فاضي", count.getVisibility() == View.GONE);
    }
}
