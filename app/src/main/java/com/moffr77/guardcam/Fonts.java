package com.moffr77.guardcam;

import android.content.Context;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

/**
 * خط التطبيق: Tajawal مضمّرن جوه الـAPK نفسه، فمش معتمد على خط الجهاز.
 * بنطبّقه على كل نص في الشاشة (بما فيها النصوص اللي بتتعمل بالكود).
 */
public final class Fonts {

    private static Typeface REG;
    private static Typeface BOLD;

    private Fonts() { }

    public static Typeface regular(Context c) {
        if (REG == null) REG = load(c, "fonts/tajawal_regular.ttf");
        return REG;
    }

    public static Typeface bold(Context c) {
        if (BOLD == null) BOLD = load(c, "fonts/tajawal_bold.ttf");
        return BOLD;
    }

    private static Typeface load(Context c, String path) {
        try {
            return Typeface.createFromAsset(c.getAssets(), path);
        } catch (Throwable t) {
            return Typeface.DEFAULT;
        }
    }

    /** بيمشي على الشجرة كلها ويطبّق الخط مرة واحدة على كل نص. */
    public static void apply(View root) {
        if (root == null) return;
        try {
            if (root instanceof TextView) {
                style((TextView) root);
                return;
            }
            if (root instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) root;
                for (int i = 0; i < g.getChildCount(); i++) apply(g.getChildAt(i));
            }
        } catch (Throwable t) { }
    }

    private static void style(TextView t) {
        try {
            if (t.getTag(R.id.font_applied) != null) return;
            Context c = t.getContext();
            Typeface cur = t.getTypeface();
            boolean isBold = (cur != null && cur.isBold())
                    || t.getPaint().isFakeBoldText()
                    || (t.getPaint().getTypeface() != null && t.getPaint().getTypeface().isBold());
            Typeface want = isBold ? bold(c) : regular(c);
            t.setTypeface(want);
            t.setTag(R.id.font_applied, Boolean.TRUE);
        } catch (Throwable t2) { }
    }
}
