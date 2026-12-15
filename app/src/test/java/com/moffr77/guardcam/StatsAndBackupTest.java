package com.moffr77.guardcam;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** الإحصائيات والنسخة الاحتياطية. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class StatsAndBackupTest {

    private static final long DAY = 24L * 60L * 60L * 1000L;

    private Attempt at(long ts, String status) {
        Attempt a = new Attempt();
        a.id = "s" + ts;
        a.ts = ts;
        a.status = status;
        a.type = "unlock";
        return a;
    }

    @Test
    public void countsTotalMonthWeekAndBusiestHour() {
        long now = System.currentTimeMillis();
        List<Attempt> list = new ArrayList<Attempt>();
        list.add(at(now - 1 * DAY, "sent"));
        list.add(at(now - 2 * DAY, "pending"));
        list.add(at(now - 30 * DAY, "sent"));
        list.add(at(now - 200 * DAY, "failed"));

        Stats s = Stats.of(list, now);
        assertEquals("كل الأحداث", 4, s.total);
        assertEquals("آخر ٧ أيام", 2, s.last7);
        assertEquals("اتبعتت", 2, s.sent);
        assertEquals("في الانتظار", 2, s.waiting);
        assertTrue("الشهر فيه أحداث", s.thisMonth >= 1);
        assertTrue("فيه ساعة", s.busiestHour >= 0 && s.busiestHour < 24);
        assertEquals("٧ خانات", 7, s.days.length);
        int sum = 0;
        for (int d : s.days) sum += d;
        assertEquals("مجموع الأيام = آخر ٧ أيام", s.last7, sum);
    }

    @Test
    public void backupZipHasEventsAndPhotos() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        AttemptStore.clear(c);

        Attempt a = at(System.currentTimeMillis(), "sent");
        a.id = "bk1";
        File photo = new File(Store.attemptsDir(c), "bk1.jpg");
        FileInputStream in = null;
        java.io.FileOutputStream fos = new java.io.FileOutputStream(photo);
        fos.write(new byte[1024]);
        fos.close();
        a.photoPath = photo.getAbsolutePath();
        AttemptStore.add(c, a);

        File zip = Backup.create(c);
        assertNotNull(zip);
        assertTrue("الملف موجود", zip.exists() && zip.length() > 0);

        boolean hasJson = false, hasPhoto = false;
        ZipInputStream zin = new ZipInputStream(new FileInputStream(zip));
        ZipEntry e;
        while ((e = zin.getNextEntry()) != null) {
            if ("events.json".equals(e.getName())) hasJson = true;
            if (e.getName().startsWith("media/") && e.getName().endsWith("bk1.jpg")) hasPhoto = true;
        }
        zin.close();
        assertTrue("فيها الأحداث", hasJson);
        assertTrue("فيها الصور", hasPhoto);
        if (in != null) in.close();
    }
}
