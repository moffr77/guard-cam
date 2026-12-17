package com.moffr77.guardcam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

/** الدفعة ٧١: لوحة تحكم فيها المحاولات والصور والفيديوهات ومستوى الأمان. */
@RunWith(RobolectricTestRunner.class)
public class Batch71Test {

    private void seed(String id, boolean photo, boolean video) {
        Attempt a = new Attempt();
        a.id = id;
        a.ts = System.currentTimeMillis();
        a.type = "unlock";
        a.status = "sent";
        if (photo) a.photoPath = "/tmp/x-" + id + ".jpg";
        if (video) a.videoPath = "/tmp/x-" + id + ".mp4";
        AttemptStore.add(RuntimeEnvironment.getApplication(), a);
    }

    @Test
    public void dashboardCountsAreArabicAndCorrect() {
        AttemptStore.clear(RuntimeEnvironment.getApplication());
        seed("d1", true, true);
        seed("d2", true, false);
        seed("d3", false, false);

        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setEnabled(true);
        MainActivity act = Robolectric.buildActivity(MainActivity.class).setup().get();

        assertEquals("٣", String.valueOf(((TextView) act.findViewById(R.id.txtDashAttempts)).getText()));
        assertEquals("٢", String.valueOf(((TextView) act.findViewById(R.id.txtDashPhotos)).getText()));
        assertEquals("١", String.valueOf(((TextView) act.findViewById(R.id.txtDashVideos)).getText()));
        String level = String.valueOf(((TextView) act.findViewById(R.id.txtDashLevel)).getText());
        System.out.println("DASH-DUMP attempts=" + ((TextView) act.findViewById(R.id.txtDashAttempts)).getText()
                + " | photos=" + ((TextView) act.findViewById(R.id.txtDashPhotos)).getText()
                + " | videos=" + ((TextView) act.findViewById(R.id.txtDashVideos)).getText()
                + " | level=" + level);
        assertTrue("مستوى الأمان لازم يبان: " + level, level.length() > 0);
        assertFalse("مفيش أرقام إنجليزية: " + level, level.matches(".*[0-9].*"));
        AttemptStore.clear(RuntimeEnvironment.getApplication());
        p.setEnabled(false);
    }

    @Test
    public void toggleIsCustomAndDrawsItsOwnTrack() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setEnabled(true);
        MainActivity act = Robolectric.buildActivity(MainActivity.class).setup().get();
        Toggle t = (Toggle) act.findViewById(
                act.getResources().getIdentifier("featSwitch", "id", act.getPackageName()));
        assertTrue("المفتاح لازم يكون موجود", t != null);
        assertEquals("مسار ٥٢dp", (int) (52 * act.getResources().getDisplayMetrics().density), t.getLayoutParams().width);
        assertEquals("ارتفاع ٣٢dp", (int) (32 * act.getResources().getDisplayMetrics().density), t.getLayoutParams().height);
        assertTrue("بيتداس عليه", t.hasOnClickListeners());
        boolean before = t.isChecked();
        t.performClick();
        assertTrue("الضغط بيغيّر الحالة", t.isChecked() != before);
        t.setChecked(before);
        p.setEnabled(false);
    }

    @Test
    public void securityLevelSaysStoppedWhenProtectionIsOff() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setEnabled(false);
        MainActivity act = Robolectric.buildActivity(MainActivity.class).setup().get();
        assertEquals("متوقف", act.securityLevel());
    }
}
