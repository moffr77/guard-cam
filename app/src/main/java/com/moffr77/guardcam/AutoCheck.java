package com.moffr77.guardcam;

import android.app.NotificationManager;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.PowerManager;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * فحص تلقائي بيشتغل أول ما التطبيق يفتح: بيختبر الصلاحيات والخدمة والسيرفر،
 * وبيجرّب الكاميرا والمايك والموقع فعليًا لو الصلاحيات ممنوحة.
 * النتيجة بتتخزن وتتعرض في الرئيسية وفي شاشة «فحص شامل».
 */
public final class AutoCheck {
    public static final String KEY_JSON = "autoCheckJson";
    public static final String KEY_AT = "autoCheckAt";

    private AutoCheck() { }

    public static class Item {
        public String name = "";
        public boolean ok = false;
        public String detail = "";
    }

    private static boolean has(Context c, String perm) {
        return c.checkSelfPermission(perm) == PackageManager.PERMISSION_GRANTED;
    }

    /** بيشتغل في ثريد منفصل، وبيرجّع النتيجة كمان. */
    public static List<Item> run(final Context ctx) {
        final List<Item> out = new ArrayList<Item>();
        Prefs p = new Prefs(ctx);

        add(out, "الكاميرا (صلاحية)", has(ctx, android.Manifest.permission.CAMERA), has(ctx, android.Manifest.permission.CAMERA) ? "ممنوحة" : "مرفوضة");
        add(out, "الميكروفون (صلاحية)", has(ctx, android.Manifest.permission.RECORD_AUDIO), has(ctx, android.Manifest.permission.RECORD_AUDIO) ? "ممنوحة" : "مرفوضة");
        boolean loc = has(ctx, android.Manifest.permission.ACCESS_FINE_LOCATION) || has(ctx, android.Manifest.permission.ACCESS_COARSE_LOCATION);
        add(out, "الموقع (صلاحية)", loc, loc ? "ممنوحة" : "مرفوضة");
        boolean notifPerm = Build.VERSION.SDK_INT < 33 || has(ctx, "android.permission.POST_NOTIFICATIONS");
        boolean notifOff = Util.notifBlocked(ctx);
        add(out, "الإشعارات", notifPerm && !notifOff,
                (notifPerm && !notifOff) ? "تعمل" : (notifOff ? "مقفولة من إعدادات النظام" : "مرفوضة"));
        boolean phone = has(ctx, android.Manifest.permission.READ_PHONE_STATE);
        add(out, "حالة الشريحة", phone, phone ? "ممنوحة" : "مرفوضة");

        boolean admin = false;
        try {
            DevicePolicyManager dpm = (DevicePolicyManager) ctx.getSystemService(Context.DEVICE_POLICY_SERVICE);
            admin = dpm != null && dpm.isAdminActive(new ComponentName(ctx, AdminReceiver.class));
        } catch (Throwable t) { }
        boolean sms = has(ctx, android.Manifest.permission.SEND_SMS);
        add(out, "الرسائل النصية (صلاحية)", sms, sms ? "ممنوحة" : "مرفوضة");
        String vnum = SmsFallback.normalizeNumber(p.smsNumber());
        add(out, "رقم الأمان للرسائل", vnum.length() >= 7, vnum.length() >= 7 ? vnum : "غير محفوظ أو غير صحيح");
        add(out, "مدير الجهاز", admin, admin ? "مفعّل" : "غير مفعّل");
        add(out, "إصدار التطبيق", true, Util.ar(BuildConfig.VERSION_NAME) + " (بناء " + Util.ar(BuildConfig.VERSION_CODE) + ")");
        boolean bioHw = Biometrics.available(ctx);
        add(out, "البصمة", bioHw || !p.bioUnlock(),
                bioHw ? (p.bioUnlock() ? "مفعّلة لفتح التطبيق" : "متاحة على الجهاز، مش مفعّلة")
                      : (p.bioUnlock() ? "مفعّلة بس الجهاز مش لاقي بصمة مسجّلة" : "الجهاز مفيهوش بصمة مسجّلة"));
        long clnAt = p.cleanupAt();
        add(out, "التنظيف التلقائي", clnAt > 0L || !p.autoCleanup(),
                !p.autoCleanup() ? "مقفول من الإعدادات"
                        : (clnAt > 0L ? ("آخر تنظيف " + Util.ago(clnAt)) : "لسه ما اشتغلش"));

        long updAt = p.updateAt();
        String updTag = p.updateTag();
        add(out, "فحص التحديث", updAt > 0L,
                updAt <= 0L ? "لسه ما اتعملش"
                        : ((updTag.length() > 0 ? ("آخر إصدار معروف " + updTag) : "مفيش إصدار أحدث") + "، " + Util.ago(updAt)));

        long bk = p.lastBackupAt();
        add(out, "النسخة الاحتياطية", bk > 0L, bk > 0L ? ("آخر نسخة " + Util.ago(bk)) : "لسه مفيش نسخة احتياطية");

        long wd = p.watchdogAt();
        add(out, "الحرس", wd > 0L, wd > 0L ? ("آخر تأكيد " + Util.ago(wd)) : "لسه ما اشتغلش");

        boolean svc = GuardService.isAlive(ctx);
        String svcDetail;
        if (svc) svcDetail = "تعمل في الخلفية";
        else if (!p.enabled()) svcDetail = "مقفلة، الحماية غير مفعّلة";
        else if (p.paused()) svcDetail = "مقفلة، إيقاف مؤقت";
        else svcDetail = "مقفلة، افتح التطبيق ودوس تشغيل الحماية";
        add(out, "خدمة الحماية", svc, svcDetail);
        add(out, "الإيقاف المؤقت", !p.paused(), Util.pauseLine(p.pauseMinutesLeft()));

        boolean batt = false;
        try {
            PowerManager pm = (PowerManager) ctx.getSystemService(Context.POWER_SERVICE);
            batt = pm != null && pm.isIgnoringBatteryOptimizations(ctx.getPackageName());
        } catch (Throwable t) { }
        add(out, "استثناء البطارية", batt, batt ? "مفعّل" : "غير مفعّل");

        boolean online = Net.online(ctx);
        add(out, "الإنترنت", online, online ? Net.describe(ctx) : "لا يوجد اتصال");

        String perr = Uploader.ping(ctx);
        add(out, "قناة التنبيه الأساسية", true, "البريد الإلكتروني عبر السيرفر (مش محتاجة إذن رسالة نصية)");
        add(out, "خادم الإرسال", perr == null, perr == null ? "يستجيب بنجاح" : perr);

        long freeBytes = 0L;
        try { freeBytes = Store.attemptsDir(ctx).getUsableSpace(); } catch (Throwable t) { }
        if (freeBytes > 0L) {
            boolean spaceOk = freeBytes > 500L * 1024L * 1024L;
            add(out, "المساحة الفاضية", spaceOk, Util.spaceLine(freeBytes));
        }

        int pending = Queue.pendingCount(ctx);
        long oldestPending = Queue.oldestPendingTs(ctx);
        add(out, "الأحداث المعلّقة", pending == 0,
                pending == 0 ? "مفيش حاجة معلّقة" : (Util.ar(pending) + " مستني الإرسال، أقدمها " + Util.ago(oldestPending)));

        long sentAt = AttemptStore.lastSentAt(ctx);
        add(out, "آخر إرسال ناجح", sentAt > 0L, sentAt > 0L ? Util.ago(sentAt) : "لسه مفيش إرسال ناجح");

        // ---- تجارب فعلية (لو الصلاحيات موجودة) ----
        if (has(ctx, android.Manifest.permission.CAMERA)) {
            try {
                byte[] jpeg = CameraCapture.captureFront(ctx, 8000);
                boolean ok = jpeg != null && jpeg.length > 1000;
                add(out, "تجربة الكاميرا", ok, ok ? ("صورة " + Util.ar(jpeg.length / 1024) + " كيلوبايت") : "أعادت نتيجة فارغة");
            } catch (Throwable t) {
                add(out, "تجربة الكاميرا", false, shortMsg(t));
            }
        } else {
            add(out, "تجربة الكاميرا", false, "يلزم إذن الكاميرا");
        }

        if (has(ctx, android.Manifest.permission.RECORD_AUDIO)) {
            AudioRecorder rec = new AudioRecorder();
            try {
                File f = rec.start(ctx);
                Thread.sleep(2000);
                File done = rec.stop();
                long size = done == null ? 0 : done.length();
                boolean ok = size > 1500;
                add(out, "تجربة الميكروفون", ok, ok ? ("تسجيل " + Util.ar(size / 1024) + " كيلوبايت") : "التسجيل فارغ");
                try { if (done != null) done.delete(); } catch (Throwable t) { }
            } catch (Throwable t) {
                try { rec.stop(); } catch (Throwable t2) { }
                add(out, "تجربة الميكروفون", false, shortMsg(t));
            }
        } else {
            add(out, "تجربة الميكروفون", false, "يلزم إذن الميكروفون");
        }

        if (loc) {
            LocationCapture.Loc l = LocationCapture.get(ctx, 12000);
            boolean ok = l != null && l.hasFix;
            add(out, "تجربة الموقع", ok, ok
                    ? (l.sourceText() + "، " + String.format(java.util.Locale.US, "%.5f, %.5f", l.lat, l.lon))
                    : "لا توجد قراءة");
        } else {
            add(out, "تجربة الموقع", false, "يلزم إذن الموقع");
        }

        try {
            android.media.MediaMetadataRetriever mmr = new android.media.MediaMetadataRetriever();
            android.content.res.AssetFileDescriptor afd = ctx.getResources().openRawResourceFd(R.raw.howto);
            mmr.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            String dur = mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION);
            String vw = mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH);
            String vh = mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT);
            long ms = 0;
            try { ms = Long.parseLong(dur == null ? "0" : dur); } catch (Throwable t) { }
            add(out, "فيديو الشرح", ms > 1000, ms > 1000 ? (Util.ar(ms / 1000) + " ثانية، " + Util.ar(vw) + "×" + Util.ar(vh)) : "تعذّرت قراءته");
            try { afd.close(); } catch (Throwable t) { }
            mmr.release();
        } catch (Throwable t) {
            add(out, "فيديو الشرح", false, shortMsg(t));
        }
        add(out, "رمز الجهاز", p.tokenVerified(), p.tokenVerified()
                ? ("مؤكَّد على " + p.tokenEmail()) : "لم يُؤكَّد بعد");

        save(ctx, out);
        try { Uploader.postDiag(ctx, out); } catch (Throwable t) { }
        return out;
    }

    /** آخر إصدار اتسجل في نتيجة الفحص المحفوظة (فاضي لو مفيش). */
    public static String lastVersion(Context c) {
        List<Item> items = last(c);
        for (int i = 0; i < items.size(); i++) {
            Item it = items.get(i);
            if (it != null && "إصدار التطبيق".equals(it.name)) {
                String d = it.detail == null ? "" : it.detail;
                int sp = d.indexOf(' ');
                return sp > 0 ? d.substring(0, sp) : d;
            }
        }
        return "";
    }

    private static void add(List<Item> list, String name, boolean ok, String detail) {
        Item i = new Item();
        i.name = name;
        i.ok = ok;
        i.detail = detail == null ? "" : detail;
        list.add(i);
    }

    private static String shortMsg(Throwable t) {
        String m = t.getMessage();
        if (m == null) m = t.getClass().getSimpleName();
        return m.length() > 90 ? m.substring(0, 90) : m;
    }

    private static void save(Context ctx, List<Item> items) {
        try {
            JSONArray arr = new JSONArray();
            for (int i = 0; i < items.size(); i++) {
                JSONObject o = new JSONObject();
                o.put("n", items.get(i).name);
                o.put("ok", items.get(i).ok);
                o.put("d", items.get(i).detail);
                arr.put(o);
            }
            Prefs p = new Prefs(ctx);
            p.setAutoCheck(arr.toString(), System.currentTimeMillis());
        } catch (Throwable t) { }
    }

    public static List<Item> last(Context ctx) {
        List<Item> out = new ArrayList<Item>();
        try {
            String s = new Prefs(ctx).autoCheckJson();
            if (s == null || s.length() == 0) return out;
            JSONArray arr = new JSONArray(s);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Item it = new Item();
                it.name = o.optString("n");
                it.ok = o.optBoolean("ok");
                it.detail = o.optString("d");
                out.add(it);
            }
        } catch (Throwable t) { }
        return out;
    }

    /** نص مختصر للرئيسية: «١٢ تمام • ٢ محتاجين تظبيط». */
    public static String summary(Context ctx) {
        List<Item> items = last(ctx);
        if (items.isEmpty()) return "";
        int ok = 0, bad = 0;
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).ok) ok++;
            else bad++;
        }
        long at = new Prefs(ctx).autoCheckAt();
        String when = "";
        if (at > 0) {
            when = "، " + new java.text.SimpleDateFormat("dd/MM HH:mm", Util.AR_LOCALE).format(new java.util.Date(at));
        }
        String head = bad == 0
                ? "كل الفحوصات سليمة (" + Util.ar(ok) + " فحص)"
                : (Util.ar(bad) + (bad == 1 ? " بند محتاج ضبط" : " بنود محتاجة ضبط")
                        + " من أصل " + Util.ar(items.size()));
        return head + when;
    }
}
