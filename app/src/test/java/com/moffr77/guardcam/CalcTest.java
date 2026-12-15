package com.moffr77.guardcam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CalcTest {
    @Test
    public void secretCode() {
        assertTrue(Calc.isSecret("1234"));
        assertTrue(Calc.isSecret(" 1234 "));
        assertFalse(Calc.isSecret("12345"));
        assertFalse(Calc.isSecret(""));
        assertFalse(Calc.isSecret(null));
    }

    @Test
    public void arithmetic() {
        assertEquals("8", Calc.eval("5+3"));
        assertEquals("2", Calc.eval("5-3"));
        assertEquals("15", Calc.eval("5×3"));
        assertEquals("2", Calc.eval("6÷3"));
        assertEquals("2.5", Calc.eval("5÷2"));
        assertEquals("1.5", Calc.eval("0.5+1"));
    }

    @Test
    public void handlesBadInput() {
        assertEquals("خطأ", Calc.eval("5÷0"));
        assertNull(Calc.eval(""));
        assertNull(Calc.eval("5+"));
        assertNull(Calc.eval("abc"));
        assertEquals("7", Calc.eval("7"));
    }
}
