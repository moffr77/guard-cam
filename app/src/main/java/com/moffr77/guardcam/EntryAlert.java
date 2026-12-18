package com.moffr77.guardcam;

/**
 * قرار تنبيه «الجهاز اتفتح». منفصل عن مسار المحاولة الفاشلة عشان يتختبر لوحده:
 * الفتح بكلمة صح مش «محاولة فاشلة»، فالتنبيه بيتبني على محاولات فاشلة سابقة
 * أو على وقت غريب — مش على كل فتحة.
 */
public final class EntryAlert {

    /** محاولة فاشلة في آخر ١٠ دقايق قبل الفتح = تنبيه. */
    public static final long RECENT_MS = 10L * 60L * 1000L;
    /** الوقت الغريب: من ١٢ بالليل لـ٦ الصبح. */
    public static final int NIGHT_START = 0;
    public static final int NIGHT_END = 6;

    private EntryAlert() { }

    /** عدد المحاولات الفاشلة المسجّلة في آخر ١٠ دقايق. */
    public static int recentFails(String failsLog, long now) {
        if (failsLog == null || failsLog.length() == 0) return 0;
        int n = 0;
        String[] parts = failsLog.split(",");
        for (int i = 0; i < parts.length; i++) {
            try {
                long t = Long.parseLong(parts[i].trim());
                long age = now - t;
                if (t > 0L && age >= 0L && age <= RECENT_MS) n++;
            } catch (Throwable x) { }
        }
        return n;
    }

    public static boolean night(int hour24) {
        return hour24 >= NIGHT_START && hour24 < NIGHT_END;
    }

    /** التنبيه بيشتغل بس لو الميزة مفعّلة وفيه سبب حقيقي. */
    public static boolean shouldAlert(boolean enabled, int recentFails, int hour24) {
        if (!enabled) return false;
        return recentFails > 0 || night(hour24);
    }

    /** سطر التقرير اللي بيروح في الإيميل مع الصورة. */
    public static String note(int recentFails, long now, int hour24) {
        String clock = Util.clock(now);
        if (recentFails > 0) {
            return "الجهاز اتفتح الساعة " + clock + " بعد "
                    + Util.span(recentFails, "محاولة فاشلة", "محاولتين فاشلتين", "محاولات فاشلة", "محاولة فاشلة");
        }
        return "الجهاز اتفتح الساعة " + clock + " في وقت غريب";
    }
}
