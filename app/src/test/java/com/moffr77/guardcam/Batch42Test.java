package com.moffr77.guardcam;

import android.content.Context;
import android.content.Intent;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** مدة الإيقاف المؤقت اللي يختارها المستخدم. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch42Test {

    private Context ctx() { return RuntimeEnvironment.getApplication(); }

    @Test
    public void pauseDurationIsStoredAndClamped() {
        Prefs p = new Prefs(ctx());
        p.setPauseMinutes(15);
        assertEquals(15, new Prefs(ctx()).pauseMinutes());
        p.setPauseMinutes(240);
        assertEquals(240, new Prefs(ctx()).pauseMinutes());
        p.setPauseMinutes(0);
        assertEquals("أقل من 5 دقايق مرفوض", 5, new Prefs(ctx()).pauseMinutes());
        p.setPauseMinutes(9999);
        assertEquals("أقصى 8 ساعات", 480, new Prefs(ctx()).pauseMinutes());
        p.setPauseMinutes(60);
    }

    @Test
    public void receiverPausesForTheChosenDuration() {
        Prefs p = new Prefs(ctx());
        p.resumeNow();
        p.setPauseMinutes(15);
        new PauseReceiver().onReceive(ctx(), new Intent(PauseReceiver.ACTION_PAUSE));
        int left = new Prefs(ctx()).pauseMinutesLeft();
        assertTrue("اتوقف 15 دقيقة تقريبًا: " + left, left >= 14 && left <= 15);
        new PauseReceiver().onReceive(ctx(), new Intent(PauseReceiver.ACTION_RESUME));
        assertEquals("الرجوع الفوري بيصفّر الإيقاف", 0, new Prefs(ctx()).pauseMinutesLeft());
        p.setPauseMinutes(60);
    }
}
