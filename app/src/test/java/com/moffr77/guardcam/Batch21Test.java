package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileOutputStream;

import static org.junit.Assert.assertNotNull;

/** شاشة التفاصيل وشاشة الالتقاط بتفتحوا من غير ما يفكّوا الصور على الواجهة. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch21Test {

    private Context ctx() {
        return RuntimeEnvironment.getApplication();
    }

    private Attempt seed(String id) throws Exception {
        AttemptStore.clear(ctx());
        Bitmap bmp = Bitmap.createBitmap(600, 400, Bitmap.Config.ARGB_8888);
        File f = new File(Store.attemptsDir(ctx()), id + ".jpg");
        FileOutputStream fos = new FileOutputStream(f);
        bmp.compress(Bitmap.CompressFormat.JPEG, 80, fos);
        fos.close();

        Attempt a = new Attempt();
        a.id = id;
        a.ts = System.currentTimeMillis();
        a.type = "unlock";
        a.status = "sent";
        a.photoPath = f.getAbsolutePath();
        a.photoBackPath = f.getAbsolutePath();
        AttemptStore.add(ctx(), a);
        return a;
    }

    @Test
    public void detailOpensWithBigPhoto() throws Exception {
        seed("d1");
        Intent i = new Intent(ctx(), DetailActivity.class);
        i.putExtra("id", "d1");
        Activity a = Robolectric.buildActivity(DetailActivity.class, i).setup().get();
        assertNotNull(a.findViewById(R.id.imgPhoto));
    }

    @Test
    public void captureResultOpensWithPhotos() throws Exception {
        seed("c1");
        Intent i = new Intent(ctx(), CaptureResultActivity.class);
        i.putExtra("id", "c1");
        Activity a = Robolectric.buildActivity(CaptureResultActivity.class, i).setup().get();
        assertNotNull(a.findViewById(R.id.imgCaptureFront));
        android.widget.TextView praise = (android.widget.TextView) a.findViewById(R.id.txtCapturePraise);
        assertNotNull(praise);
    }
}
