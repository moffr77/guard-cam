package com.moffr77.guardcam;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** «فيه نسخة أحدث»: المقارنة واللينك الآمن. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch41Test {

    @Test
    public void newerTagsAreDetected() {
        assertTrue(UpdateCheck.isNewer("v2.9.47", "2.9.46"));
        assertTrue(UpdateCheck.isNewer("v3.0.0", "2.9.99"));
        assertTrue(UpdateCheck.isNewer("v2.10.0", "2.9.46"));
        assertFalse(UpdateCheck.isNewer("v2.9.46", "2.9.46"));
        assertFalse(UpdateCheck.isNewer("v2.9.45", "2.9.46"));
    }

    @Test
    public void brokenTagsAreIgnored() {
        assertFalse(UpdateCheck.isNewer("", "2.9.46"));
        assertFalse(UpdateCheck.isNewer("abc", "2.9.46"));
        assertFalse(UpdateCheck.isNewer("v2.9.47", "مش رقم"));
        assertNull(UpdateCheck.parse("v"));
    }

    @Test
    public void onlyOurRepoLinksAreAllowed() {
        assertEquals("https://github.com/moffr77/guard-cam/releases/tag/v2.9.47",
                UpdateCheck.safeUrl("https://github.com/moffr77/guard-cam/releases/tag/v2.9.47"));
        assertNull(UpdateCheck.safeUrl("https://example.com/evil.apk"));
        assertNull(UpdateCheck.safeUrl("javascript:alert(1)"));
        assertNull(UpdateCheck.safeUrl(null));
    }
}
