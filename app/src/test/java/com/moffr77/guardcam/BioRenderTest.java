package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.widget.Switch;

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

/**
 * معاينة عناصر البصمة الجديدة وهي ظاهرة (بتظهر طبيعي على الأجهزة اللي فيها مستشعر).
 * دي معاينة مرسومة للتحقق البصري، مش صورة جهاز حقيقي.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w360dp-h2600dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class BioRenderTest {

    private void save(Bitmap bmp, String name) throws Exception {
        File out = new File(RuntimeEnvironment.getApplication().getCacheDir(), name + ".png");
        FileOutputStream fos = new FileOutputStream(out);
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        File dir = new File("/tmp/shots");
        dir.mkdirs();
        FileOutputStream fos2 = new FileOutputStream(new File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos2);
        fos2.close();
        assertTrue("الصورة اترسمت", out.length() > 5000);
    }

    private Bitmap draw(Activity a) {
        return draw(a, 4000);
    }

    private Bitmap draw(Activity a, int h) {
        View root = a.getWindow().getDecorView();
        int w = 1080;
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bmp));
        return bmp;
    }

    private int offsetTop(View v) {
        int y = 0;
        View cur = v;
        while (cur != null) {
            y += cur.getTop();
            android.view.ViewParent p = cur.getParent();
            cur = (p instanceof View) ? (View) p : null;
        }
        return y;
    }

    @Test
    public void renderBioRowInSettings() throws Exception {
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        View row = a.findViewById(R.id.rowBio);
        if (row != null) row.setVisibility(View.VISIBLE);
        Switch sw = (Switch) a.findViewById(R.id.swBio);
        if (sw != null) sw.setChecked(true);
        Bitmap full = draw(a, 8000);
        View card = row == null ? null : (View) row.getParent();
        int y0 = card == null ? 0 : Math.max(0, offsetTop(card) - 30);
        y0 = Math.min(y0, Math.max(0, full.getHeight() - 2));
        int h = card == null ? 600 : Math.min(full.getHeight() - y0, card.getHeight() + 60);
        save(Bitmap.createBitmap(full, 0, y0, 1080, Math.max(1, h)), "settings-bio");
    }

    @Test
    public void renderBioButtonOnLock() throws Exception {
        Intent i = new Intent(RuntimeEnvironment.getApplication(), LockActivity.class);
        i.putExtra("gate", true);
        Activity a = Robolectric.buildActivity(LockActivity.class, i).setup().get();
        View btn = a.findViewById(R.id.btnBio);
        if (btn != null) btn.setVisibility(View.VISIBLE);
        Bitmap full = draw(a);
        save(Bitmap.createBitmap(full, 0, 0, 1080, Math.min(full.getHeight(), 900)), "lock-bio");
    }

    @Test
    public void renderPauseCard() throws Exception {
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        View chips = a.findViewById(R.id.pauseDurations);
        Bitmap full = draw(a, 9000);
        View card = chips == null ? null : (View) chips.getParent();
        int y0 = card == null ? 0 : Math.max(0, offsetTop(card) - 40);
        y0 = Math.min(y0, Math.max(0, full.getHeight() - 2));
        int h = card == null ? 500 : Math.min(full.getHeight() - y0, card.getHeight() + 80);
        save(Bitmap.createBitmap(full, 0, y0, 1080, Math.max(1, h)), "settings-pause");
    }

    @Test
    public void renderUpdateButton() throws Exception {
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        save(draw(a, 16000), "settings-full");
    }

    @Test
    public void renderAboutScreen() throws Exception {
        Activity a = Robolectric.buildActivity(AboutActivity.class).setup().get();
        save(draw(a, 3000), "about");
    }

    @Test
    public void renderUpdateStateLine() throws Exception {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setUpdate("v2.9.99", "https://github.com/moffr77/guard-cam/releases/tag/v2.9.99");
        p.setUpdateAt(System.currentTimeMillis() - 2 * 3600000L);
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        View btn = a.findViewById(R.id.btnCheckUpdate);
        Bitmap full = draw(a, 16000);
        int y0 = btn == null ? 0 : Math.max(0, offsetTop(btn) - 40);
        y0 = Math.min(y0, Math.max(0, full.getHeight() - 2));
        int h = btn == null ? 400 : Math.min(full.getHeight() - y0, btn.getHeight() + 160);
        save(Bitmap.createBitmap(full, 0, y0, 1080, Math.max(1, h)), "settings-update-state");
        p.setUpdate("", "");
        p.setUpdateAt(0L);
    }
}
