package com.moffr77.guardcam;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextDirectionHeuristics;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.zip.Deflater;

/**
 * بيحوّل التقرير الأمني لملف PDF مقروء (A4، عربي من اليمين، ورق أبيض للطباعة والمشاركة).
 * كل صفحة بتترسم على Canvas حقيقي (نفس رسم الشاشة) وبعدين تتحول لصورة مضغوطة جوه الـPDF،
 * عشان الشكل يبقى مضمون زي ما هو مكتوب بالظبط من غير أي مكتبات خارجية.
 */
public class ReportPdf {

    public static final int W = 595;    // A4 عند 72 نقطة/بوصة
    public static final int H = 842;
    public static final int SCALE = 2;  // دقة الرسم: ١١٩٠×١٦٨٤
    private static final int MARGIN = 48;
    private static final int HEADER_H = 64;
    private static final int FOOTER_H = 40;

    /** عدد الصفحات اللي اتولدت في آخر مرة. */
    public static int lastPageCount = 0;
    /** لو مش null، بيتحفظ لكل صفحة PNG عشان نراجعها بالعين (التيستات بس). */
    public static File debugPngDir = null;

    public static File build(Context ctx, List<Attempt> list, long now, int days) throws Exception {
        return render(ctx, SecurityReport.build(list, now, days), now);
    }

