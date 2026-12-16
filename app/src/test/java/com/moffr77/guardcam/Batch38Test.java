package com.moffr77.guardcam;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** صياغة عربية صحيحة للمدد: دقيقة / دقيقتين / ٥ دقايق / ١١ دقيقة. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch38Test {

    @Test
    public void spanFollowsArabicPluralRules() {
        assertEquals("دقيقة", Util.span(1, "دقيقة", "دقيقتين", "دقايق", "دقيقة"));
        assertEquals("دقيقتين", Util.span(2, "دقيقة", "دقيقتين", "دقايق", "دقيقة"));
        assertEquals("3 دقايق", Util.span(3, "دقيقة", "دقيقتين", "دقايق", "دقيقة"));
        assertEquals("10 دقايق", Util.span(10, "دقيقة", "دقيقتين", "دقايق", "دقيقة"));
        assertEquals("11 دقيقة", Util.span(11, "دقيقة", "دقيقتين", "دقايق", "دقيقة"));
        assertEquals("45 دقيقة", Util.span(45, "دقيقة", "دقيقتين", "دقايق", "دقيقة"));
    }

    @Test
    public void durationReadsNaturally() {
        assertEquals("أقل من دقيقة", Util.duration(0));
        assertEquals("دقيقة", Util.duration(1));
        assertEquals("دقيقتين", Util.duration(2));
        assertEquals("5 دقايق", Util.duration(5));
        assertEquals("ساعة", Util.duration(60));
        assertEquals("ساعتين", Util.duration(120));
        assertEquals("3 ساعات", Util.duration(180));
        assertEquals("يومين", Util.duration(60 * 24 * 2));
    }

    @Test
    public void agoUsesTheSameWords() {
        assertEquals("دلوقتي", Util.ago(System.currentTimeMillis()));
        assertTrue(Util.ago(System.currentTimeMillis() - 120000L).equals("قبل دقيقتين"));
        assertTrue(Util.ago(System.currentTimeMillis() - 5 * 60000L).equals("قبل 5 دقايق"));
        assertTrue(Util.ago(System.currentTimeMillis() - 3 * 3600000L).equals("قبل 3 ساعات"));
        assertTrue(Util.ago(System.currentTimeMillis() - 2 * 86400000L).equals("قبل يومين"));
    }
}
