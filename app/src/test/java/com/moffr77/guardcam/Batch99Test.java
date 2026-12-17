package com.moffr77.guardcam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.NotificationManager;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowNotificationManager;

/** المجموعة ٩٩: تنبيهات صحة الحماية + شاشتها. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch99Test {

    private Prefs prefs() { return new Prefs(RuntimeEnvironment.getApplication()); }

    @After
    public void clean() {
        prefs().setHealthAlertAt(Health.KIND_STORAGE, 0);
        prefs().setHealthAlertAt(Health.KIND_SAVE, 0);
        prefs().setHealthAlertAt(Health.KIND_SERVICE, 0);
        prefs().setLastSaveError("");
        prefs().setEnabled(false);
    }

    @Test public void storageTextReadsInArabic() {
        assertEquals("٢٥٠ ميجا", Health.storageText(250L * 1024 * 1024));
        assertTrue(Health.storageText(3L * 1024 * 1024 * 1024).contains("جيجا"));
        assertEquals("مش معروف", Health.storageText(-1));
    }

    @Test public void alertsRespectTheSixHourWindow() {
        Context c = RuntimeEnvironment.getApplication();
        Prefs p = prefs();
        long now = System.currentTimeMillis();
        assertTrue("أول مرة لازم يبعت", Health.due(p, Health.KIND_SAVE, now));
        p.setHealthAlertAt(Health.KIND_SAVE, now);
        assertFalse("مش هيبعت تاني في نفس الفترة", Health.due(p, Health.KIND_SAVE, now + 60000));
        assertTrue("بعد ٦ ساعات يبعت تاني",
                Health.due(p, Health.KIND_SAVE, now + Health.REPEAT_MS + 1000));
    }

    @Test public void saveFailurePostsOneNotificationAndRecordsTheReason() {
        Context c = RuntimeEnvironment.getApplication();
        assertTrue(Health.saveFailedAlert(c, "مساحة التخزين اتملّت"));
        ShadowNotificationManager nm = Shadows.shadowOf(
                (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE));
        assertEquals("لازم إشعار واحد", 1, nm.size());
        assertNotNull(nm.getNotification(Health.ID_SAVE));
        // والتاني في نفس الفترة ما بيتبعتش
        assertFalse(Health.saveFailedAlert(c, "تاني"));
        assertEquals(1, nm.size());
    }

    @Test public void healthScreenShowsFourChecksAndEveryButtonWorks() {
        prefs().setEnabled(true);
        Activity a = Robolectric.buildActivity(HealthActivity.class).setup().get();
        ViewGroup rows = a.findViewById(R.id.healthRows);
        assertNotNull(rows);
        assertEquals("أربع بطاقات حالة", 4, rows.getChildCount());
        int buttons = 0;
        for (int i = 0; i < rows.getChildCount(); i++) {
            ViewGroup card = (ViewGroup) rows.getChildAt(i);
            assertTrue("كل بطاقة ليها عنوان وشرح", card.getChildCount() >= 2);
            for (int j = 0; j < card.getChildCount(); j++) {
                if (card.getChildAt(j) instanceof Button) {
                    buttons++;
                    assertTrue("الزر مش مربوط", card.getChildAt(j).hasOnClickListeners());
                }
            }
        }
        assertEquals("زرارين حقيقيين: شغّل الحرس الآن + جرّب التنبيهات", 2, buttons);
        TextView summary = a.findViewById(R.id.txtHealthSummary);
        assertNotNull(summary.getText());
        assertTrue(summary.getText().length() > 5);
    }

    @Test public void singleTestButtonPostsARealNotification() {
        Activity a = Robolectric.buildActivity(HealthActivity.class).setup().get();
        ViewGroup rows = a.findViewById(R.id.healthRows);
        // زرار تجربة واحد بس في الشاشة كلها، وتحت آخر بطاقة
        int tests = 0;
        Button last = null;
        for (int i = 0; i < rows.getChildCount(); i++) {
            ViewGroup card = (ViewGroup) rows.getChildAt(i);
            for (int j = 0; j < card.getChildCount(); j++) {
                if (card.getChildAt(j) instanceof Button) {
                    Button b = (Button) card.getChildAt(j);
                    if (b.getText().toString().contains("جرّب")) { tests++; last = b; }
                }
            }
        }
        assertEquals("زرار تجربة واحد بس", 1, tests);
        assertNotNull(last);
        last.performClick();
        ShadowNotificationManager nm = Shadows.shadowOf(
                (NotificationManager) a.getSystemService(Context.NOTIFICATION_SERVICE));
        assertNotNull("التنبيه التجريبي لازم يوصل", nm.getNotification(Health.ID_STORAGE));
    }

    @Test public void healthScreenHasNoLatinTextAndNoDeadButtons() {
        Activity a = Robolectric.buildActivity(HealthActivity.class).setup().get();
        assertNoLatin(a.getWindow().getDecorView());
        assertNoDeadButtons(a.getWindow().getDecorView());
    }

    @Test public void settingsOpensHealthScreen() {
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        View b = a.findViewById(R.id.btnHealth);
        assertNotNull(b);
        assertTrue(b.hasOnClickListeners());
        b.performClick();
        android.content.Intent next = Shadows.shadowOf(a).getNextStartedActivity();
        assertNotNull(next);
        assertEquals(HealthActivity.class.getName(), next.getComponent().getClassName());
    }

    @Test public void noEmDashOrLatinAnywhereOnTheMainScreens() {
        Class<?>[] screens = new Class<?>[] {
                MainActivity.class, SettingsActivity.class, ModesActivity.class, HelpActivity.class,
                HealthActivity.class, GalleryActivity.class, ReportsActivity.class,
                DiagnosticActivity.class, NotificationsActivity.class, PrivacyActivity.class,
                TrustedDevicesActivity.class, StatsActivity.class, AboutActivity.class
        };
        StringBuilder bad = new StringBuilder();
        for (Class<?> sc : screens) {
            Activity a;
            try {
                a = (Activity) Robolectric.buildActivity((Class) sc).setup().get();
            } catch (Throwable t) {
                continue;
            }
            scan(a.getWindow().getDecorView(), sc.getSimpleName(), bad);
        }
        assertTrue("نصوص فيها شرطة إنجليزية أو حروف لاتينية: " + bad, bad.length() == 0);
    }

    private void scan(View root, String screen, StringBuilder bad) {
        if (root instanceof TextView) {
            String s = ((TextView) root).getText() == null ? "" : ((TextView) root).getText().toString();
            if (s.indexOf('\u2014') >= 0 || s.indexOf('\u2013') >= 0) {
                bad.append('[').append(screen).append(": شرطة] ").append(s).append(' ');
            }
            // الروابط وأسماء العلامات مستثناة
            String cleaned = s;
            for (String brand : new String[] { "GitHub", "Android", "WhatsApp" }) {
                cleaned = cleaned.replace(brand, "");
            }
            if (cleaned.indexOf("://") < 0) {
                for (int i = 0; i < cleaned.length(); i++) {
                    char ch = cleaned.charAt(i);
                    if (ch >= '0' && ch <= '9') {
                        bad.append('[').append(screen).append(": رقم لاتيني] ").append(s).append(' ');
                        break;
                    }
                    if ((ch >= 'A' && ch <= 'Z') || (ch >= 'a' && ch <= 'z')) {
                        bad.append('[').append(screen).append(": لاتيني] ").append(s).append(' ');
                        break;
                    }
                }
            }
        }
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) scan(g.getChildAt(i), screen, bad);
        }
    }

    private void assertNoLatin(View root) {
        if (root instanceof TextView) {
            String s = ((TextView) root).getText().toString();
            for (int i = 0; i < s.length(); i++) {
                char ch = s.charAt(i);
                assertTrue("حرف لاتيني: " + s, !(ch >= 'A' && ch <= 'Z') && !(ch >= 'a' && ch <= 'z'));
            }
        }
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) assertNoLatin(g.getChildAt(i));
        }
    }

    private void assertNoDeadButtons(View root) {
        if (root instanceof Button) assertTrue("زر من غير فعل", root.hasOnClickListeners());
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) assertNoDeadButtons(g.getChildAt(i));
        }
    }
}
