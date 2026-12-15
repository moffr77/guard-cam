package com.moffr77.guardcam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class RemoteSmsTest {
    private static final String SAFE = "+201012345678";
    private static final String FROM = "+201012345678";

    @Test
    public void locateCommand() {
        assertEquals(RemoteSms.LOCATE, RemoteSms.parse("كاشف موقع", SAFE, FROM));
        assertEquals(RemoteSms.LOCATE, RemoteSms.parse("كاشف فين", SAFE, FROM));
        assertEquals(RemoteSms.LOCATE, RemoteSms.parse("GC locate", SAFE, FROM));
    }

    @Test
    public void photoAndAudio() {
        assertEquals(RemoteSms.PHOTO, RemoteSms.parse("كاشف صورة", SAFE, FROM));
        assertEquals(RemoteSms.AUDIO, RemoteSms.parse("كاشف صوت", SAFE, FROM));
    }

    @Test
    public void ignoresStrangers() {
        assertNull(RemoteSms.parse("كاشف موقع", SAFE, "+201099999999"));
        assertNull(RemoteSms.parse("كاشف موقع", "", FROM));
    }

    @Test
    public void needsTheKeyword() {
        assertNull(RemoteSms.parse("موقع", SAFE, FROM));
        assertNull(RemoteSms.parse("hello there", SAFE, FROM));
        assertNull(RemoteSms.parse(null, SAFE, FROM));
    }

    @Test
    public void numberFormatsMatch() {
        assertTrue(RemoteSms.sameNumber("01012345678", "+20 101 234 5678"));
        assertTrue(RemoteSms.sameNumber("+201012345678", "1012345678"));
        assertTrue(RemoteSms.sameNumber("٠١٠١٢٣٤٥٦٧٨", "+201012345678"));
        assertTrue(!RemoteSms.sameNumber("01012345678", "01099999999"));
        assertTrue(!RemoteSms.sameNumber("", "01012345678"));
    }

    @Test
    public void arabicVariants() {
        assertEquals(RemoteSms.LOCATE, RemoteSms.parse("كاشف مَكَان", SAFE, FROM));
        assertEquals(RemoteSms.PHOTO, RemoteSms.parse("كاشف صُورَه", SAFE, FROM));
    }
}
