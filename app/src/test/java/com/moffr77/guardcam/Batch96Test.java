package com.moffr77.guardcam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Calendar;

/** المجموعة ٩٦: الجدولة الأسبوعية، وتغيير الوضع عبر نص الليل. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch96Test {

    private Prefs prefs() { return new Prefs(RuntimeEnvironment.getApplication()); }

    @Before
    public void setup() { clearSchedule(); }

    @After
    public void clean() { clearSchedule(); prefs().setModeManual(-1); }

    private void clearSchedule() {
        Prefs p = prefs();
        for (int d = 0; d < 7; d++) p.setSchMode(d, Schedule.NONE);
        p.setModeManual(-1);
    }

    /** وقت محدد في يوم أسبوع محدد (٠ = السبت). */
    private long at(int dayIdx, int hour, int minute) {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, hour);
        c.set(Calendar.MINUTE, minute);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        int guard = 0;
        while (Schedule.dayIndex(c) != dayIdx && guard++ < 10) c.add(Calendar.DAY_OF_MONTH, 1);
        return c.getTimeInMillis();
    }

    @Test public void dayIndexStartsOnSaturday() {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(at(0, 12, 0));
        assertEquals(0, Schedule.dayIndex(c));
        c.setTimeInMillis(at(6, 12, 0));
        assertEquals(6, Schedule.dayIndex(c));
    }

    @Test public void slotInsideDay() {
        Prefs p = prefs();
        p.setSchMode(1, ProtectionModes.SAVER);          // الأحد
        p.setSchStart(1, 9 * 60);
        p.setSchEnd(1, 17 * 60);
        assertEquals(ProtectionModes.SAVER, Schedule.modeAt(p, at(1, 10, 0)));
        assertEquals(ProtectionModes.SAVER, Schedule.modeAt(p, at(1, 16, 59)));
        assertEquals(Schedule.NONE, Schedule.modeAt(p, at(1, 18, 0)));
        assertEquals(Schedule.NONE, Schedule.modeAt(p, at(2, 10, 0)));
    }

    @Test public void slotCrossingMidnightStillWorksNextDay() {
        Prefs p = prefs();
        p.setSchMode(0, ProtectionModes.STRICT);         // السبت ١٠ م → ٦ ص
        p.setSchStart(0, 22 * 60);
        p.setSchEnd(0, 6 * 60);
        assertEquals(ProtectionModes.STRICT, Schedule.modeAt(p, at(0, 23, 0)));
        // ١ ص يوم السبت: لسه الفترة مبدأتش
        assertEquals(Schedule.NONE, Schedule.modeAt(p, at(0, 1, 0)));
        // ٢ ص يوم الأحد = لسه جوه فترة السبت
        assertEquals(ProtectionModes.STRICT, Schedule.modeAt(p, at(1, 2, 0)));
        assertEquals(Schedule.NONE, Schedule.modeAt(p, at(1, 7, 0)));
    }

    @Test public void twoDifferentDaysGiveTwoDifferentModesAcrossMidnight() {
        Prefs p = prefs();
        // السبت: مشدّد من ١٠ م لـ ٦ ص
        p.setSchMode(0, ProtectionModes.STRICT);
        p.setSchStart(0, 22 * 60);
        p.setSchEnd(0, 6 * 60);
        // الأحد: موفّر من ٦ ص لـ ٨ ص (يلزق في آخر فترة السبت)
        p.setSchMode(1, ProtectionModes.SAVER);
        p.setSchStart(1, 6 * 60);
        p.setSchEnd(1, 8 * 60);

        long satLate = at(0, 23, 30);
        long sunEarly = at(1, 5, 0);
        long sunMorning = at(1, 7, 0);
        long sunNoon = at(1, 12, 0);

        assertEquals(ProtectionModes.STRICT, ProtectionModes.active(p, satLate));
        assertEquals(ProtectionModes.STRICT, ProtectionModes.active(p, sunEarly));
        assertEquals(ProtectionModes.SAVER, ProtectionModes.active(p, sunMorning));
        assertEquals(ProtectionModes.BASIC, ProtectionModes.active(p, sunNoon));
    }

    @Test public void manualOverrideBeatsSchedule() {
        Prefs p = prefs();
        p.setSchMode(1, ProtectionModes.SAVER);
        p.setSchStart(1, 9 * 60);
        p.setSchEnd(1, 17 * 60);
        long inside = at(1, 10, 0);
        assertEquals(ProtectionModes.SAVER, ProtectionModes.active(p, inside));
        p.setModeManual(ProtectionModes.BASIC);
        assertEquals(ProtectionModes.BASIC, ProtectionModes.active(p, inside));
    }

    @Test public void statusTextTellsTheTruth() {
        Prefs p = prefs();
        long now = at(1, 10, 0);
        assertEquals("مفيش جدولة لسه", Schedule.statusText(p, now));

        p.setSchMode(1, ProtectionModes.STRICT);
        p.setSchStart(1, 9 * 60);
        p.setSchEnd(1, 17 * 60);
        String inside = Schedule.statusText(p, now);
        assertTrue(inside, inside.startsWith("حسب الجدولة لحد "));
        assertTrue(inside, inside.contains("٥:٠٠ م"));

        String outside = Schedule.statusText(p, at(1, 20, 0));
        assertTrue(outside, outside.contains("مفيش وضع مجدول دلوقتي"));
    }

    @Test public void midnightSlotReportsEndOnNextDay() {
        Prefs p = prefs();
        p.setSchMode(0, ProtectionModes.STRICT);
        p.setSchStart(0, 22 * 60);
        p.setSchEnd(0, 6 * 60);
        String s = Schedule.statusText(p, at(0, 23, 0));
        assertTrue(s, s.contains("٦:٠٠ ص"));
    }

    @Test public void screenShowsSevenDaysAndNothingIsDead() {
        Activity act = Robolectric.buildActivity(ModesActivity.class).create().start().resume().get();
        ViewGroup rows = act.findViewById(R.id.scheduleRows);
        assertNotNull(rows);
        assertEquals(7, rows.getChildCount());
        // كل صف فيه زر «مفيش» شغال
        for (int i = 0; i < rows.getChildCount(); i++) {
            ViewGroup card = (ViewGroup) rows.getChildAt(i);
            assertTrue("صف من غير فعل", card.getChildCount() > 0);
            ViewGroup top = (ViewGroup) card.getChildAt(0);
            View last = top.getChildAt(top.getChildCount() - 1);
            assertTrue("زر «مفيش» مش شغال في اليوم " + i, last.hasOnClickListeners());
        }
        assertNoDeadButtons(act.getWindow().getDecorView());
    }

    @Test public void badgeCyclesThroughAllFourStates() {
        Activity act = Robolectric.buildActivity(ModesActivity.class).create().start().resume().get();
        assertEquals(Schedule.NONE, prefs().schMode(0));
        ViewGroup row = (ViewGroup) ((ViewGroup) act.findViewById(R.id.scheduleRows)).getChildAt(0);
        assertEquals("اليوم مفيش: سطر واحد بس", 1, row.getChildCount());
        TextView badge = (TextView) ((ViewGroup) row.getChildAt(0)).getChildAt(1);
        assertEquals("مفيش", badge.getText().toString());
        badge.performClick();
        assertEquals(ProtectionModes.BASIC, prefs().schMode(0));
        row = (ViewGroup) ((ViewGroup) act.findViewById(R.id.scheduleRows)).getChildAt(0);
        // بقى فيه سطر تاني للوقت
        assertTrue("لازم تظهر خانات الوقت", row.getChildCount() >= 2);
        badge = (TextView) ((ViewGroup) row.getChildAt(0)).getChildAt(1);
        assertEquals("أساسي", badge.getText().toString());
        badge.performClick();
        assertEquals(ProtectionModes.STRICT, prefs().schMode(0));
        badge = (TextView) ((ViewGroup) ((ViewGroup) ((ViewGroup) act.findViewById(R.id.scheduleRows)).getChildAt(0)).getChildAt(0)).getChildAt(1);
        badge.performClick();
        assertEquals(ProtectionModes.SAVER, prefs().schMode(0));
        badge = (TextView) ((ViewGroup) ((ViewGroup) ((ViewGroup) act.findViewById(R.id.scheduleRows)).getChildAt(0)).getChildAt(0)).getChildAt(1);
        badge.performClick();
        assertEquals("الدورة بترجع لـ«مفيش»", Schedule.NONE, prefs().schMode(0));
    }

    @Test public void unsetDaysFallBackToBasicAndNothingIsWritten() {
        Prefs p = prefs();
        p.setEnabled(true);
        p.setVideo(false);
        p.setModeManual(-1);
        // السبت ١٠ م → ٦ ص مشدّد
        p.setSchMode(0, ProtectionModes.STRICT);
        p.setSchStart(0, 22 * 60);
        p.setSchEnd(0, 6 * 60);

        // ساعة محاكاة: السبت ١٠:٠٥ م
        assertEquals(ProtectionModes.STRICT, ProtectionModes.active(p, at(0, 22, 5)));
        // ساعة محاكاة: السبت ٩:٠٠ ص → مفيش جدولة → الأساسي
        assertEquals(ProtectionModes.BASIC, ProtectionModes.active(p, at(0, 9, 0)));
        // ومفيش أي كتابة في إعدادات المستخدم
        assertEquals(-1, p.modeManual());
        assertFalse("الفيديو المخزّن ممنوع يتغيّر", p.video());
    }

    @Test public void scheduleSurvivesAcrossDayBoundaryInStatusLine() {
        Prefs p = prefs();
        p.setSchMode(0, ProtectionModes.STRICT);
        p.setSchStart(0, 22 * 60);
        p.setSchEnd(0, 6 * 60);
        // ٣ ص يوم الأحد: لسه شغال، والوقت المتبقي لحد ٦ ص
        long end = Schedule.endAt(p, at(1, 3, 0));
        assertTrue(end > at(1, 3, 0));
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(end);
        assertEquals(6, c.get(Calendar.HOUR_OF_DAY));
        assertEquals(0, c.get(Calendar.MINUTE));
    }

    private void assertNoDeadButtons(View root) {
        if (root instanceof android.widget.Button || root instanceof android.widget.ImageButton) {
            assertTrue("زر من غير فعل", root.hasOnClickListeners());
        }
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) assertNoDeadButtons(g.getChildAt(i));
        }
    }
}