    /** نفس المسار بس من نص جاهز (مفيد للاختبار ولملفات تقارير طويلة). */
    public static File render(Context ctx, String text, long now) throws Exception {
        TextPaint body = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        body.setTextSize(12f);
        body.setColor(0xFF1A1A1F);
        int width = W - MARGIN * 2;
        CharSequence styled = colorWarnings(text);
        StaticLayout layout = StaticLayout.Builder
                .obtain(styled, 0, styled.length(), body, width)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setTextDirection(TextDirectionHeuristics.RTL)
                .setLineSpacing(4f, 1f)
                .build();

        int usableFirst = H - MARGIN - FOOTER_H - HEADER_H;
        int usableRest = H - MARGIN - FOOTER_H;

        List<byte[]> pages = new ArrayList<byte[]>();
        int line = 0;
        while (line < layout.getLineCount()) {
            boolean first = pages.isEmpty();
            int top = first ? MARGIN + HEADER_H : MARGIN;
            int avail = first ? usableFirst : usableRest;
            int lineTop = layout.getLineTop(line);
            int limit = lineTop + avail;
            int end = line;
            while (end < layout.getLineCount() && layout.getLineBottom(end) <= limit) end++;
            if (end == line) end = line + 1;   // سطر واحد أطول من الصفحة: ما نعلّقش

            Bitmap bmp = Bitmap.createBitmap(W * SCALE, H * SCALE, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(bmp);
            c.scale(SCALE, SCALE);
            c.drawColor(0xFFFFFFFF);
            if (first) drawHeader(c);
            c.save();
            c.clipRect(MARGIN, top, W - MARGIN, top + avail);
            c.translate(MARGIN, top - lineTop);
            layout.draw(c);
            c.restore();
            drawFooter(c, pages.size() + 1, now);
            pages.add(rgb(bmp));
            if (debugPngDir != null) savePng(bmp, new File(debugPngDir, "report-page-" + (pages.size()) + ".png"));
            bmp.recycle();
            line = end;
        }
        if (pages.isEmpty()) {   // تقرير فاضي: صفحة واحدة بالعنوان
            Bitmap bmp = Bitmap.createBitmap(W * SCALE, H * SCALE, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(bmp);
            c.scale(SCALE, SCALE);
            c.drawColor(0xFFFFFFFF);
            drawHeader(c);
            drawFooter(c, 1, now);
            pages.add(rgb(bmp));
            if (debugPngDir != null) savePng(bmp, new File(debugPngDir, "report-page-1.png"));
            bmp.recycle();
        }

        File dir = Store.attemptsDir(ctx);
        dir.mkdirs();
        String stamp = new SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(new Date(now));
        File out = new File(dir, "report-" + stamp + ".pdf");
        FileOutputStream fos = new FileOutputStream(out);
        fos.write(pdfBytes(pages, W * SCALE, H * SCALE));
        fos.flush();
        fos.close();
        lastPageCount = pages.size();
        return out;
    }

    private static void savePng(Bitmap b, File f) throws Exception {
        f.getParentFile().mkdirs();
        FileOutputStream o = new FileOutputStream(f);
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
    }

    private static void drawHeader(Canvas c) {
        Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
        t.setColor(0xFF0A0A0C);
        t.setTextSize(17f);
        t.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        t.setTextAlign(Paint.Align.RIGHT);
        c.drawText("كاشف اللصوص — تقرير أمني", W - MARGIN, MARGIN + 16, t);
        Paint small = new Paint(Paint.ANTI_ALIAS_FLAG);
        small.setColor(0xFF6B6B75);
        small.setTextSize(10f);
        small.setTextAlign(Paint.Align.RIGHT);
        c.drawText("تطبيق حماية الكاميرا", W - MARGIN, MARGIN + 32, small);
        Paint gold = new Paint(Paint.ANTI_ALIAS_FLAG);
        gold.setColor(0xFFD4AF37);
        c.drawRect(MARGIN, MARGIN + 40, W - MARGIN, MARGIN + 43, gold);
    }

    private static void drawFooter(Canvas c, int page, long now) {
        Paint f = new Paint(Paint.ANTI_ALIAS_FLAG);
        f.setColor(0xFF6B6B75);
        f.setTextSize(9f);
        f.setTextAlign(Paint.Align.LEFT);
        c.drawText("Guard Cam • صفحة " + Util.ar(page), MARGIN, H - 24, f);
        f.setTextAlign(Paint.Align.RIGHT);
        c.drawText(new SimpleDateFormat("dd/MM/yyyy HH:mm", Util.AR_LOCALE).format(new Date(now)),
                W - MARGIN, H - 24, f);
    }

    /** بكسلات الصفحة كـRGB خام (من غير شفافية) للضغط جوه الـPDF. */
    private static byte[] rgb(Bitmap b) {
        int w = b.getWidth(), h = b.getHeight();
        int[] px = new int[w * h];
        b.getPixels(px, 0, w, 0, 0, w, h);
        byte[] out = new byte[w * h * 3];
        int j = 0;
        for (int i = 0; i < px.length; i++) {
            int p = px[i];
            out[j++] = (byte) ((p >> 16) & 0xFF);
            out[j++] = (byte) ((p >> 8) & 0xFF);
            out[j++] = (byte) (p & 0xFF);
        }
        return out;
    }

    /** كاتب PDF بسيط: صفحة A4 لكل صورة مضغوطة. */
    private static byte[] pdfBytes(List<byte[]> pages, int imgW, int imgH) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        List<Integer> offsets = new ArrayList<Integer>();
        int total = 2 + pages.size() * 3;   // Catalog + Pages + (Page, Image, Contents) لكل صفحة

        StringBuilder kids = new StringBuilder();
        for (int i = 0; i < pages.size(); i++) kids.append(3 + i * 3).append(" 0 R ");

        write(out, "%PDF-1.4\n");
        offsets.add(out.size());   // 1: Catalog
        write(out, "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");
        offsets.add(out.size());   // 2: Pages
        write(out, "2 0 obj\n<< /Type /Pages /Count " + pages.size() + " /Kids [" + kids.toString().trim() + "] >>\nendobj\n");

        for (int i = 0; i < pages.size(); i++) {
            int pageObj = 3 + i * 3, imgObj = pageObj + 1, cntObj = pageObj + 2;
            offsets.add(out.size());
            write(out, pageObj + " 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 " + W + " " + H
                    + "] /Resources << /XObject << /Im0 " + imgObj + " 0 R >> >> /Contents " + cntObj + " 0 R >>\nendobj\n");

            byte[] z = deflate(pages.get(i));
            offsets.add(out.size());
            write(out, imgObj + " 0 obj\n<< /Type /XObject /Subtype /Image /Width " + imgW + " /Height " + imgH
                    + " /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /FlateDecode /Length " + z.length + " >>\nstream\n");
            out.write(z, 0, z.length);
            write(out, "\nendstream\nendobj\n");

            byte[] content = ("q " + W + " 0 0 " + H + " 0 0 cm /Im0 Do Q\n").getBytes("US-ASCII");
            offsets.add(out.size());
            write(out, cntObj + " 0 obj\n<< /Length " + content.length + " >>\nstream\n");
            out.write(content, 0, content.length);
            write(out, "\nendstream\nendobj\n");
        }

        int xref = out.size();
        StringBuilder sb = new StringBuilder();
        sb.append("xref\n0 ").append(total + 1).append('\n');
        sb.append("0000000000 65535 f \n");
        for (int i = 0; i < offsets.size(); i++) {
            sb.append(String.format(Locale.US, "%010d 00000 n \n", offsets.get(i)));
        }
        sb.append("trailer\n<< /Size ").append(total + 1).append(" /Root 1 0 R >>\nstartxref\n")
          .append(xref).append("\n%%EOF\n");
        write(out, sb.toString());
        return out.toByteArray();
    }

    private static void write(ByteArrayOutputStream o, String s) throws Exception {
        byte[] b = s.getBytes("US-ASCII");
        o.write(b, 0, b.length);
    }

    private static byte[] deflate(byte[] raw) {
        Deflater d = new Deflater(Deflater.BEST_COMPRESSION);
        d.setInput(raw);
        d.finish();
        ByteArrayOutputStream o = new ByteArrayOutputStream(raw.length / 4);
        byte[] buf = new byte[16384];
        while (!d.finished()) {
            int n = d.deflate(buf);
            o.write(buf, 0, n);
        }
        d.end();
        return o.toByteArray();
    }

    /** سطور «تحذير:» بتتلوّن كهرماني عشان تبان في وسط التقرير. */
    private static CharSequence colorWarnings(String text) {
        SpannableString sp = new SpannableString(text);
        int at = 0;
        while (true) {
            int i = text.indexOf("تحذير:", at);
            if (i < 0) break;
            int end = text.indexOf('\n', i);
            if (end < 0) end = text.length();
            sp.setSpan(new ForegroundColorSpan(0xFFB8860B), i, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            sp.setSpan(new StyleSpan(Typeface.BOLD), i, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            at = end;
        }
        return sp;
    }
}
