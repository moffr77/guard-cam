package com.moffr77.guardcam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Intent;
import android.widget.Button;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import java.io.File;
import java.io.FileOutputStream;

/** الدفعة ٧٣: تشغيل الأدلة جوه التطبيق (فيديو/صوت) — مفيش مشغّل خارجي. */
@RunWith(RobolectricTestRunner.class)
public class Batch73Test {

    private String temp(String name) throws Exception {
        File f = new File(RuntimeEnvironment.getApplication().getCacheDir(), name);
        FileOutputStream o = new FileOutputStream(f);
        o.write(new byte[] { 0, 0, 0, 1 });
        o.close();
        return f.getAbsolutePath();
    }

    @Test
    public void playerOpensInsideTheAppWithControls() throws Exception {
        String path = temp("clip.mp4");
        Intent i = new Intent(RuntimeEnvironment.getApplication(), PlayerActivity.class);
        i.putExtra("path", path);
        i.putExtra("kind", "video");
        i.putExtra("ts", System.currentTimeMillis());
        PlayerActivity act = Robolectric.buildActivity(PlayerActivity.class, i).setup().get();

        assertNotNull("مشغّل الفيديو موجود", act.findViewById(R.id.videoPlayer));
        Button play = (Button) act.findViewById(R.id.btnPlayerPlay);
        Button close = (Button) act.findViewById(R.id.btnPlayerClose);
        assertNotNull(play);
        assertNotNull(close);
        assertTrue("زرار التشغيل شغال", play.hasOnClickListeners());
        assertTrue("زرار الإغلاق شغال", close.hasOnClickListeners());
        assertEquals("عنوان الفيديو", "فيديو المحاولة", String.valueOf(((TextView) act.findViewById(R.id.txtPlayerTitle)).getText()));
        close.performClick();
        assertTrue("الإغلاق بينهي الشاشة", act.isFinishing());
    }

    @Test
    public void missingFileSaysSoAndDisablesPlay() throws Exception {
        Intent i = new Intent(RuntimeEnvironment.getApplication(), PlayerActivity.class);
        i.putExtra("path", "/tmp/does-not-exist-12345.mp4");
        i.putExtra("kind", "audio");
        PlayerActivity act = Robolectric.buildActivity(PlayerActivity.class, i).setup().get();
        android.view.View empty = act.findViewById(R.id.playerEmpty);
        assertEquals("رسالة الملف المفقود ظاهرة في نص المساحة", android.view.View.VISIBLE, empty.getVisibility());
        Button play = (Button) act.findViewById(R.id.btnPlayerPlay);
        assertFalse("زرار التشغيل متعطّل", play.isEnabled());
        assertTrue("زرار التشغيل مش ذهبي", play.getAlpha() < 0.6f);
        assertFalse("مش بيقبل ضغط", play.isClickable());
    }
}
