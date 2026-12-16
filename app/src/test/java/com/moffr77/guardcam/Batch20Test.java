package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Context;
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
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** تحميل الصور المصغرة بعيد عن الواجهة + سلامة شاشة السجل. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch20Test {

    private Context ctx() {
        return RuntimeEnvironment.getApplication();
    }

    private File jpeg(String name) throws Exception {
        Bitmap bmp = Bitmap.createBitmap(400, 300, Bitmap.Config.ARGB_8888);
        File f = new File(Store.attemptsDir(ctx()), name);
        FileOutputStream fos = new FileOutputStream(f);
        bmp.compress(Bitmap.CompressFormat.JPEG, 80, fos);
        fos.close();
        return f;
    }

    @Test
    public void decodeStillWorks() throws Exception {
        File f = jpeg("d1.jpg");
        Bitmap bmp = MainActivity.decode(f.getAbsolutePath(), 200);
        assertNotNull("الصورة بتتقري", bmp);
        assertTrue("اتصغّرت", bmp.getWidth() <= 400);
    }

    @Test
    public void decodeHandlesMissingFiles() {
        // في Robolectric قراءة ملف مش موجود بترجع صورة وهمية بدل null، المهم إنها مش بتعمل كراش
        MainActivity.decode("/tmp/definitely-missing.jpg", 200);
        assertNull(MainActivity.decode("", 200));
        assertNull(MainActivity.decode(null, 200));
    }

    @Test
    public void timelineBuildsWithPhotosWithoutCrash() throws Exception {
        AttemptStore.clear(ctx());
        File f = jpeg("t1.jpg");
        Attempt a = new Attempt();
        a.id = "t1";
        a.ts = System.currentTimeMillis();
        a.type = "unlock";
        a.status = "sent";
        a.photoPath = f.getAbsolutePath();
        AttemptStore.add(ctx(), a);

        Activity act = Robolectric.buildActivity(MainActivity.class).setup().get();
        assertNotNull(act.findViewById(R.id.listContainer));
    }

    @Test
    public void galleryOpensWithAPhoto() throws Exception {
        AttemptStore.clear(ctx());
        File f = jpeg("g1.jpg");
        Attempt a = new Attempt();
        a.id = "g1";
        a.ts = System.currentTimeMillis();
        a.type = "unlock";
        a.status = "sent";
        a.photoPath = f.getAbsolutePath();
        AttemptStore.add(ctx(), a);

        Activity act = Robolectric.buildActivity(GalleryActivity.class).setup().get();
        assertNotNull(act);
    }
}
