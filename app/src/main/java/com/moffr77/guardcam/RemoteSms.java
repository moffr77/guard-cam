package com.moffr77.guardcam;

/**
 * التحكم عن بُعد برسالة SMS: رقم الأمان بس هو اللي يقدر يبعت أوامر،
 * والرسالة لازم تحتوي كلمة «كاشف» (أو GC) عشان أي رسالة عادية متفعّلش حاجة.
 * كل المنطق هنا نقي بدون أندرويد عشان يتختبر.
 */
public final class RemoteSms {
    private RemoteSms() { }

    public static final String LOCATE = "locate";
    public static final String PHOTO = "photo";
    public static final String AUDIO = "audio";

    private static final String[] LOCATE_WORDS = { "موقع", "مكان", "فين", "أين", "locate", "where" };
    private static final String[] PHOTO_WORDS = { "صورة", "صور", "photo", "cam", "picture" };
    private static final String[] AUDIO_WORDS = { "صوت", "سمع", "اسمع", "audio", "listen", "mic" };

    /** يرجّع الأمر أو null لو الرسالة مش أمر صالح. */
    public static String parse(String body, String safetyNumber, String sender) {
        if (body == null) return null;
        if (!sameNumber(safetyNumber, sender)) return null;
        String t = norm(body);
        if (!(t.contains("كاشف") || t.contains("gc") || t.contains("guard"))) return null;
        if (hit(t, LOCATE_WORDS)) return LOCATE;
        if (hit(t, PHOTO_WORDS)) return PHOTO;
        if (hit(t, AUDIO_WORDS)) return AUDIO;
        return null;
    }

    public static boolean sameNumber(String a, String b) {
        String x = digits(a), y = digits(b);
        if (x.length() < 7 || y.length() < 7) return false;
        int n = Math.min(x.length(), y.length());
        n = Math.min(n, 9);
        return x.substring(x.length() - n).equals(y.substring(y.length() - n));
    }

    private static boolean hit(String t, String[] words) {
        for (String w : words) if (t.contains(w)) return true;
        return false;
    }

    static String digits(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '٠' && c <= '٩') sb.append((char) ('0' + (c - '٠')));
            else if (c >= '۰' && c <= '۹') sb.append((char) ('0' + (c - '۰')));
            else if (c >= '0' && c <= '9') sb.append(c);
        }
        return sb.toString();
    }

    static String norm(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = Character.toLowerCase(s.charAt(i));
            if (c == 'ـ') continue;
            if (c >= '\u064B' && c <= '\u0652') continue;
            if (c == 'أ' || c == 'إ' || c == 'آ') c = 'ا';
            if (c == 'ى') c = 'ي';
            if (c == 'ة') c = 'ه';
            sb.append(c);
        }
        return sb.toString();
    }
}
