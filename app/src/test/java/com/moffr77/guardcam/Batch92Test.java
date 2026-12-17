package com.moffr77.guardcam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

/** المجموعة ٩٢: إشعار الأجهزة المرتبطة — تجميع، نص عربي، ويفتح قايمة الأحداث. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch92Test {

    private List<Long> times(int n, long base) {
        List<Long> out = new ArrayList<Long>();
        for (int i = 0; i < n; i++) out.add(base + i * 60000L);
        return out;
    }

    @Test
    public void singleEventTextHasTime() {
        String s = PairNotifier.text(times(1, 1765940400000L), System.currentTimeMillis());
        assertTrue("نص عربي فيه وقت: " + s, s.contains("محاولة فتح على جهازك التاني"));
        assertTrue("فيه ص/م مش شرط لكن لازم يكون فيه وقت", s.matches(".*\\d|.*[٠-٩].*"));
    }

    @Test
    public void manyEventsAreSummarisedNotRepeated() {
        String s = PairNotifier.text(times(5, 1765940400000L), System.currentTimeMillis());
        assertTrue("بيقول ٥ محاولات: " + s, s.contains("٥ محاولات"));
        assertTrue("وبيقول آخرها: " + s, s.contains("آخرها"));
    }

    @Test
    public void oneNotificationIdReplacesItself() {
        Context c = RuntimeEnvironment.getApplication();
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        PairNotifier.show(c, times(1, 1765940400000L));
        PairNotifier.show(c, times(3, 1765940400000L));
        assertEquals("إشعار واحد بس في الشريط", 1, Shadows.shadowOf(nm).size());
        Notification n = Shadows.shadowOf(nm).getNotification(PairNotifier.ID);
        assertNotNull(n);
        assertTrue(String.valueOf(n.extras.getCharSequence(Notification.EXTRA_TEXT)).contains("٣ محاولات"));
    }

    @Test
    public void tappingOpensTheEventList() {
        Context c = RuntimeEnvironment.getApplication();
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        PairNotifier.show(c, times(2, 1765940400000L));
        Notification n = Shadows.shadowOf(nm).getNotification(PairNotifier.ID);
        assertNotNull(n);
        assertNotNull("الإشعار لازم يفتح حاجة", n.contentIntent);
        android.app.PendingIntent pi = n.contentIntent;
        Intent sent = Shadows.shadowOf(pi).getSavedIntent();
        assertNotNull(sent);
        assertEquals("يفتح قايمة الأحداث", NotificationsActivity.class.getName(),
                sent.getComponent().getClassName());
    }

    @Test
    public void emptyListShowsNothing() {
        Context c = RuntimeEnvironment.getApplication();
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        assertEquals(false, PairNotifier.show(c, new ArrayList<Long>()));
        assertEquals(0, Shadows.shadowOf(nm).size());
    }
}
