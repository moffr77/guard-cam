package com.moffr77.guardcam;

import android.content.Context;
import android.content.pm.PackageManager;
import android.telephony.SmsManager;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

/**
 * لو مفيش إنترنت وقت الحدث: رسالة SMS لرقم الأمان فيها الوقت ولينك الخرائط.
 * الرقم بيتحدد من المستخدم، والإرسال بيتحسب على باقته (عشان كده الميزة اختيارية).
 */
public final class SmsFallback {
    private SmsFallback() { }

    /** ينضّف الرقم: مسافات وشرطات وأرقام عربية → أرقام إنجليزي، ويسيب + في الأول. */
    public static String normalizeNumber(String raw) {
        if (raw == null) return "";
        String t = raw.trim();
        boolean plus = t.startsWith("+") || t.startsWith("00");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < t.length(); i++) {
            char ch = t.charAt(i);
            if (ch >= '\u0660' && ch <= '\u0669') ch = (char) ('0' + (ch - '\u0660'));
            else if (ch >= '\u06F0' && ch <= '\u06F9') ch = (char) ('0' + (ch - '\u06F0'));
            if (ch >= '0' && ch <= '9') sb.append(ch);
        }
        String d = sb.toString();
        if (d.startsWith("00")) d = d.substring(2);
        if (d.length() < 7) return "";
        return (plus ? "+" : "") + d;
    }

    /** إرسال رسالة تجريبية من الإعدادات: null معناها تم. */
    public static String sendTest(Context c) {
        try {
            if (c.checkSelfPermission(android.Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
                return "صلاحية الرسائل النصية غير ممنوحة، من الصلاحيات في الشاشة الرئيسية";
            }
            String num = normalizeNumber(new Prefs(c).smsNumber());
            if (num.length() < 7) return "رقم الأمان غير صحيح أو غير محفوظ";
            sendText(c, num, "كاشف اللصوص: رسالة تجريبية، الإرسال يعمل.");
            return null;
        } catch (Throwable t) {
            String m = t.getMessage();
            return m == null ? String.valueOf(t) : m;
        }
    }

    private static void sendText(Context c, String num, String body) {
        SmsManager sm = null;
        try {
            if (android.os.Build.VERSION.SDK_INT >= 31) sm = c.getSystemService(SmsManager.class);
        } catch (Throwable t) {
            sm = null;
        }
        if (sm == null) sm = SmsManager.getDefault();
        ArrayList<String> parts = sm.divideMessage(body);
        if (parts == null || parts.isEmpty()) throw new IllegalStateException("الرسالة فارغة");
        if (parts.size() == 1) sm.sendTextMessage(num, null, parts.get(0), null, null);
        else sm.sendMultipartTextMessage(num, null, parts, null, null);
    }

    public static boolean canSend(Context c) {
        try {
            if (c.checkSelfPermission(android.Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) return false;
            String num = new Prefs(c).smsNumber();
            return num != null && num.trim().length() >= 6;
        } catch (Throwable t) {
            return false;
        }
    }

    public static String body(Context c, Attempt a) {
        SimpleDateFormat f = new SimpleDateFormat("dd/MM HH:mm", Util.AR_LOCALE);
        StringBuilder sb = new StringBuilder();
        sb.append("كاشف اللصوص: ");
        sb.append(typeText(a.type));
        sb.append(" - ").append(f.format(new Date(a.ts)));
        if (a.hasLoc) {
            sb.append("\nالموقع: https://maps.google.com/?q=")
              .append(Util.ar(String.format(Locale.US, "%.6f,%.6f", a.lat, a.lon)));
            if (a.address != null && a.address.length() > 0) sb.append("\n").append(a.address);
        } else {
            Prefs p = new Prefs(c);
            long ts = p.lastLocTs();
            if (ts > 0) {
                sb.append("\nآخر موقع معروف: https://maps.google.com/?q=")
                  .append(Util.ar(String.format(Locale.US, "%.6f,%.6f", p.lastLat(), p.lastLon())))
                  .append("\nوقته: ").append(f.format(new Date(ts)));
            } else {
                sb.append("\nلا يوجد موقع متاح");
            }
        }
        if ((a.photoPath != null && a.photoPath.length() > 0) || (a.audioPath != null && a.audioPath.length() > 0)) {
            sb.append("\n(توجد صورة أو تسجيل محفوظ في التطبيق)");
        }
        return sb.toString();
    }

    /** null لو اتبعتت، وإلا سبب الفشل. */
    public static String send(Context c, Attempt a) {
        try {
            if (!canSend(c)) {
                if (c.checkSelfPermission(android.Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) return "صلاحية الرسائل النصية غير ممنوحة";
                return "لا يوجد رقم أمان مسجّل";
            }
            String num = normalizeNumber(new Prefs(c).smsNumber());
            if (num.length() < 7) return "رقم الأمان غير صحيح";
            sendText(c, num, body(c, a));
            return null;
        } catch (Throwable t) {
            String m = t.getMessage();
            return m == null ? String.valueOf(t) : m;
        }
    }

    public static String typeText(String type) {
        if ("sim".equals(type)) return "الشريحة اتغيرت";
        if ("motion".equals(type)) return "التليفون اتحرك";
        if ("charger".equals(type)) return "الشاحن اتفصل";
        if ("locate".equals(type)) return "موقع التليفون";
        if ("repeat".equals(type)) return "محاولات فتح متكررة";
        if ("shutdown".equals(type)) return "التليفون بيتقفل";
        return "محاولة فتح خاطئة";
    }
}
