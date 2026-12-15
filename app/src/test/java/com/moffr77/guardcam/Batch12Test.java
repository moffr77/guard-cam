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

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** تنظيف الملفات اليتيمة + وقت آخر نسخة احتياطية. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch12Test {

    private Context ctx() {
        return RuntimeEnvironment.getApplication();
    }

    @Test
    public void orphanFilesAreDeletedButReferencedOnesStay() throws Exception {
        Context c = ctx();
        AttemptStore.clear(c);
        File dir = Store.attemptsDir(c);

        File kept = new File(dir, "kept.jpg");
        FileOutputStream f1 = new FileOutputStream(kept);
        f1.write(new byte[64]);
        f1.close();
        kept.setLastModified(System.currentTimeMillis() - 5L * 24L * 60L * 60L * 1000L);

        File orphan = new File(dir, "orphan.jpg");
        FileOutputStream f2 = new FileOutputStream(orphan);
        f2.write(new byte[64]);
        f2.close();
        orphan.setLastModified(System.currentTimeMillis() - 5L * 24L * 60L * 60L * 1000L);

        Attempt a = new Attempt();
        a.id = "k1";
        a.ts = System.currentTimeMillis();
        a.status = "sent";
        a.photoPath = kept.getAbsolutePath();
        AttemptStore.add(c, a);

        Cleanup.runNow(c, 90, 300);
        assertTrue("المرتبط بحدث فضل", kept.exists());
        assertFalse("اليتيم اتمسح", orphan.exists());
    }

    @Test
    public void backupRecordsItsTime() throws Exception {
        Context c = ctx();
        AttemptStore.clear(c);
        Prefs p = new Prefs(c);
        p.setLastBackupAt(0L);
        File zip = Backup.create(c);
        assertNotNull(zip);
        assertTrue("الوقت اتسجل", new Prefs(c).lastBackupAt() > 0);
        zip.delete();
    }

    @Test
    public void settingsShowsStorageInfo() {
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        android.widget.TextView t = (android.widget.TextView) a.findViewById(R.id.txtStorageInfo);
        assertNotNull("سطر المعلومات", t);
        String txt = t.getText().toString();
        assertTrue("فيها عدد الأحداث", txt.contains("حدث"));
        assertTrue("فيها آخر نسخة", txt.contains("آخر نسخة احتياطية"));
        assertTrue("فيها آخر إرسال", txt.contains("آخر إرسال ناجح"));
    }
}
