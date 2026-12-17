package com.moffr77.guardcam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

/** المجموعة ٩٣: نوع التنبيه (صوت/اهتزاز/صامت) + سطر حالة الحماية في التقرير. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch93Test {

    private Context ctx() { return RuntimeEnvironment.getApplication(); }

    @Test
    public void modesHaveDifferentChannelsAndLabels() {
        assertEquals("صوت", NotifChannels.label(NotifChannels.SOUND));
        assertEquals("اهتزاز", NotifChannels.label(NotifChannels.VIBRATE));
        assertEquals("صامت", NotifChannels.label(NotifChannels.SILENT));
        assertNotEquals(NotifChannels.idFor("guardcam", NotifChannels.SOUND),
                NotifChannels.idFor("guardcam", NotifChannels.SILENT));
        assertNotEquals(NotifChannels.idFor("guardcam", NotifChannels.SOUND),
                NotifChannels.idFor("guardcam", NotifChannels.VIBRATE));
    }

    @Test
    public void silentChannelIsLowImportanceAndQuiet() {
        String id = NotifChannels.ensure(ctx(), "guardcam", "كاشف اللصوص", NotifChannels.SILENT);
        NotificationManager nm = (NotificationManager) ctx().getSystemService(Context.NOTIFICATION_SERVICE);
        NotificationChannel ch = nm.getNotificationChannel(id);
        assertEquals(NotificationManager.IMPORTANCE_LOW, ch.getImportance());
        assertTrue("مفيش صوت", ch.getSound() == null);
        assertTrue("مفيش اهتزاز", !ch.shouldVibrate());
    }

    @Test
    public void vibrateChannelVibratesWithoutSound() {
        String id = NotifChannels.ensure(ctx(), "guardcam", "كاشف اللصوص", NotifChannels.VIBRATE);
        NotificationManager nm = (NotificationManager) ctx().getSystemService(Context.NOTIFICATION_SERVICE);
        NotificationChannel ch = nm.getNotificationChannel(id);
        assertTrue("بيهتز", ch.shouldVibrate());
        assertTrue("من غير صوت", ch.getSound() == null);
    }

    @Test
    public void settingsChipsPersistTheChoice() {
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        LinearLayout box = (LinearLayout) a.findViewById(R.id.notifModeChips);
        assertEquals("٣ اختيارات", 3, box.getChildCount());
        assertEquals("صوت", String.valueOf(((TextView) box.getChildAt(0)).getText()));
        ((TextView) box.getChildAt(2)).performClick();
        assertEquals(NotifChannels.SILENT, new Prefs(ctx()).notifMode());
        new Prefs(ctx()).setNotifMode(NotifChannels.SOUND);
    }

    @Test
    public void protectionLineIsInTheReport() {
        List<Attempt> list = new ArrayList<Attempt>();
        Attempt a = new Attempt();
        a.id = "p93"; a.ts = System.currentTimeMillis(); a.type = "unlock"; a.status = "sent";
        list.add(a);
        String on = SecurityReport.protectionLine(true, false, System.currentTimeMillis(), System.currentTimeMillis());
        assertTrue("بيقول شغالة: " + on, on.contains("شغالة"));
        assertTrue(SecurityReport.build(list, System.currentTimeMillis(), 7, on).contains("حالة الحماية وقت التقرير: شغالة"));
        String off = SecurityReport.protectionLine(false, false, 0L, System.currentTimeMillis());
        assertTrue("بيقول مقفولة: " + off, off.contains("مقفولة"));
        String paused = SecurityReport.protectionLine(true, true, 0L, System.currentTimeMillis());
        assertTrue("بيقول متوقفة مؤقتًا: " + paused, paused.contains("متوقفة مؤقتًا"));
        assertTrue("ومن غير سطر لو مش مبعوت",
                !SecurityReport.build(list, System.currentTimeMillis(), 7).contains("حالة الحماية"));
    }
}
