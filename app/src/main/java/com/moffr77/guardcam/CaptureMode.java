package com.moffr77.guardcam;

/**
 * أنماط التسجيل الخمسة. النمط مش إعداد لوحده: هو وصف للتركيبة الحالية
 * (صورة / فيديو / صوت)، فلما تختار نمط بنظبط المفاتيح التفصيلية عليه،
 * ولو المستخدم غيّر مفتاح لوحده بنرجّع «مخصص».
 */
public final class CaptureMode {

    public static final int PHOTO = 0;
    public static final int VIDEO = 1;
    public static final int PHOTO_VIDEO = 2;
    public static final int AUDIO = 3;
    public static final int ALL = 4;
    public static final int CUSTOM = -1;

    public static final String[] LABELS = new String[] {
            "صورة", "فيديو", "صورة + فيديو", "صوت", "الكل"
    };

    private CaptureMode() { }

    /** النمط الحالي من المفاتيح التفصيلية، أو CUSTOM لو التركيبة مش من الخمسة. */
    public static int of(Prefs p) {
        boolean ph = p.photo();
        boolean vd = p.video();
        boolean au = p.ambientAudio();
        if (ph && vd && au) return ALL;
        if (ph && vd) return PHOTO_VIDEO;          // هنا الصوت مقفول
        if (ph && !vd && !au) return PHOTO;
        if (!ph && vd && !au) return VIDEO;
        if (!ph && !vd && au) return AUDIO;
        return CUSTOM;
    }

    public static String label(int mode) {
        if (mode < 0 || mode >= LABELS.length) return "مخصص";
        return LABELS[mode];
    }

    /** بيطبّق النمط على المفاتيح التفصيلية. CUSTOM مش بيغيّر حاجة. */
    public static void apply(Prefs p, int mode) {
        switch (mode) {
            case PHOTO:
                p.setPhoto(true); p.setVideo(false); p.setClipMode(false); p.setAmbientAudio(false);
                break;
            case VIDEO:
                p.setPhoto(false); p.setVideo(true); p.setClipMode(false); p.setAmbientAudio(false);
                break;
            case PHOTO_VIDEO:
                p.setPhoto(true); p.setVideo(true); p.setClipMode(false); p.setAmbientAudio(false);
                break;
            case AUDIO:
                p.setPhoto(false); p.setVideo(false); p.setClipMode(false); p.setAmbientAudio(true);
                break;
            case ALL:
                p.setPhoto(true); p.setVideo(true); p.setClipMode(false); p.setAmbientAudio(true);
                break;
            default:
                break;
        }
    }
}
