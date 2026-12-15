package com.moffr77.guardcam;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class RotationTest {
    @Test
    public void backCameraPortrait() {
        assertEquals(90, Rotation.degrees(90, 0, false));
        assertEquals(0, Rotation.degrees(90, 90, false));
    }

    @Test
    public void frontCameraPortrait() {
        assertEquals(270, Rotation.degrees(270, 0, true));
        assertEquals(0, Rotation.degrees(270, 90, true));
    }

    @Test
    public void alwaysRightAngle() {
        int[] sensors = { 0, 90, 180, 270 };
        int[] devices = { 0, 90, 180, 270 };
        for (int s : sensors) for (int d : devices) {
            int r = Rotation.degrees(s, d, false);
            assertEquals("مضاعف ٩٠", 0, r % 90);
            assertEquals(true, r >= 0 && r < 360);
            int rf = Rotation.degrees(s, d, true);
            assertEquals(0, rf % 90);
        }
    }

    @Test
    public void smsNumberNormalizing() {
        assertEquals("01012345678", SmsFallback.normalizeNumber("0101 234 5678"));
        assertEquals("+201012345678", SmsFallback.normalizeNumber("+20 101 234 5678"));
        assertEquals("+201012345678", SmsFallback.normalizeNumber("00201012345678"));
        assertEquals("01012345678", SmsFallback.normalizeNumber("٠١٠١٢٣٤٥٦٧٨"));
        assertEquals("", SmsFallback.normalizeNumber("123"));
        assertEquals("", SmsFallback.normalizeNumber(null));
    }
}
