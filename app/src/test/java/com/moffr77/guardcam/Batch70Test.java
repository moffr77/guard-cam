package com.moffr77.guardcam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** الدفعة ٧٠: الأعداد المركبة والعدادات كلها بأرقام عربية. */
public class Batch70Test {

    @Test
    public void countsUseArabicDigits() {
        assertEquals("٣ دقايق", Util.span(3, "دقيقة", "دقيقتين", "دقايق", "دقيقة"));
        assertEquals("١١ دقيقة", Util.span(11, "دقيقة", "دقيقتين", "دقايق", "دقيقة"));
        assertEquals("دقيقتين", Util.span(2, "دقيقة", "دقيقتين", "دقايق", "دقيقة"));
        assertEquals("دقيقة", Util.span(1, "دقيقة", "دقيقتين", "دقايق", "دقيقة"));
        assertFalse(Util.pendingTitle(5).matches(".*[0-9].*"));
        assertTrue(Util.pendingTitle(5).contains("٥"));
        assertFalse(Util.duration(180).matches(".*[0-9].*"));
    }
}
