package com.moffr77.guardcam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.text.InputType;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlertDialog;

/** المجموعة ٨٩: ديالوجات التطبيق بشكل داكن موحّد + حقل كلمة سر مستور بزر إظهار. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch89Test {

    @After
    public void clean() {
        AttemptStore.clear(RuntimeEnvironment.getApplication());
    }

    private <T extends View> T find(View v, Class<T> type) {
        if (type.isInstance(v)) return type.cast(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                T got = find(g.getChildAt(i), type);
                if (got != null) return got;
            }
        }
        return null;
    }

    private TextView textWith(View root, String text) {
        if (root instanceof TextView && text.equals(String.valueOf(((TextView) root).getText()))) {
            return (TextView) root;
        }
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) {
                TextView t = textWith(g.getChildAt(i), text);
                if (t != null) return t;
            }
        }
        return null;
    }

    @Test
    public void passwordFieldIsMaskedAndCanBeRevealed() {
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        a.findViewById(R.id.btnBackup).performClick();
        AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
        assertNotNull(d);
        View root = d.getWindow().getDecorView();
        EditText ed = find(root, EditText.class);
        assertNotNull("لازم يكون فيه حقل كلمة سر", ed);
        assertTrue("الحقل لازم يبقى مستور افتراضيًا",
                (ed.getInputType() & InputType.TYPE_TEXT_VARIATION_PASSWORD) != 0);

        TextView toggle = textWith(root, "إظهار");
        assertNotNull("لازم يكون فيه زر إظهار", toggle);
        toggle.performClick();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertTrue("بعد الضغط الحقل بيبان",
                (ed.getInputType() & InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD) != 0);
        assertNotNull("والزر بيبقى إخفاء", textWith(d.getWindow().getDecorView(), "إخفاء"));
    }

    @Test
    public void dialogsUseTheDarkTheme() {
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        a.findViewById(R.id.btnBackup).performClick();
        AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
        assertNotNull(d);
        // ألوان الأزرار بتيجي من ستايل الديالوج الموحّد (GuardDialog)
        android.widget.Button pos = d.getButton(DialogInterface.BUTTON_POSITIVE);
        android.widget.Button neg = d.getButton(DialogInterface.BUTTON_NEGATIVE);
        assertNotNull(pos);
        assertNotNull(neg);
        assertEquals("الموجب ذهبي", 0xFFD4AF37, pos.getCurrentTextColor());
        assertEquals("السالب هادي", 0xFFB3A3A7, neg.getCurrentTextColor());
    }

    @Test
    public void destructiveConfirmUsesRedPositiveButton() throws Exception {
        java.io.File dir = Store.attemptsDir(RuntimeEnvironment.getApplication());
        dir.mkdirs();
        java.io.File photo = new java.io.File(dir, "b89.jpg");
        java.io.FileOutputStream o = new java.io.FileOutputStream(photo);
        o.write(new byte[] { 1, 2 });
        o.close();
        Attempt at = new Attempt();
        at.id = "b89";
        at.ts = System.currentTimeMillis();
        at.type = "unlock";
        at.status = "sent";
        at.photoPath = photo.getAbsolutePath();
        AttemptStore.add(RuntimeEnvironment.getApplication(), at);

        Activity a = Robolectric.buildActivity(PrivacyActivity.class).setup().get();
        a.findViewById(R.id.btnPrivacyWipe).performClick();
        AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
        assertNotNull(d);
        android.widget.Button pos = d.getButton(DialogInterface.BUTTON_POSITIVE);
        assertNotNull(pos);
        assertEquals("المسح لونه أحمر", 0xFFFF2E3F, pos.getCurrentTextColor());
    }
}
