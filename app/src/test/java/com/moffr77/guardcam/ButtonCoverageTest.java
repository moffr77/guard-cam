package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * بيغطي كل زرار في كل شاشة: بيدوس عليه ويتأكد إن مفيش كراش،
 * وإن الأزرار اللي بتفتح شاشات فعلاً بتفتحها.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class ButtonCoverageTest {

    private List<Button> buttons(View v) {
        List<Button> out = new ArrayList<Button>();
        collect(v, out);
        return out;
    }

    private void collect(View v, List<Button> out) {
        if (v == null) return;
        if (v instanceof Button) out.add((Button) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    private int clickAll(Activity a, String screen) {
        List<Button> list = buttons(a.getWindow().getDecorView());
        int clicked = 0;
        for (int i = 0; i < list.size(); i++) {
            Button b = list.get(i);
            String label = String.valueOf(b.getText());
            try {
                b.performClick();
                clicked++;
            } catch (Throwable t) {
                throw new AssertionError("زرار «" + label + "» في شاشة " + screen + " كسر: " + t);
            }
        }
        return clicked;
    }

    @Test
    public void mainScreenButtons() {
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        int n = clickAll(a, "الرئيسية");
        assertTrue("لازم يكون فيه أزرار في الرئيسية", n >= 4);
    }

    @Test
    public void settingsScreenButtons() {
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        int n = clickAll(a, "الإعدادات");
        assertTrue("الإعدادات فيها أزرار كتير", n >= 5);
    }

    @Test
    public void diagnosticScreenButtons() {
        Activity a = Robolectric.buildActivity(DiagnosticActivity.class).setup().get();
        int n = clickAll(a, "فحص شامل");
        assertTrue("فحص شامل فيه أزرار تجارب", n >= 4);
    }

    @Test
    public void setupScreenButtons() {
        Activity a = Robolectric.buildActivity(SetupActivity.class).setup().get();
        int n = clickAll(a, "الإعداد الأولي");
        assertTrue(n >= 1);
    }

    @Test
    public void lockScreenButtons() {
        Intent i = new Intent(RuntimeEnvironment.getApplication(), LockActivity.class);
        i.putExtra("pkg", "com.moffr77.guardcam");
        Activity a = Robolectric.buildActivity(LockActivity.class, i).setup().get();
        assertTrue(clickAll(a, "القفل") >= 1);
    }

    @Test
    public void galleryButtons() {
        Activity a = Robolectric.buildActivity(GalleryActivity.class).setup().get();
        clickAll(a, "الألبوم");
    }

    @Test
    public void detailButtons() {
        Attempt x = new Attempt();
        x.id = "btn1";
        x.ts = System.currentTimeMillis();
        x.type = "unlock";
        x.hasLoc = true;
        x.lat = 31.0;
        x.lon = 31.0;
        x.status = "sent";
        AttemptStore.add(RuntimeEnvironment.getApplication(), x);

        Intent i = new Intent(RuntimeEnvironment.getApplication(), DetailActivity.class);
        i.putExtra("id", "btn1");
        Activity a = Robolectric.buildActivity(DetailActivity.class, i).setup().get();
        assertTrue(clickAll(a, "التفاصيل") >= 2);
    }

    @Test
    public void albumButtonOpensGallery() {
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.findViewById(R.id.btnAlbum).performClick();
        Intent next = Shadows.shadowOf(a).getNextStartedActivity();
        assertNotNull("زرار الألبوم لازم يفتح شاشة", next);
        assertTrue(next.getComponent().getClassName().contains("GalleryActivity"));
    }

    @Test
    public void settingsButtonOpensSettings() {
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.findViewById(R.id.btnSettings).performClick();
        Intent next = Shadows.shadowOf(a).getNextStartedActivity();
        assertNotNull(next);
        assertTrue(next.getComponent().getClassName().contains("SettingsActivity"));
    }

    @Test
    public void diagButtonOpensDiagnostics() {
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.findViewById(R.id.btnDiag).performClick();
        Intent next = Shadows.shadowOf(a).getNextStartedActivity();
        assertNotNull(next);
        assertTrue(next.getComponent().getClassName().contains("DiagnosticActivity"));
    }

    @Test
    public void lifecycleSurvivesResumePause() {
        ActivityController<MainActivity> c = Robolectric.buildActivity(MainActivity.class).setup();
        c.pause().resume().pause().resume();
        assertNotNull(c.get());
        c.destroy();
    }

    @Test
    public void autoCheckProducesAndStoresResults() {
        List<AutoCheck.Item> items = AutoCheck.run(RuntimeEnvironment.getApplication());
        assertTrue("لازم يكون فيه نتايج فحص", items.size() >= 8);
        List<AutoCheck.Item> stored = AutoCheck.last(RuntimeEnvironment.getApplication());
        assertTrue("النتايج لازم تتحفظ", stored.size() == items.size());
        String summary = AutoCheck.summary(RuntimeEnvironment.getApplication());
        assertTrue("ملخص الفحص لازم يبان", summary.length() > 0);
    }

    @Test
    public void deviceTokenIsStableAndRandom() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        String t1 = p.deviceToken();
        String t2 = p.deviceToken();
        assertTrue("التوكن لازم يكون ٣٢ حرف hex على الأقل", t1.matches("[a-f0-9]{32,}"));
        assertTrue("نفس التوكن في كل مرة", t1.equals(t2));
        assertTrue("التوكن بيتحفظ", new Prefs(RuntimeEnvironment.getApplication()).deviceToken().equals(t1));
    }

    @Test
    public void newScreensButtons() {
        int n = clickAll(Robolectric.buildActivity(FeaturesActivity.class).setup().get(), "الميزات");
        assertTrue("شبكة الميزات فيها زرار رجوع", n >= 1);
        n = clickAll(Robolectric.buildActivity(NotificationsActivity.class).setup().get(), "الإشعارات");
        assertTrue("الإشعارات فيها زرار رجوع", n >= 1);
        n = clickAll(Robolectric.buildActivity(MapActivity.class).setup().get(), "الخريطة");
        assertTrue("الخريطة فيها زراري فتح ورجوع", n >= 2);
        n = clickAll(Robolectric.buildActivity(SplashActivity.class).setup().get(), "البداية");
        assertTrue(n >= 0);
    }
}
