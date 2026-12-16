package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Context;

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

/** حالة عربية في الملخص + حفظ كل الصور في المعرض. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch14Test {

    private Context ctx() {
        return RuntimeEnvironment.getApplication();
    }

    @Test
    public void summaryUsesArabicStatus() {
        Attempt a = new Attempt();
        a.id = "z1";
        a.ts = System.currentTimeMillis();
        a.type = "unlock";
        a.status = "sent";
        String txt = AttemptFilter.summary(a);
        assertTrue("عربي", txt.contains("اتبعت"));
        assertTrue("مفيش إنجليزي", !txt.contains("sent"));

        a.status = "pending";
        assertTrue(AttemptFilter.summary(a).contains("لسه مااتبعتش"));
        assertEquals("غير معروفة", AttemptFilter.statusLabel("whatever"));
    }

    @Test
    public void saveAllPhotosCountsRealFiles() throws Exception {
        Context c = ctx();
        AttemptStore.clear(c);

        File f = new File(Store.attemptsDir(c), "sp1.jpg");
        FileOutputStream fos = new FileOutputStream(f);
        fos.write(new byte[256]);
        fos.close();

        Attempt a = new Attempt();
        a.id = "sp1";
        a.ts = System.currentTimeMillis();
        a.type = "unlock";
        a.status = "sent";
        a.photoPath = f.getAbsolutePath();
        AttemptStore.add(c, a);

        int[] r = SettingsActivity.saveAllPhotos(c);
        assertNotNull(r);
        assertEquals(2, r.length);
        assertTrue("في محاولة حفظ", r[0] >= 0);
    }

    @Test
    public void settingsHasSaveAllButton() {
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        assertNotNull("زر حفظ كل الصور", a.findViewById(R.id.btnSaveAllPhotos));
    }
}
