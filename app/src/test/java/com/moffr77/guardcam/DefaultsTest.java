package com.moffr77.guardcam;

import android.app.Activity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Switch;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * الميزات كلها مفتوحة من أول لحظة، والتحكم الحقيقي في Rules مش في الشكل.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class DefaultsTest {

    @Test
    public void everyFeatureIsOnByDefault() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setConsent(true);
        assertTrue("الفيديو", p.video());
        assertTrue("الصوت", p.audio());
        assertTrue("الصورة", p.photo());
        assertTrue("الموقع", p.location());
        assertTrue("الشريحة", p.sim());
        assertTrue("الحركة", p.motion());
        assertTrue("الشاحن", p.chargerAlert());
        assertTrue("الرسائل النصية", p.smsFallback());
        assertTrue("المحاولات المتكررة", p.repeatAlert());
        assertTrue("تنبيه الإطفاء", p.shutdownAlert());
        assertTrue("التشغيل التلقائي", p.autoStart());
    }

    @Test
    public void rulesFollowTheSwitches() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setConsent(true);
        p.setEnabled(true);
        assertTrue("جلسة التسجيل شغالة افتراضيًا", Rules.recordSession(p));
        assertTrue(Rules.video(p));
        assertTrue(Rules.photo(p));
        assertTrue(Rules.location(p));
        assertTrue(Rules.motion(p));

        p.setAudio(false);
        assertTrue("الفيديو لوحده يكفي للتسجيل", Rules.recordSession(p));
        p.setVideo(false);
        assertFalse("مفيش صوت ولا فيديو = مفيش جلسة", Rules.recordSession(p));
        assertFalse(Rules.video(p));

        p.setEnabled(false);
        assertFalse("الحماية مقفولة = مفيش أي ميزة", Rules.photo(p));
        assertFalse(Rules.recordSession(p));
    }

    @Test
    public void settingsSwitchesStartOn() {
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        int[] featureSwitches = new int[] {
                R.id.swVideo, R.id.swMotion, R.id.swCharger,
                R.id.swShutdown, R.id.swRepeat, R.id.swSms, R.id.swAutoStart };
        for (int id : featureSwitches) {
            Switch sw = (Switch) a.findViewById(id);
            assertTrue("المفتاح لازم يبدأ مفتوح: " + id, sw != null && sw.isChecked());
        }
        // الاتنين دول أمنيين ومحتاجين كلمة مرور، فبيبدأوا مقفولين بقصد
        assertEquals("قفل التطبيقات", false, ((Switch) a.findViewById(R.id.swAppLock)).isChecked());
        assertTrue("سطر الشفافية", ((android.widget.TextView) a.findViewById(R.id.txtTransparency)).getText().toString().contains("الكاميرا الأمامية"));
    }

    private int count(Activity a, boolean checked) {
        int n = 0;
        ViewGroup root = (ViewGroup) a.getWindow().getDecorView();
        n = walk(root, checked);
        return n;
    }

    private int walk(ViewGroup g, boolean checked) {
        int n = 0;
        for (int i = 0; i < g.getChildCount(); i++) {
            Object c = g.getChildAt(i);
            if (c instanceof Switch) {
                if (((Switch) c).isChecked() == checked) n++;
            } else if (c instanceof ViewGroup) {
                n += walk((ViewGroup) c, checked);
            }
        }
        return n;
    }

    @Test
    public void photoAndVideoNeverFightOverTheCamera() {
        // جلسة فيديو شغالة + طلب صورة = لازم نوقف الفيديو الأول
        assertTrue(Rules.pauseVideoForPhoto(true, true, true));
        // مفيش جلسة = مفيش داعي نوقف حاجة
        assertFalse(Rules.pauseVideoForPhoto(false, true, true));
        // مش طالبين صورة = سيب الفيديو شغال
        assertFalse(Rules.pauseVideoForPhoto(true, false, true));
        // التصوير مقفول من الإعدادات = سيب الفيديو شغال
        assertFalse(Rules.pauseVideoForPhoto(true, true, false));
    }

    @Test
    public void captureExtrasAreOnAndGated() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setConsent(true);
        p.setEnabled(true);
        assertTrue("الكاميرا الخلفية مفتوحة افتراضيًا", Rules.backCamera(p));
        assertTrue("الصوت المحيطي مفتوح افتراضيًا", Rules.ambientAudio(p));
        assertFalse("الفيديو الصامت اختياري", Rules.clipMode(p));
        assertEquals("مدة الفيديو الصامت", 5, p.clipSeconds());
        assertEquals("مدة الصوت المحيطي", 15, p.ambientSeconds());

        p.setBackCamera(false);
        assertFalse(Rules.backCamera(p));
        p.setAmbientAudio(false);
        assertFalse(Rules.ambientAudio(p));
        p.setClipMode(true);
        assertTrue(Rules.clipMode(p));

        p.setEnabled(false);
        assertFalse("الحماية مقفولة = مفيش تصوير", Rules.backCamera(p));
        assertFalse(Rules.clipMode(p));
        assertFalse(Rules.ambientAudio(p));
    }

    @Test
    public void batteryAlertDefaultsOnAndResets() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setConsent(true);
        p.setEnabled(true);
        assertTrue("تنبيه البطارية مفتوح افتراضيًا", Rules.batteryAlert(p));
        p.setBatteryAlertSent(true);
        assertTrue("بيتبعت مرة واحدة", p.batteryAlertSent());
        p.setBatteryAlertSent(false);
        assertFalse("بيتصفّر لما البطارية ترجع تتشحن", p.batteryAlertSent());
        p.setBatteryAlert(false);
        assertFalse("المفتاح بيوقف التنبيه", Rules.batteryAlert(p));
        p.setEnabled(false);
        assertFalse("الحماية مقفولة = مفيش تنبيه", Rules.batteryAlert(p));
    }

    @Test
    public void lockOverlayShowsForFourSeconds() {
        assertEquals("مدة عرض صورة اللي حاول يفتح", 4000L, LockActivity.SHOW_MS);
    }
}
