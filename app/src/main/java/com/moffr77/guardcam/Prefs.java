package com.moffr77.guardcam;

import android.content.Context;
import android.content.SharedPreferences;

public class Prefs {
    private static final String NAME = Store.PREFS_NAME;
    private final SharedPreferences sp;

    public Prefs(Context c) {
        // الإعدادات بتتخزن في device-protected storage عشان تتقرأ بعد البوت
        // قبل ما المستخدم يفتح الشاشة. وأول مرة بننقل بيانات النسخ القديمة.
        Store.migrate(c);
        sp = Store.prefs(c);
    }

    public boolean permAsked() { return sp.getBoolean("permAsked", false); }
    public void setPermAsked(boolean v) { sp.edit().putBoolean("permAsked", v).apply(); }

    public boolean enabled() { return sp.getBoolean("enabled", false); }
    public void setEnabled(boolean v) { sp.edit().putBoolean("enabled", v).apply(); }

    /** توكن الجهاز: بيتولد أول تشغيل وبيتبعت مع كل طلب للسيرفر. */
    public String deviceToken() {
        String t = sp.getString("deviceToken", "");
        if (t == null || t.length() < 16) {
            StringBuilder sb = new StringBuilder();
            java.security.SecureRandom r = new java.security.SecureRandom();
            byte[] b = new byte[16];
            r.nextBytes(b);
            for (int i = 0; i < b.length; i++) sb.append(String.format("%02x", b[i]));
            t = sb.toString();
            sp.edit().putString("deviceToken", t).apply();
        }
        return t;
    }

    public boolean tokenVerified() { return sp.getBoolean("tokenVerified", false); }
    public void setTokenVerified(boolean v) { sp.edit().putBoolean("tokenVerified", v).apply(); }

    public String tokenEmail() { return sp.getString("tokenEmail", ""); }
    public void setTokenEmail(String v) { sp.edit().putString("tokenEmail", v == null ? "" : v).apply(); }

    /** آخر خطأ حصل في تشغيل الكاميرا/المايك/الفيديو — بيظهر في فحص شامل. */
    public String mediaError() { return sp.getString("mediaError", ""); }
    public void setMediaError(String v) { sp.edit().putString("mediaError", v == null ? "" : v).apply(); }

    public String autoCheckJson() { return sp.getString("autoCheckJson", ""); }
    public long autoCheckAt() { return sp.getLong("autoCheckAt", 0L); }
    public void setAutoCheck(String json, long at) {
        sp.edit().putString("autoCheckJson", json == null ? "" : json).putLong("autoCheckAt", at).apply();
    }

    /** وقت تشغيل الحماية (لعرض «شغالة من كام ساعة»). */
    public long enabledAt() { return sp.getLong("enabledAt", 0L); }
    public void setEnabledAt(long v) { sp.edit().putLong("enabledAt", v).apply(); }

    public long watchdogAt() { return sp.getLong("watchdogAt", 0L); }
    public void setWatchdogAt(long v) { sp.edit().putLong("watchdogAt", v).apply(); }

    /** آخر مرة بلّغنا المستخدم إن النظام منع تشغيل الخدمة. */
    public long lastFgWarn() { return sp.getLong("lastFgWarn", 0L); }
    public void setLastFgWarn(long v) { sp.edit().putLong("lastFgWarn", v).apply(); }

    /** نافذة إشعارات المحاولات (لمنع زحمة الإشعارات). */
    public long notifWindowStart() { return sp.getLong("notifWindowStart", 0L); }
    public int notifWindowCount() { return sp.getInt("notifWindowCount", 0); }
    public void setNotifWindow(long start, int count) {
        sp.edit().putLong("notifWindowStart", start).putInt("notifWindowCount", count).apply();
    }

    /** وقت آخر نسخة احتياطية ناجحة. */
    public long queueWarnAt() { return sp.getLong("queueWarnAt", 0L); }
    public void setQueueWarnAt(long v) { sp.edit().putLong("queueWarnAt", v).apply(); }

    public long cleanupAt() { return sp.getLong("cleanupAt", 0L); }
    public void setCleanupAt(long v) { sp.edit().putLong("cleanupAt", v).apply(); }

    public long lastBackupAt() { return sp.getLong("lastBackupAt", 0L); }
    public void setLastBackupAt(long v) { sp.edit().putLong("lastBackupAt", v).apply(); }

