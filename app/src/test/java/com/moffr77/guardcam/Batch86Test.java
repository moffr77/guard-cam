package com.moffr77.guardcam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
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

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** المجموعة ٨٦: شاشة الخصوصية — المحتوى، ومسح كل الأدلة، والروابط. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch86Test {

    @After
    public void clean() {
        AttemptStore.clear(RuntimeEnvironment.getApplication());
    }

    private void texts(View v, List<String> out) {
        if (v instanceof TextView) out.add(String.valueOf(((TextView) v).getText()));
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) texts(g.getChildAt(i), out);
        }
    }

    private List<String> screenTexts(Activity a) {
        List<String> out = new ArrayList<String>();
        texts(a.getWindow().getDecorView(), out);
        return out;
    }

    private Attempt seed(String id) throws Exception {
        File dir = Store.attemptsDir(RuntimeEnvironment.getApplication());
        dir.mkdirs();
        File photo = new File(dir, id + ".jpg");
        java.io.FileOutputStream o = new java.io.FileOutputStream(photo);
        o.write(new byte[] { 1, 2, 3, 4 });
        o.close();
        Attempt a = new Attempt();
        a.id = id;
        a.ts = System.currentTimeMillis();
        a.type = "unlock";
        a.status = "sent";
        a.photoPath = photo.getAbsolutePath();
        AttemptStore.add(RuntimeEnvironment.getApplication(), a);
        return a;
    }

    @Test
    public void screenExplainsWhatIsAndIsNotRecorded() {
        Activity a = Robolectric.buildActivity(PrivacyActivity.class).setup().get();
        List<String> t = screenTexts(a);
        String all = t.toString();
        assertTrue("قسم إيه اللي بيتسجل:\n" + all, all.contains("إيه اللي بيتسجل"));
        assertTrue("قسم اللي مبيعملوش:\n" + all, all.contains("اللي التطبيق مبيعملوش"));
        assertTrue("قسم البيانات بتروح فين:\n" + all, all.contains("بياناتك بتروح فين"));
        assertTrue("قسم التحكم:\n" + all, all.contains("انت اللي بتتحكم"));
        assertTrue("لازم يقول إنه مش بيعمل إعلانات:\n" + all, all.contains("مفيش إعلانات"));
    }

    @Test
    public void countLineShowsHowManyOnDevice() throws Exception {
        seed("p1");
        seed("p2");
        Activity a = Robolectric.buildActivity(PrivacyActivity.class).setup().get();
        TextView t = (TextView) a.findViewById(R.id.txtPrivacyCount);
        assertNotNull(t);
        String s = String.valueOf(t.getText());
        assertTrue("لازم يقول حدثين:\n" + s, s.contains("حدثين"));
    }

    @Test
    public void wipeAsksThenDeletesRecordsAndFiles() throws Exception {
        seed("w1");
        seed("w2");
        Activity a = Robolectric.buildActivity(PrivacyActivity.class).setup().get();
        a.findViewById(R.id.btnPrivacyWipe).performClick();

        AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
        assertNotNull("لازم يسأل قبل المسح", d);
        assertTrue("السؤال لازم يوضح العدد", String.valueOf(ShadowAlertDialog.getLatestAlertDialog() != null
                ? Shadows.shadowOf(d).getMessage() : "").contains("حدثين"));

        d.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertEquals("مفيش أحداث فاضلة", 0, AttemptStore.load(RuntimeEnvironment.getApplication()).size());
        File[] files = Store.attemptsDir(RuntimeEnvironment.getApplication()).listFiles();
        int left = 0;
        if (files != null) for (File f : files) if (f.isFile()) left++;
        assertEquals("مفيش ملفات أدلة فاضلة", 0, left);
    }

    @Test
    public void wipeButtonDimsWhenThereIsNothingToDelete() throws Exception {
        Activity a = Robolectric.buildActivity(PrivacyActivity.class).setup().get();
        View wipe = a.findViewById(R.id.btnPrivacyWipe);
        assertTrue("من غير أدلة الزر لازم يبهت", !wipe.isEnabled());
        assertEquals(0.38f, wipe.getAlpha(), 0.001f);

        seed("dim1");
        Activity b = Robolectric.buildActivity(PrivacyActivity.class).setup().get();
        View wipe2 = b.findViewById(R.id.btnPrivacyWipe);
        assertTrue("مع وجود دليل الزر يشتغل", wipe2.isEnabled());
        assertEquals(1f, wipe2.getAlpha(), 0.001f);
    }

    @Test
    public void wipeOnEmptySaysNothingToDelete() {
        Activity a = Robolectric.buildActivity(PrivacyActivity.class).setup().get();
        a.findViewById(R.id.btnPrivacyWipe).performClick();
        assertEquals("مفيش داعي لسؤال لو مفيش حاجة", null, ShadowAlertDialog.getLatestAlertDialog());
    }

    @Test
    public void policyButtonOpensTheRealPolicyPage() {
        Activity a = Robolectric.buildActivity(PrivacyActivity.class).setup().get();
        a.findViewById(R.id.btnPrivacyPolicy).performClick();
        Intent i = Shadows.shadowOf(a).getNextStartedActivity();
        assertNotNull(i);
        assertEquals(Intent.ACTION_VIEW, i.getAction());
        assertEquals(AboutActivity.PRIVACY_URL, String.valueOf(i.getData()));
    }

    @Test
    public void backClosesTheScreen() {
        Activity a = Robolectric.buildActivity(PrivacyActivity.class).setup().get();
        a.findViewById(R.id.btnPrivacyBack).performClick();
        assertTrue(a.isFinishing());
    }

    @Test
    public void settingsOpensPrivacyScreen() {
        Activity s = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        s.findViewById(R.id.btnPrivacy).performClick();
        Intent i = Shadows.shadowOf(s).getNextStartedActivity();
        assertNotNull("زر الخصوصية في الإعدادات لازم يفتح الشاشة", i);
        assertEquals(PrivacyActivity.class.getName(), i.getComponent().getClassName());
    }
}
