package com.moffr77.guardcam;

import android.content.Context;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * فحص «فيه نسخة أحدث» من صفحة إصدارات المشروع.
 * بيتشغّل في الخلفية مرة كل ٦ ساعات كحد أقصى، ولو لقى إصدار أحدث بيحفظ اللينك
 * عشان بانر الشاشة الرئيسية يظهره. مفيش أي بيانات بتتبعت — قراءة بس.
 */
public final class UpdateCheck {

    public static final String API = "https://api.github.com/repos/moffr77/guard-cam/releases/latest";
    /** اللينك اللي مسموح نفتحه — من نفس مستودع التطبيق بس. */
    public static final String ALLOWED_PREFIX = "https://github.com/moffr77/guard-cam/";
    public static final long EVERY_MS = 60L * 60L * 1000L;
    /** لو الفحص فشل (نت أو سيرفر)، بنحاول تاني بعد نص ساعة مش بعد ساعة. */
    public static final long RETRY_AFTER_FAIL_MS = 30L * 60L * 1000L;

    private UpdateCheck() { }

    /** "v2.9.46" → {2,9,46}. بيرجّع null لو مش رقم إصدار مفهوم. */
    public static int[] parse(String tag) {
        if (tag == null) return null;
        String s = tag.trim();
        if (s.startsWith("v") || s.startsWith("V")) s = s.substring(1);
        String[] parts = s.split("\\.");
        if (parts.length < 2) return null;
        int[] out = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            try {
                out[i] = Integer.parseInt(parts[i].trim());
            } catch (Throwable t) {
                return null;
            }
        }
        return out;
    }

    /** هل الإصدار المعلن أحدث من المثبّت؟ */
    public static boolean isNewer(String tag, String current) {
        int[] a = parse(tag);
        int[] b = parse(current);
        if (a == null || b == null) return false;
        int n = Math.max(a.length, b.length);
        for (int i = 0; i < n; i++) {
            int x = i < a.length ? a[i] : 0;
            int y = i < b.length ? b[i] : 0;
            if (x > y) return true;
            if (x < y) return false;
        }
        return false;
    }

    /** لينك تحميل آمن من نفس المستودع، أو null. */
    public static String safeUrl(String url) {
        if (url == null) return null;
        String u = url.trim();
        if (!u.startsWith(ALLOWED_PREFIX)) return null;
        return u;
    }

    /** فحص فوري بطلب من المستخدم (بيتخطى فاصل الـ٦ ساعات). */
    public static void forceCheckAsync(final Context c) {
        try {
            Prefs p = new Prefs(c);
            p.setUpdateAt(0L);
            p.setUpdateTry(0L);
        } catch (Throwable t) { }
        checkAsync(c);
    }

    /**
     * سطر حالة التحديث بالعربي — مصدر واحد للشاشة والتشخيص.
     * لو المخزّن مش أحدث من المثبّت، بنقول «إنت على أحدث نسخة» بدل ما نعرض
     * رقم إصدار قديم المستخدم هيفتكره لسه موجود.
     */
    public static String statusLine(Prefs p) {
        long at = p.updateAt();
        if (at <= 0L) return "لسه ما اتعملش";
        String tag = p.updateTag();
        String cur = BuildConfig.VERSION_NAME;
        if (tag.length() > 0 && isNewer(tag, cur)) {
            return "فيه نسخة أحدث " + Util.ar(tag) + "، آخر فحص " + Util.ago(at);
        }
        return "إنت على أحدث نسخة (" + Util.ar(cur) + ")، آخر فحص " + Util.ago(at);
    }

    /** فحص في الخلفية. مش بيوقّف الشاشة، وأي خطأ بيتجاهل بهدوء. */
    public static void checkAsync(final Context c) {
        final Prefs p = new Prefs(c);
        long last = p.updateAt();
        long failAt = p.updateTry();
        long now = System.currentTimeMillis();
        long gap = failAt > 0L ? RETRY_AFTER_FAIL_MS : EVERY_MS;
        long since = failAt > 0L ? (now - failAt) : (last > 0L ? (now - last) : Long.MAX_VALUE);
        if (since < gap) return;
        if (!Net.online(c)) return;
        new Thread(new Runnable() {
            public void run() {
                HttpURLConnection conn = null;
                try {
                    Prefs q = new Prefs(c);
                    // بنسجّل وقت المحاولة على حدة. لو فشلت، updateAt القديم بيفضل
                    // زي ما هو (بمعلومته الحقيقية) والمحاولة الجاية بعد نص ساعة.
                    q.setUpdateTry(System.currentTimeMillis());
                    URL url = new URL(API);
                    conn = (HttpURLConnection) url.openConnection();
                    conn.setConnectTimeout(8000);
                    conn.setReadTimeout(8000);
                    conn.setRequestProperty("Accept", "application/vnd.github+json");
                    if (conn.getResponseCode() != 200) return;
                    StringBuilder sb = new StringBuilder();
                    BufferedReader r = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
                    String line;
                    while ((line = r.readLine()) != null) sb.append(line);
                    r.close();
                    JSONObject o = new JSONObject(sb.toString());
                    String tag = o.optString("tag_name", "");
                    String page = safeUrl(o.optString("html_url", ""));
                    if (tag.length() == 0) return;
                    q.setUpdate(tag, page == null ? "" : page);
                    q.setUpdateAt(System.currentTimeMillis());
                    q.setUpdateTry(0L);
                } catch (Throwable t) {
                    // مفيش نت أو السيرفر مش متاح — بنحاول تاني بعد ٦ ساعات
                } finally {
                    try { if (conn != null) conn.disconnect(); } catch (Throwable t) { }
                }
            }
        }, "guardcam-update").start();
    }
}
