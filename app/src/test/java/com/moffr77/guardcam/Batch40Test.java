package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** فتح التطبيق بالبصمة: التفضيل، والتوفر، والرجوع لكلمة المرور. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch40Test {

    private Context ctx() { return RuntimeEnvironment.getApplication(); }

    @Test
    public void bioPreferenceRoundTrips() {
        Prefs p = new Prefs(ctx());
        p.setBioUnlock(false);
        assertFalse(p.bioUnlock());
        p.setBioUnlock(true);
        assertTrue(new Prefs(ctx()).bioUnlock());
        p.setBioUnlock(false);
    }

    @Test
    public void noHardwareMeansNotAvailable() {
        // مفيش مستشعر بصمة في بيئة الاختبار
        assertFalse(Biometrics.available(ctx()));
    }

    @Test
    public void lockScreenFallsBackToPasswordWithoutHardware() {
        Prefs p = new Prefs(ctx());
        p.setBioUnlock(true);
        Intent i = new Intent(ctx(), LockActivity.class);
        i.putExtra("gate", true);
        Activity a = Robolectric.buildActivity(LockActivity.class, i).setup().get();
        assertNotNull("الشاشة فتحت", a);
        View bio = a.findViewById(R.id.btnBio);
        assertNotNull("الزرار موجود في الشاشة", bio);
        assertTrue("مخفي لأن مفيش مستشعر", bio.getVisibility() == View.GONE);
        assertNotNull("كلمة المرور لسه موجودة", a.findViewById(R.id.edLockPass));
        p.setBioUnlock(false);
    }

    @Test
    public void settingsHidesBioRowWithoutHardware() {
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        View row = a.findViewById(R.id.rowBio);
        assertNotNull(row);
        assertTrue("الصف مخفي على الأجهزة اللي مفيهاش بصمة", row.getVisibility() == View.GONE);
    }
}
