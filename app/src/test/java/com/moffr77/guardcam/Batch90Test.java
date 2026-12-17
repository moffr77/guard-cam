package com.moffr77.guardcam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.view.View;
import android.widget.TextView;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;

/** المجموعة ٩٠: سطر حالة النسخة الاحتياطية + تبهيت زر المشاركة لو مفيش نسخة. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch90Test {

    @After
    public void clean() {
        AttemptStore.clear(RuntimeEnvironment.getApplication());
        File dir = Store.attemptsDir(RuntimeEnvironment.getApplication());
        File[] fs = dir.listFiles();
        if (fs != null) for (File f : fs) if (f.isFile()) f.delete();
    }

    private void seed() throws Exception {
        File dir = Store.attemptsDir(RuntimeEnvironment.getApplication());
        dir.mkdirs();
        File photo = new File(dir, "b90.jpg");
        java.io.FileOutputStream o = new java.io.FileOutputStream(photo);
        o.write(new byte[] { 5, 5, 5 });
        o.close();
        Attempt a = new Attempt();
        a.id = "b90";
        a.ts = System.currentTimeMillis();
        a.type = "unlock";
        a.status = "sent";
        a.photoPath = photo.getAbsolutePath();
        AttemptStore.add(RuntimeEnvironment.getApplication(), a);
    }

    @Test
    public void noBackupSaysSoAndDimsShare() {
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        TextView t = (TextView) a.findViewById(R.id.txtBackupStatus);
        assertNotNull(t);
        assertTrue("لازم يقول مفيش نسخة: " + t.getText(), String.valueOf(t.getText()).contains("مفيش نسخة احتياطية"));
        View share = a.findViewById(R.id.btnShareBackup);
        assertTrue("زر المشاركة لازم يبهت", !share.isEnabled());
        assertEquals(0.38f, share.getAlpha(), 0.001f);
    }

    @Test
    public void afterPlainBackupStatusShowsTimeSizeAndKind() throws Exception {
        seed();
        Backup.create(RuntimeEnvironment.getApplication());
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        String s = String.valueOf(((TextView) a.findViewById(R.id.txtBackupStatus)).getText());
        assertTrue("فيه وقت: " + s, s.contains("آخر نسخة:"));
        assertTrue("فيه حجم: " + s, s.contains("كيلو") || s.contains("ميجا"));
        assertTrue("بيقول إنها عادية: " + s, s.contains("عادية"));
        assertTrue("زر المشاركة شغال", a.findViewById(R.id.btnShareBackup).isEnabled());
    }

    @Test
    public void encryptedBackupIsLabelled() throws Exception {
        seed();
        Backup.create(RuntimeEnvironment.getApplication(), "كلمة-سر-90");
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        String s = String.valueOf(((TextView) a.findViewById(R.id.txtBackupStatus)).getText());
        assertTrue("لازم يقول مشفرة: " + s, s.contains("مشفرة"));
    }
}
