package com.moffr77.guardcam;

import android.content.Context;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * تنظيف تلقائي: بيحذف الأحداث الأقدم من مدة الاحتفاظ، وبيقصّ العدد لآخر ٣٠٠ حدث،
 * وبيسيب أي حدث لسه في الطابور (لسه مااتبعتش) لو عمره أقل من ٧ أيام.
 */
public final class Cleanup {
    public static final int MAX_EVENTS = 300;
    public static final long KEEP_UNSENT_MS = 7L * 24L * 60L * 60L * 1000L;

    private Cleanup() { }

    /** التنظيف حسب الإعدادات. بيرجع {عدد اللي اتمسح، كيلوبايت اتحررت}. */
    public static int[] run(Context c) {
        Prefs p = new Prefs(c);
        if (!p.autoCleanup()) return new int[] { 0, 0 };
        return runNow(c, p.retentionDays(), MAX_EVENTS);
    }

    public static int[] runNow(Context c, int days, int max) {
        List<Attempt> list = AttemptStore.load(c);
        long now = System.currentTimeMillis();
        long cutoff = now - Math.max(1, days) * 24L * 60L * 60L * 1000L;
        List<Attempt> keep = new ArrayList<Attempt>();
        int deleted = 0;
        long freed = 0L;
        int kept = 0;
        for (Attempt a : list) {
            boolean tooOld = a.ts < cutoff;
            boolean tooMany = kept >= max;
            boolean unsent = "pending".equals(a.status) || "failed".equals(a.status);
            boolean keepUnsent = unsent && (now - a.ts) < KEEP_UNSENT_MS;
            if ((tooOld || tooMany) && !keepUnsent) {
                freed += sizeOf(a);
                AttemptStore.deleteFiles(a);
                deleted++;
            } else {
                keep.add(a);
                kept++;
            }
        }
        if (deleted > 0) AttemptStore.replace(c, keep);
        return new int[] { deleted, (int) (freed / 1024L) };
    }

    static long sizeOf(Attempt a) {
        long n = 0L;
        n += len(a.photoPath);
        n += len(a.photoBackPath);
        n += len(a.videoPath);
        n += len(a.audioPath);
        return n;
    }

    private static long len(String path) {
        try {
            if (path == null || path.length() == 0) return 0L;
            File f = new File(path);
            return f.exists() ? f.length() : 0L;
        } catch (Throwable t) { return 0L; }
    }
}
