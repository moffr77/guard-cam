package com.moffr77.guardcam;

import android.content.Context;
import android.content.Intent;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileInputStream;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** الإيقاف المؤقت واسترجاع النسخة الاحتياطية. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch3Test {

    private Context ctx() {
        return RuntimeEnvironment.getApplication();
    }

    @Test
    public void pauseStopsCaptureThenComesBack() {
        Prefs p = new Prefs(ctx());
        p.setConsent(true);
        p.setEnabled(true);
        p.setAudio(true);
        p.resumeNow();
        assertTrue("شغالة قبل الإيقاف", Rules.recordSession(p));

        p.pauseFor(60);
        assertTrue("الوقت اتسجل", p.paused());
        assertTrue("فاضل حوالي ساعة", p.pauseMinutesLeft() > 55 && p.pauseMinutesLeft() <= 60);
        assertFalse("مفيش تصوير وقت الإيقاف", Rules.recordSession(p));
        assertFalse("ولا فيديو", Rules.video(p));
        assertFalse("ولا تنبيه شريحة", Rules.simAlert(p));

        p.resumeNow();
        assertFalse(p.paused());
        assertTrue("رجعت", Rules.recordSession(p));
    }

    @Test
    public void pauseReceiverPausesAndResumes() {
        Prefs p = new Prefs(ctx());
        p.resumeNow();

        PauseReceiver r = new PauseReceiver();
        r.onReceive(ctx(), new Intent(ctx(), PauseReceiver.class).setAction(PauseReceiver.ACTION_PAUSE));
        assertTrue("الإشعار بيوقف الحماية", new Prefs(ctx()).paused());

        r.onReceive(ctx(), new Intent(ctx(), PauseReceiver.class).setAction(PauseReceiver.ACTION_RESUME));
        assertFalse("وبيرجعها", new Prefs(ctx()).paused());
    }

    @Test
    public void backupRestoresEventsAndSkipsDuplicates() throws Exception {
        Context c = ctx();
        AttemptStore.clear(c);

        Attempt a = new Attempt();
        a.id = "r1";
        a.ts = System.currentTimeMillis();
        a.type = "unlock";
        a.status = "sent";
        File photo = new File(Store.attemptsDir(c), "r1.jpg");
        java.io.FileOutputStream fos = new java.io.FileOutputStream(photo);
        fos.write(new byte[512]);
        fos.close();
        a.photoPath = photo.getAbsolutePath();
        AttemptStore.add(c, a);

        File zip = Backup.create(c);
        assertNotNull(zip);

        AttemptStore.clear(c);
        assertEquals("فاضي بعد المسح", 0, AttemptStore.load(c).size());

        FileInputStream in = new FileInputStream(zip);
        int[] r = Backup.restore(c, in);
        in.close();
        assertEquals("حدث واحد اترجع", 1, r[0]);
        assertTrue("ملف واحد اترجع", r[1] >= 1);
        List<Attempt> back = AttemptStore.load(c);
        assertEquals(1, back.size());
        assertEquals("r1", back.get(0).id);
        assertTrue("الصورة رجعت", new File(back.get(0).photoPath).exists());

        FileInputStream in2 = new FileInputStream(zip);
        int[] r2 = Backup.restore(c, in2);
        in2.close();
        assertEquals("مفيش تكرار", 0, r2[0]);
        assertEquals("لسه حدث واحد", 1, AttemptStore.load(c).size());
    }

    @Test
    public void settingsScreenHasPauseAndRestoreButtons() {
        android.app.Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        assertNotNull("زر الإيقاف المؤقت", a.findViewById(R.id.btnPauseToggle));
        assertNotNull("زر الاسترجاع", a.findViewById(R.id.btnRestore));
        assertNotNull("حالة الإيقاف", a.findViewById(R.id.txtPauseState));
        assertNotNull("شرائح المدة", a.findViewById(R.id.btnOverlay4));
    }
}
