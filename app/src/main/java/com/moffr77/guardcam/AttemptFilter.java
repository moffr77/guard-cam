package com.moffr77.guardcam;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** فلترة الأحداث بالبحث النصي: المكان، الملاحظة، النوع، والتاريخ. */
public final class AttemptFilter {

    private AttemptFilter() { }

    public static boolean matches(Attempt a, String query) {
        if (a == null) return false;
        String q = norm(query).trim();
        if (q.length() == 0) return true;
        String coords = a.hasLoc ? String.format(Locale.US, "%.5f %.5f", a.lat, a.lon) : "";
        String hay = nz(a.address) + " " + nz(a.note) + " " + typeLabel(a.type) + " "
                + dateText(a.ts) + " " + nz(a.error) + " " + nz(a.locSource) + " " + coords;
        return norm(hay).contains(q);
    }

    /**
     * توحيد النص العربي قبل البحث: الهمزات (أ إ آ) بقت ألف، والى بقت ياء،
     * والتاء المربوطة بقت هاء، والتشكيل والتطويل بيتشالوا. عشان «احمد» يلاقي «أحمد».
     */
    public static String norm(String s) {
        if (s == null) return "";
        String t = s.toLowerCase(Locale.US);
        StringBuilder b = new StringBuilder(t.length());
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            if (c >= 0x064B && c <= 0x0652) continue; // التشكيل
            if (c == 0x0640) continue;                // التطويل
            if (c >= '\u0660' && c <= '\u0669') c = (char) ('0' + (c - '\u0660')); // أرقام عربية → إنجليزية للبحث
            if (c == 'أ' || c == 'إ' || c == 'آ' || c == 'ٱ') c = 'ا';
            else if (c == 'ى') c = 'ي';
            else if (c == 'ة') c = 'ه';
            else if (c == 'ؤ') c = 'و';
            else if (c == 'ئ') c = 'ي';
            b.append(c);
        }
        return b.toString();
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

    /** حالة الإرسال بالعربي — ممنوع أي نص إنجليزي يظهر للمستخدم. */
    public static String statusLabel(String status) {
        if ("sent".equals(status)) return "اتبعت";
        if ("sms".equals(status)) return "اتبعت برسالة نصية";
        if ("failed".equals(status)) return "في الانتظار (هيعيد المحاولة)";
        if ("pending".equals(status)) return "لسه مااتبعتش";
        return "غير معروفة";
    }

    public static String dateText(long ts) {
        try {
            return new SimpleDateFormat("yyyy-MM-dd HH:mm", Util.AR_LOCALE).format(new Date(ts));
        } catch (Throwable t) {
            return "";
        }
    }

    /** ملخص نصي لحدث واحد، للمشاركة. */
    public static String summary(Attempt a) {
        if (a == null) return "";
        StringBuilder sb = new StringBuilder();
        sb.append("حدث كاشف اللصوص\n");
        sb.append("النوع: ").append(typeLabel(a.type)).append('\n');
        sb.append("الوقت: ").append(dateText(a.ts)).append('\n');
        if (a.address != null && a.address.length() > 0) sb.append("المكان: ").append(a.address).append('\n');
        if (a.hasLoc) sb.append(String.format(Locale.US, "الإحداثيات: %.6f, %.6f%n", a.lat, a.lon));
        sb.append("الحالة: ").append(statusLabel(a.status)).append('\n');
        sb.append("صور: ").append(a.photoPath != null && a.photoPath.length() > 0 ? "نعم" : "لا");
        return sb.toString();
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}
