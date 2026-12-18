package com.moffr77.guardcam;

/**
 * قواعد واحدة لكل الميزات: كل حتة في التطبيق بتسأل هنا، عشان المفتاح
 * في الشاشة الرئيسية يوقف الميزة فعليًا مش بس يغيّر شكلها.
 */
public final class Rules {
    private Rules() { }

    /** جلسة صوت/فيديو مع أول محاولة فاشلة — بشرط موافقة المستخدم الصريحة. */
    public static boolean recordSession(Prefs p) {
        return p.consent() && p.enabled() && !p.paused()
                && ((p.audio() && ProtectionModes.activeCfg(p).audio) || (p.video() && ProtectionModes.activeCfg(p).video));
    }

    /**
     * الصورة والفيديو مش بيشتغلوا على نفس الكاميرا في نفس اللحظة:
     * لو فيه جلسة فيديو شغالة وطلبنا صورة، لازم نوقف الفيديو الأول.
     */
    public static boolean pauseVideoForPhoto(boolean videoRunning, boolean takePhoto, boolean photoOn) {
        return videoRunning && takePhoto && photoOn;
    }

    public static boolean video(Prefs p) { return p.enabled() && !p.paused() && ProtectionModes.videoOn(p) && ProtectionModes.activeCfg(p).video; }
    public static boolean photo(Prefs p) { return p.enabled() && !p.paused() && p.photo() && ProtectionModes.activeCfg(p).photo; }
    public static boolean backCamera(Prefs p) {
        return p.enabled() && !p.paused() && p.photo() && p.backCamera() && ProtectionModes.activeCfg(p).back;
    }
    public static boolean frontCamera(Prefs p) { return p.enabled() && !p.paused() && p.photo() && p.frontCamera(); }
    public static boolean clipMode(Prefs p) { return p.enabled() && !p.paused() && p.photo() && p.clipMode(); }
    public static boolean ambientAudio(Prefs p) {
        return p.enabled() && !p.paused() && p.audio() && p.ambientAudio() && ProtectionModes.activeCfg(p).audio;
    }
    public static boolean location(Prefs p) { return p.enabled() && !p.paused() && p.location() && ProtectionModes.activeCfg(p).location; }
    public static boolean simAlert(Prefs p) { return p.enabled() && !p.paused() && p.sim(); }
    public static boolean motion(Prefs p) { return p.enabled() && !p.paused() && p.motion(); }
    public static boolean chargerAlert(Prefs p) { return p.enabled() && !p.paused() && p.chargerAlert(); }
    public static boolean bootStart(Prefs p) { return p.enabled() && !p.paused() && p.autoStart(); }
    public static boolean entryAlert(Prefs p) { return p.enabled() && !p.paused() && p.entryAlert(); }
    public static boolean weeklySummary(Prefs p) { return p.weeklySummary(); }
    public static boolean repeatAlert(Prefs p) { return p.enabled() && !p.paused() && p.repeatAlert(); }
    public static boolean batteryAlert(Prefs p) { return p.enabled() && !p.paused() && p.batteryAlert(); }

    /**
     * جودة الصورة الفعّالة: الوضع الموفّر بيفرض «موفّرة» عشان يوفّر المساحة،
     * وغيره بيمشي على اختيار المستخدم (٠ عالية، ١ متوسطة، ٢ موفّرة).
     */
    public static int photoQuality(Prefs p) {
        if (ProtectionModes.active(p) == ProtectionModes.SAVER) return ImageQuality.SAVER;
        return p.photoQuality();
    }

    /** عدد الصور الفعّال: الأقل بين اختيار المستخدم وسقف الوضع. */
    public static int maxPhotos(Prefs p) {
        int mine = p.maxPhotos();
        int cap = ProtectionModes.activeCfg(p).maxPhotos;
        return Math.max(1, Math.min(mine, cap));
    }
}
