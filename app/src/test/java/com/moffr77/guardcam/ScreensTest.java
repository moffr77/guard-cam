package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Intent;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Switch;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** كل شاشة لازم تفتح من غير كراش، والمفاتيح في الرئيسية لازم تكون موجودة. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class ScreensTest {

    @Test
    public void mainScreenOpens() {
        ActivityController<MainActivity> c = Robolectric.buildActivity(MainActivity.class).setup();
        MainActivity a = c.get();
        assertNotNull(a);
        assertNotNull(a.findViewById(R.id.txtStatus));
        assertNotNull(a.findViewById(R.id.featureGrid));
        assertNotNull(a.findViewById(R.id.btnDiag));
    }

    @Test
    public void settingsScreenOpens() {
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        assertNotNull(a.findViewById(R.id.swEnabled));
        assertNotNull(a.findViewById(R.id.swAutoStart));
        assertNotNull("سطر الشفافية", a.findViewById(R.id.txtTransparency));
        assertNotNull(a.findViewById(R.id.swShutdown));
        assertNotNull(a.findViewById(R.id.swRepeat));
        assertNotNull(a.findViewById(R.id.swSms));
        assertNotNull(a.findViewById(R.id.edSmsNumber));
    }

    @Test
    public void diagnosticScreenOpens() {
        Activity a = Robolectric.buildActivity(DiagnosticActivity.class).setup().get();
        assertNotNull(a.findViewById(R.id.diagBox));
        ViewGroup box = a.findViewById(R.id.diagBox);
        assertTrue("لازم يكون فيه صفوف فحص", box.getChildCount() >= 15);
    }

    @Test
    public void setupScreenOpens() {
        Activity a = Robolectric.buildActivity(SetupActivity.class).setup().get();
        assertNotNull(a.findViewById(R.id.edEmail));
    }

    @Test
    public void galleryAndLockOpen() {
        Activity g = Robolectric.buildActivity(GalleryActivity.class).setup().get();
        assertNotNull(g);
        Intent lockIntent = new Intent(RuntimeEnvironment.getApplication(), LockActivity.class);
        lockIntent.putExtra("pkg", "com.moffr77.guardcam");
        Activity l = Robolectric.buildActivity(LockActivity.class, lockIntent).setup().get();
        assertNotNull(l.findViewById(R.id.edLockPass));
    }

    @Test
    public void detailScreenOpensWithAnAttempt() {
        Attempt a = new Attempt();
        a.id = "test1";
        a.ts = System.currentTimeMillis();
        a.type = "unlock";
        a.note = "تجربة";
        a.hasLoc = true;
        a.lat = 31.04;
        a.lon = 31.38;
        a.address = "المنصورة";
        a.status = "sent";
        AttemptStore.add(RuntimeEnvironment.getApplication(), a);

        Intent detailIntent = new Intent(RuntimeEnvironment.getApplication(), DetailActivity.class);
        detailIntent.putExtra("id", "test1");
        Activity d = Robolectric.buildActivity(DetailActivity.class, detailIntent).setup().get();
        assertNotNull(d.findViewById(R.id.txtPlace));
        assertNotNull(d.findViewById(R.id.btnLoadMap));
    }

    @Test
    public void appLockPickerOpens() {
        Activity a = Robolectric.buildActivity(AppLockPickerActivity.class).setup().get();
        assertNotNull(a);
    }

    @Test
    public void consentScreenIsRequiredAndSavesAgreement() {
        Activity a = Robolectric.buildActivity(ConsentActivity.class).setup().get();
        Prefs p = new Prefs(a);
        assertFalse("مفيش موافقة قبل الدوس", p.consent());
        a.findViewById(R.id.btnAgree).performClick();
        assertTrue("الموافقة بتتحفظ", new Prefs(a).consent());
    }
}
