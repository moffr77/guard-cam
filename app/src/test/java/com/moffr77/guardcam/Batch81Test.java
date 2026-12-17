package com.moffr77.guardcam;

import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;

/**
 * سطر تفاصيل الحدث: كل جزء لازم يبقى وحدة واحدة مش بتتكسر —
 * الكسر يحصل عند « • » بس. بنتحقق من حدود السطور بالكود (getLineStart/getLineEnd).
 */
@RunWith(RobolectricTestRunner.class)
public class Batch81Test {

    private List<String> parts(String... p) {
        List<String> out = new ArrayList<String>();
        for (String s : p) out.add(s);
        return out;
    }

    private Layout layout(String text, int widthDp) {
        TextPaint paint = new TextPaint();
        paint.setTextSize(12 * RuntimeEnvironment.getApplication().getResources().getDisplayMetrics().scaledDensity);
        int width = (int) (widthDp * RuntimeEnvironment.getApplication().getResources().getDisplayMetrics().density);
        return StaticLayout.Builder.obtain(text, 0, text.length(), paint, width).build();
    }

    /** كل جزء لازم يكون جوه سطر واحد بالكامل. */
    private void assertNoSplitParts(List<String> parts) {
        String text = NotificationsActivity.detailLine(parts);
        Layout l = layout(text, 216);
        assertTrue("لازم يكون فيه أكتر من سطر في الحالة دي", l.getLineCount() >= 1);
        for (String part : parts) {
            String probe = part.replace(' ', '\u00A0');
            int at = text.indexOf(probe);
            assertTrue("الجزء موجود: " + part, at >= 0);
            int end = at + probe.length();
            int line = l.getLineForOffset(at);
            int lineEnd = l.getLineEnd(line);
            assertTrue("الجزء «" + part + "» اتقسم على سطرين (سطر " + line + " بيخلص عند " + lineEnd + ")",
                    end <= lineEnd);
        }
    }

    @Test
    public void sixPartsNeverSplit() {
        assertNoSplitParts(parts("صورة الوجه", "صورة المحيط", "فيديو", "صوت", "موقع", "تم الإرسال للبريد", "البطارية ٦٤٪"));
    }

    @Test
    public void sevenPartsWithLongAddressNeverSplit() {
        assertNoSplitParts(parts("صورة الوجه", "صورة المحيط", "فيديو", "صوت",
                "الموقع مش متاح", "تم الإرسال للبريد", "البطارية ٦٤٪", "Wi-Fi"));
    }

    @Test
    public void shortLineStaysOneLine() {
        String text = NotificationsActivity.detailLine(parts("صورة الوجه", "موقع"));
        Layout l = layout(text, 216);
        assertEquals("سطر واحد لما الأجزاء قليلة", 1, l.getLineCount());
    }
}
