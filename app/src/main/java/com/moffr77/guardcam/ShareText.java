package com.moffr77.guardcam;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** نصوص المشاركة: موقع الحدث كنص عربي + لينك خرائط يفتح عند أي حد. */
public final class ShareText {

    private ShareText() { }

    public static String mapsLink(Attempt a) {
        if (a == null) return "";
        return "https://maps.google.com/?q=" + String.format(Locale.US, "%.5f", a.lat)
                + "," + String.format(Locale.US, "%.5f", a.lon);
    }

    /** رسالة جاهزة للمشاركة: إيه اللي حصل، إمتى، وفين. */
    public static String location(Attempt a) {
        if (a == null) return "";
        SimpleDateFormat f = new SimpleDateFormat("dd/MM/yyyy HH:mm", Util.AR_LOCALE);
        StringBuilder sb = new StringBuilder();
        sb.append("موقع حدث: ").append(AttemptFilter.typeLabel(a.type)).append('\n');
        sb.append("الوقت: ").append(Util.ar(f.format(new Date(a.ts)))).append('\n');
        String place = a.address == null ? "" : a.address.trim();
        if (place.length() > 0) sb.append("المكان: ").append(place).append('\n');
        sb.append("اللينك: ").append(mapsLink(a)).append('\n');
        sb.append("— من تطبيق كاشف اللصوص");
        return sb.toString();
    }
}
