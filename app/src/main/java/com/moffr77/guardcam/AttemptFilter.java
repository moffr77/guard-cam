package com.moffr77.guardcam;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** فلترة الأحداث بالبحث النصي: المكان، الملاحظة، النوع، والتاريخ. */
public final class AttemptFilter {

    private AttemptFilter() { }

    public static boolean matches(Attempt a, String query) {
        if (a == null) return false;
        String q = query == null ? "" : query.trim().toLowerCase(Locale.US);
        if (q.length() == 0) return true;
        String hay = nz(a.address) + " " + nz(a.note) + " " + typeLabel(a.type) + " "
                + dateText(a.ts) + " " + nz(a.error) + " " + nz(a.locSource);
        return hay.toLowerCase(Locale.US).contains(q);
    }

    public static String typeLabel(String type) {
        if ("sim".equals(type)) return "الشريحة";
        if ("motion".equals(type)) return "حركة";
        if ("charger".equals(type)) return "الشاحن";
        if ("locate".equals(type)) return "موقع";
        if ("repeat".equals(type)) return "محاولة متكررة";
        if ("shutdown".equals(type)) return "إطفاء";
        return "محاولة فتح";
    }

    public static String dateText(long ts) {
        try {
            return new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date(ts));
        } catch (Throwable t) {
            return "";
        }
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}
