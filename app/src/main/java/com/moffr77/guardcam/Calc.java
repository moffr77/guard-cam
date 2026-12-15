package com.moffr77.guardcam;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * آلة الحاسبة اللي بتخفي التطبيق: حساب عادي، ولما الناتج يبقى 1234
 * (يعني المستخدم كتب 1234 ثم =) بتفتح التطبيق الحقيقي.
 */
public final class Calc {
    private Calc() { }

    public static final String SECRET = "1234";

    /** هل الرقم المكتوب هو الكود السري؟ */
    public static boolean isSecret(String display) {
        if (display == null) return false;
        return SECRET.equals(display.trim());
    }

    /** حساب تعبير بسيط: رقم عملية رقم. بيرجّع null لو التعبير مش مفهوم. */
    public static String eval(String expr) {
        if (expr == null) return null;
        String s = expr.replace("×", "*").replace("÷", "/").replace(" ", "");
        if (s.length() == 0) return null;
        int op = -1;
        char which = 0;
        for (int i = 1; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '+' || c == '-' || c == '*' || c == '/') { op = i; which = c; break; }
        }
        if (op < 0) {
            try { new BigDecimal(s); return trim(s); } catch (Throwable t) { return null; }
        }
        try {
            BigDecimal a = new BigDecimal(s.substring(0, op));
            BigDecimal b = new BigDecimal(s.substring(op + 1));
            BigDecimal r;
            switch (which) {
                case '+': r = a.add(b); break;
                case '-': r = a.subtract(b); break;
                case '*': r = a.multiply(b); break;
                case '/':
                    if (b.signum() == 0) return "خطأ";
                    r = a.divide(b, 6, RoundingMode.HALF_UP);
                    break;
                default: return null;
            }
            return trim(r.toPlainString());
        } catch (Throwable t) {
            return null;
        }
    }

    private static String trim(String v) {
        if (v == null) return null;
        String s = v;
        if (s.indexOf('.') >= 0) {
            while (s.endsWith("0")) s = s.substring(0, s.length() - 1);
            if (s.endsWith(".")) s = s.substring(0, s.length() - 1);
        }
        if (s.equals("-0")) s = "0";
        return s;
    }
}
