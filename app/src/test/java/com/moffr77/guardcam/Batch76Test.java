package com.moffr77.guardcam;

import android.app.Activity;
import android.graphics.Bitmap;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import java.io.ByteArrayOutputStream;

import static org.junit.Assert.*;

/** إعدادات المرحلة ٣: جودة الصور، جودة الفيديو، كاميرا أمامية. */
@RunWith(RobolectricTestRunner.class)
public class Batch76Test {

    private byte[] jpeg(int w, int h) throws Exception {
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        for (int x = 0; x < w; x += 7) {
            for (int y = 0; y < h; y += 7) b.setPixel(x, y, 0xFF000000 | (x * 31 + y * 17));
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        b.compress(Bitmap.CompressFormat.JPEG, 95, out);
        return out.toByteArray();
    }

    @Test
    public void photoQualityPrefsRoundTripAndClamp() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setPhotoQuality(2);
        assertEquals(2, p.photoQuality());
        p.setPhotoQuality(9);
        assertEquals("بيتقصّ على ٢", 2, p.photoQuality());
        p.setPhotoQuality(-3);
        assertEquals("بيتقصّ على ٠", 0, p.photoQuality());
        p.setPhotoQuality(0);
    }

    @Test
    public void saverQualityMakesSmallerFileAndHighKeepsOriginal() throws Exception {
        byte[] src = jpeg(240, 240);
        assertSame("عالية = زي ما هي", src, ImageQuality.apply(src, ImageQuality.HIGH));
        byte[] med = ImageQuality.apply(src, ImageQuality.MEDIUM);
        byte[] sav = ImageQuality.apply(src, ImageQuality.SAVER);
        assertTrue("المتوسطة أصغر: " + med.length + " < " + src.length, med.length < src.length);
        assertTrue("الموفّرة أصغر من المتوسطة: " + sav.length + " < " + med.length, sav.length < med.length);
        assertEquals("الأصل ما اتغيّرش", 0xFF, src[0] & 0xFF);
    }

    @Test
    public void videoQualityProfilesAndLabels() {
        int[] high = VideoSession.profileFor(0);
        int[] mid = VideoSession.profileFor(1);
        int[] low = VideoSession.profileFor(2);
        assertEquals(1280, high[0]);
        assertEquals(640, mid[0]);
        assertEquals(480, low[0]);
        assertTrue("العالية بِترِيت أعلى", high[2] > mid[2] && mid[2] > low[2]);
        assertEquals("عالية", VideoSession.label(0));
        assertEquals("متوسطة", VideoSession.label(1));
        assertEquals("موفّرة", VideoSession.label(2));
        assertEquals("عالية", ImageQuality.label(0));
        assertEquals("موفّرة", ImageQuality.label(2));
    }

    @Test
    public void settingsScreenShowsTheNewControlsAndPersists() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setPhotoQuality(1);
        p.setVideoQuality(2);
        p.setFrontCamera(false);

        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        LinearLayout photo = (LinearLayout) a.findViewById(R.id.photoQualityChips);
        LinearLayout video = (LinearLayout) a.findViewById(R.id.videoQualityChips);
        assertNotNull(photo);
        assertNotNull(video);
        assertEquals("٣ شرائح جودة صور", 3, photo.getChildCount());
        assertEquals("٣ شرائح جودة فيديو", 3, video.getChildCount());
        assertEquals("متوسطة", ((TextView) photo.getChildAt(1)).getText().toString());
        assertEquals("موفّرة", ((TextView) video.getChildAt(2)).getText().toString());

        View swFront = a.findViewById(R.id.swFront);
        assertNotNull(swFront);
        assertFalse("المفتاح مقفول زي الإعداد", ((com.moffr77.guardcam.Toggle) swFront).isChecked());

        photo.getChildAt(0).performClick();
        assertEquals("الضغط بيحفظ", 0, new Prefs(RuntimeEnvironment.getApplication()).photoQuality());
        video.getChildAt(1).performClick();
        assertEquals("الضغط بيحفظ", 1, new Prefs(RuntimeEnvironment.getApplication()).videoQuality());
        p.setFrontCamera(true);
    }

    @Test
    public void frontCameraRuleFollowsTheSetting() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setEnabled(true);
        p.setPauseUntil(0L);
        p.setPhoto(true);
        p.setFrontCamera(false);
        assertFalse("الكاميرا الأمامية مقفولة", Rules.frontCamera(p));
        p.setFrontCamera(true);
        assertTrue("الكاميرا الأمامية شغالة", Rules.frontCamera(p));
    }
}
