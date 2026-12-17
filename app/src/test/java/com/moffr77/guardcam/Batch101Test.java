package com.moffr77.guardcam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** المجموعة ١٠١: أقسام الإعدادات القابلة للفتح. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch101Test {

    private ViewGroup container(Activity a) {
        ViewGroup root = a.findViewById(android.R.id.content);
        return find(root);
    }

    private ViewGroup find(View v) {
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            if (g.getChildCount() > 39) return g;
            for (int i = 0; i < g.getChildCount(); i++) {
                ViewGroup r = find(g.getChildAt(i));
                if (r != null) return r;
            }
        }
        return null;
    }

    @Test public void settingsHasFiveCollapsibleSections() {
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        ViewGroup c = container(a);
        assertNotNull(c);
        int heads = 0;
        for (int i = 0; i < c.getChildCount(); i++) {
            View v = c.getChildAt(i);
            if (v instanceof TextView) {
                String t = ((TextView) v).getText().toString();
                if (t.startsWith("▾ ") || t.startsWith("▸ ")) {
                    heads++;
                    assertTrue("عنوان القسم لازم يكون مربوط", v.hasOnClickListeners());
                }
            }
        }
        assertEquals("خمس أقسام", 5, heads);
    }

    @Test public void tappingASectionTogglesItsContent() {
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        ViewGroup c = container(a);
        // قسم «الأمان والقفل» بيبدأ مقفول
        TextView lock = null;
        for (int i = 0; i < c.getChildCount(); i++) {
            View v = c.getChildAt(i);
            if (v instanceof TextView) {
                String t = ((TextView) v).getText().toString();
                if (t.contains("الأمان والقفل")) { lock = (TextView) v; break; }
            }
        }
        assertNotNull(lock);
        assertTrue("بيبدأ مقفول", lock.getText().toString().startsWith("▸"));
        int idx = c.indexOfChild(lock);
        View firstChild = c.getChildAt(idx + 1);
        assertEquals("المحتوى مخفي والقسم مقفول", View.GONE, firstChild.getVisibility());
        lock.performClick();
        assertTrue("بقى مفتوح", lock.getText().toString().startsWith("▾"));
        assertEquals(View.VISIBLE, firstChild.getVisibility());
        lock.performClick();
        assertEquals(View.GONE, firstChild.getVisibility());
    }

    @Test public void protectionSectionStartsOpen() {
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        ViewGroup c = container(a);
        boolean found = false;
        for (int i = 0; i < c.getChildCount(); i++) {
            View v = c.getChildAt(i);
            if (v instanceof TextView) {
                String t = ((TextView) v).getText().toString();
                if (t.contains("الحماية والتسجيل")) {
                    found = true;
                    assertTrue("القسم الأساسي مفتوح افتراضيًا", t.startsWith("▾"));
                }
            }
        }
        assertTrue(found);
    }

    @Test public void backButtonStaysVisibleWithSectionsClosed() {
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        View back = a.findViewById(R.id.btnBackSettings);
        assertNotNull(back);
        assertEquals("زر الرجوع مش جوه أي قسم", View.VISIBLE, back.getVisibility());
        assertTrue(back.hasOnClickListeners());
    }
}
