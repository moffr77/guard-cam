package com.moffr77.guardcam;

/**
 * أوضاع الحماية: الوضع بيضيّق اللي بيترصد (مش بيوسّع)، ومستحيل يوقف تسجيل
 * محاولة الفتح. أي تضييق بيبان في سطر حالة الحماية.
 */
public final class ProtectionModes {

    public static final int BASIC = 0;
    public static final int STRICT = 1;
    public static final int SAVER = 2;
    public static final int[] ALL = new int[] { BASIC, STRICT, SAVER };

    private ProtectionModes() { }

    public static String label(int mode) {
        if (mode == STRICT) return "مشدّد";
        if (mode == SAVER) return "موفّر";
        return "أساسي";
    }

    public static String desc(int mode) {
        if (mode == STRICT) return "صورة أمامية وخلفية لكل محاولة، بحد أقصى ٣ صور، والفيديو بيتفعّل لوحده، أما الصوت فمحتاج تفعيل منفصل من الإعدادات.";
        if (mode == SAVER) return "صورة واحدة بجودة أقل، والفيديو بيتقفل، والموقع بيبقى تقريبي، والإرسال بيتجمّع لما النت يرجع.";
        return "التطبيق بيمشي على إعداداتك بالظبط: الصورة الأمامية والموقع والإرسال على بريدك.";
    }

    /** إعدادات الوضع الفعّالة = إعدادات المستخدم العامة مقيّدة بالوضع. */
    public static final class Cfg {
        public boolean photo = true;
        public boolean back = true;   // الأساسي مابيمنعش الكاميرا الخلفية
        public boolean video = true;
        public boolean audio = true;
        public boolean location = true;
        public boolean coarseLocation = false;
        public int photoQualityCap = 2;   // ٠ عالية، ١ متوسطة، ٢ موفّرة (زي ImageQuality)
        public int maxPhotos = 3;   // الأساسي مابيضيّقش عدد الصور
    }

    public static Cfg cfg(int mode) {
        Cfg c = new Cfg();
        if (mode == STRICT) {
            c.back = true;
            c.maxPhotos = 3;
            c.photoQualityCap = 2;
        } else if (mode == SAVER) {
            c.video = false;
            c.audio = false;
            c.photoQualityCap = 0;
            c.coarseLocation = true;
            c.maxPhotos = 1;
        }
        return c;
    }

    /** الوضع الشغال دلوقتي: يدوي لو المستخدم اختار، وإلا الجدولة، وإلا الأساسي. */
    public static int active(Prefs p) {
        return active(p, System.currentTimeMillis());
    }

    public static int active(Prefs p, long now) {
        int manual = p.modeManual();
        if (manual >= 0) return manual;
        int sch = Schedule.modeAt(p, now);
        return sch >= 0 ? sch : BASIC;
    }

    /** الوضع جاي منين — للعرض في سطر الحالة. */
    public static String source(Prefs p) {
        return p.modeManual() >= 0 ? "يدوي" : "حسب الجدولة";
    }

    /**
     * الفيديو الفعّال وقت التشغيل — الوضع بيعمل overlay على اختيار المستخدم
     * ومابيكتبش في إعداداته أبدًا: مشدّد = فيديو شغال، موفّر = مقفول،
     * أساسي = زي ما المستخدم مختار بالظبط.
     */
    public static boolean videoOn(Prefs p) {
        int m = active(p);
        if (m == STRICT) return true;
        if (m == SAVER) return false;
        return p.video();
    }

    public static Cfg activeCfg(Prefs p) {
        return cfg(active(p));
    }
}
