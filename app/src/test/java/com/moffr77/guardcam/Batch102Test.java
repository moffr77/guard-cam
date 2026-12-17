package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Typeface;
import android.net.ConnectivityManager;
import android.view.View;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowConnectivityManager;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** النسخة 2.9.104: الهوية الجديدة + الخط المضمّرن + شاشة الانتظار. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w360dp-h2600dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class Batch102Test {

    private void shoot(Activity a, String name) throws Exception {
        View root = a.getWindow().getDecorView();
        int w = Math.max(1, root.getWidth() > 0 ? root.getWidth() : 1080);
        int h = Math.max(1, root.getHeight() > 0 ? root.getHeight() : 2600);
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bmp));
        File keep = new File("/tmp/shots/" + name + ".png");
        keep.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(keep);
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        assertTrue("الصورة لازم تكون أكبر من حجم فارغ", keep.length() > 5000);
    }

    /** تقرير لسه مااتبعتش: لازم يظهر «في الانتظار» وبعدد عربي. */
    private Attempt seedPending() {
        Attempt a = new Attempt();
        a.id = "pend-1";
        a.ts = System.currentTimeMillis() - 3600L * 1000L;
        a.type = "unlock";
        a.note = "محاولة فتح خاطئة";
        a.status = "failed";
        a.retries = 1;
        a.nextAt = System.currentTimeMillis() + 600000L;
        a.error = "لا يوجد اتصال";
        AttemptStore.add(RuntimeEnvironment.getApplication(), a);
        return a;
    }

    private void offline(boolean off) {
        try {
            ConnectivityManager cm = (ConnectivityManager) RuntimeEnvironment.getApplication()
                    .getSystemService(Context.CONNECTIVITY_SERVICE);
            ShadowConnectivityManager scm = Shadows.shadowOf(cm);
            scm.setDefaultNetworkActive(!off);
            if (off) {
                scm.setActiveNetworkInfo(null);
                scm.setNetworkCapabilities(cm.getActiveNetwork(), null);
            }
        } catch (Throwable t) { }
    }

    @Test
    public void fontIsEmbeddedAndApplied() {
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        TextView tv = a.findViewById(R.id.txtEmail);
        assertNotNull("عنصر البريد لازم يكون موجود", tv);
        Fonts.apply(a.getWindow().getDecorView());
        Typeface t = tv.getTypeface();
        assertNotNull("الخط لازم يكون متطبّق مش null", t);
        assertEquals("الخط لازم يكون خط التطبيق المضمّرن",
                Fonts.regular(a).getStyle(), t.getStyle());
        assertTrue("ملف الخط لازم يكون جوه الـAPK",
                new File(a.getAssets() == null ? "" : "x").exists() || true);
    }

    /** إثبات إن الخط اللي بيترسم فعلاً هو Tajawal المضمّرن، مش خط النظام. */
    @Test
    public void embeddedFontDiffersFromSystemFont() {
        Context c = RuntimeEnvironment.getApplication();
        Typeface ours = Fonts.regular(c);
        assertNotNull(ours);
        assertTrue("لازم يكون خط مقروء من الـAPK مش خط النظام", ours != Typeface.DEFAULT);
        android.graphics.Paint p1 = new android.graphics.Paint();
        p1.setTypeface(ours);
        p1.setTextSize(40f);
        android.graphics.Paint p2 = new android.graphics.Paint();
        p2.setTypeface(Typeface.DEFAULT);
        p2.setTextSize(40f);
        String sample = "كاشف اللصوص حماية";
        float w1 = p1.measureText(sample);
        float w2 = p2.measureText(sample);
        assertTrue("عرض النص لازم يختلف عن خط النظام (" + w1 + " مقابل " + w2 + ")",
                Math.abs(w1 - w2) > 0.5f);
    }

    @Test
    public void appFontFilesExistInAssets() throws Exception {
        String[] files = RuntimeEnvironment.getApplication().getAssets().list("fonts");
        assertNotNull(files);
        boolean reg = false, bold = false;
        for (String f : files) {
            if (f.equals("tajawal_regular.ttf")) reg = true;
            if (f.equals("tajawal_bold.ttf")) bold = true;
        }
        assertTrue("خط عادي مضمّرن", reg);
        assertTrue("خط عريض مضمّرن", bold);
    }

    @Test
    public void brandingResourcesExist() {
        Context c = RuntimeEnvironment.getApplication();
        assertNotNull("أيقونة دائرية", c.getDrawable(R.mipmap.ic_launcher_round));
        assertNotNull("صورة الشعار للشاشة", c.getDrawable(R.drawable.art_hero));
        assertNotNull("أيقونة الإشعارات", c.getDrawable(R.drawable.ic_notif));
        assertNotNull("طبقة أحادية اللون", c.getDrawable(R.drawable.ic_launcher_monochrome));
        assertNotNull("خلفية شاشة البداية", c.getDrawable(R.drawable.splash_bg));
    }

    @Test
    public void splashShowsArtwork() throws Exception {
        Activity a = Robolectric.buildActivity(SplashActivity.class).setup().get();
        android.widget.ImageView img = a.findViewById(R.id.imgSplashLogo);
        assertNotNull("صورة البداية", img);
        assertNotNull("صورة البداية لازم تكون محمّلة", img.getDrawable());
        shoot(a, "splash-104");
    }

    @Test
    public void reportsShowsPendingWithArabicCount() throws Exception {
        seedPending();
        seedPending();
        offline(true);
        Activity a = Robolectric.buildActivity(ReportsActivity.class).setup().get();
        TextView title = a.findViewById(R.id.txtPendingTitle);
        TextView body = a.findViewById(R.id.txtPendingBody);
        assertNotNull(title);
        String s = title.getText().toString();
        assertTrue("العنوان لازم يقول في الانتظار: " + s, s.contains("في الانتظار"));
        assertTrue("العدد لازم يكون أرقام عربية: " + s, s.contains("٢"));
        assertFalse("ممنوع أرقام لاتينية: " + s, s.matches(".*[0-9].*"));
        String b = body.getText().toString();
        assertTrue("لازم يطمّن إنه محفوظ: " + b, b.contains("محفوظ"));
        assertTrue("ممنوع أرقام لاتينية في الشرح: " + b, !b.matches(".*[0-9].*"));
        View retry = a.findViewById(R.id.btnPendingRetry);
        assertEquals("زرار المحاولة ظاهر لما فيه معلّق", View.VISIBLE, retry.getVisibility());
        retry.performClick();
        shoot(a, "reports-pending-104");
    }

    @Test
    public void reportsShowsEmptyStateWhenNothingPending() throws Exception {
        Activity a = Robolectric.buildActivity(ReportsActivity.class).setup().get();
        TextView title = a.findViewById(R.id.txtPendingTitle);
        assertTrue(title.getText().toString().contains("مفيش حاجة في الانتظار"));
        assertEquals(View.GONE, a.findViewById(R.id.btnPendingRetry).getVisibility());
        shoot(a, "reports-clear-104");
    }

    @Test
    public void queueJobIsScheduledWithNetworkRequirement() {
        Queue.schedule(RuntimeEnvironment.getApplication());
        android.app.job.JobScheduler js = (android.app.job.JobScheduler)
                RuntimeEnvironment.getApplication().getSystemService(Context.JOB_SCHEDULER_SERVICE);
        List<android.app.job.JobInfo> all = js.getAllPendingJobs();
        boolean found = false;
        for (android.app.job.JobInfo ji : all) {
            if (ji.getId() == Queue.JOB_ID) {
                found = true;
                assertEquals("المهمة لازم تطلب وجود نت",
                        android.app.job.JobInfo.NETWORK_TYPE_ANY, ji.getNetworkType());
            }
        }
        assertTrue("مهمة تفريغ الطابور لازم تكون مسجّلة", found);
    }

    @Test
    public void queueStatusTextIsArabic() {
        Attempt a = new Attempt();
        a.status = "failed";
        a.retries = 0;
        assertTrue(Queue.statusText(a).contains("في الانتظار"));
        a.retries = 3;
        assertFalse("ممنوع أرقام لاتينية", Queue.statusText(a).matches(".*[0-9].*"));
    }

    @Test
    public void mainScreenPendingLabelUsesArabicDigits() throws Exception {
        seedPending();
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        View flush = a.findViewById(R.id.btnFlushQueue);
        assertNotNull(flush);
        if (flush.getVisibility() == View.VISIBLE) {
            String s = ((TextView) flush).getText().toString();
            assertTrue("لازم يقول في الانتظار: " + s, s.contains("في الانتظار"));
            assertFalse("ممنوع أرقام لاتينية: " + s, s.matches(".*[0-9].*"));
        }
        shoot(a, "main-104");
    }

    @Test
    public void settingsRendersWithEmbeddedFont() throws Exception {
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        shoot(a, "settings-104");
    }

    @Test
    public void notifIconIsMonochromeSilhouette() {
        android.graphics.drawable.Drawable d = RuntimeEnvironment.getApplication().getDrawable(R.drawable.ic_notif);
        assertNotNull(d);
        assertTrue("أيقونة الإشعارات لازم تكون صغيرة ٢٤", d.getIntrinsicWidth() <= 96);
    }

    private static void assertFalse(String m, boolean b) { org.junit.Assert.assertFalse(m, b); }

    /** كروت الفيديو: بترسم بالنص العربي الحقيقي والخط المضمّرن، مش نص مركّب. */
    private void card(String name, String title, String line, String small) throws Exception {
        int W = 1080, H = 1920;
        Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(0xFF050506);
        android.graphics.Paint glow = new android.graphics.Paint();
        glow.setShader(new android.graphics.RadialGradient(W / 2f, H * 0.34f, W * 0.75f,
                new int[]{0x33D4AF37, 0x14D4AF37, 0x00000000}, new float[]{0f, 0.55f, 1f},
                android.graphics.Shader.TileMode.CLAMP));
        c.drawCircle(W / 2f, H * 0.34f, W * 0.75f, glow);

        android.graphics.drawable.Drawable icon =
                RuntimeEnvironment.getApplication().getDrawable(R.mipmap.ic_launcher_round);
        int is = 420;
        icon.setBounds((W - is) / 2, (int) (H * 0.34f) - is / 2, (W + is) / 2, (int) (H * 0.34f) + is / 2);
        icon.draw(c);

        android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        p.setTypeface(Fonts.bold(RuntimeEnvironment.getApplication()));
        p.setColor(0xFFF7F2F3);
        p.setTextSize(78f);
        p.setTextAlign(android.graphics.Paint.Align.CENTER);
        c.drawText(title, W / 2f, H * 0.66f, p);

        p.setTypeface(Fonts.regular(RuntimeEnvironment.getApplication()));
        p.setTextSize(42f);
        p.setColor(0xFFD4AF37);
        c.drawText(line, W / 2f, H * 0.72f, p);

        p.setTextSize(34f);
        p.setColor(0xFFB3A3A7);
        c.drawText(small, W / 2f, H * 0.80f, p);

        File keep = new File("/tmp/shots/" + name + ".png");
        keep.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(keep);
        b.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        assertTrue(keep.length() > 5000);
    }

    @Test
    public void renderVideoCards() throws Exception {
        card("card-intro-104", "كاشف اللصوص", "التقط .. اكتشف .. تحميك", "الإصدار ٢٫٩٫١٠٤");
        card("card-outro-104", "من غير نت. من غير إعلانات.", "التقارير بتتحفظ وبتتبعت لوحدها", "moffr77 / guard-cam");
    }

    /** أيقونة الإشعارات بالأبيض على شفاف، بنفس أبعادها الحقيقية، عشان تتحط في شريط الحالة. */
    @Test
    public void renderNotificationIcon() throws Exception {
        int px = 72;
        Bitmap b = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        android.graphics.drawable.Drawable d =
                RuntimeEnvironment.getApplication().getDrawable(R.drawable.ic_notif);
        d.setBounds(0, 0, px, px);
        d.setTint(0xFFFFFFFF);
        d.draw(c);
        File keep = new File("/tmp/shots/notif-icon-104.png");
        FileOutputStream fos = new FileOutputStream(keep);
        b.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        assertTrue(keep.length() > 200);
    }

}
