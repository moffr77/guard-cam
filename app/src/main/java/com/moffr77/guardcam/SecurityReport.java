package com.moffr77.guardcam;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** تقرير أمني نصي من سجل الأحداث — يتشارك كملف نصي أو رسالة. */
public final class SecurityReport {

    private SecurityReport() { }

    /** أسماء الفترات: ٠ = كل الوقت، وإلا عدد أيام. */
    public static String periodLabel(int days) {
        if (days <= 0) return "كل الوقت";
        if (days == 1) return "آخر يوم";
        if (days == 7) return "آخر أسبوع";
        if (days == 30) return "آخر شهر";
        return "آخر " + Util.ar(days) + " يوم";
    }

    /** سطر حالة الحماية وقت التقرير + الوضع الشغال. */
    public static String protectionLine(boolean enabled, boolean paused, long since, long now, String modeText) {
        String base = protectionLine(enabled, paused, since, now);
        if (modeText == null || modeText.length() == 0) return base;
        return base + "، " + modeText;
    }

    /** سطر حالة الحماية وقت التقرير. */
    public static String protectionLine(boolean enabled, boolean paused, long since, long now) {
        SimpleDateFormat f = new SimpleDateFormat("dd/MM/yyyy HH:mm", Util.AR_LOCALE);
        if (!enabled) return "حالة الحماية وقت التقرير: مقفولة، مفيش رصد بيحصل";
        if (paused) return "حالة الحماية وقت التقرير: متوقفة مؤقتًا، الرصد واقف لحد ما ترجع";
        String from = since > 0 ? " (مفعّلة من " + f.format(new Date(since)) + ")" : "";
        return "حالة الحماية وقت التقرير: شغالة" + from;
    }

    /** نفس التقرير بس لفترة محددة (٠ = كل الوقت). */
    public static String build(List<Attempt> list, long now, int days) {
        return build(list, now, days, null);
    }

    /** نفس التقرير + سطر حالة الحماية لو اتبعت. */
    public static String build(List<Attempt> list, long now, int days, String protection) {
        if (days <= 0) {
            String base = build(list, now);
            if (protection == null || protection.length() == 0) return base;
            return base.replaceFirst("تقرير أمني، كاشف اللصوص\n",
                    "تقرير أمني، كاشف اللصوص\n" + protection + "\n");
        }
        java.util.List<Attempt> filtered = new java.util.ArrayList<Attempt>();
        long cutoff = now - days * 24L * 60L * 60L * 1000L;
        if (list != null) {
            for (Attempt a : list) if (a != null && a.ts >= cutoff) filtered.add(a);
        }
        String body = build(filtered, now);
        String head = "تقرير أمني، كاشف اللصوص\nالفترة: " + periodLabel(days) + "\n";
        if (protection != null && protection.length() > 0) head += protection + "\n";
        return body.replaceFirst("تقرير أمني، كاشف اللصوص\n", head);
    }

