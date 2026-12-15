package com.moffr77.guardcam;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.TextPaint;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

import static org.junit.Assert.assertTrue;

/** يولّد شرائط العنوان الكبيرة بالفيديو (خط عربي متصل صح عن طريق أندرويد نفسه). */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TitleShotTest {

    private static final String[] TITLES = {
            "افتح التطبيق",
            "فعّل الحماية",
            "اسمح بالصلاحيات",
            "صورتك توصلك",
            "شوف السجل",
            "اضبط الإعدادات",
            "كاشف اللصوص",
    };

    @Test
    public void renderTitles() throws Exception {
        File dir = new File("/tmp/titles");
        dir.mkdirs();
        for (int i = 0; i < TITLES.length; i++) {
            int w = 720, h = 260;
            Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(bmp);
            Paint bg = new Paint();
            bg.setColor(Color.argb(0xD0, 5, 5, 6));
            c.drawRect(0, 0, w, h, bg);

            TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
            tp.setColor(Color.parseColor("#FF2E3F"));
            tp.setTextSize(74f);
            tp.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
            tp.setTextAlign(Paint.Align.CENTER);
            c.drawText(TITLES[i], w / 2f, h / 2f + 26f, tp);

            Paint line = new Paint();
            line.setColor(Color.parseColor("#FF2E3F"));
            c.drawRect(w / 2f - 90, h - 34, w / 2f + 90, h - 28, line);

            File out = new File(dir, "t" + (i + 1) + ".png");
            FileOutputStream fos = new FileOutputStream(out);
            bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.close();
            assertTrue("شريط العنوان اتولد", out.length() > 1500);
        }
    }
}
