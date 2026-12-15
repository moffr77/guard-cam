package com.moffr77.guardcam;

import android.app.Activity;
import android.view.WindowManager;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** تصدير CSV + منع تصوير الشاشات الحساسة. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch5Test {

    private Attempt at(String addr, String type, String status) {
        Attempt a = new Attempt();
        a.id = "c1";
        a.ts = 1765800000000L;
        a.type = type;
        a.status = status;
        a.address = addr;
        a.hasLoc = true;
        a.lat = 30.123456;
        a.lon = 31.654321;
        a.photoPath = "/tmp/x.jpg";
        return a;
    }

    @Test
    public void csvHasHeaderAndEscapesCommas() {
        List<Attempt> list = new ArrayList<Attempt>();
        list.add(at("مدينة نصر, القاهرة", "unlock", "sent"));
        String csv = Csv.build(list);
        String[] lines = csv.split("\n");
        assertEquals("سطر عنوان + سطر حدث", 2, lines.length);
        assertTrue("العنوان", lines[0].startsWith("date,time,type,address"));
        assertTrue("الفاصلة جوه الخانة بتتحط بين علامات", lines[1].contains("\"مدينة نصر, القاهرة\""));
        assertTrue("فيها الإحداثيات", lines[1].contains("30.123456"));
        assertTrue("فيها الصورة", lines[1].endsWith(",yes"));
    }

    @Test
    public void csvEscapesQuotes() {
        assertEquals("\"a\"\"b\"", Csv.cell("a\"b"));
        assertEquals("plain", Csv.cell("plain"));
        assertEquals("", Csv.cell(null));
    }

    @Test
    public void sensitiveScreensBlockScreenCapture() {
        Activity d = Robolectric.buildActivity(DetailActivity.class).setup().get();
        int flags = d.getWindow().getAttributes().flags;
        assertTrue("شاشة التفاصيل", (flags & WindowManager.LayoutParams.FLAG_SECURE) != 0);

        Activity g = Robolectric.buildActivity(GalleryActivity.class).setup().get();
        flags = g.getWindow().getAttributes().flags;
        assertTrue("الألبوم", (flags & WindowManager.LayoutParams.FLAG_SECURE) != 0);
    }

    @Test
    public void settingsHasCsvButton() {
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        assertNotNull("زر تصدير الجدول", a.findViewById(R.id.btnExportCsv));
    }
}
