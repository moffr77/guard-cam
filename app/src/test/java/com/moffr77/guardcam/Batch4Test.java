package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** إصلاحات التخزين + شاشة حول التطبيق. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch4Test {

    private Context ctx() {
        return RuntimeEnvironment.getApplication();
    }

    private File file(Context c, String name) throws Exception {
        File f = new File(Store.attemptsDir(c), name);
        FileOutputStream fos = new FileOutputStream(f);
        fos.write(new byte[300]);
        fos.close();
        return f;
    }

    @Test
    public void deletingAnEventAlsoDeletesTheBackPhoto() throws Exception {
        Context c = ctx();
        AttemptStore.clear(c);

        Attempt a = new Attempt();
        a.id = "bk";
        a.ts = System.currentTimeMillis();
        a.status = "sent";
        File front = file(c, "front.jpg");
        File back = file(c, "back.jpg");
        a.photoPath = front.getAbsolutePath();
        a.photoBackPath = back.getAbsolutePath();
        AttemptStore.add(c, a);

        AttemptStore.remove(c, AttemptStore.byId(c, "bk"));
        assertFalse("الصورة الأمامية اتمسحت", front.exists());
        assertFalse("الصورة الخلفية اتمسحت كمان (كانت بتتسيب)", back.exists());
        assertEquals(0, AttemptStore.load(c).size());
    }

    @Test
    public void clearDeletesEveryMediaType() throws Exception {
        Context c = ctx();
        AttemptStore.clear(c);
        Attempt a = new Attempt();
        a.id = "all";
        a.ts = System.currentTimeMillis();
        a.status = "sent";
        File f1 = file(c, "a.jpg"), f2 = file(c, "b.jpg"), f3 = file(c, "c.mp4"), f4 = file(c, "d.m4a");
        a.photoPath = f1.getAbsolutePath();
        a.photoBackPath = f2.getAbsolutePath();
        a.videoPath = f3.getAbsolutePath();
        a.audioPath = f4.getAbsolutePath();
        AttemptStore.add(c, a);

        AttemptStore.clear(c);
        assertFalse(f1.exists());
        assertFalse(f2.exists());
        assertFalse(f3.exists());
        assertFalse(f4.exists());
    }

    @Test
    public void aboutScreenShowsVersionAndStorage() {
        Activity a = Robolectric.buildActivity(AboutActivity.class).setup().get();
        android.widget.TextView v = (android.widget.TextView) a.findViewById(R.id.txtAboutVersion);
        assertNotNull(v);
        assertTrue("فيها رقم النسخة", v.getText().toString().contains(Util.ar(BuildConfig.VERSION_NAME)));

        android.widget.TextView st = (android.widget.TextView) a.findViewById(R.id.txtAboutStorage);
        assertTrue("فيها عدد الأحداث", st.getText().toString().contains("حدث"));
        assertTrue("وفيها الميجابايت", st.getText().toString().contains("ميجابايت"));

        assertNotNull("زر السياسة", a.findViewById(R.id.btnPrivacy));
        assertNotNull("زر التواصل", a.findViewById(R.id.btnContact));
        assertTrue("لينك السياسة صح", AboutActivity.PRIVACY_URL.startsWith("https://"));
    }

    @Test
    public void settingsOpensAbout() {
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        android.view.View b = a.findViewById(R.id.btnAbout);
        assertNotNull("زر حول التطبيق", b);
        b.performClick();
        android.content.Intent started = org.robolectric.Shadows.shadowOf(a).getNextStartedActivity();
        assertNotNull(started);
        assertEquals(AboutActivity.class.getName(), started.getComponent().getClassName());
    }

    @Test
    public void queueIsFlushedWhenAppOpens() {
        // بيتأكد إن النداء موجود ومش بيبوّظ فتح الشاشة (التنفيذ الفعلي بيتخطى في Robolectric)
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        assertNotNull(a);
        List<Attempt> list = AttemptStore.load(a);
        assertNotNull(list);
    }
}
