package com.moffr77.guardcam;

import android.app.Activity;
import android.view.View;
import android.widget.FrameLayout;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.lang.reflect.Field;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

/** زر «ملء الشاشة»: يخفي الأشرطة ويوسّع الفيديو، وبعد الرجوع بيرجع لنفس المشغّل. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class FullscreenTest {

    @Test
    public void fullscreenTogglesBarsAndKeepsSamePlayer() throws Exception {
        Activity a = Robolectric.buildActivity(HowToActivity.class).setup().get();
        View top = a.findViewById(R.id.howtoTop);
        View bottom = a.findViewById(R.id.howtoBottom);
        View btn = a.findViewById(R.id.btnHowToFull);
        View host = a.findViewById(R.id.videoHost);
        assertNotNull("شريط فوق", top);
        assertNotNull("شريط تحت", bottom);
        assertNotNull("زر ملء الشاشة", btn);
        assertNotNull("مكان الفيديو", host);

        Field pf = HowToActivity.class.getDeclaredField("player");
        pf.setAccessible(true);
        Object playerBefore = pf.get(a);

        assertEquals(View.VISIBLE, top.getVisibility());
        assertEquals(View.VISIBLE, bottom.getVisibility());

        btn.performClick();
        assertEquals("الأشرطة تختفي في ملء الشاشة", View.GONE, top.getVisibility());
        assertEquals(View.GONE, bottom.getVisibility());
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) host.getLayoutParams();
        assertEquals("الفيديو ياخد الشاشة كلها", FrameLayout.LayoutParams.MATCH_PARENT, lp.height);
        if (playerBefore != null) {
            assertEquals("نفس المشغّل شغال", playerBefore, pf.get(a));
        }

        btn.performClick();
        assertEquals("الأشرطة ترجع", View.VISIBLE, top.getVisibility());
        assertEquals(View.VISIBLE, bottom.getVisibility());
        if (playerBefore != null) {
            assertEquals("نفس المشغّل بعد الرجوع", playerBefore, pf.get(a));
        }
    }
}
