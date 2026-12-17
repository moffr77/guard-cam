package com.moffr77.guardcam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.widget.EditText;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlertDialog;

import java.io.File;

/** المجموعة ٨٨: واجهة النسخة الاحتياطية المشفرة من شاشة الإعدادات. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch88Test {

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
        File photo = new File(dir, "s88.jpg");
        java.io.FileOutputStream o = new java.io.FileOutputStream(photo);
        o.write(new byte[] { 1, 2, 3 });
        o.close();
        Attempt a = new Attempt();
        a.id = "s88";
        a.ts = System.currentTimeMillis();
        a.type = "unlock";
        a.status = "sent";
        a.photoPath = photo.getAbsolutePath();
        AttemptStore.add(RuntimeEnvironment.getApplication(), a);
    }

    private EditText passwordField(AlertDialog d) {
        android.view.View v = d.findViewById(android.R.id.content);
        return find(v);
    }

    private EditText find(android.view.View v) {
        if (v instanceof EditText) return (EditText) v;
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                EditText e = find(g.getChildAt(i));
                if (e != null) return e;
            }
        }
        return null;
    }

    private File[] backups() {
        File dir = Store.attemptsDir(RuntimeEnvironment.getApplication());
        return dir.listFiles(new java.io.FileFilter() {
            public boolean accept(File f) {
                return f.isFile() && f.getName().startsWith("guardcam-backup-");
            }
        });
    }

    @Test
    public void backupButtonAsksForPassword() throws Exception {
        seed();
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        a.findViewById(R.id.btnBackup).performClick();
        AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
        assertNotNull("الزر لازم يسأل عن كلمة السر", d);
        assertTrue("العنوان", String.valueOf(Shadows.shadowOf(d).getTitle()).contains("نسخة احتياطية"));
        assertNotNull("لازم يكون فيه خانة كلمة سر", passwordField(d));
    }

    @Test
    public void shortPasswordIsRejected() throws Exception {
        seed();
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        a.findViewById(R.id.btnBackup).performClick();
        AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
        passwordField(d).setText("123");
        d.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        File[] made = backups();
        assertEquals("مفيش نسخة اتعملت بكلمة سر قصيرة", 0, made == null ? 0 : made.length);
    }

    @Test
    public void goodPasswordCreatesEncryptedBackup() throws Exception {
        seed();
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        a.findViewById(R.id.btnBackup).performClick();
        AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
        passwordField(d).setText("كلمة-قوية-1");
        d.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        // النسخة بتتعمل على ثريد: بنستنى لحد ما تظهر
        File made = null;
        for (int i = 0; i < 60 && made == null; i++) {
            Thread.sleep(50);
            File[] fs = backups();
            if (fs != null && fs.length > 0) made = fs[0];
        }
        assertNotNull("لازم تتعمل نسخة", made);
        assertTrue("النسخة لازم تكون مشفرة: " + made.getName(), made.getName().endsWith(BackupCrypto.EXT));
        byte[] head = new byte[5];
        java.io.FileInputStream in = new java.io.FileInputStream(made);
        assertEquals(5, in.read(head));
        in.close();
        assertEquals("GCBK1", new String(head, "US-ASCII"));
    }
}