    /** قفل التطبيق نفسه بكلمة المرور عند فتحه. */
    public boolean appGate() { return sp.getBoolean("appGate", false); }
    public boolean bioUnlock() { return sp.getBoolean("bioUnlock", false); }
    public String updateTag() { return sp.getString("updateTag", ""); }
    public String updateUrl() { return sp.getString("updateUrl", ""); }
    public long updateAt() { return sp.getLong("updateAt", 0L); }
    public void setUpdateAt(long v) { sp.edit().putLong("updateAt", v).apply(); }
    /** وقت آخر محاولة فحص فاشلة (صفر يعني آخر محاولة نجحت). */
    public long updateTry() { return sp.getLong("updateTry", 0L); }
    public void setUpdateTry(long v) { sp.edit().putLong("updateTry", v).apply(); }
    public void setUpdate(String tag, String url) {
        sp.edit().putString("updateTag", tag == null ? "" : tag)
                .putString("updateUrl", url == null ? "" : url).apply();
    }
    public void setBioUnlock(boolean v) { sp.edit().putBoolean("bioUnlock", v).apply(); }
    public void setAppGate(boolean v) { sp.edit().putBoolean("appGate", v).apply(); }

    /** آخر فلتر وبحث استخدمهم المستخدم. */
    /** نوع تنبيهات التطبيق: ٠ صوت، ١ اهتزاز، ٢ صامت. */
    public int notifMode() { return sp.getInt("notifMode", 0); }
    public void setNotifMode(int v) { sp.edit().putInt("notifMode", v < 0 ? 0 : (v > 2 ? 2 : v)).apply(); }

    /** الوضع اليدوي: -١ = حسب الجدولة، وإلا رقم الوضع. */
    public int modeManual() { return sp.getInt("modeManual", -1); }
    public void setModeManual(int v) { sp.edit().putInt("modeManual", v < 0 ? -1 : v).apply(); }

    public String notifFilter() { return sp.getString("notifFilter", "all"); }
    public void setNotifFilter(String v) { sp.edit().putString("notifFilter", v == null ? "all" : v).apply(); }

    /** ترتيب سجل الأحداث: الأقدم الأول ولا الأحدث الأول. */
    public boolean notifOldest() { return sp.getBoolean("notifOldest", false); }
    public void setNotifOldest(boolean v) { sp.edit().putBoolean("notifOldest", v).apply(); }

    public boolean galleryLock() { return sp.getBoolean("galleryLock", false); }
    public void setGalleryLock(boolean v) { sp.edit().putBoolean("galleryLock", v).apply(); }

    public String lastFilter() { return sp.getString("lastFilter", "all"); }
    public void setLastFilter(String v) { sp.edit().putString("lastFilter", v == null ? "all" : v).apply(); }

    /** إيقاف مؤقت للحماية (مثلاً وانت مسافر) — بيرجع لوحده بعد المدة. */
    public long pauseUntil() { return sp.getLong("pauseUntil", 0L); }
    public void setPauseUntil(long ts) { sp.edit().putLong("pauseUntil", ts).apply(); }
    public boolean paused() { return System.currentTimeMillis() < pauseUntil(); }
    public int pauseMinutesLeft() {
        long left = pauseUntil() - System.currentTimeMillis();
        return left <= 0 ? 0 : (int) Math.ceil(left / 60000.0);
    }
    /** مدة الإيقاف المؤقت اللي اختارها المستخدم بالدقايق (١٥ / ٦٠ / ٢٤٠). */
    public int pauseMinutes() {
        int v = sp.getInt("pauseMinutes", 60);
        if (v < 5) v = 5;
        if (v > 480) v = 480;
        return v;
    }
    public void setPauseMinutes(int v) { sp.edit().putInt("pauseMinutes", v < 5 ? 5 : (v > 480 ? 480 : v)).apply(); }

    public void pauseFor(int minutes) { setPauseUntil(System.currentTimeMillis() + minutes * 60000L); }
    public void resumeNow() { setPauseUntil(0L); }

    /** مدة ظهور صورة المتطفل على شاشة القفل بالملي ثانية. */
    public int overlayMs() { return sp.getInt("overlayMs", 4000); }
    public void setOverlayMs(int v) { sp.edit().putInt("overlayMs", Math.max(1000, Math.min(10000, v))).apply(); }

