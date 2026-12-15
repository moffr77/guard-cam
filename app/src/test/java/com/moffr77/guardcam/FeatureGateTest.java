package com.moffr77.guardcam;

import android.content.Context;
import android.content.Intent;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** الميزة المقفولة لازم تتوقف فعليًا: القواعد + سلوك الريسيفر. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class FeatureGateTest {

    private Context ctx() {
        return RuntimeEnvironment.getApplication();
    }

    @Test
    public void recordingSessionRuleFollowsBothSwitches() {
        Prefs p = new Prefs(ctx());
        p.setConsent(true);
        p.setEnabled(true);
        p.setAudio(false);
        p.setVideo(false);
        assertFalse(Rules.recordSession(p));

        p.setAudio(true);
        assertTrue(Rules.recordSession(p));

        p.setAudio(false);
        p.setVideo(true);
        assertTrue(Rules.recordSession(p));

        p.setEnabled(false);
        assertFalse("الحماية مقفولة: مفيش تسجيل", Rules.recordSession(p));

        p.setEnabled(true);
        p.setAudio(true);
        p.setConsent(false);
        assertFalse("من غير موافقة صريحة مفيش تصوير", Rules.recordSession(p));
    }

    @Test
    public void everyFeatureRuleHonoursItsSwitch() {
        Prefs p = new Prefs(ctx());
        p.setEnabled(true);

        p.setPhoto(false);
        assertFalse(Rules.photo(p));
        p.setPhoto(true);
        assertTrue(Rules.photo(p));

        p.setLocation(false);
        assertFalse(Rules.location(p));
        p.setLocation(true);
        assertTrue(Rules.location(p));

        p.setSim(false);
        assertFalse(Rules.simAlert(p));
        p.setSim(true);
        assertTrue(Rules.simAlert(p));

        p.setMotion(false);
        assertFalse(Rules.motion(p));
        p.setMotion(true);
        assertTrue(Rules.motion(p));

        p.setChargerAlert(false);
        assertFalse(Rules.chargerAlert(p));
        p.setChargerAlert(true);
        assertTrue(Rules.chargerAlert(p));

        p.setVideo(false);
        assertFalse(Rules.video(p));
        p.setVideo(true);
        assertTrue(Rules.video(p));
    }

    @Test
    public void nothingHappensWhenProtectionIsOff() {
        Prefs p = new Prefs(ctx());
        p.setEnabled(false);
        p.setAudio(true);
        p.setVideo(true);
        p.setThreshold(1);
        p.setFailCount(0);
        p.setFailsLog("");

        new AdminReceiver().onPasswordFailed(ctx(), new Intent());

        assertEquals("الحماية مقفولة: مفيش عدّاد ولا أحداث", 0, new Prefs(ctx()).failCount());
        assertEquals("", new Prefs(ctx()).failsLog());
    }

    @Test
    public void thresholdCountsFailuresAndResetsOnSuccess() {
        Prefs p = new Prefs(ctx());
        p.setEnabled(true);
        p.setAudio(false);
        p.setVideo(false);
        p.setThreshold(3);
        p.setFailCount(0);
        p.setFailsLog("");

        AdminReceiver r = new AdminReceiver();
        r.onPasswordFailed(ctx(), new Intent());
        r.onPasswordFailed(ctx(), new Intent());
        assertEquals(2, new Prefs(ctx()).failCount());

        r.onPasswordSucceeded(ctx(), new Intent());
        assertEquals("الدخول الصح بيصفّر العدّاد", 0, new Prefs(ctx()).failCount());
    }

    @Test
    public void tenQuickFailuresTriggerTheRepeatAlert() {
        Prefs p = new Prefs(ctx());
        p.setEnabled(true);
        p.setAudio(false);
        p.setVideo(false);
        p.setRepeatAlert(true);
        p.setThreshold(99);
        p.setFailCount(0);
        p.setFailsLog("");

        AdminReceiver r = new AdminReceiver();
        for (int i = 0; i < 9; i++) r.onPasswordFailed(ctx(), new Intent());
        assertEquals("قبل العاشر: العدّاد شغال عادي", 9, new Prefs(ctx()).failCount());
        assertTrue("سجل المحاولات مليان", new Prefs(ctx()).failsLog().length() > 0);

        r.onPasswordFailed(ctx(), new Intent());
        assertEquals("بعد العاشر: العدّاد اتصفّر", 0, new Prefs(ctx()).failCount());
        assertEquals("وسجل المحاولات اتصفّر برضه", "", new Prefs(ctx()).failsLog());
    }

    @Test
    public void repeatAlertCanBeTurnedOff() {
        Prefs p = new Prefs(ctx());
        p.setEnabled(true);
        p.setAudio(false);
        p.setVideo(false);
        p.setRepeatAlert(false);
        p.setThreshold(99);
        p.setFailCount(0);
        p.setFailsLog("");

        AdminReceiver r = new AdminReceiver();
        for (int i = 0; i < 12; i++) r.onPasswordFailed(ctx(), new Intent());
        assertEquals("المفتاح مقفول: مفيش تصفير للمتكرر", 12, new Prefs(ctx()).failCount());
    }

    @Test
    public void bootStartRuleFollowsTheSwitch() {
        Prefs p = new Prefs(ctx());
        p.setEnabled(true);
        p.setAutoStart(false);
        assertFalse(Rules.bootStart(p));
        p.setAutoStart(true);
        assertTrue(Rules.bootStart(p));
        p.setEnabled(false);
        assertFalse(Rules.bootStart(p));
    }

    @Test
    public void everyFeatureCardIsCompleteAndAlive() {
        String[][] f = FeaturesActivity.features();
        assertEquals("عدد المميزات حسب النسخة", BuildConfig.STORE_EDITION ? 13 : 15, f.length);
        for (String[] row : f) {
            assertEquals("كل صف ٦ أعمدة", 6, row.length);
            assertTrue("اسم الميزة مش فاضي", row[1] != null && row[1].length() > 2);
            assertTrue("حالة معروفة: " + row[1],
                    "مُفعّلة".equals(row[2]) || "جزئية".equals(row[2]) || "قيد التنفيذ".equals(row[2]));
            assertTrue("شرح للميزة: " + row[1], row[3] != null && row[3].length() > 20);
            assertTrue("طريقة التفعيل: " + row[1], row[4] != null && row[4].length() > 10);
            int target = Integer.parseInt(row[5]);
            assertTrue("هدف التنقل معروف: " + row[1], target >= 0 && target <= 5);
            String all = row[1] + row[3] + row[4];
            assertFalse("ممنوع أي بند عن التمويه أو إخفاء الأيقونة: " + row[1],
                    all.contains("التمويه") || all.contains("إخفاء الأيقونة") || all.contains("آلة حاسبة"));
        }
    }
}
