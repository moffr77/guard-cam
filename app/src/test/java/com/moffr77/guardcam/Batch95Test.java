package com.moffr77.guardcam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** المجموعة ٩٥: أوضاع الحماية (أساسي/مشدّد/موفّر) + التجاوز اليدوي + تسجيل الوضع على كل حدث. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch95Test {

    private Prefs prefs() { return new Prefs(RuntimeEnvironment.getApplication()); }

    @After
    public void clean() {
        AttemptStore.clear(RuntimeEnvironment.getApplication());
        // نرجّع الإعدادات زي ما كانت عشان مانلوّثش اختبارات تانية
        Prefs p = prefs();
        p.setModeManual(-1);
        p.setVideo(true);
        p.setAudio(true);
        p.setAmbientAudio(true);
        p.setBackCamera(true);
        p.setClipMode(false);
        p.setPhotoQuality(2);
        p.setMaxPhotos(3);
        p.setEnabled(false);
    }

    @Test public void threeModesHaveLabelsAndDescriptions() {
        assertEquals("أساسي", ProtectionModes.label(ProtectionModes.BASIC));
        assertEquals("مشدّد", ProtectionModes.label(ProtectionModes.STRICT));
        assertEquals("موفّر", ProtectionModes.label(ProtectionModes.SAVER));
        for (int m = 0; m < 3; m++) {
            assertTrue(ProtectionModes.desc(m) != null && ProtectionModes.desc(m).length() > 5);
            assertNotNull(ProtectionModes.cfg(m));
        }
    }

    @Test public void strictCapsPhotosAndKeepsBothCameras() {
        ProtectionModes.Cfg c = ProtectionModes.cfg(ProtectionModes.STRICT);
        assertTrue(c.video);
        assertTrue(c.back);
        assertEquals(3, c.maxPhotos);
        assertEquals(2, c.photoQualityCap);
    }

    @Test public void saverTurnsOffVideoAndAudio() {
        ProtectionModes.Cfg c = ProtectionModes.cfg(ProtectionModes.SAVER);
        assertTrue(!c.video);
        assertTrue(!c.audio);
        assertEquals(1, c.maxPhotos);
        assertEquals(0, c.photoQualityCap);
    }

    @Test public void manualOverrideBeatsSchedule() {
        Prefs p = prefs();
        p.setModeManual(-1);
        assertEquals(ProtectionModes.BASIC, ProtectionModes.active(p));
        assertEquals("حسب الجدولة", ProtectionModes.source(p));
        p.setModeManual(ProtectionModes.SAVER);
        assertEquals(ProtectionModes.SAVER, ProtectionModes.active(p));
        assertEquals("يدوي", ProtectionModes.source(p));
    }

    @Test public void rulesNarrowUserChoiceToModeCap() {
        Prefs p = prefs();
        p.setEnabled(true);
        p.setModeManual(ProtectionModes.SAVER);
        p.setPhotoQuality(0);              // المستخدم مختار «عالية»
        p.setMaxPhotos(3);
        assertEquals("الموفّر بيفرض جودة موفّرة", ImageQuality.SAVER, Rules.photoQuality(p));
        assertEquals(1, Rules.maxPhotos(p));
        p.setModeManual(ProtectionModes.BASIC);
        assertEquals("الأساسي بيمشي على اختيار المستخدم", 0, Rules.photoQuality(p));
        assertEquals(3, Rules.maxPhotos(p));
    }

    @Test public void saverDisablesVideoAndAudioRules() {
        Prefs p = prefs();
        p.setEnabled(true);
        p.setVideo(true);
        p.setAudio(true);
        p.setModeManual(ProtectionModes.SAVER);
        assertTrue(!Rules.video(p));
        assertTrue(!Rules.ambientAudio(p));
        p.setModeManual(ProtectionModes.BASIC);
        assertTrue(Rules.video(p));
    }

    @Test public void modeIsStoredOnEachAttempt() {
        Attempt a = new Attempt();
        a.id = "m95-1";
        a.ts = System.currentTimeMillis();
        a.mode = ProtectionModes.STRICT;
        AttemptStore.add(RuntimeEnvironment.getApplication(), a);
        Attempt back = AttemptStore.byId(RuntimeEnvironment.getApplication(), "m95-1");
        assertNotNull(back);
        assertEquals(ProtectionModes.STRICT, back.mode);
    }

    @Test public void reportCountsEventsPerMode() {
        long now = System.currentTimeMillis();
        for (int i = 0; i < 3; i++) {
            Attempt a = new Attempt();
            a.id = "m95-r" + i;
            a.ts = now - 60000L * i;
            a.type = "motion";
            a.status = "sent";
            a.mode = i == 0 ? ProtectionModes.STRICT : ProtectionModes.BASIC;
            AttemptStore.add(RuntimeEnvironment.getApplication(), a);
        }
        String txt = SecurityReport.build(
                AttemptStore.load(RuntimeEnvironment.getApplication()), now, 7, null);
        assertTrue(txt.contains("حسب الوضع"));
        assertTrue(txt.contains("مشدّد"));
        assertTrue(txt.contains("أساسي"));
    }

    @Test public void protectionLineCarriesModeAndSource() {
        String line = SecurityReport.protectionLine(true, false, System.currentTimeMillis() - 60000, System.currentTimeMillis(), "الوضع: مشدّد (يدوي)");
        assertTrue(line.contains("مشدّد"));
        assertTrue(line.contains("يدوي"));
    }

    @Test public void modesScreenShowsThreeCardsAndNoDeadControls() {
        Activity act = Robolectric.buildActivity(ModesActivity.class).create().start().resume().get();
        ViewGroup cards = act.findViewById(R.id.modeCards);
        assertNotNull(cards);
        assertEquals(3, cards.getChildCount());
        for (int i = 0; i < cards.getChildCount(); i++) {
            assertTrue("كارت من غير فعل", cards.getChildAt(i).hasOnClickListeners());
        }
        ViewGroup chips = act.findViewById(R.id.modeSourceChips);
        assertNotNull(chips);
        assertEquals(2, chips.getChildCount());
        for (int i = 0; i < chips.getChildCount(); i++) {
            assertTrue("شريحة من غير فعل", chips.getChildAt(i).hasOnClickListeners());
        }
        assertTrue(act.findViewById(R.id.btnModeBack).hasOnClickListeners());
        TextView now = act.findViewById(R.id.txtModeNow);
        assertTrue(now.getText().toString().contains("أساسي"));
        // مفيش أي زر ظاهر من غير فعل
        assertNoDeadButtons(act.getWindow().getDecorView());
    }

    @Test public void modesScreenShowsVoiceCaveat() {
        Activity act = Robolectric.buildActivity(ModesActivity.class).create().start().resume().get();
        TextView warn = act.findViewById(R.id.txtVoiceCaveat);
        assertNotNull(warn);
        assertTrue(warn.getText().toString().contains("صوت"));
    }

    @Test public void strictEnablesVideoAsOverlayWithoutTouchingSettings() {
        Prefs p = prefs();
        p.setEnabled(true);
        p.setVideo(false);
        p.setAudio(false);
        p.setModeManual(ProtectionModes.STRICT);
        assertTrue("المشدّد لازم يفعّل الفيديو فعليًا", Rules.video(p));
        assertFalse("إعداد المستخدم نفسه ممنوع يتغيّر", p.video());
        assertFalse("ممنوع أي وضع يفعّل الصوت لوحده", p.audio());
        // رجوع للأساسي: الفيديو يرجع لقيمة المستخدم الأصلية (مقفول)
        p.setModeManual(ProtectionModes.BASIC);
        assertFalse("أساسي = زي إعداداتك، مش بعد ما الأوضاع عبثت فيها", Rules.video(p));
        assertFalse(p.video());
        // والموفّر يقفل الفيديو حتى لو المستخدم شغّله
        p.setVideo(true);
        p.setModeManual(ProtectionModes.SAVER);
        assertFalse(Rules.video(p));
        p.setModeManual(ProtectionModes.BASIC);
        assertTrue("الفيديو يرجع زي ما المستخدم حبّه", Rules.video(p));
    }

    @Test public void modesTopLineSaysNoScheduleYet() {
        Activity act = Robolectric.buildActivity(ModesActivity.class).create().start().resume().get();
        TextView now = act.findViewById(R.id.txtModeNow);
        assertTrue(now.getText().toString().contains("مفيش جدولة لسه"));
        TextView chip = (TextView) ((ViewGroup) act.findViewById(R.id.modeSourceChips)).getChildAt(0);
        assertEquals("تلقائي", chip.getText().toString());
    }

    @Test public void diagnosticCountsSimAndDeviceAdminAsSoft() {
        Activity act = Robolectric.buildActivity(DiagnosticActivity.class).create().start().resume().get();
        String sum = ((TextView) act.findViewById(R.id.txtDiagSummary)).getText().toString();
        assertTrue("البانر لازم يقول «محتاجة ضبط» من غير «من أصل»", !sum.contains("من أصل"));
        assertTrue(sum.contains("مستحسن"));
    }

    @Test public void choosingSaverPersistsManualOverride() {
        Activity act = Robolectric.buildActivity(ModesActivity.class).create().start().resume().get();
        ((ViewGroup) act.findViewById(R.id.modeCards)).getChildAt(2).performClick();
        assertEquals(ProtectionModes.SAVER, prefs().modeManual());
        assertEquals(ProtectionModes.SAVER, ProtectionModes.active(prefs()));
    }

    private void assertNoDeadButtons(View root) {
        if (root instanceof android.widget.Button || root instanceof android.widget.ImageButton) {
            assertTrue("زر من غير فعل: " + root, root.hasOnClickListeners());
        }
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) assertNoDeadButtons(g.getChildAt(i));
        }
    }
}