    /** تنظيف تلقائي للأحداث القديمة وعدد الأيام اللي بنحتفظ بيها. */
    public boolean autoCleanup() { return sp.getBoolean("autoCleanup", true); }
    public void setAutoCleanup(boolean v) { sp.edit().putBoolean("autoCleanup", v).apply(); }
    public int retentionDays() { return sp.getInt("retentionDays", 90); }
    public void setRetentionDays(int v) { sp.edit().putInt("retentionDays", v).apply(); }

    /** موافقة صريحة على تصوير محاولة الفتح الخاطئ (شاشة أول تشغيل). */
    public boolean consent() { return sp.getLong("consentAt", 0L) > 0L; }
    public void setConsent(boolean v) { sp.edit().putLong("consentAt", v ? System.currentTimeMillis() : 0L).apply(); }

    /** تشغيل تلقائي بعد إعادة تشغيل التليفون (قبل فتح الشاشة). */
    public boolean autoStart() { return sp.getBoolean("autoStart", true); }
    public void setAutoStart(boolean v) { sp.edit().putBoolean("autoStart", v).apply(); }

    public boolean video() { return sp.getBoolean("video", true); }
    public void setVideo(boolean v) { sp.edit().putBoolean("video", v).apply(); }

    public int videoSeconds() { return sp.getInt("videoSeconds", 60); }
    public void setVideoSeconds(int v) { sp.edit().putInt("videoSeconds", v).apply(); }

    /** إرسال SMS لرقم الأمان لو مفيش إنترنت وقت الحدث (اختياري، بيتحسب على باقة المستخدم). */
    public boolean smsFallback() { return sp.getBoolean("smsFallback", true); }
    public void setSmsFallback(boolean v) { sp.edit().putBoolean("smsFallback", v).apply(); }

    public String smsNumber() { return sp.getString("smsNumber", ""); }
    public void setSmsNumber(String v) { sp.edit().putString("smsNumber", v == null ? "" : v).apply(); }

    /** تنبيه + صورة لحظة إطفاء التليفون. */
    public boolean shutdownAlert() { return sp.getBoolean("shutdownAlert", true); }
    public void setShutdownAlert(boolean v) { sp.edit().putBoolean("shutdownAlert", v).apply(); }

    /** تنبيه لما حد يجرّب يفتح ١٠ مرات أو أكتر في ١٠ دقايق. */
    /** تنبيه «الجهاز اتفتح» بعد محاولات فاشلة أو في وقت غريب. */
    public boolean entryAlert() { return sp.getBoolean("entryAlert", true); }
    public void setEntryAlert(boolean v) { sp.edit().putBoolean("entryAlert", v).apply(); }
    /** الملخص الأسبوعي في إشعار واحد. */
    public boolean weeklySummary() { return sp.getBoolean("weeklySummary", true); }
    public void setWeeklySummary(boolean v) { sp.edit().putBoolean("weeklySummary", v).apply(); }
    public long weeklyAt() { return sp.getLong("weeklyAt", 0L); }
    public void setWeeklyAt(long v) { sp.edit().putLong("weeklyAt", v).apply(); }
    public boolean repeatAlert() { return sp.getBoolean("repeatAlert", true); }
    public void setRepeatAlert(boolean v) { sp.edit().putBoolean("repeatAlert", v).apply(); }

    /** أوقات المحاولات الفاشلة (ملي ثانية، مفصولة بفاصلة) في آخر ١٠ دقايق. */
    public String failsLog() { return sp.getString("failsLog", ""); }
    public void setFailsLog(String v) { sp.edit().putString("failsLog", v == null ? "" : v).apply(); }

    /** تسجيل الصوت (مايك) وقت المحاولات. */
    public boolean audio() { return sp.getBoolean("audio", true); }
    public void setAudio(boolean v) { sp.edit().putBoolean("audio", v).apply(); }

