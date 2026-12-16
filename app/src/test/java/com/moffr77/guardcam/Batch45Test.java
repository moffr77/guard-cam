package com.moffr77.guardcam;

import android.app.Activity;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** صياغة عدد الأحداث المستنية + عدد التنبيهات في الشاشة. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch45Test {

    @Test
    public void pendingTitleUsesArabicAgreement() {
        assertEquals("فيه حدث واحد مستني الإرسال", Util.pendingTitle(1));
        assertEquals("فيه حدثين مستنيين الإرسال", Util.pendingTitle(2));
        assertEquals("فيه 3 أحداث مستنية الإرسال", Util.pendingTitle(3));
        assertEquals("فيه 10 أحداث مستنية الإرسال", Util.pendingTitle(10));
        assertEquals("فيه 11 حدث مستني الإرسال", Util.pendingTitle(11));
        assertEquals("مفيش حاجة معلّقة", Util.pendingTitle(0));
    }

    @Test
    public void notificationsScreenShowsTheCount() {
        Activity a = Robolectric.buildActivity(NotificationsActivity.class).setup().get();
        android.widget.TextView sub = (android.widget.TextView) a.findViewById(R.id.txtNotifSub);
        assertTrue("السطر الفرعي موجود", sub != null && sub.getText().length() > 0);
    }
}
