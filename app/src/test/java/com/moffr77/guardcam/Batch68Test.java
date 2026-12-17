package com.moffr77.guardcam;

import static org.junit.Assert.assertTrue;

import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;

/** الدفعة ٦٨: معاينة شكل الإيميل من شاشة الفحص — وزرارها شغال فعلًا. */
@RunWith(RobolectricTestRunner.class)
public class Batch68Test {

    private Button findButton(View v, String label) {
        if (v instanceof Button && label.contentEquals(((Button) v).getText())) return (Button) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                Button b = findButton(g.getChildAt(i), label);
                if (b != null) return b;
            }
        }
        return null;
    }

    @Test
    public void previewButtonExistsAndOpensBrowser() {
        DiagnosticActivity act = Robolectric.buildActivity(DiagnosticActivity.class).setup().get();
        Button b = findButton(act.getWindow().getDecorView(), "اعرض المعاينة");
        assertTrue("زرار المعاينة لازم يكون موجود", b != null);
        assertTrue("لازم يكون له مفعول", b.hasOnClickListeners());
        b.performClick();
        Intent next = org.robolectric.Shadows.shadowOf(act).getNextStartedActivity();
        assertTrue("لازم يفتح المتصفح على صفحة المعاينة",
                next != null && String.valueOf(next.getData()).endsWith("/preview"));
    }
}
