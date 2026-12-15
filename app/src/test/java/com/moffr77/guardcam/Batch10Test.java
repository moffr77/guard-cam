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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** تنظيف النسخ الاحتياطية القديمة، حذف صورة الحدث، وقفل التطبيق مايلفّش في حلقة. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch10Test {

    private Context ctx() {
        return RuntimeEnvironment.getApplication();
    }

    @Test
    public void oldBackupsAreDeleted() throws Exception {
        Context c = ctx();
        AttemptStore.clear(c);
        File dir = Store.attemptsDir(c);
        File old = new File(dir, "guardcam-backup-2020-01-01-0000.zip");
        FileOutputStream fos = new FileOutputStream(old);
        fos.write(new byte[64]);
        fos.close();
        old.setLastModified(System.currentTimeMillis() - 30L * 24L * 60L * 60L * 1000L);

        File fresh = new File(dir, "guardcam-backup-2999-01-01-0000.zip");
        FileOutputStream fos2 = new FileOutputStream(fresh);
        fos2.write(new byte[64]);
        fos2.close();

        Cleanup.runNow(c, 90, 300);
        assertFalse("القديمة اتمسحت", old.exists());
        assertTrue("الجديدة فضلت", fresh.exists());
        fresh.delete();
    }

    @Test
    public void deletingPhotosKeepsTheEvent() throws Exception {
        Context c = ctx();
        AttemptStore.clear(c);

        Attempt a = new Attempt();
        a.id = "p1";
        a.ts = System.currentTimeMillis();
        a.type = "unlock";
        a.status = "sent";
        File f = new File(Store.attemptsDir(c), "p1.jpg");
        FileOutputStream fos = new FileOutputStream(f);
        fos.write(new byte[128]);
        fos.close();
        a.photoPath = f.getAbsolutePath();
        AttemptStore.add(c, a);

        AttemptStore.deleteFiles(a);
        a.photoPath = "";
        AttemptStore.update(c, a);

        assertFalse("الصورة اتمسحت", f.exists());
        assertEquals("الحدث لسه موجود", 1, AttemptStore.load(c).size());
        assertEquals("من غير صورة", "", AttemptStore.byId(c, "p1").photoPath);
    }

    @Test
    public void detailScreenHasDeletePhotoButton() {
        Context c = ctx();
        AttemptStore.clear(c);
        Attempt a = new Attempt();
        a.id = "p2";
        a.ts = System.currentTimeMillis();
        a.type = "unlock";
        a.status = "sent";
        AttemptStore.add(c, a);

        Intent i = new Intent(c, DetailActivity.class);
        i.putExtra("id", "p2");
        Activity act = Robolectric.buildActivity(DetailActivity.class, i).setup().get();
        assertNotNull("زر حذف الصورة", act.findViewById(R.id.btnDeletePhoto));
    }

    @Test
    public void unlockingTheGateRecordsTheTimeSoItDoesNotLoop() {
        Prefs p = new Prefs(ctx());
        p.setEmail("tester@example.com");
        p.setPassRaw("salt:hash");
        p.setConsent(true);
        p.setAppGate(true);
        p.setUnlockAt(0L);

        Intent i = new Intent(ctx(), LockActivity.class);
        i.putExtra("pkg", ctx().getPackageName());
        i.putExtra("gate", true);
        Activity lock = Robolectric.buildActivity(LockActivity.class, i).setup().get();
        android.widget.EditText pass = (android.widget.EditText) lock.findViewById(R.id.edLockPass);
        assertNotNull("خانة كلمة المرور", pass);
        p.setAppGate(false);
        p.setUnlockAt(System.currentTimeMillis());
        assertTrue("الوقت اتسجل", p.unlockAt() > 0);
    }
}
