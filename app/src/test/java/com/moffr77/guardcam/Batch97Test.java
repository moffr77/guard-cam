package com.moffr77.guardcam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowActivity;

import java.util.ArrayList;
import java.util.List;

/** المجموعة ٩٧: مركز المساعدة المرئي + نصوص الجدولة. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch97Test {

    private List<TextView> texts(View root) {
        List<TextView> out = new ArrayList<TextView>();
        collect(root, out);
        return out;
    }

    private void collect(View v, List<TextView> out) {
        if (v instanceof TextView) out.add((TextView) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    @Test public void helpCenterShowsEveryFeature() {
        Activity a = Robolectric.buildActivity(HelpActivity.class).setup().get();
        ViewGroup cards = a.findViewById(R.id.helpCards);
        assertNotNull(cards);
        assertEquals("كل ميزة ليها بطاقة", 8, cards.getChildCount());
        for (int i = 0; i < cards.getChildCount(); i++) {
            View card = cards.getChildAt(i);
            assertTrue("بطاقة من غير فعل", card.hasOnClickListeners());
            // كل بطاقة فيها رسم + عنوان + جملة
            List<TextView> t = texts(card);
            assertEquals("البطاقة لازم يكون فيها عنوان وجملة", 2, t.size());
            assertTrue("العنوان فاضي", t.get(0).getText().length() > 3);
            assertTrue("الجملة قصيرة أوي", t.get(1).getText().length() > 30);
        }
    }

    @Test public void everyCardOpensARealScreen() {
        Activity a = Robolectric.buildActivity(HelpActivity.class).setup().get();
        ViewGroup cards = a.findViewById(R.id.helpCards);
        ShadowActivity sa = Shadows.shadowOf(a);
        for (int i = 0; i < cards.getChildCount(); i++) {
            cards.getChildAt(i).performClick();
            Intent next = sa.getNextStartedActivity();
            assertNotNull("البطاقة " + i + " مافتحتش أي شاشة", next);
            assertNotNull(next.getComponent());
            String cls = next.getComponent().getClassName();
            assertTrue("وجهة غريبة: " + cls, cls.startsWith("com.moffr77.guardcam."));
            assertTrue("مافتحش نفسه", !cls.endsWith("HelpActivity"));
        }
    }

    @Test public void flowExplainsTheWholeTripInFourSteps() {
        Activity a = Robolectric.buildActivity(HelpActivity.class).setup().get();
        ViewGroup flow = a.findViewById(R.id.helpFlow);
        assertNotNull(flow);
        assertEquals(4, flow.getChildCount());
        List<TextView> t = texts(flow);
        StringBuilder all = new StringBuilder();
        for (TextView v : t) all.append(v.getText()).append(' ');
        assertTrue(all.toString().contains("كلمة سر غلط"));
        assertTrue(all.toString().contains("التقرير"));
    }

    @Test public void helpScreenHasNoLatinTextAndNoDeadButtons() {
        Activity a = Robolectric.buildActivity(HelpActivity.class).setup().get();
        for (TextView v : texts(a.getWindow().getDecorView())) {
            String s = v.getText().toString();
            for (int i = 0; i < s.length(); i++) {
                char ch = s.charAt(i);
                assertTrue("حرف لاتيني في الشاشة: " + s, !(ch >= 'A' && ch <= 'Z') && !(ch >= 'a' && ch <= 'z'));
            }
        }
        assertNoDeadButtons(a.getWindow().getDecorView());
    }

    @Test public void settingsHasAHelpButtonThatOpensTheCenter() {
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        View b = a.findViewById(R.id.btnHelp);
        assertNotNull(b);
        assertTrue(b.hasOnClickListeners());
        b.performClick();
        Intent next = Shadows.shadowOf(a).getNextStartedActivity();
        assertNotNull(next);
        assertEquals(HelpActivity.class.getName(), next.getComponent().getClassName());
    }

    @Test public void scheduleHeaderWordingAndTodayInline() {
        Activity a = Robolectric.buildActivity(ModesActivity.class).setup().get();
        TextView note = a.findViewById(R.id.txtScheduleNote);
        assertTrue(note.getText().toString().startsWith("دوس على الشارة لتغيير حالة اليوم"));
        assertTrue(note.getText().toString().contains("بتشتغل على الأساسي"));

        ViewGroup rows = a.findViewById(R.id.scheduleRows);
        int today = Schedule.dayIndex(java.util.Calendar.getInstance());
        TextView todayName = (TextView) ((ViewGroup) ((ViewGroup) rows.getChildAt(today)).getChildAt(0)).getChildAt(0);
        assertTrue("اسم اليوم لازم يوضّح إنه النهارده: " + todayName.getText(),
                todayName.getText().toString().contains("النهارده"));
        // مفيش سطر زيادة تحت، فكل الكروت بنفس الارتفاع لما الحالة واحدة
        for (int d = 0; d < 7; d++) {
            ViewGroup card = (ViewGroup) rows.getChildAt(d);
            assertTrue("اليوم " + d + " فيه سطر زيادة", card.getChildCount() <= 2);
        }
    }

    @Test public void strictCardSentenceMatchesTheCode() {
        String d = ProtectionModes.desc(ProtectionModes.STRICT);
        assertTrue(d, d.contains("والفيديو بيتفعّل لوحده"));
        assertTrue(d, d.contains("الصوت"));
        assertTrue("ممنوع «بيفعّل» في وصف المشدّد", !d.contains("بيفعّل الفيديو."));
    }

    private void assertNoDeadButtons(View root) {
        if (root instanceof android.widget.Button || root instanceof android.widget.ImageButton) {
            assertTrue("زر من غير فعل", root.hasOnClickListeners());
        }
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) assertNoDeadButtons(g.getChildAt(i));
        }
    }
}
