package com.moffr77.guardcam;

import android.app.Activity;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import static org.junit.Assert.*;

/** أقصى عدد صور لكل حدث: ١..٣ صور متتابعة. */
@RunWith(RobolectricTestRunner.class)
public class Batch78Test {

    @Test
    public void maxPhotosDefaultsToOneAndClamps() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setMaxPhotos(1);
        assertEquals(1, p.maxPhotos());
        p.setMaxPhotos(3);
        assertEquals(3, p.maxPhotos());
        p.setMaxPhotos(9);
        assertEquals("أقصى حاجة ٣", 3, p.maxPhotos());
        p.setMaxPhotos(0);
        assertEquals("أقل حاجة ١", 1, p.maxPhotos());
        p.setMaxPhotos(1);
    }

    @Test
    public void extraPhotosSurviveStoreAndDeleteTogether() throws Exception {
        Attempt a = new Attempt();
        a.id = "mp1";
        a.ts = System.currentTimeMillis();
        a.photoPath = "/tmp/mp1-1.jpg";
        a.photoPath2 = "/tmp/mp1-2.jpg";
        a.photoPath3 = "/tmp/mp1-3.jpg";
        a.photoBackPath = "/tmp/mp1-back.jpg";

        Attempt back = Attempt.fromJson(a.toJson());
        assertEquals("/tmp/mp1-2.jpg", back.photoPath2);
        assertEquals("/tmp/mp1-3.jpg", back.photoPath3);
        assertEquals("كل الصور بالترتيب", 4, back.allPhotos().size());
        assertEquals("/tmp/mp1-back.jpg", back.allPhotos().get(3));

        java.io.File f2 = new java.io.File("/tmp/mp1-2.jpg");
        java.io.File f3 = new java.io.File("/tmp/mp1-3.jpg");
        f2.createNewFile();
        f3.createNewFile();
        AttemptStore.deleteFiles(back);
        assertFalse("الصورة التانية اتمسحت", f2.exists());
        assertFalse("التالتة اتمسحت", f3.exists());
    }

    @Test
    public void settingsShowsThreeChoicesAndSaves() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setMaxPhotos(2);
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        LinearLayout chips = (LinearLayout) a.findViewById(R.id.maxPhotosChips);
        assertNotNull(chips);
        assertEquals(3, chips.getChildCount());
        assertEquals("صورة واحدة", ((TextView) chips.getChildAt(0)).getText().toString());
        assertEquals("٣ صور", ((TextView) chips.getChildAt(2)).getText().toString());
        chips.getChildAt(2).performClick();
        assertEquals(3, new Prefs(RuntimeEnvironment.getApplication()).maxPhotos());
        p.setMaxPhotos(1);
    }
}
