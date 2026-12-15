package com.moffr77.guardcam;

/**
 * قواعد واحدة لكل الميزات: كل حتة في التطبيق بتسأل هنا، عشان المفتاح
 * في الشاشة الرئيسية يوقف الميزة فعليًا مش بس يغيّر شكلها.
 */
public final class Rules {
    private Rules() { }

    /** جلسة صوت/فيديو مع أول محاولة فاشلة — بشرط موافقة المستخدم الصريحة. */
    public static boolean recordSession(Prefs p) {
        return p.consent() && p.enabled() && (p.audio() || p.video());
    }

    /**
     * الصورة والفيديو مش بيشتغلوا على نفس الكاميرا في نفس اللحظة:
     * لو فيه جلسة فيديو شغالة وطلبنا صورة، لازم نوقف الفيديو الأول.
     */
    public static boolean pauseVideoForPhoto(boolean videoRunning, boolean takePhoto, boolean photoOn) {
        return videoRunning && takePhoto && photoOn;
    }

    public static boolean video(Prefs p) { return p.enabled() && p.video(); }
    public static boolean photo(Prefs p) { return p.enabled() && p.photo(); }
    public static boolean backCamera(Prefs p) { return p.enabled() && p.photo() && p.backCamera(); }
    public static boolean clipMode(Prefs p) { return p.enabled() && p.photo() && p.clipMode(); }
    public static boolean ambientAudio(Prefs p) { return p.enabled() && p.audio() && p.ambientAudio(); }
    public static boolean location(Prefs p) { return p.enabled() && p.location(); }
    public static boolean simAlert(Prefs p) { return p.enabled() && p.sim(); }
    public static boolean motion(Prefs p) { return p.enabled() && p.motion(); }
    public static boolean chargerAlert(Prefs p) { return p.enabled() && p.chargerAlert(); }
    public static boolean bootStart(Prefs p) { return p.enabled() && p.autoStart(); }
    public static boolean repeatAlert(Prefs p) { return p.enabled() && p.repeatAlert(); }
    public static boolean batteryAlert(Prefs p) { return p.enabled() && p.batteryAlert(); }
}
