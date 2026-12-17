package com.moffr77.guardcam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/** المجموعة ٨٤: تصدير التقرير PDF + كارت فترة التقرير + أكتر الساعات. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w360dp-h2600dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class Batch84Test {

    @After
    public void clean() {
        AttemptStore.clear(RuntimeEnvironment.getApplication());
    }

    private Attempt make(String id, long ts, String type) {
        Attempt a = new Attempt();
        a.id = id;
        a.ts = ts;
        a.type = type;
        a.status = "sent";
        a.battery = 70;
        a.hasLoc = true;
        a.address = "المعادي، القاهرة";
        return a;
    }

    private long atHour(int hour) {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, hour);
        c.set(Calendar.MINUTE, 12);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    private List<Attempt> seed(int n) {
        List<Attempt> list = new ArrayList<Attempt>();
        long now = System.currentTimeMillis();
        for (int i = 0; i < n; i++) {
            Attempt a = make("b84-" + i, now - i * 60000L, i % 2 == 0 ? "unlock" : "power");
            a.status = i == 0 ? "sent" : (i == 1 ? "failed" : "pending");
            AttemptStore.add(RuntimeEnvironment.getApplication(), a);
            list.add(a);
        }
        return list;
    }

    @Test
    public void pdfIsARealPdfFile() throws Exception {
        ReportPdf.debugPngDir = new File("/tmp/shots");
        List<Attempt> list = seed(3);
        File f = ReportPdf.build(RuntimeEnvironment.getApplication(), list, System.currentTimeMillis(), 0);
        assertTrue("الملف لازم يتولد", f.exists());
        assertTrue("الحجم أكبر من مجرد عنوان: " + f.length(), f.length() > 1200);
        byte[] head = new byte[5];
        FileInputStream in = new FileInputStream(f);
        assertEquals(5, in.read(head));
        in.close();
        assertEquals("%PDF-", new String(head, "US-ASCII"));
        assertTrue("صفحة واحدة على الأقل", ReportPdf.lastPageCount >= 1);
        // نسخة نفحصها بالعين بره التيست
        File keep = new File("/tmp/shots/report-sample.pdf");
        keep.getParentFile().mkdirs();
        java.io.FileInputStream src = new java.io.FileInputStream(f);
        java.io.FileOutputStream dst = new java.io.FileOutputStream(keep);
        byte[] buf = new byte[8192];
        int r;
        while ((r = src.read(buf)) > 0) dst.write(buf, 0, r);
        src.close();
        dst.close();
    }

    @Test
    public void longReportSpansPages() throws Exception {
        StringBuilder longText = new StringBuilder("تقرير أمني — كاشف اللصوص\n");
        for (int i = 0; i < 120; i++) longText.append("• سطر تجريبي رقم ").append(Util.ar(i + 1)).append(" في تقرير طويل عشان نتأكد إن الصفحات بتتقسم صح\n");
        ReportPdf.debugPngDir = new File("/tmp/shots");
        File longPdf = ReportPdf.render(RuntimeEnvironment.getApplication(), longText.toString(), System.currentTimeMillis());
        File keep = new File("/tmp/shots/report-long.pdf");
        java.io.FileInputStream src = new java.io.FileInputStream(longPdf);
        java.io.FileOutputStream dst = new java.io.FileOutputStream(keep);
        byte[] buf = new byte[8192];
        int r;
        while ((r = src.read(buf)) > 0) dst.write(buf, 0, r);
        src.close();
        dst.close();
        assertTrue("ملف التقرير الطويل لازم يتولد: " + longPdf.length(), longPdf.length() > 20000);
        assertTrue("التقرير الطويل لازم يتقسم صفحات: " + ReportPdf.lastPageCount, ReportPdf.lastPageCount >= 2);
    }

    @Test
    public void reportButtonSharesPdf() throws Exception {
        seed(2);
        Activity act = Robolectric.buildActivity(NotificationsActivity.class).setup().get();
        act.findViewById(R.id.btnReport).performClick();
        Intent chooser = Shadows.shadowOf(act).getNextStartedActivity();
        assertNotNull("الزرار لازم يفتح المشاركة", chooser);
        Intent inner = chooser.getParcelableExtra(Intent.EXTRA_INTENT);
        assertNotNull("جوه الـchooser لازم يكون فيه intent", inner);
        assertEquals("application/pdf", inner.getType());
        Uri stream = inner.getParcelableExtra(Intent.EXTRA_STREAM);
        assertNotNull("لازم يبعت ملف مش نص بس", stream);
        assertTrue("الملف لازم يكون PDF: " + stream, String.valueOf(stream).endsWith(".pdf"));
        assertTrue(String.valueOf(inner.getStringExtra(Intent.EXTRA_TEXT)).contains("تقرير أمني"));
        assertEquals("application/pdf",
                RuntimeEnvironment.getApplication().getContentResolver().getType(stream));
    }

    @Test
    public void busiestHoursAreListed() {
        AttemptStore.clear(RuntimeEnvironment.getApplication());
        List<Attempt> list = new ArrayList<Attempt>();
        list.add(make("h1", atHour(2), "unlock"));
        list.add(make("h2", atHour(2), "unlock"));
        list.add(make("h3", atHour(15), "power"));
        String text = SecurityReport.build(list, System.currentTimeMillis());
        assertTrue("القسم لازم يظهر:\n" + text, text.contains("أكتر الساعات"));
        assertTrue("الساعة اللي فيها محاولتين:\n" + text, text.contains("٢:٠٠ ص"));
        assertTrue("ساعة تانية:\n" + text, text.contains("٣:٠٠ م"));
        assertTrue(text.contains("حدثين"));
    }

    @Test
    public void periodBlockHasItsOwnTitle() {
        seed(1);
        Activity act = Robolectric.buildActivity(NotificationsActivity.class).setup().get();
        TextView title = (TextView) act.findViewById(R.id.txtReportPeriodTitle);
        assertNotNull("العنوان فوق الشرائح لازم يكون موجود", title);
        assertEquals("فترة التقرير", title.getText().toString());
        LinearLayout chips = (LinearLayout) act.findViewById(R.id.reportPeriodChips);
        assertEquals(4, chips.getChildCount());
        assertNotNull("الشرائح جوه كارت التصدير", act.findViewById(R.id.reportCard));
    }
}