    /** تصوير الكاميرا الأمامية وقت الحدث. */
    // الجدولة الأسبوعية: لكل يوم وضع (-١ = مفيش) وفترة بالدقايق من نص الليل.
    public int schMode(int day) { return sp.getInt("sch" + day + "mode", -1); }
    public void setSchMode(int day, int v) { sp.edit().putInt("sch" + day + "mode", v).apply(); }
    public int schStart(int day) { return sp.getInt("sch" + day + "start", 22 * 60); }
    public void setSchStart(int day, int v) { sp.edit().putInt("sch" + day + "start", ((v % 1440) + 1440) % 1440).apply(); }
    public int schEnd(int day) { return sp.getInt("sch" + day + "end", 6 * 60); }
    public void setSchEnd(int day, int v) { sp.edit().putInt("sch" + day + "end", ((v % 1440) + 1440) % 1440).apply(); }

    /** آخر مرة اتبعت فيها تنبيه صحة حماية من نوع معين. */
    public long healthAlertAt(int kind) { return sp.getLong("healthAlert" + kind, 0L); }
    public void setHealthAlertAt(int kind, long v) { sp.edit().putLong("healthAlert" + kind, v).apply(); }

    /** آخر سبب لفشل حفظ دليل — بيتعرض في شاشة صحة الحماية. */
    public String lastSaveError() { return sp.getString("lastSaveError", ""); }
    public void setLastSaveError(String v) {
        sp.edit().putString("lastSaveError", v == null ? "" : v)
                .putLong("lastSaveErrorAt", System.currentTimeMillis()).apply();
    }
    public long lastSaveErrorAt() { return sp.getLong("lastSaveErrorAt", 0L); }

    public int photoQuality() { return sp.getInt("photoQuality", 0); }
    public void setPhotoQuality(int v) { sp.edit().putInt("photoQuality", v < 0 ? 0 : (v > 2 ? 2 : v)).apply(); }

    /** فترة التقرير الأمني بالأيام (٠ = كل الوقت). */
    public int reportDays() { return sp.getInt("reportDays", 0); }
    public void setReportDays(int v) { sp.edit().putInt("reportDays", Math.max(0, v)).apply(); }

    /** حد أقصى لحجم الأدلة بالميجا (٠ = مش محدود). */
    public int maxStorageMb() { return sp.getInt("maxStorageMb", 0); }
    public void setMaxStorageMb(int v) { sp.edit().putInt("maxStorageMb", Math.max(0, v)).apply(); }

    /** تنظيف تلقائي: يمسح الأقدم من كام يوم (٠ = مقفول). */
    public int autoCleanDays() { return sp.getInt("autoCleanDays", 0); }
    public long autoCleanAt() { return sp.getLong("autoCleanAt", 0L); }
    public void setAutoCleanAt(long v) { sp.edit().putLong("autoCleanAt", v).apply(); }

    public void setAutoCleanDays(int v) { sp.edit().putInt("autoCleanDays", Math.max(0, Math.min(365, v))).apply(); }

    /** أقصى عدد صور أمامية لكل حدث: ١ إلى ٣. */
    public int maxPhotos() { return sp.getInt("maxPhotos", 1); }
    public void setMaxPhotos(int v) { sp.edit().putInt("maxPhotos", Math.max(1, Math.min(3, v))).apply(); }

    public int videoQuality() { return sp.getInt("videoQuality", 1); }
    public void setVideoQuality(int v) { sp.edit().putInt("videoQuality", v < 0 ? 0 : (v > 2 ? 2 : v)).apply(); }

    public boolean frontCamera() { return sp.getBoolean("frontCamera", true); }
    public void setFrontCamera(boolean v) { sp.edit().putBoolean("frontCamera", v).apply(); }

    public boolean photo() { return sp.getBoolean("photo", true); }
    public void setPhoto(boolean v) { sp.edit().putBoolean("photo", v).apply(); }

    /** تسجيل الموقع مع كل حدث. */
    public boolean location() { return sp.getBoolean("location", true); }
    public void setLocation(boolean v) { sp.edit().putBoolean("location", v).apply(); }

    /** تنبيه تغيير الشريحة. */
    public boolean sim() { return sp.getBoolean("sim", true); }
    public void setSim(boolean v) { sp.edit().putBoolean("sim", v).apply(); }

    public boolean motion() { return sp.getBoolean("motion", true); }
    public void setMotion(boolean v) { sp.edit().putBoolean("motion", v).apply(); }

