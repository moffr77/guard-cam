package com.moffr77.guardcam;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import java.io.FileOutputStream;

/** بيكتب شجرة الـviews (الـDOM) في /tmp/doms/*.txt عشان تتبعت كنص. */
@RunWith(RobolectricTestRunner.class)
public class DomDumpTest {

    private void walk(View v, StringBuilder sb, int depth) {
        for (int i = 0; i < depth; i++) sb.append("  ");
        String name = v.getClass().getSimpleName();
        int id = v.getId();
        String idn = id == View.NO_ID ? "-" : v.getResources().getResourceEntryName(id);
        String vis = v.getVisibility() == View.VISIBLE ? "VISIBLE"
                : (v.getVisibility() == View.INVISIBLE ? "INVISIBLE" : "GONE");
        sb.append(name).append(" #").append(idn).append(" [").append(vis).append("]");
        int l = v.getLeft(), t = v.getTop(), r = v.getRight(), b = v.getBottom();
        sb.append(" ").append(l).append(",").append(t).append("-").append(r).append(",").append(b);
        if (v instanceof TextView) {
            CharSequence txt = ((TextView) v).getText();
            if (txt != null && txt.length() > 0) sb.append(" \"").append(txt).append("\"");
            sb.append(" ").append((int) ((TextView) v).getTextSize()).append("sp-ish");
        }
        sb.append("\n");
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) walk(g.getChildAt(i), sb, depth + 1);
        }
    }

    private void dump(Activity a, String name) throws Exception {
        StringBuilder sb = new StringBuilder();
        walk(a.getWindow().getDecorView(), sb, 0);
        new java.io.File("/tmp/doms").mkdirs();
        FileOutputStream fos = new FileOutputStream("/tmp/doms/" + name + ".txt");
        fos.write(sb.toString().getBytes("UTF-8"));
        fos.close();
    }

    @Test
    public void dumpNotifications() throws Exception {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        AttemptStore.clear(RuntimeEnvironment.getApplication());
        Attempt a = new Attempt();
        a.id = "d1"; a.ts = 1765940400000L; a.type = "unlock"; a.status = "sent";
        a.photoPath = "/tmp/x1.jpg"; a.photoBackPath = "/tmp/x2.jpg"; a.hasLoc = true; a.battery = 64;
        AttemptStore.add(RuntimeEnvironment.getApplication(), a);
        dump(Robolectric.buildActivity(NotificationsActivity.class).setup().get(), "notifications");
        AttemptStore.clear(RuntimeEnvironment.getApplication());
        p.setNotifFilter("all");
    }

    @Test
    public void dumpGalleryLock() throws Exception {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setPassRaw(Util.hashPassword("1234"));
        p.setGalleryLock(true);
        dump(Robolectric.buildActivity(GalleryActivity.class).setup().get(), "gallery-lock");
        p.setGalleryLock(false);
        p.setPassRaw("");
    }

    @Test
    public void dumpSettings() throws Exception {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setPhotoQuality(0);
        p.setVideoQuality(1);
        p.setFrontCamera(true);
        dump(Robolectric.buildActivity(SettingsActivity.class).setup().get(), "settings");
    }

    @Test
    public void dumpNotificationsWithPhoto() throws Exception {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        AttemptStore.clear(RuntimeEnvironment.getApplication());
        Attempt a = new Attempt();
        a.id = "dp1"; a.ts = 1765940400000L; a.type = "unlock"; a.status = "sent";
        a.photoPath = "/tmp/x1.jpg"; a.photoBackPath = "/tmp/x2.jpg"; a.hasLoc = true; a.battery = 64;
        AttemptStore.add(RuntimeEnvironment.getApplication(), a);
        dump(Robolectric.buildActivity(NotificationsActivity.class).setup().get(), "notif-photo");
        AttemptStore.clear(RuntimeEnvironment.getApplication());
        p.setReportDays(0);
    }
}
