package com.moffr77.guardcam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.content.Context;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** المجموعة ٨٧: النسخة الاحتياطية — كل الصور جواها، والتشفير بكلمة سر. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch87Test {

    private Context ctx;

    @Before
    public void setUp() {
        ctx = RuntimeEnvironment.getApplication();
        AttemptStore.clear(ctx);
    }

    @After
    public void clean() {
        AttemptStore.clear(ctx);
    }

    private String media(String name) throws Exception {
        File dir = Store.attemptsDir(ctx);
        dir.mkdirs();
        File f = new File(dir, name);
        java.io.FileOutputStream o = new java.io.FileOutputStream(f);
        o.write(new byte[] { 9, 8, 7, 6, 5 });
        o.close();
        return f.getAbsolutePath();
    }

    private Attempt seedFull() throws Exception {
        Attempt a = new Attempt();
        a.id = "full-1";
        a.ts = System.currentTimeMillis();
        a.type = "unlock";
        a.status = "sent";
        a.photoPath = media("f1.jpg");
        a.photoBackPath = media("f2.jpg");
        a.photoPath2 = media("f3.jpg");
        a.photoPath3 = media("f4.jpg");
        a.videoPath = media("f5.mp4");
        a.audioPath = media("f6.m4a");
        AttemptStore.add(ctx, a);
        return a;
    }

    @Test
    public void backupCarriesEveryPhotoOfAMultiShot() throws Exception {
        seedFull();
        File zip = Backup.create(ctx);
        assertTrue("الملف لازم يكون zip", zip.getName().endsWith(".zip"));
        Set<String> names = new HashSet<String>();
        ZipFile z = new ZipFile(zip);
        Enumeration<? extends ZipEntry> en = z.entries();
        while (en.hasMoreElements()) names.add(en.nextElement().getName());
        z.close();
        assertTrue("events.json", names.contains("events.json"));
        for (String n : new String[] { "f1.jpg", "f2.jpg", "f3.jpg", "f4.jpg", "f5.mp4", "f6.m4a" }) {
            assertTrue("الصورة/الملف " + n + " ناقص من النسخة: " + names, names.contains("media/" + n));
        }
    }

    @Test
    public void encryptedBackupRoundTripRestoresEverything() throws Exception {
        seedFull();
        File enc = Backup.create(ctx, "سر-قوي-123");
        assertTrue("الامتداد لازم يكون مشفّر: " + enc.getName(), enc.getName().endsWith(BackupCrypto.EXT));

        byte[] head = new byte[5];
        FileInputStream in = new FileInputStream(enc);
        assertEquals(5, in.read(head));
        in.close();
        assertEquals("GCBK1", new String(head, "US-ASCII"));

        // مش zip مقروء من غير كلمة السر
        try {
            new ZipFile(enc);
            fail("الملف المشفّر مايتقريش كـzip");
        } catch (Exception expected) { }

        AttemptStore.clear(ctx);
        int[] r = Backup.restore(ctx, new FileInputStream(enc), "سر-قوي-123");
        assertEquals("الحدث رجع", 1, r[0]);
        assertTrue("الملفات رجعت", r[1] >= 6);
        List<Attempt> back = AttemptStore.load(ctx);
        assertEquals(1, back.size());
        assertNotNull(back.get(0).photoPath2);
        assertTrue("صورة تانية من الكاميرا الخلفية موجودة", new File(back.get(0).photoPath2).exists());
    }

    @Test
    public void wrongPasswordIsRejectedAndNothingChanges() throws Exception {
        seedFull();
        File enc = Backup.create(ctx, "كلمة-صح");
        AttemptStore.clear(ctx);
        try {
            Backup.restore(ctx, new FileInputStream(enc), "كلمة-غلط");
            fail("كلمة سر غلط لازم ترفض");
        } catch (Exception expected) { }
        assertEquals("مفيش حاجة اتغيرت", 0, AttemptStore.load(ctx).size());
    }

    @Test
    public void encryptedBackupAsksForPassword() throws Exception {
        seedFull();
        File enc = Backup.create(ctx, "كلمة-سر");
        try {
            Backup.restore(ctx, new FileInputStream(enc), null);
            fail("لازم يطلب كلمة سر");
        } catch (IllegalStateException e) {
            assertTrue(String.valueOf(e.getMessage()).contains("كلمة سر"));
        }
    }

    @Test
    public void plainBackupStillWorks() throws Exception {
        seedFull();
        File zip = Backup.create(ctx);
        AttemptStore.clear(ctx);
        int[] r = Backup.restore(ctx, new FileInputStream(zip), null);
        assertEquals(1, r[0]);
        assertEquals(1, AttemptStore.load(ctx).size());
    }

    @Test
    public void cryptoIsNotDeterministic() throws Exception {
        byte[] plain = "نفس البيانات".getBytes("UTF-8");
        byte[] a = BackupCrypto.encrypt(plain, "كلمة");
        byte[] b = BackupCrypto.encrypt(plain, "كلمة");
        assertFalse("ملح وIV مختلفين كل مرة", java.util.Arrays.equals(a, b));
        assertEquals("نفس البيانات", new String(BackupCrypto.decrypt(a, "كلمة"), "UTF-8"));
        assertEquals("نفس البيانات", new String(BackupCrypto.decrypt(b, "كلمة"), "UTF-8"));
    }
}
