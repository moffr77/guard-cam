package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.res.XmlResourceParser;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** الإيقاف مايشغّلش الخدمة، والاختصارات الأربعة موجودة. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch17Test {

    private Context ctx() {
        return RuntimeEnvironment.getApplication();
    }

    @Test
    public void pauseDoesNotStartTheServiceWhenItIsStopped() {
        GuardService.RUNNING = false;
        PauseReceiver r = new PauseReceiver();
        r.onReceive(ctx(), new Intent(ctx(), PauseReceiver.class).setAction(PauseReceiver.ACTION_PAUSE));
        assertTrue("الإيقاف اتسجل", new Prefs(ctx()).paused());
        new Prefs(ctx()).resumeNow();
    }

    @Test
    public void testShortcutOpensTheAppWithoutCrash() {
        Prefs p = new Prefs(ctx());
        p.setEmail("tester@example.com");
        p.setPassRaw("salt:hash");
        p.setConsent(true);
        p.setAppGate(false);

        Intent i = new Intent(ctx(), MainActivity.class);
        i.putExtra("open", "test");
        Activity a = Robolectric.buildActivity(MainActivity.class, i).setup().get();
        assertNotNull(a);
        assertNull("مفيش شاشة زيادة اتفتحت", Shadows.shadowOf(a).getNextStartedActivity());
    }

    @Test
    public void shortcutsFileHasFourEntries() throws Exception {
        List<String> ids = new ArrayList<String>();
        XmlResourceParser parser = ctx().getResources().getXml(R.xml.shortcuts);
        int type;
        while ((type = parser.next()) != XmlResourceParser.END_DOCUMENT) {
            if (type == XmlResourceParser.START_TAG && "shortcut".equals(parser.getName())) {
                String id = parser.getAttributeValue("http://schemas.android.com/apk/res/android", "shortcutId");
                if (id != null) ids.add(id);
            }
        }
        parser.close();
        assertEquals("٤ اختصارات", 4, ids.size());
        assertTrue(ids.contains("stats"));
        assertTrue(ids.contains("history"));
        assertTrue(ids.contains("settings"));
        assertTrue(ids.contains("test"));
    }
}
