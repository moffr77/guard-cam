package com.moffr77.guardcam;

import android.app.Activity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import static org.junit.Assert.*;

/** قفل المعرض: البصمة/كلمة المرور قبل ما الصور تبان. */
@RunWith(RobolectricTestRunner.class)
public class Batch75Test {

    @Test
    public void galleryIsOpenWhenLockIsOff() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setGalleryLock(false);
        Activity a = Robolectric.buildActivity(GalleryActivity.class).setup().get();
        assertEquals(View.GONE, a.findViewById(R.id.galleryGate).getVisibility());
        assertEquals(View.VISIBLE, a.findViewById(R.id.galleryBody).getVisibility());
    }

    @Test
    public void galleryGateHidesPhotosWhenLockIsOn() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setGalleryLock(true);
        Activity a = Robolectric.buildActivity(GalleryActivity.class).setup().get();
        assertEquals("شاشة القفل ظاهرة", View.VISIBLE, a.findViewById(R.id.galleryGate).getVisibility());
        assertEquals("الصور مخفية", View.GONE, a.findViewById(R.id.galleryBody).getVisibility());
        TextView t = (TextView) a.findViewById(R.id.chipGalleryLock);
        assertEquals("المعرض مقفول", t.getText().toString());
        p.setGalleryLock(false);
    }

    @Test
    public void rightPasswordOpensGalleryAndWrongOneKeepsItLocked() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setPassRaw(Util.hashPassword("1234"));
        p.setGalleryLock(true);
        Activity a = Robolectric.buildActivity(GalleryActivity.class).setup().get();
        EditText ed = (EditText) a.findViewById(R.id.edGatePass);
        Button ok = (Button) a.findViewById(R.id.btnGatePass);

        ed.setText("9999");
        ok.performClick();
        assertEquals("كلمة غلط = لسه مقفول", View.GONE, a.findViewById(R.id.galleryBody).getVisibility());

        ed.setText("1234");
        ok.performClick();
        assertEquals("كلمة صح = المعرض فتح", View.VISIBLE, a.findViewById(R.id.galleryBody).getVisibility());
        assertEquals(View.GONE, a.findViewById(R.id.galleryGate).getVisibility());
        p.setGalleryLock(false);
        p.setPassRaw("");
    }
}
