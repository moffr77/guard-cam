package com.moffr77.guardcam;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlertDialog;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** تأكيد قبل إيقاف الحماية + آخر نشاط في «حول التطبيق». */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch24Test {

    private Context ctx() {
        return RuntimeEnvironment.getApplication();
    }

    @Test
    public void stoppingProtectionAsksFirst() {
        Prefs p = new Prefs(ctx());
        p.setEmail("tester@example.com");
        p.setPassRaw("salt:hash");
        p.setConsent(true);
        p.setEnabled(true);

        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.findViewById(R.id.btnToggle).performClick();

        AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
        assertNotNull("ديالوج تأكيد", d);
        assertTrue("بيشرح النتيجة", String.valueOf(org.robolectric.Shadows.shadowOf(d).getMessage()).contains("مش هيحصل أي تصوير"));
        assertTrue("الحماية لسه شغالة قبل التأكيد", new Prefs(a).enabled());

        d.getButton(AlertDialog.BUTTON_NEGATIVE).performClick();
        assertTrue("الرجوع مبيوقفش الحماية", new Prefs(a).enabled());

        p.setEnabled(false);
    }

    @Test
    public void aboutShowsLastProtectionActivity() {
        Activity a = Robolectric.buildActivity(AboutActivity.class).setup().get();
        String txt = ((android.widget.TextView) a.findViewById(R.id.txtAboutStorage)).getText().toString();
        assertTrue("فيها سطر آخر نشاط", txt.contains("آخر نشاط للحماية"));
    }
}
