package com.moffr77.guardcam;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** تصدير الأحداث كـCSV يفتح في إكسل أو جوجل شيتس. */
public final class Csv {

    private Csv() { }

    public static String build(List<Attempt> list) {
        StringBuilder sb = new StringBuilder();
        sb.append("date,time,type,address,lat,lon,status,photo\n");
        SimpleDateFormat d = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        SimpleDateFormat t = new SimpleDateFormat("HH:mm", Locale.US);
        for (Attempt a : list) {
            Date when = new Date(a.ts);
            sb.append(cell(d.format(when))).append(',')
              .append(cell(t.format(when))).append(',')
              .append(cell(AttemptFilter.typeLabel(a.type))).append(',')
              .append(cell(a.address == null || a.address.length() == 0 ? a.note : a.address)).append(',')
              .append(a.hasLoc ? String.format(Locale.US, "%.6f", a.lat) : "").append(',')
              .append(a.hasLoc ? String.format(Locale.US, "%.6f", a.lon) : "").append(',')
              .append(cell(AttemptFilter.statusLabel(a.status))).append(',')
              .append(a.photoPath != null && a.photoPath.length() > 0 ? "yes" : "no")
              .append('\n');
        }
        return sb.toString();
    }

    /** حماية بسيطة: أي فاصلة أو سطر جديد جوه الخانة بيتحط بين علامات تنصيص. */
    static String cell(String v) {
        if (v == null) return "";
        String s = v.replace("\"", "\"\"");
        if (s.indexOf(',') >= 0 || s.indexOf('\n') >= 0 || s.indexOf('"') >= 0) {
            return "\"" + s + "\"";
        }
        return s;
    }
}
