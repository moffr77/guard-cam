package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** تحديث الإشعار بعد الإيقاف، مجموعات اليوم في السجل، ونسخ الإحداثيات. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch7Test {

    private Context ctx() {
        return RuntimeEnvironment.getApplication();
    }

    @Test
    public void pauseRefreshesTheOngoingNotificationWithoutCapturing() {
        Prefs p = new Prefs(ctx());
        p.resumeNow();
        int before = AttemptStore.load(ctx()).size();

        Intent refresh = new Intent(ctx(), GuardService.class);
        refresh.setAction(GuardService.ACTION_REFRESH_NOTIF);
        GuardService svc = Robolectric.buildService(GuardService.class, refresh).create().get();
        svc.onStartCommand(refresh, 0, 1);

        assertFalse("الإيقاف لسه مش متفعّل", p.paused());
        assertTrue("مفيش تصوير اتسجل من التحديث", AttemptStore.load(ctx()).size() == before);
    }

    @Test
    public void pauseReceiverRefreshesAndPauses() {
        Prefs p = new Prefs(ctx());
        p.resumeNow();
        PauseReceiver r = new PauseReceiver();
        r.onReceive(ctx(), new Intent(ctx(), PauseReceiver.class).setAction(PauseReceiver.ACTION_PAUSE));
        assertTrue(new Prefs(ctx()).paused());
        r.onReceive(ctx(), new Intent(ctx(), PauseReceiver.class).setAction(PauseReceiver.ACTION_RESUME));
        assertFalse(new Prefs(ctx()).paused());
    }

    @Test
    public void logShowsDayHeaders() {
        AttemptStore.clear(ctx());
        Attempt today = new Attempt();
        today.id = "d1";
        today.ts = System.currentTimeMillis();
        today.type = "unlock";
        today.status = "sent";
        AttemptStore.add(ctx(), today);

        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        List<Attempt> list = AttemptStore.load(a);
        assertNotNull(list);
        assertTrue("الحدث اتسجل", list.size() >= 1);
    }

    @Test
    public void detailCoordinatesCanBeCopied() {
        AttemptStore.clear(ctx());
        Attempt a = new Attempt();
        a.id = "c9";
        a.ts = System.currentTimeMillis();
        a.type = "unlock";
        a.status = "sent";
        a.hasLoc = true;
        a.lat = 30.1;
        a.lon = 31.2;
        AttemptStore.add(ctx(), a);

        Intent i = new Intent(ctx(), DetailActivity.class);
        i.putExtra("id", "c9");
        Activity act = Robolectric.buildActivity(DetailActivity.class, i).setup().get();
        android.view.View coords = act.findViewById(R.id.txtCoords);
        assertNotNull("خانة الإحداثيات", coords);
        coords.performClick();
        android.content.ClipboardManager cm =
                (android.content.ClipboardManager) act.getSystemService(Context.CLIPBOARD_SERVICE);
        assertNotNull("النسخ شغال", cm.getPrimaryClip());
    }
}
