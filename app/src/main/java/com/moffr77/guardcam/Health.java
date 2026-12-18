package com.moffr77.guardcam;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/**
 * تنبيهات صحة الحماية: مساحة التخزين، فشل حفظ الأدلة، وتوقف خدمة الحماية.
 * كل تنبيه بيتبعت مرة واحدة كل فترة، عشان مايبقاش مصدر إزعاج.
 */
public final class Health {

    /** أقل مساحة فاضية نقبل نسيبها من غير ما ننبّه (٢٥٠ ميجا). */
    public static final long MIN_FREE_BYTES = 250L * 1024L * 1024L;
    /** أقل مدة بين تنبيهين من نفس النوع. */
    public static final long REPEAT_MS = 6L * 60L * 60L * 1000L;

    public static final int KIND_STORAGE = 0;
    public static final int KIND_SAVE = 1;
    public static final int KIND_SERVICE = 2;

    public static final int ID_STORAGE = 8101;
    public static final int ID_SAVE = 8102;
    public static final int ID_SERVICE = 8103;

    private Health() { }

    /** المساحة الفاضية في مكان تخزين الأدلة. */
    public static long freeBytes(Context c) {
        try {
            java.io.File dir = Store.attemptsDir(c);
            dir.mkdirs();
            return dir.getUsableSpace();
        } catch (Throwable t) {
            return -1L;
        }
    }

    public static boolean lowStorage(Context c) {
        long free = freeBytes(c);
        return free >= 0 && free < MIN_FREE_BYTES;
    }

    /** نص المساحة بصيغة عربية مفهومة. */
    public static String storageText(long bytes) {
        if (bytes < 0) return "مش معروف";
        double mb = bytes / (1024.0 * 1024.0);
        if (mb < 1024) return Util.ar((int) mb) + " ميجا";
        return Util.ar((int) (mb / 1024)) + " جيجا";
    }

    private static String key(int kind) { return "healthAlert" + kind; }

    /** هل ينفع نبعت التنبيه ده دلوقتي (مابعتش في آخر ٦ ساعات)؟ */
    public static boolean due(Prefs p, int kind, long now) {
        long last = p.healthAlertAt(kind);
        return last <= 0L || now - last > REPEAT_MS;
    }

    /** يبعت تنبيه صحة الحماية (مع احترام الفترة). بيرجع true لو اتبعت فعلًا. */
    public static boolean alert(Context c, int kind, String title, String body, Class<?> open) {
        Prefs p = new Prefs(c);
        long now = System.currentTimeMillis();
        if (!due(p, kind, now)) return false;
        p.setHealthAlertAt(kind, now);
        post(c, idFor(kind), title, body, open);
        return true;
    }

    public static int idFor(int kind) {
        if (kind == KIND_SAVE) return ID_SAVE;
        if (kind == KIND_SERVICE) return ID_SERVICE;
        return ID_STORAGE;
    }

    /** تنبيه مباشر بدون فترة — بيستخدمه زر «جرّب التنبيه». */
    public static void post(Context c, int id, String title, String body, Class<?> open) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
            PendingIntent pi = PendingIntent.getActivity(c, id,
                    new Intent(c, open == null ? HealthActivity.class : open), flags);
            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(c, GuardService.CHANNEL_ID)
                    : new Notification.Builder(c);
            b.setContentTitle(title)
                    .setContentText(body)
                    .setSmallIcon(R.drawable.ic_notif)
                    .setLargeIcon(Notify.large(c))
                    .setContentIntent(pi)
                    .setAutoCancel(true);
            nm.notify(id, b.build());
        } catch (Throwable t) { }
    }

    /** سبب فشل الحفظ بصياغة عربية مفهومة (مش رسالة النظام). */
    public static String saveFailureReason(Context c) {
        if (lowStorage(c)) return "المساحة كانت قربت تخلص";
        return "ملف الدليل ماتكتبش على الجهاز";
    }

    /** مساحة التخزين قرّبت تخلص. */
    public static boolean storageAlert(Context c) {
        if (!lowStorage(c)) return false;
        return alert(c, KIND_STORAGE,
                "مساحة التخزين قرّبت تخلص",
                "فاضل " + storageText(freeBytes(c)) + " بس، التطبيق مش هيقدر يحفظ أدلة جديدة",
                HealthActivity.class);
    }

    /** دليل ماتحفظش على الجهاز. */
    public static boolean saveFailedAlert(Context c, String reason) {
        String why = reason == null || reason.length() == 0 ? "سبب مش معروف" : reason;
        return alert(c, KIND_SAVE,
                "دليل ماتحفظش",
                "محاولة اتسجلت بس الملف ماتحفظش: " + why,
                HealthActivity.class);
    }

    /** خدمة الحماية كانت واقفة واتشغّلت تاني. */
    public static boolean serviceStoppedAlert(Context c) {
        return alert(c, KIND_SERVICE,
                "خدمة الحماية كانت واقفة",
                "النظام وقّف خدمة الحماية، والتطبيق شغّلها تاني. راجع شاشة صحة الحماية",
                HealthActivity.class);
    }
}
