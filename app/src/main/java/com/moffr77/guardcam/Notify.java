package com.moffr77.guardcam;

/** سياسة الإشعارات: لما المحاولات تتكرر بسرعة، بنبعت إشعار واحد مجمّع بدل زحمة إشعارات. */
public final class Notify {

    public static final int MAX_PER_WINDOW = 3;
    public static final long WINDOW_MS = 10L * 60L * 1000L;

    /** post: إشعار عادي، summary: إشعار مجمّع، silent: مفيش إشعار. */
    public enum Kind { POST, SUMMARY, SILENT }

    private Notify() { }

    /**
     * @param count       عدد المحاولات في النافذة الحالية
     * @param windowStart بداية النافذة (0 يعني مفيش نافذة)
     * @param now         الوقت الحالي
     */
    public static Kind decide(int count, long windowStart, long now) {
        boolean fresh = windowStart <= 0L || now - windowStart > WINDOW_MS;
        if (fresh) return Kind.POST;
        if (count < MAX_PER_WINDOW) return Kind.POST;
        if (count == MAX_PER_WINDOW) return Kind.SUMMARY;
        return Kind.SILENT;
    }
}
