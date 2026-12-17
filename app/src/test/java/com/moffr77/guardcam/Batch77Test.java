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

/** أنماط التسجيل الخمسة. */
@RunWith(RobolectricTestRunner.class)
public class Batch77Test {

    @Test
    public void eachModeSetsTheRightCombination() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        int[] modes = new int[] { CaptureMode.PHOTO, CaptureMode.VIDEO, CaptureMode.PHOTO_VIDEO,
                CaptureMode.AUDIO, CaptureMode.ALL };
        for (int mode : modes) {
            CaptureMode.apply(p, mode);
            assertEquals("النمط " + CaptureMode.label(mode) + " بيرجع زي ما اتظبط",
                    mode, CaptureMode.of(p));
        }
        CaptureMode.apply(p, CaptureMode.PHOTO);
        assertTrue(p.photo());
        assertFalse("الصورة لوحدها من غير فيديو", p.video());
        assertFalse("ومن غير صوت", p.ambientAudio());
        CaptureMode.apply(p, CaptureMode.AUDIO);
        assertFalse(p.photo());
        assertFalse(p.video());
        assertTrue(p.ambientAudio());
        CaptureMode.apply(p, CaptureMode.ALL);
        assertTrue(p.photo() && p.video() && p.ambientAudio());
    }

    @Test
    public void customCombinationIsReportedAsCustom() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        CaptureMode.apply(p, CaptureMode.ALL);
        p.setPhoto(false); // بقى فيديو + صوت = مش من الخمسة
        assertEquals(CaptureMode.CUSTOM, CaptureMode.of(p));
        assertEquals("مخصص", CaptureMode.label(CaptureMode.CUSTOM));
        assertEquals("صورة + فيديو", CaptureMode.label(CaptureMode.PHOTO_VIDEO));
    }

    @Test
    public void settingsShowsFiveModeChipsAndPicksOne() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        CaptureMode.apply(p, CaptureMode.PHOTO);
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        LinearLayout chips = (LinearLayout) a.findViewById(R.id.modeChips);
        assertNotNull(chips);
        assertEquals("٥ أنماط", 5, chips.getChildCount());
        assertEquals("صورة", ((TextView) chips.getChildAt(0)).getText().toString());
        assertEquals("الكل", ((TextView) chips.getChildAt(4)).getText().toString());
        TextView now = (TextView) a.findViewById(R.id.txtModeNow);
        assertEquals("الشريحة المختارة بتقول النمط، فالسطر مخفي", android.view.View.GONE, now.getVisibility());

        chips.getChildAt(4).performClick();
        Prefs after = new Prefs(RuntimeEnvironment.getApplication());
        assertEquals("الضغط على «الكل» بيظبط المفاتيح", CaptureMode.ALL, CaptureMode.of(after));
        assertTrue(after.photo() && after.video() && after.ambientAudio());
        CaptureMode.apply(after, CaptureMode.PHOTO);
    }

    @Test
    public void customModeShowsTheLineAndIrrelevantControlsAreDimmed() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        CaptureMode.apply(p, CaptureMode.PHOTO);
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        // نمط «صورة»: مفيش فيديو → شرائح الجودة مبهتة ومقفولة
        LinearLayout vq = (LinearLayout) a.findViewById(R.id.videoQualityChips);
        assertEquals("شرائح جودة الفيديو مبهتة", 0.38f, vq.getAlpha(), 0.001f);
        assertFalse("ومقفولة", vq.getChildAt(0).isEnabled());
        android.view.View durTitle = a.findViewById(R.id.txtDurationTitle);
        assertEquals("عنوان مدة الفيديو بيبهت مع شرائحه", 0.38f, durTitle.getAlpha(), 0.001f);
        // وباقي تحكمات الصورة شغالة
        android.view.View swFront = a.findViewById(R.id.swFront);
        assertTrue(swFront.isEnabled());

        // بقى مخصص: فيديو + صوت
        p.setPhoto(false);
        Activity b = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        TextView now = (TextView) b.findViewById(R.id.txtModeNow);
        assertEquals("سطر المخصص ظاهر", android.view.View.VISIBLE, now.getVisibility());
        assertEquals("النمط الحالي: مخصص — ظبطت المفاتيح بنفسك تحت", now.getText().toString());
        android.view.View clip = b.findViewById(R.id.swClip);
        assertFalse("الفيديو الصامت مش مؤثر من غير صورة", clip.isEnabled());
        CaptureMode.apply(p, CaptureMode.PHOTO);
    }
}
