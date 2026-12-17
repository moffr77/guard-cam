package com.moffr77.guardcam;

import android.app.Activity;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import static org.junit.Assert.*;

/** التنظيف التلقائي: يمسح القديم اللي اتبعت بس، ومرة كل ١٢ ساعة. */
@RunWith(RobolectricTestRunner.class)
public class Batch82Test {

    private Attempt add(String id, long ts, String status) {
        Attempt a = new Attempt();
        a.id = id;
        a.ts = ts;
        a.type = "unlock";
        a.status = status;
        AttemptStore.add(RuntimeEnvironment.getApplication(), a);
        return a;
    }

    @Test
    public void autoRunDeletesOldSentOnly() {
        AttemptStore.clear(RuntimeEnvironment.getApplication());
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setAutoCleanup(true);
        p.setAutoCleanDays(7);
        p.setAutoCleanAt(0L);

        long now = System.currentTimeMillis();
        long day = 24L * 60L * 60L * 1000L;
        add("old-sent", now - 10 * day, "sent");
        add("old-pending", now - 10 * day, "pending");
        add("fresh", now - day, "sent");

        int[] r = Cleanup.autoRun(RuntimeEnvironment.getApplication());
        assertNotNull("اشتغل لأن الإعداد مفعّل", r);
        assertEquals("اتمسح حدث واحد", 1, r[0]);
        java.util.List<Attempt> left = AttemptStore.load(RuntimeEnvironment.getApplication());
        assertEquals("فضل اتنين", 2, left.size());
        for (Attempt a : left) assertNotEquals("اللي لسه مااتبعتش ما اتلمسش", "old-sent", a.id);
        AttemptStore.clear(RuntimeEnvironment.getApplication());
        p.setAutoCleanDays(0);
    }

    @Test
    public void autoRunRespectsMasterSwitchAndCadence() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setAutoCleanDays(7);
        p.setAutoCleanup(false);
        assertNull("المفتاح الأمّ مقفول", Cleanup.autoRun(RuntimeEnvironment.getApplication()));

        p.setAutoCleanup(true);
        p.setAutoCleanAt(System.currentTimeMillis());
        assertNull("مش هيشتغل تاني قبل ١٢ ساعة", Cleanup.autoRun(RuntimeEnvironment.getApplication()));

        p.setAutoCleanDays(0);
        p.setAutoCleanAt(0L);
        assertNull("مفيش مدة مختارة", Cleanup.autoRun(RuntimeEnvironment.getApplication()));
    }

    @Test
    public void settingsShowsFourChoicesAndSaves() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setAutoCleanDays(30);
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        LinearLayout chips = (LinearLayout) a.findViewById(R.id.autoCleanChips);
        assertNotNull(chips);
        assertEquals(4, chips.getChildCount());
        assertEquals("مش تلقائي", ((TextView) chips.getChildAt(0)).getText().toString());
        assertEquals("شهر", ((TextView) chips.getChildAt(2)).getText().toString());
        chips.getChildAt(1).performClick();
        assertEquals(7, new Prefs(RuntimeEnvironment.getApplication()).autoCleanDays());
        p.setAutoCleanDays(0);
    }

    @Test
    public void storageCapDropsOldestSentFirst() {
        AttemptStore.clear(RuntimeEnvironment.getApplication());
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setMaxStorageMb(1); // ١ ميجا
        long now = System.currentTimeMillis();

        // حدثين "قديمين" بملفات كبيرة (٢ ميجا لكل واحد) وحدث جديد معلّق
        for (int i = 0; i < 2; i++) {
            Attempt a = new Attempt();
            a.id = "cap-" + i;
            a.ts = now - (10 - i) * 1000L;
            a.type = "unlock";
            a.status = "sent";
            java.io.File f = new java.io.File(Store.attemptsDir(RuntimeEnvironment.getApplication()), "cap-" + i + ".bin");
            try {
                f.getParentFile().mkdirs();
                java.io.FileOutputStream fos = new java.io.FileOutputStream(f);
                byte[] buf = new byte[1024 * 1024];
                fos.write(buf);
                fos.write(buf);
                fos.close();
            } catch (Throwable t) { }
            a.photoPath = f.getAbsolutePath();
            AttemptStore.add(RuntimeEnvironment.getApplication(), a);
        }
        Attempt pending = new Attempt();
        pending.id = "cap-pending";
        pending.ts = now;
        pending.type = "unlock";
        pending.status = "pending";
        AttemptStore.add(RuntimeEnvironment.getApplication(), pending);

        int[] r = Cleanup.enforceCap(RuntimeEnvironment.getApplication());
        assertTrue("مسح حاجة: " + r[0], r[0] >= 1);
        java.util.List<Attempt> left = AttemptStore.load(RuntimeEnvironment.getApplication());
        boolean hasPending = false, hasOldest = false;
        for (Attempt a : left) {
            if ("cap-pending".equals(a.id)) hasPending = true;
            if ("cap-0".equals(a.id)) hasOldest = true;
        }
        assertTrue("المعلّق ما اتلمسش", hasPending);
        assertFalse("الأقدم اتمسح الأول", hasOldest);
        AttemptStore.clear(RuntimeEnvironment.getApplication());
        p.setMaxStorageMb(0);
    }

    @Test
    public void settingsShowsStorageCapChoices() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setMaxStorageMb(500);
        android.app.Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        LinearLayout chips = (LinearLayout) a.findViewById(R.id.storageCapChips);
        assertNotNull(chips);
        assertEquals(4, chips.getChildCount());
        assertEquals("مش محدود", ((TextView) chips.getChildAt(0)).getText().toString());
        assertEquals("جيجا", ((TextView) chips.getChildAt(3)).getText().toString());
        chips.getChildAt(1).performClick();
        assertEquals(200, new Prefs(RuntimeEnvironment.getApplication()).maxStorageMb());
        p.setMaxStorageMb(0);
    }
}
