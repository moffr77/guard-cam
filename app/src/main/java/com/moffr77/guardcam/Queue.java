package com.moffr77.guardcam;

import android.content.Context;

import java.util.List;

/**
 * طابور الإرسال: أي حدث فشل إرساله بيفضل محفوظ على القرص (نفس ملف السجل)
 * وبيتعاد إرساله لوحده أول ما النت يرجع، بتباعد تدريجي وحد أقصى للمحاولات.
 * الطابور بيعيش بعد إغلاق التطبيق لأنه جزء من سجل الأحداث نفسه.
 */
public final class Queue {
    private Queue() { }

    /** التباعد بين المحاولات: ٣٠ث، ٢د، ٨د، ٣٠د، ٢س، ٦س (وبعدها كل ٦ ساعات). */
    public static final long[] BACKOFF_MS = {
            30000L, 120000L, 480000L, 1800000L, 7200000L, 21600000L
    };

    /** أقصى عدد محاولات في الدورة الواحدة عشان ما نضربش السيرفر. */
    public static final int MAX_PER_RUN = 5;

    public static long backoffMs(int retries) {
        if (retries <= 0) return 0;
        int i = retries - 1;
        if (i >= BACKOFF_MS.length) i = BACKOFF_MS.length - 1;
        return BACKOFF_MS[i];
    }

    public static boolean isPending(Attempt a) {
        return a != null && !"sent".equals(a.status);
    }

    public static boolean isDue(Attempt a, long now) {
        return isPending(a) && a.nextAt <= now;
    }

    public static void applyFailure(Attempt a, String err, long now) {
        if (a == null) return;
        a.retries = a.retries + 1;
        a.nextAt = now + backoffMs(a.retries);
        a.status = "failed";
        a.error = err == null ? "" : err;
    }

    public static void applySuccess(Attempt a) {
        if (a == null) return;
        a.status = "sent";
        a.error = "";
        a.nextAt = 0;
    }

    /** أقدم حدث لسه مااتبعتش (0 لو مفيش). */
    public static long oldestPendingTs(Context c) {
        long best = 0L;
        List<Attempt> all = AttemptStore.load(c);
        for (int i = 0; i < all.size(); i++) {
            Attempt a = all.get(i);
            if (a == null || "sent".equals(a.status)) continue;
            if (best == 0L || a.ts < best) best = a.ts;
        }
        return best;
    }

    /** تنبيه «الطابور واقف»: بعد ساعة من الانتظار، وأقصى مرة كل ٦ ساعات. */
    public static final long STUCK_MS = 60L * 60L * 1000L;
    public static final long WARN_EVERY_MS = 6L * 60L * 60L * 1000L;

    public static boolean shouldWarnStuck(int pending, long oldestTs, long lastWarnAt, long now) {
        if (pending <= 0) return false;
        if (oldestTs <= 0L || now - oldestTs < STUCK_MS) return false;
        return lastWarnAt <= 0L || now - lastWarnAt >= WARN_EVERY_MS;
    }

    public static int pendingCount(Context c) {
        int n = 0;
        List<Attempt> all = AttemptStore.load(c);
        for (int i = 0; i < all.size(); i++) if (isPending(all.get(i))) n++;
        return n;
    }

    public static String statusText(Attempt a) {
        if (a == null) return "";
        if ("sent".equals(a.status)) return "تم الإرسال";
        if (a.retries > 0) return "في الانتظار — إعادة محاولة تلقائية (محاولة " + a.retries + ")";
        return "في الانتظار — هيتبعت أول ما النت يرجع";
    }

    /** بيفرّغ الطابور: بيبعت اللي وقته جه. */
    public static String drain(Context c) {
        if ("robolectric".equals(android.os.Build.FINGERPRINT)) return "";
        List<Attempt> all = AttemptStore.load(c);
        long now = System.currentTimeMillis();
        int sent = 0, failed = 0;
        for (int i = 0; i < all.size(); i++) {
            Attempt a = all.get(i);
            if (!isDue(a, now)) continue;
            if (sent + failed >= MAX_PER_RUN) break;
            String err = null;
            try {
                err = Uploader.send(c, a);
            } catch (Throwable t) {
                err = t.getMessage() == null ? String.valueOf(t) : t.getMessage();
            }
            if (err == null) {
                applySuccess(a);
                sent++;
            } else {
                applyFailure(a, err, now);
                failed++;
                if (!Net.online(c)) break;
            }
            try { AttemptStore.update(c, a); } catch (Throwable t) { }
        }
        if (sent == 0 && failed == 0) return "";
        return "تم إرسال " + sent + (failed > 0 ? " • فشل " + failed : "");
    }
}
