package com.moffr77.guardcam;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import java.util.List;

/**
 * الملخص الأسبوعي: إشعار واحد كل ٧ أيام فيه حصيلة آخر أسبوع.
 * لو مفيش أي حدث في الأسبوع، مفيش إشعار خالص (ومش بنسجّل إننا بعتنا).
 */
public final class Weekly {

    public static final long WEEK_MS = 7L * 24L * 60L * 60L * 1000L;
    public static final int NOTIF_ID = 4807;

    private Weekly() { }

    public static boolean due(long lastAt, long now) {
        if (now <= 0L) return false;
        if (lastAt <= 0L) return true;
        if (now < lastAt) return true;
        return now - lastAt >= WEEK_MS;
    }

    /** نص الإشعار. فاضي لو مفيش نشاط في آخر ٧ أيام. */
    public static String body(Stats s) {
        if (s == null || s.last7 <= 0) return "";
        StringBuilder b = new StringBuilder();
        b.append(Util.span(s.last7, "حدث واحد", "حدثين", "أحداث", "حدث")).append(" في آخر ٧ أيام");
        if (s.busiestHour >= 0) b.append(" • أكتر وقت: ").append(Util.hourLabel(s.busiestHour));
        if (s.waiting > 0) {
            b.append(" • ").append(Util.span(s.waiting, "حدث مستني الإرسال", "حدثين مستنيين الإرسال", "أحداث مستنية الإرسال", "حدث مستني الإرسال"));
        }
        return b.toString();
    }

    /** بيتنادى من خدمة الحماية ومن البوت: لو الأسبوع خلص وفيه نشاط، بيبعت إشعار واحد. */
    public static void maybePost(Context c) {
        try {
            Prefs p = new Prefs(c);
            if (!Rules.weeklySummary(p)) return;
            long now = System.currentTimeMillis();
            if (!due(p.weeklyAt(), now)) return;
            List<Attempt> list = AttemptStore.load(c);
            Stats s = Stats.of(list, now);
            String text = body(s);
            if (text.length() == 0) return;
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            GuardService.ensureChannel(c);
            Intent open = new Intent(c, StatsActivity.class);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (android.os.Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
            PendingIntent pi = PendingIntent.getActivity(c, 0, open, flags);
            Notification.Builder b = android.os.Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(c, GuardService.CHANNEL_ID)
                    : new Notification.Builder(c);
            b.setSmallIcon(R.drawable.ic_notif)
                    .setContentTitle("حصيلة الأسبوع")
                    .setContentText(text)
                    .setStyle(new Notification.BigTextStyle().bigText(text))
                    .setAutoCancel(true)
                    .setContentIntent(pi);
            android.graphics.Bitmap big = Notify.large(c);
            if (big != null) b.setLargeIcon(big);
            nm.notify(NOTIF_ID, b.build());
            p.setWeeklyAt(now);
        } catch (Throwable t) { }
    }
}
