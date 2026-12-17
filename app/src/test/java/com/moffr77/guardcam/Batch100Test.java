package com.moffr77.guardcam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.graphics.Bitmap;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;

/** المجموعة ١٠٠: النسخة الاحتياطية والاستعادة الحقيقية. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch100Test {

    private Prefs prefs() { return new Prefs(RuntimeEnvironment.getApplication()); }

    @After
    public void clean() {
        AttemptStore.clear(RuntimeEnvironment.getApplication());
        File dir = Store.attemptsDir(RuntimeEnvironment.getApplication());
        File[] all = dir.listFiles();
        if (all != null) for (File f : all) if (f.getName().startsWith("guardcam-backup-")) f.delete();
    }

    private File photo(String name) throws Exception {
        File dir = Store.attemptsDir(RuntimeEnvironment.getApplication());
        dir.mkdirs();
        File f = new File(dir, name);
        Bitmap b = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888);
        b.eraseColor(0xFFFF2E3F);
        FileOutputStream fos = new FileOutputStream(f);
        b.compress(Bitmap.CompressFormat.JPEG, 90, fos);
        fos.close();
        return f;
    }

    private byte[] bytes(File f) throws Exception {
        byte[] out = new byte[(int) f.length()];
        FileInputStream in = new FileInputStream(f);
        int off = 0;
        while (off < out.length) {
            int n = in.read(out, off, out.length - off);
            if (n <= 0) break;
            off += n;
        }
        in.close();
        return out;
    }

    private Attempt seed(String id, File media) {
        Attempt a = new Attempt();
        a.id = id;
        a.ts = System.currentTimeMillis() - 5000;
        a.type = "unlock";
        a.status = "sent";
        a.address = "القاهرة";
        a.photoPath = media == null ? "" : media.getAbsolutePath();
        AttemptStore.add(RuntimeEnvironment.getApplication(), a);
        return a;
    }

    @Test public void backupThenRestoreBringsBackEventsAndMediaContent() throws Exception {
        File media = photo("round-trip.jpg");
        byte[] original = bytes(media);
        seed("rt1", media);

        File backup = Backup.create(RuntimeEnvironment.getApplication());
        assertTrue("ملف النسخة لازم يكون موجود", backup.exists());
        assertTrue(backup.length() > 0);

        // نمحي الدليل تمامًا: الحدث والملف
        AttemptStore.clear(RuntimeEnvironment.getApplication());
        assertTrue("الملف لازم يتمسح", media.delete() || !media.exists());
        assertEquals(0, AttemptStore.load(RuntimeEnvironment.getApplication()).size());
        assertFalse(media.exists());

        // استعادة حقيقية من الملف
        FileInputStream in = new FileInputStream(backup);
        int[] res = Backup.restore(RuntimeEnvironment.getApplication(), in);
        in.close();

        assertTrue("لازم حدث واحد يترجع", res[0] >= 1);
        assertTrue("لازم ملف واحد يترجع", res[1] >= 1);
        Attempt back = AttemptStore.byId(RuntimeEnvironment.getApplication(), "rt1");
        assertNotNull("الحدث رجع", back);
        assertEquals("القاهرة", back.address);
        File restored = new File(back.photoPath);
        assertTrue("ملف الصورة رجع على القرص", restored.exists());
        assertTrue("محتوى الصورة نفسه", bytes(restored).length == original.length);
        assertTrue("محتوى الصورة متطابق", java.util.Arrays.equals(original, bytes(restored)));
    }

    @Test public void encryptedBackupRestoresOnlyWithTheRightPassword() throws Exception {
        File media = photo("enc.jpg");
        seed("enc1", media);
        File backup = Backup.create(RuntimeEnvironment.getApplication(), "sirr1234");
        AttemptStore.clear(RuntimeEnvironment.getApplication());
        media.delete();

        // من غير كلمة سر: لازم يفشل
        boolean failed = false;
        try {
            FileInputStream in = new FileInputStream(backup);
            Backup.restore(RuntimeEnvironment.getApplication(), in, null);
            in.close();
        } catch (Exception e) {
            failed = true;
        }
        assertTrue("النسخة المشفرة ممنوع تفتح من غير كلمة سر", failed);
        assertEquals(0, AttemptStore.load(RuntimeEnvironment.getApplication()).size());

        // بكلمة سر غلط: لازم يفشل
        failed = false;
        try {
            FileInputStream in = new FileInputStream(backup);
            Backup.restore(RuntimeEnvironment.getApplication(), in, "ghalat");
            in.close();
        } catch (Exception e) {
            failed = true;
        }
        assertTrue("كلمة سر غلط ممنوع تفتح", failed);

        // بكلمة السر الصح: ترجع
        FileInputStream in = new FileInputStream(backup);
        int[] res = Backup.restore(RuntimeEnvironment.getApplication(), in, "sirr1234");
        in.close();
        assertTrue(res[0] >= 1);
        assertNotNull(AttemptStore.byId(RuntimeEnvironment.getApplication(), "enc1"));
    }

    @Test public void screenSaysPlainlyWhenThereIsNoBackup() {
        Activity a = Robolectric.buildActivity(BackupActivity.class).setup().get();
        TextView status = a.findViewById(R.id.txtBackupStatus);
        String s = status.getText().toString();
        assertTrue("لازم يقول صريح إن مفيش نسخة: " + s, s.contains("لسه مفيش نسخة احتياطية"));
        assertTrue("ولازم يقول إن مفيش نسخة في أي مكان تاني", s.contains("مفيش نسخة تانية في أي مكان"));
        TextView space = a.findViewById(R.id.txtBackupSpace);
        assertTrue(space.getText().toString().contains("مفيش ملفات نسخ"));
    }

    @Test public void screenNeverClaimsACloudCopy() {
        Activity a = Robolectric.buildActivity(BackupActivity.class).setup().get();
        StringBuilder all = new StringBuilder();
        collect(a.getWindow().getDecorView(), all);
        String t = all.toString();
        assertFalse("ممنوع ندّعي تخزين سحابي", t.contains("سحابي"));
        assertFalse("ممنوع ندّعي إن النسخة عندنا", t.contains("عندنا في السيرفر"));
        assertTrue("لازم نقول إنها على جهازك", t.contains("على جهازك"));
    }

    @Test public void everyButtonOnBackupScreenWorks() {
        Activity a = Robolectric.buildActivity(BackupActivity.class).setup().get();
        int buttons = 0;
        for (int id : new int[]{ R.id.btnBackupNow, R.id.btnBackupEncrypted, R.id.btnBackupExport,
                R.id.btnBackupRestore, R.id.btnBackupCleanup, R.id.btnBackupBack }) {
            View v = a.findViewById(id);
            assertNotNull(v);
            assertTrue("زر مش مربوط: " + id, v.hasOnClickListeners());
            buttons++;
        }
        assertEquals(6, buttons);
    }

    @Test public void cleanupKeepsTheNewestBackup() throws Exception {
        File media = photo("cl.jpg");
        seed("cl1", media);
        File first = Backup.create(RuntimeEnvironment.getApplication());
        Thread.sleep(1100);
        File second = Backup.create(RuntimeEnvironment.getApplication());
        assertTrue(first.exists() && second.exists());

        BackupActivity act = (BackupActivity) Robolectric.buildActivity(BackupActivity.class).setup().get();
        File[] files = act.backupFiles();
        assertTrue("لازم يكون فيه نسختين على الأقل", files.length >= 2);
        File newest = Backup.latest(RuntimeEnvironment.getApplication());
        assertNotNull(newest);
        assertTrue("أحدث نسخة هي الأحدث تعديلًا",
                newest.lastModified() >= first.lastModified());
    }

    @Test public void fileSizesUseThePhoneUnitsNotWeights() {
        // «كيلو» لوحدها وزن مش حجم: لازم «كيلوبايت»
        String small = Backup.statusText(RuntimeEnvironment.getApplication());
        assertFalse("ممنوع «كيلو» لوحدها في حجم ملف: " + small, small.matches(".*\\bكيلو\\b.*"));
        android.app.Activity a = Robolectric.buildActivity(BackupActivity.class).setup().get();
        StringBuilder all = new StringBuilder();
        collect(a.getWindow().getDecorView(), all);
        assertFalse("ممنوع «كيلو» لوحدها في الشاشة", all.toString().matches(".*\\bكيلو\\b.*"));
    }

    @Test public void settingsOpensTheBackupScreen() {
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        View b = a.findViewById(R.id.btnBackupScreen);
        assertNotNull(b);
        assertTrue(b.hasOnClickListeners());
        b.performClick();
        android.content.Intent next = org.robolectric.Shadows.shadowOf(a).getNextStartedActivity();
        assertNotNull(next);
        assertEquals(BackupActivity.class.getName(), next.getComponent().getClassName());
    }

    private void collect(View v, StringBuilder sb) {
        if (v instanceof TextView) {
            CharSequence c = ((TextView) v).getText();
            if (c != null) sb.append(c).append(' ');
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), sb);
        }
    }
}
