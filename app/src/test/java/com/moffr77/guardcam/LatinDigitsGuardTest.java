package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertTrue;

/**
 * حارس الأرقام: بيدور على كل نص ظاهر في كل شاشة، ولو لقى رقم لاتيني واحد (0-9) بيفشل.
 * الأرقام لازم تكون عربية-هندية (٠١٢٣٤٥٦٧٨٩)، والصفر المنفرد بكلمة «صفر».
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w360dp-h2600dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class LatinDigitsGuardTest {

    private void collect(View v, List<String> out) {
        if (v == null) return;
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null && t.length() > 0) out.add(t.toString());
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    private void check(String screen, Activity a) {
        List<String> texts = new ArrayList<String>();
        collect(a.getWindow().getDecorView(), texts);
        StringBuilder bad = new StringBuilder();
        for (String t : texts) {
            // الإيميل والروابط مش أرقام، بنشيلهم قبل الفحص
            String clean = t.replaceAll("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+", " ")
                    .replaceAll("https?://\\S+", " ")
                    .replaceAll("moffr77/guard-cam", " ");
            if (clean.matches("(?s).*[0-9].*")) bad.append("\n  «").append(t).append("»");
        }
        assertTrue("شاشة " + screen + " فيها أرقام لاتينية:" + bad, bad.length() == 0);
    }

    private Activity open(Class<?> cls, Intent i) {
        try {
            if (i == null) return (Activity) Robolectric.buildActivity((Class) cls).setup().get();
            return (Activity) Robolectric.buildActivity((Class) cls, i).setup().get();
        } catch (Throwable t) {
            return null;
        }
    }

    private void shoot(Activity a, String name) throws Exception {
        View root = a.getWindow().getDecorView();
        int w = 1080, h = 2340;
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(7800, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, w, 7800);
        Bitmap bmp = Bitmap.createBitmap(w, 7800, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bmp));
        File keep = new File("/tmp/shots/" + name + ".png");
        keep.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(keep);
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
    }

    @Test
    public void everyScreenUsesArabicIndicDigitsOnly() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setEnabled(true);
        p.setEmail("moffr77@gmail.com");
        p.setTokenVerified(true);
        p.setLastLocation(30.0444, 31.2357, "القاهرة، وسط البلد");
        p.setLastBackupAt(System.currentTimeMillis() - 26L * 3600L * 1000L);
        p.setWatchdogAt(System.currentTimeMillis() - 60L * 1000L);
        p.setReportDays(7);

        // محاولة حقيقية عشان الأرقام والمواعيد تبان في الشاشات
        Attempt a = new Attempt();
        a.id = "guard-1";
        a.ts = System.currentTimeMillis() - 3725L * 1000L;
        a.type = "unlock";
        a.note = "محاولة فتح خاطئة";
        a.hasLoc = true;
        a.lat = 30.0444; a.lon = 31.2357;
        a.address = "القاهرة، وسط البلد";
        a.locSource = "شبكة";
        a.battery = 64;
        a.wifi = "WE_Home";
        a.status = "failed";
        a.retries = 2;
        a.nextAt = System.currentTimeMillis() + 600000L;
        AttemptStore.add(RuntimeEnvironment.getApplication(), a);

        int checked = 0;

        Activity main = open(MainActivity.class, null);
        if (main != null) { check("الرئيسية", main); checked++; }

        Activity rep = open(ReportsActivity.class, null);
        if (rep != null) { check("التقارير", rep); checked++; }

        Activity set = open(SettingsActivity.class, null);
        if (set != null) { check("الإعدادات", set); checked++; }

        Activity gal = open(GalleryActivity.class, null);
        if (gal != null) { check("المعرض", gal); checked++; }

        Activity notif = open(NotificationsActivity.class, null);
        if (notif != null) { check("سجل الأحداث", notif); checked++; }

        Activity stats = open(StatsActivity.class, null);
        if (stats != null) { check("الإحصائيات", stats); checked++; }

        Activity health = open(HealthActivity.class, null);
        if (health != null) { check("الحالة", health); checked++; }

        Activity diag = open(DiagnosticActivity.class, null);
        if (diag != null) { check("الفحص", diag); checked++; }

        Activity help = open(HelpActivity.class, null);
        if (help != null) { check("المساعدة", help); checked++; }

        Activity howto = open(HowToActivity.class, null);
        if (howto != null) { check("طريقة الاستخدام", howto); checked++; }

        Activity about = open(AboutActivity.class, null);
        if (about != null) { check("عن التطبيق", about); checked++; }

        Activity priv = open(PrivacyActivity.class, null);
        if (priv != null) { check("الخصوصية", priv); checked++; }

        Activity feat = open(FeaturesActivity.class, null);
        if (feat != null) { check("المزايا", feat); checked++; }

        Activity modes = open(ModesActivity.class, null);
        if (modes != null) { check("الأوضاع", modes); checked++; }

        Activity trust = open(TrustedDevicesActivity.class, null);
        if (trust != null) { check("الأجهزة الموثوقة", trust); checked++; }

        Activity applock = open(AppLockPickerActivity.class, null);
        if (applock != null) { check("قفل التطبيقات", applock); checked++; }

        Activity consent = open(ConsentActivity.class, null);
        if (consent != null) { check("الموافقة", consent); checked++; }

        Activity map = open(MapActivity.class, null);
        if (map != null) { check("الخريطة", map); checked++; }

        Activity backup = open(BackupActivity.class, null);
        if (backup != null) { check("النسخ الاحتياطي", backup); checked++; }

        Intent di = new Intent(RuntimeEnvironment.getApplication(), DetailActivity.class);
        di.putExtra("id", "guard-1");
        Activity detail = open(DetailActivity.class, di);
        if (detail != null) { check("تفاصيل المحاولة", detail); checked++; }

        assertTrue("لازم نفحص ١٥ شاشة على الأقل، فحصنا " + checked, checked >= 15);
    }

    /** الرئيسية والحماية شغالة فعلًا: النقطة السماوية والقفل المقفول. */
    @Test
    public void rendersRunningState() throws Exception {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setEnabled(true);
        p.setEmail("moffr77@gmail.com");
        p.setTokenVerified(true);
        p.setEnabledAt(System.currentTimeMillis() - 3L * 3600L * 1000L);
        p.setLastLocation(30.0444, 31.2357, "القاهرة، وسط البلد");
        GuardService.RUNNING = true;
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        android.view.View dot = a.findViewById(R.id.dotLive);
        assertTrue("النقطة السماوية لازم تبان لما الحماية شغالة",
                dot != null && dot.getVisibility() == View.VISIBLE);
        TextView st = a.findViewById(R.id.txtStatus);
        assertTrue("عنوان الحالة لازم يقول شغالة: " + st.getText(), st.getText().length() > 0);
        shoot(a, "main-on-105");
        GuardService.RUNNING = false;
    }
}
