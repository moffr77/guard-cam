package com.moffr77.guardcam;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** الفحص التلقائي بيعرف إصداره المحفوظ، والصياغة الصح للمحاولات. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch39Test {

    private Context ctx() { return RuntimeEnvironment.getApplication(); }

    @Test
    public void lastVersionComesFromSavedItems() throws Exception {
        Prefs p = new Prefs(ctx());
        p.setAutoCheck("", 0L);
        assertEquals("مفيش فحص محفوظ", "", AutoCheck.lastVersion(ctx()));

        JSONArray arr = new JSONArray();
        JSONObject a = new JSONObject();
        a.put("n", "الكاميرا (صلاحية)");
        a.put("ok", true);
        a.put("d", "ممنوحة");
        arr.put(a);
        JSONObject v = new JSONObject();
        v.put("n", "إصدار التطبيق");
        v.put("ok", true);
        v.put("d", "2.9.44 (بناء 63)");
        arr.put(v);
        p.setAutoCheck(arr.toString(), System.currentTimeMillis());

        assertEquals("2.9.44", AutoCheck.lastVersion(ctx()));
        assertTrue("الإصدار الحالي مختلف — يعني الفحص هيتعاد بعد التحديث",
                !BuildConfig.VERSION_NAME.equals(AutoCheck.lastVersion(ctx())));
    }

    @Test
    public void attemptsWordingIsArabicCorrect() {
        assertEquals("محاولتين", Util.span(2, "محاولة", "محاولتين", "محاولات", "محاولة"));
        assertEquals("محاولة", Util.span(1, "محاولة", "محاولتين", "محاولات", "محاولة"));
    }
}