    public boolean chargerAlert() { return sp.getBoolean("charger", true); }
    public void setChargerAlert(boolean v) { sp.edit().putBoolean("charger", v).apply(); }

    /** كاميرا خلفية كمان مع كل حدث (صورة المكان). */
    public boolean backCamera() { return sp.getBoolean("backCamera", true); }
    public void setBackCamera(boolean v) { sp.edit().putBoolean("backCamera", v).apply(); }

    /** فيديو صامت قصير بدل الصورة الثابتة. */
    public boolean clipMode() { return sp.getBoolean("clipMode", false); }
    public void setClipMode(boolean v) { sp.edit().putBoolean("clipMode", v).apply(); }

    public int clipSeconds() { return sp.getInt("clipSeconds", 5); }
    public void setClipSeconds(int v) { sp.edit().putInt("clipSeconds", Math.max(3, Math.min(15, v))).apply(); }

    /** تسجيل صوتي محيطي لحظة المحاولة. */
    public boolean ambientAudio() { return sp.getBoolean("ambientAudio", true); }
    public void setAmbientAudio(boolean v) { sp.edit().putBoolean("ambientAudio", v).apply(); }

    public int ambientSeconds() { return sp.getInt("ambientSeconds", 15); }
    public void setAmbientSeconds(int v) { sp.edit().putInt("ambientSeconds", Math.max(5, Math.min(30, v))).apply(); }

    /** تنبيه «آخر نفس» لما البطارية توصل ٣٪. */
    public boolean batteryAlert() { return sp.getBoolean("batteryAlert", true); }
    public void setBatteryAlert(boolean v) { sp.edit().putBoolean("batteryAlert", v).apply(); }
    public boolean batteryAlertSent() { return sp.getBoolean("batteryAlertSent", false); }
    public void setBatteryAlertSent(boolean v) { sp.edit().putBoolean("batteryAlertSent", v).apply(); }

    public boolean appLock() { return sp.getBoolean("appLock", false); }
    public void setAppLock(boolean v) { sp.edit().putBoolean("appLock", v).apply(); }

    public String lockedApps() { return sp.getString("lockedApps", ""); }
    public void setLockedApps(String v) { sp.edit().putString("lockedApps", v == null ? "" : v).apply(); }

    public int threshold() { return sp.getInt("threshold", 1); }
    public void setThreshold(int v) { sp.edit().putInt("threshold", v).apply(); }

    public int failCount() { return sp.getInt("failCount", 0); }
    public void setFailCount(int v) { sp.edit().putInt("failCount", v).apply(); }

    public String email() { return sp.getString("email", ""); }
    public void setEmail(String v) { sp.edit().putString("email", v == null ? "" : v).apply(); }

    public String pass() { return sp.getString("pass", ""); }
    public void setPass(String salt, String hash) { sp.edit().putString("pass", salt + ":" + hash).apply(); }
    /** بيحفظ كلمة السر بعد التهشير (PBKDF2 بملح). */
    public void setPassRaw(String value) { sp.edit().putString("pass", value == null ? "" : value).apply(); }

    public long unlockAt() { return sp.getLong("unlockAt", 0L); }
    public void setUnlockAt(long v) { sp.edit().putLong("unlockAt", v).apply(); }

    public String simKey() { return sp.getString("simKey", ""); }
    public void setSimKey(String v) { sp.edit().putString("simKey", v == null ? "" : v).apply(); }

    public double lastLat() { return Double.longBitsToDouble(sp.getLong("lastLatBits", 0L)); }
    public double lastLon() { return Double.longBitsToDouble(sp.getLong("lastLonBits", 0L)); }
    public long lastLocTs() { return sp.getLong("lastLocTs", 0L); }
    public String lastAddr() { return sp.getString("lastAddr", ""); }

    public void setLastLocation(double lat, double lon, String addr) {
        sp.edit()
                .putLong("lastLatBits", Double.doubleToLongBits(lat))
                .putLong("lastLonBits", Double.doubleToLongBits(lon))
                .putString("lastAddr", addr == null ? "" : addr)
                .putLong("lastLocTs", System.currentTimeMillis())
                .apply();
    }

    public String endpoint() {
        String e = sp.getString("endpoint", Config.ENDPOINT);
        if (e == null || e.length() == 0 || e.startsWith("__")) return Config.ENDPOINT;
        return e;
    }
}
