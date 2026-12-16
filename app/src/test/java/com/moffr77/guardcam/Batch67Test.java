package com.moffr77.guardcam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Intent;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.shadows.ShadowToast;

/** الدفعة ٦٧: حدث متمسح مبيعملش شاشة فاضية ولا شاشة بتقفل من غير تفسير. */
@RunWith(RobolectricTestRunner.class)
public class Batch67Test {

    @Test
    public void missingEventShowsClearMessageInsteadOfEmptyScreen() {
        AttemptStore.clear(RuntimeEnvironment.getApplication());
        Intent i = new Intent(RuntimeEnvironment.getApplication(), CaptureResultActivity.class);
        i.putExtra("id", "مش-موجود");
        CaptureResultActivity act = Robolectric.buildActivity(CaptureResultActivity.class, i).setup().get();
        TextView state = (TextView) act.findViewById(R.id.txtCaptureState);
        assertNotNull(state);
        assertTrue("لازم رسالة واضحة: " + state.getText(),
                String.valueOf(state.getText()).contains("مش موجود"));
        Button open = (Button) act.findViewById(R.id.btnCaptureOpen);
        assertEquals("زرار التفاصيل لازم يختفي", View.GONE, open.getVisibility());
        Button ok = (Button) act.findViewById(R.id.btnCaptureOk);
        assertEquals("زرار الإغلاق يفضل ظاهر", View.VISIBLE, ok.getVisibility());
        assertTrue("زرار الإغلاق لازم يشتغل", ok.hasOnClickListeners());
    }

    @Test
    public void missingEventOnDetailExplainsWhyItClosed() {
        AttemptStore.clear(RuntimeEnvironment.getApplication());
        Intent i = new Intent(RuntimeEnvironment.getApplication(), DetailActivity.class);
        i.putExtra("id", "مش-موجود");
        Robolectric.buildActivity(DetailActivity.class, i).setup();
        String toast = ShadowToast.getTextOfLatestToast();
        assertNotNull("لازم توضيح للمستخدم", toast);
        assertTrue("التوضيح بالعربي: " + toast, toast.contains("مش موجود"));
    }
}
