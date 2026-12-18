package com.moffr77.guardcam;

import android.util.Base64;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Random;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class Util {

    /** لوكيل عربي: بيطلّع الأرقام والتواريخ بالأرقام العربية ٠١٢٣٤٥٦٧٨٩. */
    public static final java.util.Locale AR_LOCALE = new java.util.Locale("ar", "EG");

    /** أيقونة متجهة بدل الرموز النصية/الإيموجي — الشكل واحد على كل جهاز. */
    public static int iconFor(String glyph) {
        if (glyph == null) return 0;
        if (glyph.contains("\uD83D\uDEE1") || glyph.contains("\uD83D\uDCF7") || glyph.contains("\u25CE") || glyph.equals("camera")) return R.drawable.ic_v_camera;
        if (glyph.contains("\uD83C\uDFA5") || glyph.contains("\u25B6") || glyph.contains("\uD83C\uDF9E") || glyph.equals("video")) return R.drawable.ic_v_video;
        if (glyph.contains("\uD83C\uDF99") || glyph.contains("\uD83C\uDFA4") || glyph.contains("\u266A") || glyph.equals("mic")) return R.drawable.ic_v_mic;
        if (glyph.contains("\uD83D\uDCCD") || glyph.contains("\u2316") || glyph.contains("\uD83D\uDDFA") || glyph.equals("location")) return R.drawable.ic_v_pin;
        if (glyph.contains("\u25A3") || glyph.contains("\uD83D\uDCF1") || glyph.equals("sim")) return R.drawable.ic_v_sim;
        if (glyph.contains("\u21C4") || glyph.contains("\uD83D\uDD01") || glyph.equals("motion")) return R.drawable.ic_v_motion;
        if (glyph.contains("\u2709") || glyph.contains("\uD83D\uDCE9") || glyph.equals("sms")) return R.drawable.ic_v_sms;
        if (glyph.contains("\u26A1") || glyph.equals("bolt")) return R.drawable.ic_v_bolt;
        if (glyph.contains("\uD83D\uDD0B") || glyph.equals("battery")) return R.drawable.ic_v_battery;
        if (glyph.contains("\uD83D\uDCF6") || glyph.equals("wifi")) return R.drawable.ic_v_wifi;
        if (glyph.contains("\uD83D\uDEE1") || glyph.equals("shield")) return R.drawable.ic_v_shield;
        if (glyph.contains("\uD83D\uDD14") || glyph.equals("bell")) return R.drawable.ic_v_bell;
        if (glyph.contains("\uD83D\uDE0E") || glyph.contains("\uD83D\uDE02") || glyph.equals("smile")) return R.drawable.ic_v_smile;
        if (glyph.contains("\u2699") || glyph.contains("\uD83C\uDF9B") || glyph.equals("gear")) return R.drawable.ic_v_gear;
        if (glyph.contains("\u26A0") || glyph.equals("warning")) return R.drawable.ic_v_warning;
        if (glyph.contains("\uD83D\uDCF8") || glyph.contains("\uD83D\uDDBC") || glyph.equals("photo")) return R.drawable.ic_v_photo;
        if (glyph.contains("\uD83D\uDDD1") || glyph.contains("\uD83E\uDDF9") || glyph.equals("trash")) return R.drawable.ic_v_trash;
        if (glyph.contains("\u2934") || glyph.equals("share")) return R.drawable.ic_v_share;
        if (glyph.contains("\u2713") || glyph.contains("\u2714") || glyph.equals("check")) return R.drawable.ic_v_check;
        if (glyph.contains("\u23F8") || glyph.equals("stop")) return R.drawable.ic_v_stop;
        if (glyph.contains("\u23F1") || glyph.contains("\uD83D\uDCCA") || glyph.equals("stats")) return R.drawable.ic_v_stats;
        if (glyph.contains("\u2753") || glyph.equals("help")) return R.drawable.ic_v_help;
        if (glyph.contains("\uD83D\uDD0E") || glyph.equals("search")) return R.drawable.ic_v_search;
        if (glyph.contains("\u27A4") || glyph.contains("\u2B06") || glyph.contains("\u2B07") || glyph.equals("arrow")) return R.drawable.ic_v_arrow;
        if (glyph.contains("\uD83D\uDC46") || glyph.equals("fingerprint")) return R.drawable.ic_v_fingerprint;
        if (glyph.contains("\uD83C\uDF19") || glyph.equals("moon")) return R.drawable.ic_v_moon;
        if (glyph.contains("\u23F3") || glyph.contains("\uD83D\uDD52") || glyph.equals("clock")) return R.drawable.ic_v_clock;
        if (glyph.contains("\uD83D\uDD12") || glyph.contains("\uD83D\uDD13") || glyph.contains("\uD83D\uDD10") || glyph.equals("lock")) return R.drawable.ic_v_lock;
        if (glyph.contains("\uD83D\uDCBE") || glyph.contains("\uD83D\uDCC4") || glyph.equals("doc")) return R.drawable.ic_v_doc;
        return 0;
    }

    /** بيحوّل أي أرقام إنجليزية في النص لأرقام عربية. */
    public static String ar(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '0' && c <= '9') b.append((char) ('\u0660' + (c - '0')));
            else b.append(c);
        }
        return b.toString();
    }

    /** رقم بيتعرض لوحده: الصفر بيتكتب «صفر» بالكلمة، مش الرمز ٠ اللي بيتقري نقطة. */
    public static String count(long n) {
        return n == 0 ? "صفر" : ar(n);
    }

    public static String ar(long n) {
        return ar(String.valueOf(n));
    }

    private Util() { }

    public static boolean validEmail(String e) {
        if (e == null) return false;
        String s = e.trim();
        if (s.length() < 6 || s.length() > 120) return false;
        int at = s.indexOf('@');
        if (at <= 0 || at != s.lastIndexOf('@')) return false;
        String user = s.substring(0, at);
        String host = s.substring(at + 1);
        if (user.length() == 0 || host.length() < 4) return false;
        if (host.indexOf('.') < 1 || host.endsWith(".")) return false;
        if (s.indexOf(' ') >= 0) return false;
        return host.substring(host.lastIndexOf('.') + 1).length() >= 2;
    }

    public static String sha256(String s) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] out = md.digest(s.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < out.length; i++) sb.append(String.format("%02x", out[i]));
            return sb.toString();
        } catch (Throwable t) {
            return "";
        }
    }

    public static String newSalt() {
        Random r = new Random();
        StringBuilder sb = new StringBuilder();
        String chars = "abcdefghijklmnopqrstuvwxyz0123456789";
        for (int i = 0; i < 16; i++) sb.append(chars.charAt(r.nextInt(chars.length())));
        return sb.toString();
    }

    private static final int PBKDF2_ITER = 120000;
    private static final int PBKDF2_BITS = 256;

    /** كلمة السر بتتخزن PBKDF2-HMAC-SHA256 بملح عشوائي — مش نص صريح ولا هاش بسيط. */
    public static String hashPassword(String password) {
        try {
            byte[] salt = new byte[16];
            new SecureRandom().nextBytes(salt);
            byte[] dk = pbkdf2(password, salt, PBKDF2_ITER);
            return "pbkdf2$" + PBKDF2_ITER + "$"
                    + Base64.encodeToString(salt, Base64.NO_WRAP) + "$"
                    + Base64.encodeToString(dk, Base64.NO_WRAP);
        } catch (Throwable t) {
            // لو الجهاز مش بيدعم PBKDF2 (نادر جدًا): SHA-256 بملح كحل أخير
            String salt = newSalt();
            return "legacy$" + salt + "$" + sha256(salt + password);
        }
    }

    private static byte[] pbkdf2(String password, byte[] salt, int iterations) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, PBKDF2_BITS);
        SecretKeyFactory f = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1");
        byte[] out = f.generateSecret(spec).getEncoded();
        spec.clearPassword();
        return out;
    }

    public static boolean checkPassword(Prefs p, String entered) {
        String stored = p.pass();
        if (stored == null || stored.length() == 0) return false;
        if (stored.startsWith("pbkdf2$")) {
            try {
                String[] parts = stored.split("\\$");
                if (parts.length != 4) return false;
                int iter = Integer.parseInt(parts[1]);
                byte[] salt = Base64.decode(parts[2], Base64.NO_WRAP);
                byte[] want = Base64.decode(parts[3], Base64.NO_WRAP);
                byte[] got = pbkdf2(entered, salt, iter);
                return MessageDigest.isEqual(want, got);
            } catch (Throwable t) {
                return false;
            }
        }
        if (stored.startsWith("legacy$")) {
            String[] parts = stored.split("\\$");
            if (parts.length != 3) return false;
            boolean ok = MessageDigest.isEqual(
                    sha256(parts[1] + entered).getBytes(), parts[2].getBytes());
            if (ok) p.setPassRaw(hashPassword(entered)); // ترقية تلقائية
            return ok;
        }
        // صيغة النسخ القديمة: salt:sha256
        int c = stored.indexOf(':');
        if (c < 0) return false;
        String salt = stored.substring(0, c);
        String hash = stored.substring(c + 1);
        boolean ok = MessageDigest.isEqual(sha256(salt + entered).getBytes(), hash.getBytes());
        if (ok) p.setPassRaw(hashPassword(entered)); // ترقية تلقائية لـPBKDF2
        return ok;
    }

    /** إشعار تجريبي عشان المستخدم يتأكد إن التنبيهات بتوصله فعلًا. */
    public static boolean postTestNotification(android.content.Context c) {
        try {
            android.app.NotificationManager nm =
                    (android.app.NotificationManager) c.getSystemService(android.content.Context.NOTIFICATION_SERVICE);
            if (nm == null) return false;
            GuardService.ensureChannel(c);
            android.content.Intent open = new android.content.Intent(c, MainActivity.class);
            int flags = android.app.PendingIntent.FLAG_UPDATE_CURRENT;
            if (android.os.Build.VERSION.SDK_INT >= 23) flags |= android.app.PendingIntent.FLAG_IMMUTABLE;
            android.app.PendingIntent pi = android.app.PendingIntent.getActivity(c, 21, open, flags);
            android.app.Notification.Builder b = android.os.Build.VERSION.SDK_INT >= 26
                    ? new android.app.Notification.Builder(c, GuardService.CHANNEL_ID)
                    : new android.app.Notification.Builder(c);
            b.setContentTitle("إشعار تجريبي")
                    .setContentText("كده التنبيهات بتوصلك، لو مش شايفه، اسمح بالإشعارات من الإعدادات")
                    .setSmallIcon(R.drawable.ic_notif)
                    .setLargeIcon(Notify.large(c))
                    .setContentIntent(pi)
                    .setAutoCancel(true);
            nm.notify(8001, b.build());
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** سطر المساحة الفاضية، مع تحذير لو قربت تخلص. */
    public static String spaceLine(long freeBytes) {
        if (freeBytes <= 0L) return "";
        String g = String.format(java.util.Locale.US, "%.1f", freeBytes / 1073741824.0);
        String s = "فاضي " + ar(g) + " جيجا";
        if (freeBytes < 500L * 1024L * 1024L) s += "، المساحة قربت تخلص";
        return s;
    }

    /** الإشعارات مقفولة؟ (صلاحية ناقصة أو قناة مطفية من إعدادات النظام) */
    public static boolean notifBlocked(android.content.Context c) {
        try {
            if (android.os.Build.VERSION.SDK_INT >= 33
                    && c.checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                        != android.content.pm.PackageManager.PERMISSION_GRANTED) return true;
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                android.app.NotificationManager nm =
                        (android.app.NotificationManager) c.getSystemService(android.content.Context.NOTIFICATION_SERVICE);
                if (nm == null) return true;
                if (!nm.areNotificationsEnabled()) return true;
                android.app.NotificationChannel ch = nm.getNotificationChannel(GuardService.CHANNEL_ID);
                if (ch != null && ch.getImportance() == android.app.NotificationManager.IMPORTANCE_NONE) return true;
            }
        } catch (Throwable t) { }
        return false;
    }

    /** بيفتح شاشة إشعارات التطبيق في إعدادات النظام. */
    public static void openNotifSettings(android.app.Activity a) {
        try {
            android.content.Intent i = new android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS);
            i.putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, a.getPackageName());
            a.startActivity(i);
        } catch (Throwable t) {
            try {
                a.startActivity(new android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        android.net.Uri.parse("package:" + a.getPackageName())));
            } catch (Throwable t2) { }
        }
    }

    /** «قبل ٧ دقايق» / «قبل ٣ ساعات» — صياغة عربية قصيرة للوقت اللي فات. */
    /** صياغة عربية صحيحة للعدد: دقيقة، دقيقتين، ٣ دقايق، ١١ دقيقة. */
    /** ساعة بنظام ١٢ مع ص/م وأرقام عربية: ٢:٠٠ ص */
    /** ساعة ودقيقة بنظام ١٢ وأرقام عربية: ٢:١٥ ص */
    public static String clock(long ts) {
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTimeInMillis(ts);
        int h24 = c.get(java.util.Calendar.HOUR_OF_DAY);
        int h = h24 % 12;
        if (h == 0) h = 12;
        int m = c.get(java.util.Calendar.MINUTE);
        return ar(h) + ":" + (m < 10 ? "\u0660" : "") + ar(m) + " " + (h24 < 12 ? "ص" : "م");
    }

    public static String hourLabel(int hour24) {
        int h = hour24 % 12;
        if (h == 0) h = 12;
        return ar(h) + ":\u0660\u0660 " + (hour24 < 12 ? "ص" : "م");
    }

    public static String span(int n, String one, String two, String few, String many) {
        if (n == 0) return "صفر " + many;   // الصفر بكلمة، مش الرمز اللي بيتقري نقطة
        if (n == 1) return one;
        if (n == 2) return two;
        if (n >= 3 && n <= 10) return ar(n) + " " + few;
        return ar(n) + " " + many;
    }

    /** تسمية تحت رقم كبير: الصفر بيسيب الاسم لوحده لأن الرقم ظاهر فوقه. */
    public static String label(int n, String one, String two, String few, String many) {
        if (n == 0) return many;
        return span(n, one, two, few, many);
    }

    public static String ago(long ts) {
        if (ts <= 0L) return "";
        long mins = Math.max(0L, (System.currentTimeMillis() - ts) / 60000L);
        if (mins < 1) return "دلوقتي";
        if (mins < 60) return "قبل " + span((int) mins, "دقيقة", "دقيقتين", "دقايق", "دقيقة");
        if (mins < 60 * 24) return "قبل " + span((int) (mins / 60), "ساعة", "ساعتين", "ساعات", "ساعة");
        return "قبل " + span((int) (mins / (60 * 24)), "يوم", "يومين", "أيام", "يوم");
    }

    /** «فيه حدث واحد مستني الإرسال» / «فيه ٣ أحداث مستنية الإرسال». */
    public static String pendingTitle(int n) {
        if (n <= 0) return "مفيش حاجة معلّقة";
        if (n == 1) return "فيه حدث واحد مستني الإرسال";
        if (n == 2) return "فيه حدثين مستنيين الإرسال";
        if (n <= 10) return "فيه " + ar(n) + " أحداث مستنية الإرسال";
        return "فيه " + ar(n) + " حدث مستني الإرسال";
    }

    /** سطر حالة الإيقاف المؤقت بالعربي. */
    public static String pauseLine(int minutesLeft) {
        if (minutesLeft <= 0) return "الحماية شغالة";
        return "موقوفة مؤقتًا، فاضل " + duration(minutesLeft);
    }

    /** مدة بصياغة عربية: ٥ دقايق / ٣ ساعات / يومين. */
    public static String duration(int mins) {
        if (mins < 1) return "أقل من دقيقة";
        if (mins < 60) return span(mins, "دقيقة", "دقيقتين", "دقايق", "دقيقة");
        if (mins < 60 * 24) return span(mins / 60, "ساعة", "ساعتين", "ساعات", "ساعة");
        return span(mins / (60 * 24), "يوم", "يومين", "أيام", "يوم");
    }

    /** هل النظام مستثني التطبيق من توفير البطارية؟ */
    public static boolean batteryExempt(android.content.Context c) {
        try {
            android.os.PowerManager pm = (android.os.PowerManager) c.getSystemService(android.content.Context.POWER_SERVICE);
            return pm != null && pm.isIgnoringBatteryOptimizations(c.getPackageName());
        } catch (Throwable t) {
            return false;
        }
    }

    /** بيفتح شاشة النظام لاستثناء التطبيق. بيرجّع false لو مفيش شاشة تفتح. */
    public static boolean requestBatteryExemption(android.app.Activity a) {
        try {
            android.content.Intent i = new android.content.Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
            i.setData(android.net.Uri.parse("package:" + a.getPackageName()));
            a.startActivity(i);
            return true;
        } catch (Throwable t) {
            try {
                a.startActivity(new android.content.Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
                return true;
            } catch (Throwable t2) {
                return false;
            }
        }
    }
}