    public static String build(List<Attempt> list, long now) {
        StringBuilder sb = new StringBuilder();
        SimpleDateFormat day = new SimpleDateFormat("dd/MM/yyyy HH:mm", Util.AR_LOCALE);
        sb.append("تقرير أمني، كاشف اللصوص\n");
        sb.append("اتعمل في: ").append(day.format(new Date(now))).append('\n');
        int total = 0;
        if (list != null) for (int i = 0; i < list.size(); i++) if (list.get(i) != null) total++;
        sb.append("إجمالي الأحداث: ").append(Util.count(total)).append('\n');
        if (total == 0) {
            sb.append("اتبعتت: \u0660، لسه: \u0660، فشلت: \u0660\n");
            sb.append("\nمفيش أحداث مسجّلة لحد دلوقتي.\n");
            return sb.toString();
        }

        int sent = 0, waiting = 0, failed = 0, other = 0;
        int withPhoto = 0, withVideo = 0, withAudio = 0, withLoc = 0, noLoc = 0;
        long first = Long.MAX_VALUE, last = 0L;
        java.util.Map<String, Integer> byType = new java.util.LinkedHashMap<String, Integer>();
        for (int i = 0; i < total; i++) {
            Attempt a = list.get(i);
            if (a == null) continue;
            if ("sent".equals(a.status) || "sms".equals(a.status)) sent++;
            else if ("pending".equals(a.status)) waiting++;
            else if ("failed".equals(a.status)) failed++;
            else other++;
            if (a.photoPath != null && a.photoPath.length() > 0) withPhoto++;
            if (a.videoPath != null && a.videoPath.length() > 0) withVideo++;
            if (a.audioPath != null && a.audioPath.length() > 0) withAudio++;
            if (a.hasLoc) withLoc++;
            else if (a.locMissing) noLoc++;
            if (a.ts < first) first = a.ts;
            if (a.ts > last) last = a.ts;
            String label = AttemptFilter.typeLabel(a.type);
            Integer c = byType.get(label);
            byType.put(label, c == null ? 1 : c + 1);
        }
        sb.append("اتبعتت: ").append(Util.count(sent))
          .append("، لسه: ").append(Util.count(waiting))
          .append("، فشلت: ").append(Util.count(failed)).append('\n');
        if (other > 0) sb.append("حالة غير معروفة: ").append(Util.count(other)).append('\n');
        if (failed > 0) {
            sb.append("تحذير: ")
              .append(Util.span(failed, "حدث واحد مابعتش", "حدثين مابعتوش", "أحداث مابعتتش", "حدث مابعتش"))
              .append("، راجع السجل\n");
        }
        sb.append("صور: ").append(Util.count(withPhoto))
          .append("، فيديو: ").append(Util.count(withVideo))
          .append("، صوت: ").append(Util.count(withAudio))
          .append("، بموقع: ").append(Util.count(withLoc)).append('\n');
        if (noLoc > 0) {
            sb.append("أحداث من غير موقع: ").append(Util.count(noLoc))
              .append("، الإعدادات بتطلب الموقع بس مفيش GPS ولا شبكة وقت الحدث\n");
        }
        if (first != Long.MAX_VALUE) {
            sb.append("من ").append(day.format(new Date(first)))
              .append(" إلى ").append(day.format(new Date(last))).append('\n');
        }
        sb.append("\nحسب النوع:\n");
        for (java.util.Map.Entry<String, Integer> e : byType.entrySet()) {
            sb.append("• ").append(e.getKey()).append(": ").append(Util.ar(e.getValue())).append('\n');
        }

        java.util.Map<String, Integer> byMode = new java.util.LinkedHashMap<String, Integer>();
        for (int i = 0; i < total; i++) {
            Attempt a = list.get(i);
            if (a == null || a.mode < 0) continue;
            String lbl = ProtectionModes.label(a.mode);
            Integer c = byMode.get(lbl);
            byMode.put(lbl, c == null ? 1 : c + 1);
        }
        if (!byMode.isEmpty()) {
            sb.append("\nحسب الوضع:\n");
            for (java.util.Map.Entry<String, Integer> e : byMode.entrySet()) {
                sb.append("• ").append(e.getKey()).append(": ").append(Util.ar(e.getValue())).append('\n');
            }
        }
        sb.append(busiestHours(list, total, now));
        sb.append("\nآخر الأحداث:\n");
        int shown = 0;
        for (int i = 0; i < total && shown < 15; i++) {
            Attempt a = list.get(i);
            if (a == null) continue;
            sb.append("• ").append(day.format(new Date(a.ts)))
              .append("، ").append(AttemptFilter.typeLabel(a.type))
              .append("، ").append(AttemptFilter.statusLabel(a.status));
            if (a.address != null && a.address.length() > 0) sb.append("، ").append(a.address);
            sb.append('\n');
            shown++;
        }
        if (total > shown) sb.append("و").append(Util.ar(total - shown)).append(" حدث قبل كده.\n");
        sb.append("\nالتقرير ده من تطبيق كاشف اللصوص على الجهاز نفسه.\n");
        return sb.toString();
    }

    /** أكتر الساعات اللي فيها محاولات — أعلى ٣ ساعات بالعدد. */
    public static String busiestHours(List<Attempt> list, int total, long now) {
        int[] hours = new int[24];
        java.util.Calendar c = java.util.Calendar.getInstance();
        for (int i = 0; i < total; i++) {
            Attempt a = list.get(i);
            if (a == null) continue;
            c.setTimeInMillis(a.ts);
            int h = c.get(java.util.Calendar.HOUR_OF_DAY);
            if (h >= 0 && h < 24) hours[h]++;
        }
        int[] top = new int[3];
        int[] topCount = new int[3];
        for (int h = 0; h < 24; h++) {
            for (int k = 0; k < 3; k++) {
                if (hours[h] > topCount[k]) {
                    for (int m = 2; m > k; m--) { topCount[m] = topCount[m - 1]; top[m] = top[m - 1]; }
                    topCount[k] = hours[h];
                    top[k] = h;
                    break;
                }
            }
        }
        if (topCount[0] == 0) return "";
        StringBuilder sb = new StringBuilder();
        sb.append("\nأكتر الساعات اللي فيها محاولات:\n");
        for (int k = 0; k < 3; k++) {
            if (topCount[k] == 0) continue;
            sb.append("• ").append(Util.hourLabel(top[k])).append("، ")
              .append(Util.span(topCount[k], "حدث واحد", "حدثين", "أحداث", "حدث")).append('\n');
        }
        return sb.toString();
    }
}
