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
    /** ملفات النسخ الاحتياطية القديمة بتتشال بعد ٧ أيام. */
    public static final long BACKUP_KEEP_MS = 7L * 24L * 60L * 60L * 1000L;

    private Cleanup() { }

    /** التنظيف حسب الإعدادات. بيرجع {عدد اللي اتمسح، كيلوبايت اتحررت}. */
    public static int[] run(Context c) {
        Prefs p = new Prefs(c);
        if (!p.autoCleanup()) return new int[] { 0, 0 };
        p.setCleanupAt(System.currentTimeMillis());
        return runNow(c, p.retentionDays(), MAX_EVENTS);
    }

    public static int[] runNow(Context c, int days, int max) {
        deleteOldBackups(c);
        deleteOrphans(c);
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

    /** بيحذف الأحداث الأقدم من عدد أيام — بيرجع {عدد اللي اتمسح، كيلوبايت اتحررت}. */
    /** التنظيف التلقائي حسب الإعدادات: بيرجّع {عدد اللي اتمسح، كيلوبايت اتحرّرت} أو null لو مقفول. */
    public static int[] autoRun(Context c) {
        try {
            Prefs p = new Prefs(c);
            if (!p.autoCleanup()) return null;   // المفتاح الأمّ بتاع التنظيف
            int days = p.autoCleanDays();
            if (days <= 0 && p.maxStorageMb() <= 0) return null;
            long last = p.autoCleanAt();
            long now = System.currentTimeMillis();
            // مرة كل ١٢ ساعة كفاية، ومش بنلف على الملفات كل ما التطبيق يفتح
            if (last > 0 && now - last < 12L * 60L * 60L * 1000L) return null;
            p.setAutoCleanAt(now);
            int[] r = olderThan(c, days);
            int[] cap = enforceCap(c);
            return new int[] { r[0] + cap[0], r[1] + cap[1] };
        } catch (Throwable t) {
            return null;
        }
    }

    public static int[] olderThan(Context c, int days) {
        List<Attempt> list = AttemptStore.load(c);
        long cutoff = System.currentTimeMillis() - Math.max(1, days) * 24L * 60L * 60L * 1000L;
        List<Attempt> keep = new ArrayList<Attempt>();
        int deleted = 0;
        long freed = 0L;
        for (Attempt a : list) {
            boolean unsent = a != null && ("pending".equals(a.status) || "failed".equals(a.status));
            if (a != null && a.ts < cutoff && !unsent) {
                freed += sizeOf(a);
                AttemptStore.deleteFiles(a);
                deleted++;
            } else if (a != null) {
                keep.add(a);
            }
        }
        if (deleted > 0) AttemptStore.replace(c, keep);
        return new int[] { deleted, (int) (freed / 1024L) };
    }

    /**
     * حد المساحة: لو الأدلة عدّت الحد، بيمسح الأقدم اللي اتبعت الأول لحد ما يرجع تحت الحد.
     * الأحداث اللي لسه مااتبعتش مش بتتلمس أبدًا.
     */
    public static int[] enforceCap(Context c) {
        try {
            Prefs p = new Prefs(c);
            int capMb = p.maxStorageMb();
            if (capMb <= 0) return new int[] { 0, 0 };
            long cap = capMb * 1024L * 1024L;
            java.util.List<Attempt> list = AttemptStore.load(c);
            long total = 0L;
            for (Attempt a : list) total += sizeOf(a);
            if (total <= cap) return new int[] { 0, 0 };
            // الأقدم الأول
            java.util.List<Attempt> sorted = new java.util.ArrayList<Attempt>(list);
            java.util.Collections.sort(sorted, new java.util.Comparator<Attempt>() {
                public int compare(Attempt a, Attempt b) { return a.ts < b.ts ? -1 : (a.ts > b.ts ? 1 : 0); }
            });
            java.util.Set<String> drop = new java.util.HashSet<String>();
            int deleted = 0;
            long freed = 0L;
            for (Attempt a : sorted) {
                if (total <= cap) break;
                boolean unsent = "pending".equals(a.status) || "failed".equals(a.status);
                if (unsent) continue;
                long sz = sizeOf(a);
                AttemptStore.deleteFiles(a);
                drop.add(a.id);
                total -= sz;
                freed += sz;
                deleted++;
            }
            if (deleted > 0) {
                java.util.List<Attempt> keep = new java.util.ArrayList<Attempt>();
                for (Attempt a : list) if (!drop.contains(a.id)) keep.add(a);
                AttemptStore.replace(c, keep);
            }
            return new int[] { deleted, (int) (freed / 1024L) };
        } catch (Throwable t) {
            return new int[] { 0, 0 };
        }
    }

    /** ملفات في مجلد التطبيق مش مرتبطة بأي حدث (باقي حذف ناقص أو كراش) بتتشال بعد يوم. */
    static int deleteOrphans(Context c) {
        int n = 0;
        try {
            java.util.Set<String> used = new java.util.HashSet<String>();
            for (Attempt a : AttemptStore.load(c)) {
                addName(used, a.photoPath);
                addName(used, a.photoBackPath);
                addName(used, a.videoPath);
                addName(used, a.audioPath);
            }
            File dir = Store.attemptsDir(c);
            File[] files = dir.listFiles();
            if (files == null) return 0;
            long cutoff = System.currentTimeMillis() - 24L * 60L * 60L * 1000L;
            for (File f : files) {
                if (f == null || !f.isFile()) continue;
                String name = f.getName();
                if (name.endsWith(".json") || name.endsWith(".zip")) continue;
                if (used.contains(name)) continue;
                if (f.lastModified() > cutoff) continue;
                if (f.delete()) n++;
            }
        } catch (Throwable t) { }
        return n;
    }

    private static void addName(java.util.Set<String> set, String path) {
        try {
            if (path == null || path.length() == 0) return;
            set.add(new File(path).getName());
        } catch (Throwable t) { }
    }

    /** بيمسح ملفات النسخ الاحتياطية اللي عدّت ٧ أيام عشان مكلّفش مساحة. */
    static int deleteOldBackups(Context c) {
        int n = 0;
        try {
            File dir = Store.attemptsDir(c);
            File[] files = dir.listFiles();
            if (files == null) return 0;
            long cutoff = System.currentTimeMillis() - BACKUP_KEEP_MS;
            for (File f : files) {
                if (f == null || !f.isFile()) continue;
                String name = f.getName();
                if (!name.startsWith("guardcam-backup-") || !name.endsWith(".zip")) continue;
                if (f.lastModified() < cutoff && f.delete()) n++;
            }
        } catch (Throwable t) { }
        return n;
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
