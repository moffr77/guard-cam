package com.moffr77.guardcam;

import android.app.Activity;
import android.view.View;
import android.widget.Button;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import static org.junit.Assert.*;

/** مشاركة الموقع مع شخص موثوق. */
@RunWith(RobolectricTestRunner.class)
public class Batch80Test {

    private Attempt withLoc() {
        Attempt a = new Attempt();
        a.id = "share-1";
        a.ts = 1765940400000L;
        a.type = "unlock";
        a.status = "sent";
        a.hasLoc = true;
        a.lat = 31.16772;
        a.lon = 32.01070;
        a.address = "المعادي، القاهرة";
        return a;
    }

    @Test
    public void shareTextHasPlaceTimeAndLink() {
        String txt = ShareText.location(withLoc());
        assertTrue("المكان: " + txt, txt.contains("المعادي، القاهرة"));
        assertTrue("اللينك: " + txt, txt.contains("https://maps.google.com/?q=31.16772,32.01070"));
        assertTrue("نوع الحدث: " + txt, txt.contains("محاولة فتح"));
        assertTrue("فيه وقت: " + txt, txt.contains("الوقت: ١٧/١٢/"));
        // اللينك فيه إحداثيات لاتينية بطبيعته — بنستثني سطر اللينك
        StringBuilder visible = new StringBuilder();
        for (String line : txt.split("\n")) if (!line.contains("https://")) visible.append(line).append("\n");
        assertFalse("مفيش أرقام لاتينية في النص الظاهر", visible.toString().matches("(?s).*[0-9].*"));
        assertTrue("توقيع التطبيق", txt.contains("كاشف اللصوص"));
    }

    @Test
    public void noAddressStillGivesALink() {
        Attempt a = withLoc();
        a.address = "";
        String txt = ShareText.location(a);
        assertFalse(txt.contains("المكان:"));
        assertTrue(txt.contains("maps.google.com"));
    }

    @Test
    public void detailScreenShowsShareOnlyWhenThereIsALocation() {
        Attempt a = withLoc();
        AttemptStore.clear(RuntimeEnvironment.getApplication());
        AttemptStore.add(RuntimeEnvironment.getApplication(), a);
        android.content.Intent i = new android.content.Intent(RuntimeEnvironment.getApplication(), DetailActivity.class);
        i.putExtra("id", "share-1");
        Activity act = Robolectric.buildActivity(DetailActivity.class, i).setup().get();
        Button share = (Button) act.findViewById(R.id.btnShareLoc);
        assertNotNull(share);
        assertEquals("ظاهر لما فيه موقع", View.VISIBLE, share.getVisibility());
        assertTrue("وليه وظيفة", share.hasOnClickListeners());

        Attempt noLoc = withLoc();
        noLoc.id = "share-2";
        noLoc.hasLoc = false;
        AttemptStore.add(RuntimeEnvironment.getApplication(), noLoc);
        android.content.Intent i2 = new android.content.Intent(RuntimeEnvironment.getApplication(), DetailActivity.class);
        i2.putExtra("id", "share-2");
        Activity act2 = Robolectric.buildActivity(DetailActivity.class, i2).setup().get();
        Button share2 = (Button) act2.findViewById(R.id.btnShareLoc);
        assertEquals("مخفي لما مفيش موقع", View.GONE, share2.getVisibility());
        AttemptStore.clear(RuntimeEnvironment.getApplication());
    }
}
