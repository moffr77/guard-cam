package com.moffr77.guardcam;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** نص شاشة التنبيهات وهي فاضية. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch31Test {

    @Test
    public void emptyLineMentionsLastSuccessfulSend() {
        String withSend = NotificationsActivity.emptyLine(System.currentTimeMillis() - 3600000L);
        assertTrue("بيقول آخر إرسال", withSend.contains("آخر إرسال ناجح"));
        assertTrue("بالعربي", withSend.contains("ساعة"));

        String fresh = NotificationsActivity.emptyLine(0L);
        assertFalse("مفيش إرسال — مفيش ذكر لوقت", fresh.contains("قبل"));
        assertTrue("بيشرح إن التنبيهات هتظهر هنا", fresh.contains("هيظهر هنا"));
    }
}
