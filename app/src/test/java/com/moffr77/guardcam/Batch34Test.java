package com.moffr77.guardcam;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** سطر المساحة الفاضية والتحذير. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch34Test {

    private static final long GB = 1024L * 1024L * 1024L;
    private static final long MB = 1024L * 1024L;

    @Test
    public void spaceLineShowsGigabytes() {
        String s = Util.spaceLine(3 * GB);
        assertTrue("بيقول المساحة: " + s, s.contains("3.0"));
        assertTrue(s.contains("جيجا"));
        assertFalse("مساحة كويسة — مفيش تحذير", s.contains("قربت تخلص"));
    }

    @Test
    public void spaceLineWarnsWhenLow() {
        String s = Util.spaceLine(200 * MB);
        assertTrue("فيه تحذير: " + s, s.contains("قربت تخلص"));
    }

    @Test
    public void spaceLineEmptyWhenUnknown() {
        assertEquals("", Util.spaceLine(0L));
        assertEquals("", Util.spaceLine(-5L));
    }
}
