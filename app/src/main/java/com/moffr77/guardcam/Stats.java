package com.moffr77.guardcam;

import java.util.Calendar;
import java.util.List;

/** حسابات الإحصائيات: منفصلة عن الشاشة عشان تتختبر. */
public final class Stats {
    public int total = 0;
    public int thisMonth = 0;
    public int last7 = 0;
    public int sent = 0;
    public int waiting = 0;
    public int busiestHour = -1;
    public int prevMonth = 0;
    public double perDay = 0;
    /** عدد الأحداث في آخر ٧ أيام، الأقدم الأول. */
    public int[] days = new int[7];

    private Stats() { }

    public static Stats of(List<Attempt> list, long now) {
        Stats s = new Stats();
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(now);
        int month = c.get(Calendar.MONTH);
        int year = c.get(Calendar.YEAR);

        long dayMs = 24L * 60L * 60L * 1000L;
        long todayStart = startOfDay(now);

        Calendar prev = Calendar.getInstance();
        prev.setTimeInMillis(now);
        prev.add(Calendar.MONTH, -1);
        int prevMonthNum = prev.get(Calendar.MONTH);
        int prevYear = prev.get(Calendar.YEAR);
        long oldest = now;

        int[] hours = new int[24];
        for (Attempt a : list) {
            if (a.ts > 0 && a.ts < oldest) oldest = a.ts;
            s.total++;
            Calendar t = Calendar.getInstance();
            t.setTimeInMillis(a.ts);
            if (t.get(Calendar.MONTH) == month && t.get(Calendar.YEAR) == year) s.thisMonth++;
            if (t.get(Calendar.MONTH) == prevMonthNum && t.get(Calendar.YEAR) == prevYear) s.prevMonth++;
            int hour = t.get(Calendar.HOUR_OF_DAY);
            if (hour >= 0 && hour < 24) hours[hour]++;
            if ("sent".equals(a.status) || "sms".equals(a.status)) s.sent++;
            else s.waiting++;

            long diff = todayStart - startOfDay(a.ts);
            int idx = 6 - (int) (diff / dayMs);
            if (idx >= 0 && idx < 7) { s.days[idx]++; s.last7++; }
        }

        int best = -1, bestCount = 0;
        for (int h = 0; h < 24; h++) {
            if (hours[h] > bestCount) { bestCount = hours[h]; best = h; }
        }
        s.busiestHour = bestCount > 0 ? best : -1;
        long days = Math.max(1L, (now - oldest) / dayMs + 1L);
        if (days > 90L) days = 90L;
        s.perDay = s.total / (double) days;
        return s;
    }

    private static long startOfDay(long ts) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ts);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    public int maxDay() {
        int m = 0;
        for (int d : days) if (d > m) m = d;
        return m;
    }
}
