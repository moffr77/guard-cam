package com.moffr77.guardcam;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** ٢٫٩٫١٠٧: تنبيه «الجهاز اتفتح»، الملخص الأسبوعي، وأوضح لقطة في الضلمة. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch120Test {

    private Context ctx() { return RuntimeEnvironment.getApplication(); }

    private static long now() { return 1797560000000L; }

    // ---------- تنبيه «الجهاز اتفتح» ----------

    @Test
    public void recentFailsCountsOnlyTheLastTenMinutes() {
        long n = now();
        String log = (n - 60_000L) + "," + (n - 9L * 60_000L) + "," + (n - 40L * 60_000L);
        assertEquals("محاولتين في آخر ١٠ دقايق بس", 2, EntryAlert.recentFails(log, n));
        assertEquals("لوج فاضي", 0, EntryAlert.recentFails("", n));
        assertEquals("لوج خربان مايكسرش حاجة", 0, EntryAlert.recentFails("abc,", n));
        assertEquals("محاولة في المستقبل مش بتتحسب", 0, EntryAlert.recentFails(String.valueOf(n + 60000L), n));
    }

    @Test
    public void nightWindowIsMidnightToSix() {
        assertTrue(EntryAlert.night(0));
        assertTrue(EntryAlert.night(3));
        assertTrue(EntryAlert.night(5));
        assertFalse(EntryAlert.night(6));
        assertFalse(EntryAlert.night(12));
        assertFalse(EntryAlert.night(23));
    }

    @Test
    public void plainUnlockInTheDaytimeStaysSilent() {
        assertFalse("فتحة عادية في النهار مالهاش تنبيه", EntryAlert.shouldAlert(true, 0, 14));
        assertTrue("بعد محاولات فاشلة", EntryAlert.shouldAlert(true, 2, 14));
        assertTrue("في وقت غريب", EntryAlert.shouldAlert(true, 0, 3));
        assertFalse("الميزة مقفولة", EntryAlert.shouldAlert(false, 3, 3));
    }

    @Test
    public void noteSaysWhatHappenedInArabic() {
        String afterFails = EntryAlert.note(3, now(), 14);
        assertTrue(afterFails, afterFails.contains("بعد"));
        assertTrue(afterFails, afterFails.contains("محاولات فاشلة"));
        assertTrue("بالأرقام العربية-الهندية: " + afterFails, afterFails.contains("٣"));
        String atNight = EntryAlert.note(0, now(), 3);
        assertTrue(atNight, atNight.contains("وقت غريب"));
        assertTrue("مفيش رقم لاتيني: " + atNight, !atNight.matches(".*[0-9].*"));
    }

    // ---------- الملخص الأسبوعي ----------

    @Test
    public void weeklyIsDueEverySevenDays() {
        long n = now();
        assertTrue("أول مرة", Weekly.due(0L, n));
        assertFalse("بعد ٦ أيام", Weekly.due(n - 6L * 24L * 3600_000L, n));
        assertTrue("بعد ٧ أيام", Weekly.due(n - 7L * 24L * 3600_000L, n));
        assertTrue("الساعة رجعت لورا", Weekly.due(n + 3600_000L, n));
        assertFalse("وقت غلط", Weekly.due(0L, 0L));
    }

    @Test
    public void weeklySummarySkipsQuietWeeks() {
        long n = now();
        Stats empty = Stats.of(new ArrayList<Attempt>(), n);
        assertEquals("مفيش نشاط = مفيش إشعار", "", Weekly.body(empty));

        List<Attempt> list = new ArrayList<Attempt>();
        for (int i = 0; i < 4; i++) {
            Attempt a = new Attempt();
            a.ts = n - i * 3600_000L;
            a.status = "pending";
            list.add(a);
        }
        Stats s = Stats.of(list, n);
        String body = Weekly.body(s);
        assertTrue(body, body.contains("٤"));
        assertTrue("فيه أكتر وقت: " + body, body.contains("أكتر وقت"));
        assertTrue("مفيش رقم لاتيني: " + body, !body.matches(".*[0-9].*"));
    }

    // ---------- أوضح لقطة في الضلمة ----------

    @Test
    public void brightestFrameWins() {
        assertEquals(0, Light.bestIndex(new int[] {}));
        assertEquals(2, Light.bestIndex(new int[] { 30, 40, 120 }));
        assertEquals(0, Light.bestIndex(new int[] { -1, -1 }));
        assertEquals(1, Light.bestIndex(new int[] { 95, 96 }));
    }

    @Test
    public void clockIsArabicIndic() {
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.set(java.util.Calendar.HOUR_OF_DAY, 2);
        c.set(java.util.Calendar.MINUTE, 15);
        String s = Util.clock(c.getTimeInMillis());
        assertTrue(s, s.contains("٢"));
        assertTrue(s, s.contains("١٥"));
        assertTrue(s, s.contains("ص"));
        assertTrue("مفيش رقم لاتيني: " + s, !s.matches(".*[0-9].*"));
    }

    // ---------- رقم الإصدار ----------

    @Test
    public void versionFileMatchesTheBuild() throws Exception {
        java.io.File dir = new java.io.File("").getAbsoluteFile();
        java.io.File f = null;
        for (int i = 0; i < 4 && dir != null; i++) {
            java.io.File c = new java.io.File(dir, "VERSION");
            if (c.exists()) { f = c; break; }
            dir = dir.getParentFile();
        }
        assertNotNull("لازم يكون فيه ملف VERSION في الريبو", f);
        java.util.List<String> lines = java.nio.file.Files.readAllLines(f.toPath(), java.nio.charset.StandardCharsets.UTF_8);
        assertTrue("الملف لازم يكون فيه سطرين على الأقل", lines.size() >= 2);
        assertEquals("اسم الإصدار في VERSION لازم يطابق اللي في الـAPK", BuildConfig.VERSION_NAME, lines.get(0).trim());
        assertEquals("رقم البناء في VERSION لازم يطابق اللي في الـAPK", String.valueOf(BuildConfig.VERSION_CODE), lines.get(1).trim());
    }

    // ---------- المفاتيح ----------

    @Test
    public void newSwitchesDefaultOnAndFollowTheMainSwitch() {
        Prefs p = new Prefs(ctx());
        assertTrue("تنبيه الفتح مفعّل افتراضيًا", new Prefs(ctx()).entryAlert());
        assertTrue("الملخص الأسبوعي مفعّل افتراضيًا", new Prefs(ctx()).weeklySummary());
        p.setEnabled(true);
        assertTrue("الحماية شغالة = تنبيه الفتح شغال", Rules.entryAlert(new Prefs(ctx())));
        p.setEnabled(false);
        assertFalse("الحماية مقفولة = مفيش تنبيه فتح", Rules.entryAlert(new Prefs(ctx())));
        p.setEnabled(true);
        p.pauseFor(30);
        assertFalse("إيقاف مؤقت = مفيش تنبيه فتح", Rules.entryAlert(new Prefs(ctx())));
        p.resumeNow();
        p.setEntryAlert(false);
        assertFalse("المستخدم قفلها", Rules.entryAlert(new Prefs(ctx())));
    }
}
