package com.moffr77.guardcam;

import android.app.Activity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** صفوف شاشة الفحص لازم تتظبط على العناوين الصح حتى لو فيه نتايج فحص تلقائي. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch32Test {

    /** بيرجّع نص التفصيل بتاع الصف اللي عنوانه فيه الكلمة دي. */
    private String detailFor(Activity a, String titlePart) {
        LinearLayout box = (LinearLayout) a.findViewById(R.id.diagBox);
        assertNotNull(box);
        for (int i = 0; i < box.getChildCount(); i++) {
            View card = box.getChildAt(i);
            if (!(card instanceof LinearLayout)) continue;
            LinearLayout ll = (LinearLayout) card;
            if (ll.getChildCount() < 2) continue;
            View top = ll.getChildAt(0);
            if (!(top instanceof LinearLayout)) continue;
            LinearLayout topRow = (LinearLayout) top;
            if (topRow.getChildCount() == 0) continue;
            View t0 = topRow.getChildAt(0);
            if (!(t0 instanceof TextView)) continue;
            String title = ((TextView) t0).getText().toString();
            if (title.contains(titlePart)) {
                View d = ll.getChildAt(1);
                return d instanceof TextView ? ((TextView) d).getText().toString() : null;
            }
        }
        return null;
    }

    @Test
    public void rowsStayAlignedWithAutoCheckResults() throws Exception {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        JSONArray arr = new JSONArray();
        String[] names = { "الكاميرا (صلاحية)", "الميكروفون (صلاحية)", "الموقع (صلاحية)", "خدمة الحماية", "الإنترنت" };
        for (int i = 0; i < names.length; i++) {
            JSONObject o = new JSONObject();
            o.put("n", names[i]);
            o.put("ok", true);
            o.put("d", "سليم");
            arr.put(o);
        }
        p.setAutoCheck(arr.toString(), System.currentTimeMillis());

        Activity a = Robolectric.buildActivity(DiagnosticActivity.class).setup().get();

        String storage = detailFor(a, "التخزين");
        assertNotNull("صف التخزين موجود", storage);
        assertTrue("تفصيل التخزين راح على صفه الصح: " + storage, storage.contains("ميجا"));

        String version = detailFor(a, "إصدار التطبيق");
        assertNotNull("صف الإصدار موجود", version);
        assertTrue("الإصدار ظاهر: " + version, version.contains(Util.ar(BuildConfig.VERSION_NAME)));

        String camera = detailFor(a, "صلاحية الكاميرا");
        assertNotNull(camera);
        assertTrue("شرح صلاحية الكاميرا زي ما هو: " + camera, camera.contains("تلتقط صورة"));
    }
}
