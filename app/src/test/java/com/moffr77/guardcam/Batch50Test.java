package com.moffr77.guardcam;

import android.app.Activity;
import android.view.View;
import android.widget.Button;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** زر الإيقاف/الرجوع + زر فحص التحديث + ملخص الإحصائيات. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch50Test {

    @Test
    public void pauseButtonTurnsIntoResume() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setEnabled(true);
        p.setPauseMinutes(15);
        p.resumeNow();
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Button b = (Button) a.findViewById(R.id.btnPauseQuick);
        assertNotNull(b);
        assertTrue("ظاهر والحماية شغالة", b.getVisibility() == View.VISIBLE);
        assertTrue("بيقول إيقاف مؤقت: " + b.getText(), b.getText().toString().contains("إيقاف مؤقت"));

        p.pauseFor(15);
        Activity c = Robolectric.buildActivity(MainActivity.class).setup().get();
        Button b2 = (Button) c.findViewById(R.id.btnPauseQuick);
        assertTrue("بقى رجوع فورًا: " + b2.getText(), b2.getText().toString().contains("رجوع فورًا"));
        p.resumeNow();
        p.setEnabled(false);
        p.setPauseMinutes(60);
    }

    @Test
    public void settingsHasUpdateCheckButton() {
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        assertNotNull(a.findViewById(R.id.btnCheckUpdate));
    }

    @Test
    public void summaryMentionsToday() {
        Attempt a = new Attempt();
        a.id = "s1";
        a.ts = System.currentTimeMillis();
        a.status = "sent";
        java.util.List<Attempt> list = new java.util.ArrayList<Attempt>();
        list.add(a);
        Stats s = Stats.of(list, System.currentTimeMillis());
        String txt = StatsActivity.summary(s);
        assertTrue("فيه النهاردة: " + txt, txt.contains("النهاردة: ١"));
        assertFalse("مفيش أرقام إنجليزية في الملخص: " + txt, txt.matches(".*[0-9].*"));
        assertFalse(txt.contains("null"));
    }
}
