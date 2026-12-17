package com.moffr77.guardcam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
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

import java.util.List;

/** المجموعة ٩٤: شاشة التقارير المستقلة. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch94Test {

    @After
    public void clean() {
        AttemptStore.clear(RuntimeEnvironment.getApplication());
        new Prefs(RuntimeEnvironment.getApplication()).setReportDays(0);
    }

    private void seed(int n) {
        long now = System.currentTimeMillis();
        for (int i = 0; i < n; i++) {
            Attempt a = new Attempt();
            a.id = "r94-" + i;
            a.ts = now - i * 3600_000L;
            a.type = "unlock";
            a.status = i == 0 ? "sent" : "failed";
            AttemptStore.add(RuntimeEnvironment.getApplication(), a);
        }
    }

    @Test
    public void screenShowsPeriodsAndSummary() {
        seed(3);
        Activity a = Robolectric.buildActivity(ReportsActivity.class).setup().get();
        LinearLayout chips = (LinearLayout) a.findViewById(R.id.reportPeriodChips2);
        assertEquals("٤ فترات", 4, chips.getChildCount());
        assertEquals("كل الوقت", String.valueOf(((TextView) chips.getChildAt(0)).getText()));
        String s = String.valueOf(((TextView) a.findViewById(R.id.txtReportSummary)).getText());
        assertTrue("فيه إجمالي: " + s, s.contains("إجمالي الأحداث"));
        assertTrue("فيه فشلت: " + s, s.contains("فشلت"));
        assertTrue("فيه حالة الحماية: " + s, s.contains("حالة الحماية"));
    }

    @Test
    public void changingPeriodUpdatesTheSummary() {
        seed(3);
        Activity a = Robolectric.buildActivity(ReportsActivity.class).setup().get();
        LinearLayout chips = (LinearLayout) a.findViewById(R.id.reportPeriodChips2);
        ((TextView) chips.getChildAt(1)).performClick();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertEquals(1, new Prefs(RuntimeEnvironment.getApplication()).reportDays());
        String s = String.valueOf(((TextView) a.findViewById(R.id.txtReportSummary)).getText());
        assertTrue("بيقول الفترة: " + s, s.contains("الفترة: آخر يوم"));
    }

    @Test
    public void pdfButtonSharesAPdf() {
        seed(2);
        Activity a = Robolectric.buildActivity(ReportsActivity.class).setup().get();
        a.findViewById(R.id.btnReportPdf).performClick();
        Intent chooser = Shadows.shadowOf(a).getNextStartedActivity();
        assertNotNull(chooser);
        Intent inner = chooser.getParcelableExtra(Intent.EXTRA_INTENT);
        assertNotNull(inner);
        assertEquals("application/pdf", inner.getType());
        assertNotNull(inner.getParcelableExtra(Intent.EXTRA_STREAM));
    }

    @Test
    public void textButtonSharesPlainText() {
        seed(1);
        Activity a = Robolectric.buildActivity(ReportsActivity.class).setup().get();
        a.findViewById(R.id.btnReportText).performClick();
        Intent chooser = Shadows.shadowOf(a).getNextStartedActivity();
        Intent inner = chooser.getParcelableExtra(Intent.EXTRA_INTENT);
        assertEquals("text/plain", inner.getType());
        assertTrue(String.valueOf(inner.getStringExtra(Intent.EXTRA_TEXT)).contains("تقرير أمني"));
    }

    @Test
    public void logButtonOpensTheEventList() {
        Activity a = Robolectric.buildActivity(ReportsActivity.class).setup().get();
        a.findViewById(R.id.btnReportLog).performClick();
        Intent i = Shadows.shadowOf(a).getNextStartedActivity();
        assertEquals(NotificationsActivity.class.getName(), i.getComponent().getClassName());
    }

    @Test
    public void settingsOpensReports() {
        Activity s = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        s.findViewById(R.id.btnReports).performClick();
        Intent i = Shadows.shadowOf(s).getNextStartedActivity();
        assertEquals(ReportsActivity.class.getName(), i.getComponent().getClassName());
    }
}
