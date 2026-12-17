package com.moffr77.guardcam;

import java.util.Calendar;

/**
 * الجدولة الأسبوعية: لكل يوم وضع وفترة «من–إلى»، أو «مفيش».
 * الفترة اللي بتعدّي نص الليل بتتحسب على اليوم اللي بدأت فيه.
 */
public final class Schedule {

    public static final int NONE = -1;
    public static final String[] DAYS = {
            "السبت", "الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة"
    };

    private Schedule() { }

    /** ترتيب اليوم في الأسبوع: ٠ = السبت … ٦ = الجمعة. */
    public static int dayIndex(Calendar c) {
        return c.get(Calendar.DAY_OF_WEEK) % 7;
    }

    public static int minutesOf(Calendar c) {
        return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE);
    }

    /** فيه أي يوم متظبط؟ */
    public static boolean hasAny(Prefs p) {
        for (int d = 0; d < 7; d++) if (p.schMode(d) >= 0) return true;
        return false;
    }

    /** الوضع المجدول في اللحظة دي، أو NONE. */
    public static int modeAt(Prefs p, long now) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(now);
        int d = dayIndex(c);
        int m = minutesOf(c);

        int mode = p.schMode(d);
        if (mode >= 0) {
            int s = p.schStart(d), e = p.schEnd(d);
            if (s == e) return mode;                 // ٢٤ ساعة
            if (s < e) {
                if (m >= s && m < e) return mode;
            } else if (m >= s) {
                return mode;                          // بدأ النهارده وبيخلص بعد نص الليل
            }
        }

        // امتداد فترة أمس اللي بتعدّي نص الليل
        int pd = (d + 6) % 7;
        int pm = p.schMode(pd);
        if (pm >= 0) {
            int ps = p.schStart(pd), pe = p.schEnd(pd);
            if (ps > pe && m < pe) return pm;
        }
        return NONE;
    }

    /** الوقت اللي الفترة الشغالة بتخلص فيه (ملي ثانية)، أو ٠ لو مفيش. */
    public static long endAt(Prefs p, long now) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(now);
        int d = dayIndex(c);
        int m = minutesOf(c);

        int mode = p.schMode(d);
        if (mode >= 0) {
            int s = p.schStart(d), e = p.schEnd(d);
            boolean inToday = (s == e) || (s < e ? (m >= s && m < e) : (m >= s));
            if (inToday) {
                Calendar out = (Calendar) c.clone();
                out.set(Calendar.HOUR_OF_DAY, e / 60);
                out.set(Calendar.MINUTE, e % 60);
                out.set(Calendar.SECOND, 0);
                out.set(Calendar.MILLISECOND, 0);
                if (s == e || s > e) out.add(Calendar.DAY_OF_MONTH, 1);
                return out.getTimeInMillis();
            }
        }
        int pd = (d + 6) % 7;
        int pm = p.schMode(pd);
        if (pm >= 0) {
            int ps = p.schStart(pd), pe = p.schEnd(pd);
            if (ps > pe && m < pe) {
                Calendar out = (Calendar) c.clone();
                out.set(Calendar.HOUR_OF_DAY, pe / 60);
                out.set(Calendar.MINUTE, pe % 60);
                out.set(Calendar.SECOND, 0);
                out.set(Calendar.MILLISECOND, 0);
                return out.getTimeInMillis();
            }
        }
        return 0L;
    }

    /** «١٠:٠٠ م» بصيغة عربية. */
    public static String time(int minutes) {
        int h = (minutes / 60) % 24;
        int mm = minutes % 60;
        int h12 = h % 12;
        if (h12 == 0) h12 = 12;
        String suffix = h < 12 ? "ص" : "م";
        return Util.ar(h12) + ":" + Util.ar(mm < 10 ? "0" + mm : "" + mm) + " " + suffix;
    }

    /** وصف مصدر الوضع الحالي للعرض في الشاشة والتقرير. */
    public static String statusText(Prefs p, long now) {
        if (p.modeManual() >= 0) return "اختيار يدوي";
        if (!hasAny(p)) return "مفيش جدولة لسه";
        int m = modeAt(p, now);
        if (m < 0) return "حسب الجدولة — مفيش وضع مجدول دلوقتي";
        long end = endAt(p, now);
        if (end <= 0) return "حسب الجدولة";
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(end);
        return "حسب الجدولة لحد " + time(c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE));
    }

    /** تظبيط يوم كامل بأول مرة: وضع أساسي من ١٠ م لـ ٦ ص. */
    public static void enable(Prefs p, int day) {
        p.setSchMode(day, ProtectionModes.BASIC);
        p.setSchStart(day, 22 * 60);
        p.setSchEnd(day, 6 * 60);
    }

    public static void disable(Prefs p, int day) {
        p.setSchMode(day, NONE);
    }
}
