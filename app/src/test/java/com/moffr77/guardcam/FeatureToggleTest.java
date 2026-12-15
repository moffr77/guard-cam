package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Switch;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** كل كارت ميزة لازم يكون مفتاح حقيقي: يتضغط، يتغير، ويتحفظ بعد ما الشاشة تقفل وتفتح. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class FeatureToggleTest {

    private ViewGroup grid(Activity a) {
        return (ViewGroup) a.findViewById(R.id.featureGrid);
    }

    @Test
    public void sevenFeatureCardsEachWithASwitch() {
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        ViewGroup grid = grid(a);
        assertEquals("عدد كروت الميزات", 7, grid.getChildCount());
        for (int i = 0; i < grid.getChildCount(); i++) {
            View card = grid.getChildAt(i);
            Switch sw = (Switch) card.findViewById(R.id.featSwitch);
            TextView name = (TextView) card.findViewById(R.id.featName);
            assertNotNull("كارت " + i + " لازم يكون فيه مفتاح", sw);
            assertNotNull(name);
            assertTrue("الكارت لازم يكون قابل للضغط", card.isClickable());
        }
    }

    @Test
    public void togglingVideoOffPersistsAfterReopen() {
        Context ctx = RuntimeEnvironment.getApplication();
        Prefs p = new Prefs(ctx);
        p.setVideo(true);

        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        ViewGroup grid = grid(a);
        Switch video = (Switch) grid.getChildAt(0).findViewById(R.id.featSwitch);
        assertTrue("المفتاح بيبدأ شغال", video.isChecked());

        video.setChecked(false);
        assertFalse("الإعداد لازم يتغير فورًا", new Prefs(ctx).video());

        // اقفل الشاشة وافتحها من جديد
        Activity a2 = Robolectric.buildActivity(MainActivity.class).setup().get();
        Switch video2 = (Switch) grid(a2).getChildAt(0).findViewById(R.id.featSwitch);
        assertFalse("لازم يفضل مقفول بعد إعادة الفتح", video2.isChecked());
    }

    @Test
    public void tappingTheCardItselfTogglesTheSwitch() {
        Context ctx = RuntimeEnvironment.getApplication();
        new Prefs(ctx).setMotion(true);
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        View card = grid(a).getChildAt(5); // كشف الحركة
        Switch sw = (Switch) card.findViewById(R.id.featSwitch);
        assertTrue(sw.isChecked());
        card.performClick();
        assertFalse("الضغط على الكارت نفسه لازم يقلب المفتاح", new Prefs(ctx).motion());
    }

    @Test
    public void allFeaturePrefsPersistIndependently() {
        Context ctx = RuntimeEnvironment.getApplication();
        Prefs p = new Prefs(ctx);
        p.setVideo(false);
        p.setAudio(false);
        p.setPhoto(false);
        p.setLocation(false);
        p.setSim(false);
        p.setMotion(false);
        p.setChargerAlert(false);

        Prefs again = new Prefs(ctx);
        assertFalse(again.video());
        assertFalse(again.audio());
        assertFalse(again.photo());
        assertFalse(again.location());
        assertFalse(again.sim());
        assertFalse(again.motion());
        assertFalse(again.chargerAlert());
    }

    @Test
    public void defaultsAreOn() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        assertTrue(p.video());
        assertTrue(p.audio());
        assertTrue(p.photo());
        assertTrue(p.location());
        assertTrue(p.sim());
        assertTrue(p.motion());
        assertTrue(p.chargerAlert());
    }
}
