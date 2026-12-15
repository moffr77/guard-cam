package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

import static org.junit.Assert.assertTrue;

/** بيرسم الشاشات من الـview hierarchy الحقيقي ويحفظها PNG. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w360dp-h2600dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ScreenshotTest {

    private void shoot(Activity a, String name) throws Exception {
        View root = a.getWindow().getDecorView();
        int w = Math.max(1, root.getWidth() > 0 ? root.getWidth() : 1080);
        int h = Math.max(1, root.getHeight() > 0 ? root.getHeight() : 2600);
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        root.draw(c);

        File out = new File(RuntimeEnvironment.getApplication().getCacheDir(), name + ".png");
        FileOutputStream fos = new FileOutputStream(out);
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        // نسخة في مجلد معروف عشان نلاقيها بسهولة
        File keep = new File("/tmp/shots/" + name + ".png");
        keep.getParentFile().mkdirs();
        FileOutputStream fos2 = new FileOutputStream(keep);
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos2);
        fos2.close();
        assertTrue("الصورة لازم تكون أكبر من حجم فارغ: " + out.length(), out.length() > 5000);
    }

    @Test
    public void renderMainScreen() throws Exception {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setEnabled(true);
        p.setEmail("moffr77@gmail.com");
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        shoot(a, "main");
    }

    @Test
    public void renderSettingsScreen() throws Exception {
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        shoot(a, "settings");
    }

    @Test
    public void renderDiagnosticScreen() throws Exception {
        Activity a = Robolectric.buildActivity(DiagnosticActivity.class).setup().get();
        shoot(a, "diagnostic");
    }

    @Test
    public void renderLockScreen() throws Exception {
        Intent i = new Intent(RuntimeEnvironment.getApplication(), LockActivity.class);
        i.putExtra("pkg", "com.moffr77.guardcam");
        Activity a = Robolectric.buildActivity(LockActivity.class, i).setup().get();
        shoot(a, "lock");
    }
}
