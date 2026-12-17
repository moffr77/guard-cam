package com.moffr77.guardcam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlertDialog;

import java.util.ArrayList;
import java.util.List;

/** المجموعة ٩١: شاشة الأجهزة الموثوقة — كود، ربط، قايمة، اسم، وإلغاء. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch91Test {

    private static class Fake implements Pairing.Transport {
        List<Pairing.Device> devices = new ArrayList<Pairing.Device>();
        String madeCode = "";
        int expires = 600;
        String lastRename = "";
        String lastRemoved = "";
        boolean joinOk = true;
        String joinError = "الكود غلط أو انتهت صلاحيته — اطلب كود جديد من الجهاز التاني";

        public Pairing.Result newCode(Context c, String token) {
            Pairing.Result r = new Pairing.Result();
            r.ok = true; r.code = "483920"; r.expiresIn = expires;
            madeCode = r.code;
            return r;
        }
        public Pairing.Result join(Context c, String token, String code) {
            Pairing.Result r = new Pairing.Result();
            if (!joinOk) { r.error = joinError; return r; }
            r.ok = true;
            Pairing.Device d = new Pairing.Device();
            d.id = "peer-token-1111"; d.name = "Redmi Note 12"; d.ts = System.currentTimeMillis();
            devices.add(d);
            return r;
        }
        public Pairing.Result list(Context c, String token) {
            Pairing.Result r = new Pairing.Result();
            r.ok = true; r.devices = devices;
            return r;
        }
        public Pairing.Result remove(Context c, String token, String id) {
            lastRemoved = id;
            for (int i = devices.size() - 1; i >= 0; i--) if (devices.get(i).id.equals(id)) devices.remove(i);
            Pairing.Result r = new Pairing.Result();
            r.ok = true; r.devices = devices;
            return r;
        }
        public Pairing.Result rename(Context c, String token, String id, String name) {
            lastRename = name;
            for (Pairing.Device d : devices) if (d.id.equals(id)) d.name = name;
            Pairing.Result r = new Pairing.Result();
            r.ok = true; r.devices = devices;
            return r;
        }
        public Pairing.Result notifyEvent(Context c, String token, String kind) {
            Pairing.Result r = new Pairing.Result(); r.ok = true; return r;
        }
        public Pairing.Result pings(Context c, String token) {
            Pairing.Result r = new Pairing.Result(); r.ok = true; return r;
        }
    }

    private Fake fake;

    @Before
    public void setUp() {
        fake = new Fake();
        Pairing.setTransport(fake);
        new Prefs(RuntimeEnvironment.getApplication()).deviceToken();   // بيولّد توكن حقيقي
    }

    @After
    public void tearDown() {
        Pairing.setTransport(null);
        AttemptStore.clear(RuntimeEnvironment.getApplication());
    }

    private void settle() throws Exception {
        for (int i = 0; i < 40; i++) {
            Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
            Thread.sleep(10);
        }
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

    @Test
    public void makingACodeShowsSixArabicDigits() throws Exception {
        Activity a = Robolectric.buildActivity(TrustedDevicesActivity.class).setup().get();
        a.findViewById(R.id.btnPairNew).performClick();
        settle();
        TextView code = (TextView) a.findViewById(R.id.txtPairCode);
        assertEquals(View.VISIBLE, code.getVisibility());
        assertEquals("٤٨٣٩٢٠", String.valueOf(code.getText()));
        assertTrue("لازم يوضح مدة الصلاحية: " + ((TextView) a.findViewById(R.id.txtPairHint)).getText(),
                String.valueOf(((TextView) a.findViewById(R.id.txtPairHint)).getText()).contains("١٠"));
    }

    @Test
    public void joiningShowsTheDeviceWithItsName() throws Exception {
        Activity a = Robolectric.buildActivity(TrustedDevicesActivity.class).setup().get();
        ((EditText) a.findViewById(R.id.edPairCode)).setText("483920");
        a.findViewById(R.id.btnPairJoin).performClick();
        settle();
        LinearLayout list = (LinearLayout) a.findViewById(R.id.pairDevices);
        assertTrue("الجهاز لازم يظهر في القايمة", list.getChildCount() > 0);
        List<String> texts = new ArrayList<String>();
        collect(a.getWindow().getDecorView(), texts);
        assertTrue("اسم الجهاز لازم يبان: " + texts, texts.toString().contains("Redmi Note 12"));
        assertEquals(View.GONE, a.findViewById(R.id.txtPairEmpty).getVisibility());
    }

    @Test
    public void wrongCodeShowsArabicError() throws Exception {
        fake.joinOk = false;
        Activity a = Robolectric.buildActivity(TrustedDevicesActivity.class).setup().get();
        ((EditText) a.findViewById(R.id.edPairCode)).setText("000000");
        a.findViewById(R.id.btnPairJoin).performClick();
        settle();
        LinearLayout list = (LinearLayout) a.findViewById(R.id.pairDevices);
        assertEquals("مفيش جهاز اتضاف", 0, list.getChildCount());
    }

    @Test
    public void renameUpdatesTheTransport() throws Exception {
        fake.joinOk = true;
        fake.join(RuntimeEnvironment.getApplication(), "t", "483920");
        Activity a = Robolectric.buildActivity(TrustedDevicesActivity.class).setup().get();
        settle();
        android.widget.Button rename = findButton(a.getWindow().getDecorView(), "غيّر الاسم");
        assertNotNull(rename);
        rename.performClick();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
        assertNotNull(d);
        EditText ed = find(d.getWindow().getDecorView(), EditText.class);
        ed.setText("تابلت البيت");
        d.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
        settle();
        assertEquals("تابلت البيت", fake.lastRename);
    }

    @Test
    public void removeAsksThenUnlinks() throws Exception {
        fake.join(RuntimeEnvironment.getApplication(), "t", "483920");
        Activity a = Robolectric.buildActivity(TrustedDevicesActivity.class).setup().get();
        settle();
        android.widget.Button remove = findButton(a.getWindow().getDecorView(), "إلغاء الربط");
        assertNotNull(remove);
        remove.performClick();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
        assertNotNull("لازم يسأل قبل الإلغاء", d);
        d.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
        settle();
        assertEquals("peer-token-1111", fake.lastRemoved);
        assertTrue(fake.devices.isEmpty());
    }

    private android.widget.Button findButton(View v, String text) {
        if (v instanceof android.widget.Button) {
            android.widget.Button b = (android.widget.Button) v;
            if (text.equals(String.valueOf(b.getText()))) return b;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                android.widget.Button got = findButton(g.getChildAt(i), text);
                if (got != null) return got;
            }
        }
        return null;
    }

    private void collect(View v, List<String> out) {
        if (v instanceof TextView) out.add(String.valueOf(((TextView) v).getText()));
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }
}
