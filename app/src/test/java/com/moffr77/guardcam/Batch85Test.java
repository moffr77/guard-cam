package com.moffr77.guardcam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

/** المجموعة ٨٥: أرقام التقرير لازم تجمع دايمًا — إجمالي = اتبعتت + لسه + فشلت. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch85Test {

    private Attempt ev(String id, String status) {
        Attempt a = new Attempt();
        a.id = id;
        a.ts = 1765940400000L;
        a.type = "unlock";
        a.status = status;
        return a;
    }

    /** بيحوّل الأرقام العربية الهندية لرقم عادي. */
    private int num(String s) {
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (c >= '\u0660' && c <= '\u0669') sb.append((char) ('0' + (c - '\u0660')));
            else if (c >= '0' && c <= '9') sb.append(c);
        }
        if (sb.length() == 0) return -1;
        return Integer.parseInt(sb.toString());
    }

    private int after(String text, String marker) {
        int i = text.indexOf(marker);
        assertTrue("مفيش «" + marker + "» في التقرير:\n" + text, i >= 0);
        int end = text.indexOf('\n', i);
        int bullet = text.indexOf('\u2022', i);
        if (bullet >= 0 && bullet < end) end = bullet;
        int comma = text.indexOf('\u060C', i);   // الفاصل بقى فاصلة عربية
        if (comma >= 0 && comma < end) end = comma;
        String seg = text.substring(i + marker.length(), end < 0 ? text.length() : end).trim();
        if (seg.startsWith("صفر")) return 0;
        return num(seg);
    }

    private void checkSums(List<Attempt> list) {
        String t = SecurityReport.build(list, System.currentTimeMillis());
        int total = after(t, "إجمالي الأحداث:");
        int sent = after(t, "اتبعتت:");
        int waiting = after(t, "لسه:");
        int failed = after(t, "فشلت:");
        assertEquals("الأرقام لازم تجمع:\n" + t, total, sent + waiting + failed);
        assertEquals("عدد الأحداث الحقيقي", list.size(), total);
    }

    @Test
    public void allSentAddsUp() {
        List<Attempt> l = new ArrayList<Attempt>();
        l.add(ev("1", "sent"));
        l.add(ev("2", "sms"));
        checkSums(l);
        assertFalse(SecurityReport.build(l, System.currentTimeMillis()).contains("تحذير:"));
    }

    @Test
    public void failedEventIsCountedAndWarned() {
        List<Attempt> l = new ArrayList<Attempt>();
        l.add(ev("1", "sent"));
        l.add(ev("2", "failed"));
        l.add(ev("3", "pending"));
        checkSums(l);
        String t = SecurityReport.build(l, System.currentTimeMillis());
        assertEquals(1, after(t, "فشلت:"));
        assertTrue("لازم تحذير:\n" + t, t.contains("تحذير:"));
        assertTrue(t.contains("حدث واحد مابعتش، راجع السجل"));
    }

    @Test
    public void pendingOnlyAddsUp() {
        List<Attempt> l = new ArrayList<Attempt>();
        l.add(ev("1", "pending"));
        l.add(ev("2", "pending"));
        checkSums(l);
        assertFalse(SecurityReport.build(l, System.currentTimeMillis()).contains("تحذير:"));
    }

    @Test
    public void mixedAddsUpAndWarnsTwice() {
        List<Attempt> l = new ArrayList<Attempt>();
        l.add(ev("1", "sent"));
        l.add(ev("2", "failed"));
        l.add(ev("3", "pending"));
        l.add(ev("4", "sms"));
        l.add(ev("5", "failed"));
        checkSums(l);
        String t = SecurityReport.build(l, System.currentTimeMillis());
        assertEquals(2, after(t, "فشلت:"));
        assertTrue(t.contains("حدثين مابعتوش"));
    }

    @Test
    public void emptyReportStillAddsUp() {
        checkSums(new ArrayList<Attempt>());
    }
}
