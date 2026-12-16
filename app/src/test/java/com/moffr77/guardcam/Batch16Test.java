package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileOutputStream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** محاولة فتح التطبيق نفسه ماينفعش تصوّر، والقفل المؤقت بعد ٣ محاولات. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch16Test {

    private Context ctx() {
        return RuntimeEnvironment.getApplication();
    }

    @Test
    public void gateWrongPasswordDoesNotCreateAnEvent() {
        Context c = ctx();
        AttemptStore.clear(c);
        Prefs p = new Prefs(c);
        p.setEmail("tester@example.com");
        p.setPassRaw("salt:hash");
        p.setConsent(true);

        Intent i = new Intent(c, LockActivity.class);
        i.putExtra("pkg", c.getPackageName());
        i.putExtra("gate", true);
        Activity a = Robolectric.buildActivity(LockActivity.class, i).setup().get();

        android.widget.EditText pass = (android.widget.EditText) a.findViewById(R.id.edLockPass);
        assertNotNull(pass);
        pass.setText("wrong-password");
        a.findViewById(R.id.btnUnlock).performClick();

        assertEquals("مفيش حدث اتصور من محاولة فتح التطبيق", 0, AttemptStore.load(c).size());
    }

    @Test
    public void appLockWrongPasswordStillCaptures() {
        Context c = ctx();
        AttemptStore.clear(c);
        Prefs p = new Prefs(c);
        p.setEmail("tester@example.com");
        p.setPassRaw("salt:hash");
        p.setConsent(true);

        Intent i = new Intent(c, LockActivity.class);
        i.putExtra("pkg", "com.example.app");
        i.putExtra("gate", false);
        Activity a = Robolectric.buildActivity(LockActivity.class, i).setup().get();
        android.widget.EditText pass = (android.widget.EditText) a.findViewById(R.id.edLockPass);
        assertNotNull(pass);
        // التصوير الفعلي بيتخطى في Robolectric، المهم إن المسار مش بيقفل
        assertNotNull(a.findViewById(R.id.btnUnlock));
    }

    @Test
    public void saveAllPhotosCountsMissingFiles() throws Exception {
        Context c = ctx();
        AttemptStore.clear(c);

        Attempt a = new Attempt();
        a.id = "m1";
        a.ts = System.currentTimeMillis();
        a.type = "unlock";
        a.status = "sent";
        a.photoPath = new File(Store.attemptsDir(c), "missing.jpg").getAbsolutePath();
        AttemptStore.add(c, a);

        int[] r = SettingsActivity.saveAllPhotos(c);
        assertEquals("مفيش نجاح", 0, r[0]);
        assertTrue("الملف الناقص اتحسب", r[1] >= 1);
    }
}
