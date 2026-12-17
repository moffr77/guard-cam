package com.moffr77.guardcam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import java.io.File;
import java.io.FileOutputStream;

/** الدفعة ٧٢: فلاتر معرض الأدلة (الكل / صور / فيديو / صوت) بالعدد. */
@RunWith(RobolectricTestRunner.class)
public class Batch72Test {

    private String makeFile(String name) throws Exception {
        File dir = RuntimeEnvironment.getApplication().getCacheDir();
        File f = new File(dir, name);
        FileOutputStream out = new FileOutputStream(f);
        out.write(new byte[] { 1, 2, 3, 4 });
        out.close();
        return f.getAbsolutePath();
    }

    private void seed(String id, String photo, String video) throws Exception {
        Attempt a = new Attempt();
        a.id = id;
        a.ts = System.currentTimeMillis();
        a.type = "unlock";
        a.status = "sent";
        if (photo != null) a.photoPath = makeFile(photo);
        if (video != null) a.videoPath = makeFile(video);
        AttemptStore.add(RuntimeEnvironment.getApplication(), a);
    }

    private int chips(LinearLayout bar) { return bar == null ? 0 : bar.getChildCount(); }

    @Test
    public void galleryFiltersByKindWithCounts() throws Exception {
        AttemptStore.clear(RuntimeEnvironment.getApplication());
        seed("g1", "a.jpg", "a.mp4");
        seed("g2", "b.jpg", null);

        GalleryActivity act = Robolectric.buildActivity(GalleryActivity.class).setup().get();
        LinearLayout bar = (LinearLayout) act.findViewById(R.id.galleryFilters);
        assertNotNull("شريط الفلاتر موجود", bar);
        assertEquals("الكل + صور + فيديو", 3, chips(bar));
        assertEquals("الكل (٣)", String.valueOf(((TextView) bar.getChildAt(0)).getText()));
        assertEquals("صور (٢)", String.valueOf(((TextView) bar.getChildAt(1)).getText()));
        assertEquals("فيديو (١)", String.valueOf(((TextView) bar.getChildAt(2)).getText()));

        // نفلتر على الفيديو: تفضل خلية واحدة
        bar.getChildAt(2).performClick();
        LinearLayout grid = (LinearLayout) act.findViewById(R.id.grid);
        int cells = 0;
        for (int i = 0; i < grid.getChildCount(); i++) {
            View row = grid.getChildAt(i);
            if (row instanceof LinearLayout) {
                for (int j = 0; j < ((LinearLayout) row).getChildCount(); j++) {
                    View c = ((LinearLayout) row).getChildAt(j);
                    if (c.findViewById(R.id.mediaThumb) != null) cells++;
                }
            }
        }
        assertEquals("فيديو واحد بس", 1, cells);
        AttemptStore.clear(RuntimeEnvironment.getApplication());
    }
}
