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
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** نسخة احتياطية تلقائية أسبوعية + مشاركة آخر نسخة. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch18Test {

    private static final long DAY = 24L * 60L * 60L * 1000L;

    private Context ctx() {
        return RuntimeEnvironment.getApplication();
    }

    @Test
    public void autoBackupRule() {
        Prefs p = new Prefs(ctx());
        long now = System.currentTimeMillis();

        assertFalse("مفيش أحداث = مفيش نسخة", Backup.shouldAutoBackup(p, 0, now));

        p.setLastBackupAt(0L);
        assertTrue("أول مرة", Backup.shouldAutoBackup(p, 3, now));

        p.setLastBackupAt(now - 2 * DAY);
        assertFalse("عملها من يومين", Backup.shouldAutoBackup(p, 3, now));

        p.setLastBackupAt(now - 9 * DAY);
        assertTrue("عدّت أسبوع", Backup.shouldAutoBackup(p, 3, now));
    }

    @Test
    public void latestReturnsTheNewestBackup() throws Exception {
        Context c = ctx();
        AttemptStore.clear(c);
        File dir = Store.attemptsDir(c);
        for (File f : dir.listFiles()) {
            if (f.getName().startsWith("guardcam-backup-")) f.delete();
        }

        File old = new File(dir, "guardcam-backup-2020-01-01-0000.zip");
        FileOutputStream f1 = new FileOutputStream(old);
        f1.write(new byte[16]);
        f1.close();
        old.setLastModified(System.currentTimeMillis() - 5 * DAY);

        File fresh = new File(dir, "guardcam-backup-2020-01-02-0000.zip");
        FileOutputStream f2 = new FileOutputStream(fresh);
        f2.write(new byte[16]);
        f2.close();

        File latest = Backup.latest(c);
        assertNotNull(latest);
        assertTrue("أحدث ملف", latest.getName().equals(fresh.getName()));
        old.delete();
        fresh.delete();
    }

    @Test
    public void latestIsNullWhenThereIsNoBackup() {
        Context c = ctx();
        File dir = Store.attemptsDir(c);
        File[] files = dir.listFiles();
        if (files != null) {
            for (File f : files) if (f.getName().startsWith("guardcam-backup-")) f.delete();
        }
        assertNull(Backup.latest(c));
    }

    @Test
    public void settingsHasShareBackupButton() {
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        assertNotNull("زر مشاركة النسخة", a.findViewById(R.id.btnShareBackup));
    }
}
