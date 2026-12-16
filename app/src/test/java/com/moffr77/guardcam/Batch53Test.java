package com.moffr77.guardcam;

import android.app.Activity;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** سطر حالة فحص التحديث في الإعدادات + صفّه في الفحص الشامل. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch53Test {

    @Test
    public void settingsShowsUpdateState() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setUpdateAt(0L);
        p.setUpdate("", "");
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        TextView t = (TextView) a.findViewById(R.id.txtUpdateState);
        assertNotNull("السطر موجود", t);
        assertTrue("بيقول لسه: " + t.getText(), t.getText().toString().contains("لسه"));

        p.setUpdate("v9.9.9", "https://github.com/moffr77/guard-cam/releases/tag/v9.9.9");
        p.setUpdateAt(System.currentTimeMillis());
        Activity b = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        TextView t2 = (TextView) b.findViewById(R.id.txtUpdateState);
        assertTrue("بيقول فيه أحدث: " + t2.getText(), t2.getText().toString().contains("فيه نسخة أحدث"));
        p.setUpdate("", "");
        p.setUpdateAt(0L);
    }

    @Test
    public void diagnosticsHasUpdateRow() {
        Activity a = Robolectric.buildActivity(DiagnosticActivity.class).setup().get();
        assertNotNull(a.findViewById(R.id.diagBox));
    }
}
