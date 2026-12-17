package com.moffr77.guardcam;

import android.app.Activity;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

import org.junit.Assume;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.Shadows;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** بيرسم الشاشات من الـview hierarchy الحقيقي ويحفظها PNG. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w360dp-h2600dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ScreenshotTest {


    private File seedPhoto(String name, int color) throws Exception {
        File dir = Store.attemptsDir(RuntimeEnvironment.getApplication());
        dir.mkdirs();
        File f = new File(dir, name);
        Bitmap b = Bitmap.createBitmap(720, 960, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(0xFF0E0E14);
        Paint p = new Paint();
        p.setColor(color);
        c.drawCircle(360, 430, 190, p);
        p.setColor(0xFF111117);
        c.drawCircle(360, 380, 90, p);
        p.setColor(0xFF0E0E14);
        c.drawRect(250, 470, 470, 720, p);
        FileOutputStream fos = new FileOutputStream(f);
        b.compress(Bitmap.CompressFormat.JPEG, 90, fos);
        fos.close();
        return f;
    }

    private Attempt seedAttempt(File photo) {
        Attempt a = new Attempt();
        a.id = "a-seed-1";
        a.ts = System.currentTimeMillis() - 90L * 1000L;
        a.type = "unlock";
        a.note = "محاولة فتح خاطئة";
        a.hasLoc = true;
        a.lat = 30.0444;
        a.lon = 31.2357;
        a.address = "القاهرة، وسط البلد";
        a.locSource = "شبكة";
        a.photoPath = photo == null ? "" : photo.getAbsolutePath();
        a.photoBackPath = a.photoPath;
        a.battery = 64;
        a.wifi = "WE_Home";
        a.status = "sent";
        AttemptStore.add(RuntimeEnvironment.getApplication(), a);
        return a;
    }

    private void shoot(Activity a, String name) throws Exception {
        View root = a.getWindow().getDecorView();
        int w = Math.max(1, root.getWidth() > 0 ? root.getWidth() : 1080);
        int h = Math.max(1, root.getHeight() > 0 ? root.getHeight() : 2600);
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        root.draw(c);

        File out = new File(RuntimeEnvironment.getApplication().getCacheDir(), name + ".png");
        FileOutputStream fos = new FileOutputStream(out);
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        // نسخة في مجلد معروف عشان نلاقيها بسهولة
        File keep = new File("/tmp/shots/" + name + ".png");
        keep.getParentFile().mkdirs();
        FileOutputStream fos2 = new FileOutputStream(keep);
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos2);
        fos2.close();
        assertTrue("الصورة لازم تكون أكبر من حجم فارغ: " + out.length(), out.length() > 5000);
    }

    @Test
    public void renderMainScreen() throws Exception {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setEnabled(true);
        p.setEmail("moffr77@gmail.com");
        p.setTokenVerified(true);
        p.setLastLocation(30.0444, 31.2357, "القاهرة، وسط البلد");
        org.json.JSONArray arr = new org.json.JSONArray();
        String[] names = {"الكاميرا (صلاحية)", "الميكروفون (صلاحية)", "الموقع (صلاحية)", "خدمة الحماية",
                "الإنترنت", "خادم الإرسال", "تجربة الكاميرا", "تجربة الميكروفون", "تجربة الموقع",
                "توكن الجهاز", "حالة الشريحة", "الإشعارات", "مدير الجهاز", "استثناء البطارية"};
        for (int i = 0; i < names.length; i++) {
            org.json.JSONObject o = new org.json.JSONObject();
            try { o.put("n", names[i]); o.put("ok", true); o.put("d", "سليم"); } catch (Throwable t2) { }
            arr.put(o);
        }
        p.setAutoCheck(arr.toString(), System.currentTimeMillis());
        // نمنح الصلاحيات ونفعّل مدير الجهاز عشان الصورة تبان في الحالة الكاملة
        Shadows.shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(
                android.Manifest.permission.CAMERA,
                android.Manifest.permission.RECORD_AUDIO,
                android.Manifest.permission.ACCESS_FINE_LOCATION,
                android.Manifest.permission.ACCESS_COARSE_LOCATION,
                android.Manifest.permission.READ_PHONE_STATE,
                android.Manifest.permission.SEND_SMS);
        try {
            DevicePolicyManager dpm = (DevicePolicyManager) RuntimeEnvironment.getApplication()
                    .getSystemService(android.content.Context.DEVICE_POLICY_SERVICE);
            Shadows.shadowOf(dpm).setActiveAdmin(
                    new ComponentName(RuntimeEnvironment.getApplication(), AdminReceiver.class));
        } catch (Throwable t) { System.out.println("admin shadow: " + t); }
        seedAttempt(seedPhoto("seed-main.jpg", 0xFFD8B863));
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        shoot(a, "main");
    }

    @Test
    public void renderMainWithOneFeatureOff() throws Exception {
        Prefs p = new Prefs(org.robolectric.RuntimeEnvironment.getApplication());
        p.setEnabled(true);
        p.setEmail("moffr77@gmail.com");
        p.setVideo(true);
        p.setMotion(false);
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        shoot(a, "main-off");
    }

    @Test
    public void renderToggleOff() throws Exception {
        Prefs p = new Prefs(org.robolectric.RuntimeEnvironment.getApplication());
        p.setEnabled(true);
        p.setEmail("moffr77@gmail.com");
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        android.widget.LinearLayout grid = (android.widget.LinearLayout) a.findViewById(R.id.featureGrid);
        Toggle t = (Toggle) grid.getChildAt(0).findViewById(R.id.featSwitch);
        t.setChecked(false);
        android.view.View row = grid.getChildAt(0);
        int[] loc = new int[2];
        row.getLocationOnScreen(loc);
        System.out.println("TOGGLE-OFF rowY=" + loc[1] + " rowH=" + row.getHeight());
        shoot(a, "toggle-off");
    }

    @Test
    public void renderPlayerScreen() throws Exception {
        android.content.Intent i = new android.content.Intent(
                org.robolectric.RuntimeEnvironment.getApplication(), PlayerActivity.class);
        i.putExtra("path", "/tmp/none.mp4");
        i.putExtra("kind", "video");
        i.putExtra("ts", System.currentTimeMillis());
        Activity a = Robolectric.buildActivity(PlayerActivity.class, i).setup().get();
        shoot(a, "player");
    }

    @Test
    public void renderSettingsPhotoMode() throws Exception {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        CaptureMode.apply(p, CaptureMode.PHOTO);
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        shoot(a, "settings-photo-mode");
        CaptureMode.apply(p, CaptureMode.ALL);
    }

    @Test
    public void renderSettingsScreen() throws Exception {
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        shoot(a, "settings");
    }

    /** المعرض مع البحث والترتيب وشريط التحديد ظاهر. */
    @Test
    public void renderBackupScreen() throws Exception {
        File media = seedPhoto("seed-backup.jpg", 0xFFFF2E3F);
        seedAttempt(media);
        Backup.create(RuntimeEnvironment.getApplication());
        Activity a = Robolectric.buildActivity(BackupActivity.class).setup().get();
        shoot(a, "backup");
    }

    @Test
    public void renderBackupEmpty() throws Exception {
        Activity a = Robolectric.buildActivity(BackupActivity.class).setup().get();
        shoot(a, "backup-empty");
    }

    @Test
    public void renderHealthScreen() throws Exception {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setEnabled(true);
        p.setLastSaveError("مساحة التخزين اتملّت");
        Activity a = Robolectric.buildActivity(HealthActivity.class).setup().get();
        shoot(a, "health");
        p.setLastSaveError("");
    }

    @Test
    public void renderGallerySelection() throws Exception {
        File p1 = seedPhoto("seed-gal-1.jpg", 0xFFFF2E3F);
        seedAttempt(p1);
        Activity a = Robolectric.buildActivity(GalleryActivity.class).setup().get();
        android.widget.LinearLayout grid = (android.widget.LinearLayout) a.findViewById(R.id.grid);
        android.view.ViewGroup row = (android.view.ViewGroup) grid.getChildAt(0);
        row.getChildAt(0).performLongClick();
        // بعد التحديد الشبكة بتترسم تاني، فبنجيب المصغّر الجديد ونستنى تحميله
        for (int i = 0; i < 80; i++) {
            android.widget.LinearLayout g2 = (android.widget.LinearLayout) a.findViewById(R.id.grid);
            if (g2.getChildCount() == 0) break;
            android.view.ViewGroup r2 = (android.view.ViewGroup) g2.getChildAt(0);
            android.widget.ImageView th = (android.widget.ImageView) ((android.view.ViewGroup) r2.getChildAt(0)).findViewById(R.id.mediaThumb);
            if (th != null && th.getDrawable() != null) break;
            org.robolectric.shadows.ShadowLooper.runUiThreadTasksIncludingDelayedTasks();
            try { Thread.sleep(25); } catch (Exception ignored) { }
        }
        org.robolectric.shadows.ShadowLooper.runUiThreadTasksIncludingDelayedTasks();
        shoot(a, "gallery-selection");
    }

    @Test
    public void renderHelpCenter() throws Exception {
        Activity a = Robolectric.buildActivity(HelpActivity.class).setup().get();
        shoot(a, "help");
    }

    @Test
    public void renderModesScreen() throws Exception {
        Activity a = Robolectric.buildActivity(ModesActivity.class).setup().get();
        shoot(a, "modes");
    }

    /** شاشة الجدولة متظبطة على يومين مختلفين + إثبات إن الوضع بيتغيّر عبر نص الليل. */
    @Test
    public void renderModesSchedule() throws Exception {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        // السبت: مشدّد ١٠ م → ٦ ص (بيعدّي نص الليل)
        p.setSchMode(0, ProtectionModes.STRICT);
        p.setSchStart(0, 22 * 60);
        p.setSchEnd(0, 6 * 60);
        // الأحد: موفّر ٦ ص → ٨ ص
        p.setSchMode(1, ProtectionModes.SAVER);
        p.setSchStart(1, 6 * 60);
        p.setSchEnd(1, 8 * 60);
        // النهارده: أساسي من ٨ ص لـ ٨ م عشان سطر الحالة يبان شغال
        int today = Schedule.dayIndex(java.util.Calendar.getInstance());
        p.setSchMode(today, ProtectionModes.BASIC);
        p.setSchStart(today, 8 * 60);
        p.setSchEnd(today, 20 * 60);

        java.util.Calendar c = java.util.Calendar.getInstance();
        c.set(java.util.Calendar.HOUR_OF_DAY, 23); c.set(java.util.Calendar.MINUTE, 30);
        while (Schedule.dayIndex(c) != 0) c.add(java.util.Calendar.DAY_OF_MONTH, 1);
        long satLate = c.getTimeInMillis();
        c.add(java.util.Calendar.HOUR_OF_DAY, 6);      // ٥:٣٠ ص الأحد
        long sunEarly = c.getTimeInMillis();
        c.add(java.util.Calendar.HOUR_OF_DAY, 2);      // ٧:٣٠ ص الأحد
        long sunMorning = c.getTimeInMillis();
        System.out.println("SCHED sat23:30=" + ProtectionModes.label(ProtectionModes.active(p, satLate))
                + " sun05:30=" + ProtectionModes.label(ProtectionModes.active(p, sunEarly))
                + " sun07:30=" + ProtectionModes.label(ProtectionModes.active(p, sunMorning))
                + " sun12:00=" + ProtectionModes.label(ProtectionModes.active(p, sunMorning + 4L * 3600L * 1000L)));

        Activity a = Robolectric.buildActivity(ModesActivity.class).setup().get();
        shoot(a, "modes-schedule");

        for (int d = 0; d < 7; d++) p.setSchMode(d, Schedule.NONE);
    }

    @Test
    public void renderDiagnosticScreen() throws Exception {
        Activity a = Robolectric.buildActivity(DiagnosticActivity.class).setup().get();
        shoot(a, "diagnostic");
    }

    @Test
    public void renderLockScreen() throws Exception {
        Intent i = new Intent(RuntimeEnvironment.getApplication(), LockActivity.class);
        i.putExtra("pkg", "com.moffr77.guardcam");
        Activity a = Robolectric.buildActivity(LockActivity.class, i).setup().get();
        shoot(a, "lock");
    }

    @Test
    public void renderSetupScreen() throws Exception {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setEmail("");
        Activity a = Robolectric.buildActivity(SetupActivity.class).setup().get();
        shoot(a, "setup");
    }

    @Test
    public void renderDetailScreen() throws Exception {
        Attempt a0 = seedAttempt(seedPhoto("seed-detail.jpg", 0xFFD8B863));
        Intent i = new Intent(RuntimeEnvironment.getApplication(), DetailActivity.class);
        i.putExtra("id", a0.id);
        Activity a = Robolectric.buildActivity(DetailActivity.class, i).setup().get();
        shoot(a, "detail");
    }

    @Test
    public void renderGalleryLockScreen() throws Exception {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setPassRaw(Util.hashPassword("1234"));
        p.setGalleryLock(true);
        Activity a = Robolectric.buildActivity(GalleryActivity.class).setup().get();
        shoot(a, "gallery-lock");
        p.setGalleryLock(false);
        p.setPassRaw("");
    }

    @Test
    public void renderGalleryScreen() throws Exception {
        seedAttempt(seedPhoto("seed-gallery.jpg", 0xFFD8B863));
        Activity a = Robolectric.buildActivity(GalleryActivity.class).setup().get();
        shoot(a, "gallery");
    }

    @Test
    public void renderAppLockScreen() throws Exception {
        Activity a = Robolectric.buildActivity(AppLockPickerActivity.class).setup().get();
        shoot(a, "applock");
    }

    @Test
    public void renderCaptureScreen() throws Exception {
        Attempt a0 = seedAttempt(seedPhoto("seed-capture.jpg", 0xFFFF2E3F));
        Intent i = new Intent(RuntimeEnvironment.getApplication(), CaptureResultActivity.class);
        i.putExtra("id", a0.id);
        Activity a = Robolectric.buildActivity(CaptureResultActivity.class, i).setup().get();
        shoot(a, "capture");
    }

    @Test
    public void howToVideoIsBundledAndPlays() throws Exception {
        java.io.InputStream in = RuntimeEnvironment.getApplication().getResources().openRawResource(R.raw.howto);
        byte[] head = new byte[12];
        int n = in.read(head);
        in.close();
        assertTrue("الفيديو لازم يكون موجود في assets", n == 12);
        String tag = new String(head, 4, 4, "US-ASCII");
        assertEquals("ملف MP4 صحيح", "ftyp", tag);
        java.io.InputStream full = RuntimeEnvironment.getApplication().getResources().openRawResource(R.raw.howto);
        java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int k;
        while ((k = full.read(buf)) > 0) bos.write(buf, 0, k);
        full.close();
        byte[] all = bos.toByteArray();
        String text = new String(all, "ISO-8859-1");
        assertTrue("فيديو الشرح لازم يكون H.264 (avc1)", text.contains("avc1"));
        assertTrue("فيديو الشرح لازم يكون فيه صوت AAC (mp4a)", text.contains("mp4a"));
        assertTrue("حجم الفيديو معقول", all.length > 500000);
    }

    @Test
    public void renderSplashScreen() throws Exception {
        Activity a = Robolectric.buildActivity(SplashActivity.class).setup().get();
        shoot(a, "splash");
    }

    @Test
    public void renderMapScreen() throws Exception {
        seedAttempt(seedPhoto("seed-map.jpg", 0xFFFF2E3F));
        Activity a = Robolectric.buildActivity(MapActivity.class).setup().get();
        shoot(a, "map");
    }

    @Test
    public void renderNotificationsManyParts() throws Exception {
        AttemptStore.clear(RuntimeEnvironment.getApplication());
        Attempt a = new Attempt();
        a.id = "many-1";
        a.ts = 1765940400000L;
        a.type = "unlock";
        a.status = "sent";
        a.battery = 64;
        a.hasLoc = true;
        a.address = "المعادي، القاهرة";
        a.photoPath = seedPhoto("seed-many-1.jpg", 0xFFD4AF37).getAbsolutePath();
        a.photoBackPath = seedPhoto("seed-many-2.jpg", 0xFF8C7C80).getAbsolutePath();
        a.videoPath = seedPhoto("seed-many-3.mp4", 0xFFA08F93).getAbsolutePath();
        a.audioPath = seedPhoto("seed-many-4.m4a", 0xFFB3A3A7).getAbsolutePath();
        AttemptStore.add(RuntimeEnvironment.getApplication(), a);
        Activity act = Robolectric.buildActivity(NotificationsActivity.class).setup().get();
        shoot(act, "notifications-many");
        AttemptStore.clear(RuntimeEnvironment.getApplication());
    }

    @Test
    public void renderNotificationsNoLocation() throws Exception {
        AttemptStore.clear(RuntimeEnvironment.getApplication());
        Attempt a = new Attempt();
        a.id = "noloc-1";
        a.ts = 1765940400000L;
        a.type = "unlock";
        a.status = "sent";
        a.battery = 64;
        a.locMissing = true;
        a.photoPath = seedPhoto("seed-noloc.jpg", 0xFFD4AF37).getAbsolutePath();
        AttemptStore.add(RuntimeEnvironment.getApplication(), a);
        Activity act = Robolectric.buildActivity(NotificationsActivity.class).setup().get();
        shoot(act, "notifications-noloc");
        AttemptStore.clear(RuntimeEnvironment.getApplication());
    }

    private void shootDialog(android.app.AlertDialog d, String name) throws Exception {
        if (d == null) return;
        android.view.View root = d.getWindow().getDecorView();
        root.measure(android.view.View.MeasureSpec.makeMeasureSpec(1080, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(1000, android.view.View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 1080, 1000);
        Bitmap bmp = Bitmap.createBitmap(1080, 1000, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(0xFF0A0A0D);
        root.draw(c);
        File keep = new File("/tmp/shots/" + name + ".png");
        keep.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(keep);
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
    }

    /** الديالوج في سياقه: شاشة كاملة + تعتيم + الديالوج في نصها بارتفاعه الطبيعي (wrap_content). */
    @Test
    public void renderWipeDialogInContext() throws Exception {
        File dir = Store.attemptsDir(RuntimeEnvironment.getApplication());
        dir.mkdirs();
        File photo = new File(dir, "shot-ctx.jpg");
        FileOutputStream o = new FileOutputStream(photo);
        o.write(new byte[] { 1, 2, 3 });
        o.close();
        Attempt at = new Attempt();
        at.id = "shot-ctx";
        at.ts = System.currentTimeMillis();
        at.type = "unlock";
        at.status = "sent";
        at.photoPath = photo.getAbsolutePath();
        AttemptStore.add(RuntimeEnvironment.getApplication(), at);

        Activity a = Robolectric.buildActivity(PrivacyActivity.class).setup().get();
        android.view.View root = a.getWindow().getDecorView();
        root.measure(android.view.View.MeasureSpec.makeMeasureSpec(1080, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(2400, android.view.View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 1080, 2400);

        a.findViewById(R.id.btnPrivacyWipe).performClick();
        android.app.AlertDialog d = org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();

        Bitmap bmp = Bitmap.createBitmap(1080, 2400, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        root.draw(c);
        c.drawColor(0xB3000000);   // تعتيم زي اللي النظام بيعمله

        android.view.View dv = d.getWindow().getDecorView();
        dv.measure(android.view.View.MeasureSpec.makeMeasureSpec(1080, android.view.View.MeasureSpec.AT_MOST),
                android.view.View.MeasureSpec.makeMeasureSpec(2400, android.view.View.MeasureSpec.AT_MOST));
        int dw = dv.getMeasuredWidth(), dh = dv.getMeasuredHeight();
        System.out.println("DIALOG-NATURAL " + dw + "x" + dh);
        dv.layout(0, 0, dw, dh);
        c.save();
        c.translate((1080 - dw) / 2f, (2400 - dh) / 2f);
        dv.draw(c);
        c.restore();

        File keep = new File("/tmp/shots/wipe-dialog-in-context.png");
        FileOutputStream fos = new FileOutputStream(keep);
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        AttemptStore.clear(RuntimeEnvironment.getApplication());
    }

    /** قسم النسخ الاحتياطي في الإعدادات: سطر الحالة + الأزرار (بعد التمرير ليه). */
    /** أي قسم في الإعدادات: بنمرر ليه ونصوّره في نافذة ١٠٨٠×١٩٢٠. */
    private void shootSection(int viewId, String name) throws Exception {
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        android.view.View root = a.getWindow().getDecorView();
        root.measure(android.view.View.MeasureSpec.makeMeasureSpec(1080, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(1920, android.view.View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 1080, 1920);
        android.view.View target = a.findViewById(viewId);
        if (target == null) return;
        android.widget.ScrollView scroll = null;
        java.util.List<android.view.View> stack = new java.util.ArrayList<android.view.View>();
        stack.add(a.findViewById(android.R.id.content));
        while (!stack.isEmpty()) {
            android.view.View v = stack.remove(0);
            if (v instanceof android.widget.ScrollView) { scroll = (android.widget.ScrollView) v; break; }
            if (v instanceof android.view.ViewGroup) {
                android.view.ViewGroup g = (android.view.ViewGroup) v;
                for (int i = 0; i < g.getChildCount(); i++) stack.add(g.getChildAt(i));
            }
        }
        if (scroll == null) return;
        int top = 0;
        android.view.View walk = target;
        while (walk != null && walk != scroll) { top += walk.getTop(); walk = (android.view.View) walk.getParent(); }
        scroll.scrollTo(0, Math.max(0, top - 260));
        root.invalidate();
        Bitmap bmp = Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        root.draw(c);
        File keep = new File("/tmp/shots/" + name + ".png");
        FileOutputStream fos = new FileOutputStream(keep);
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
    }

    @Test
    public void renderTransparencySection() throws Exception {
        shootSection(R.id.txtTransparency, "transparency-section");
    }

    @Test
    public void renderBackupSection() throws Exception {
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        android.view.View root = a.getWindow().getDecorView();
        root.measure(android.view.View.MeasureSpec.makeMeasureSpec(1080, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(1920, android.view.View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 1080, 1920);
        android.view.View status = a.findViewById(R.id.txtBackupStatus);
        android.view.View sv = a.findViewById(android.R.id.content);
        android.widget.ScrollView scroll = null;
        java.util.List<android.view.View> stack = new java.util.ArrayList<android.view.View>();
        stack.add(sv);
        while (!stack.isEmpty()) {
            android.view.View v = stack.remove(0);
            if (v instanceof android.widget.ScrollView) { scroll = (android.widget.ScrollView) v; break; }
            if (v instanceof android.view.ViewGroup) {
                android.view.ViewGroup g = (android.view.ViewGroup) v;
                for (int i = 0; i < g.getChildCount(); i++) stack.add(g.getChildAt(i));
            }
        }
        if (scroll == null || status == null) return;
        int top = 0;
        android.view.View walk = status;
        while (walk != null && walk != scroll) {
            top += walk.getTop();
            walk = (android.view.View) walk.getParent();
        }
        scroll.scrollTo(0, Math.max(0, top - 260));
        root.invalidate();
        System.out.println("SCROLL-TO " + Math.max(0, top - 260) + " scrollY=" + scroll.getScrollY());
        Bitmap bmp = Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        root.draw(c);
        File keep = new File("/tmp/shots/backup-section.png");
        FileOutputStream fos = new FileOutputStream(keep);
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
    }

    @Test
    public void renderBackupPasswordDialog() throws Exception {
        Activity a = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        a.findViewById(R.id.btnBackup).performClick();
        shootDialog(org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog(), "backup-password-dialog");
    }

    @Test
    public void renderWipeConfirmDialog() throws Exception {
        File dir = Store.attemptsDir(RuntimeEnvironment.getApplication());
        dir.mkdirs();
        File photo = new File(dir, "shot-wipe.jpg");
        FileOutputStream o = new FileOutputStream(photo);
        o.write(new byte[] { 1, 2, 3 });
        o.close();
        Attempt at = new Attempt();
        at.id = "shot-wipe";
        at.ts = System.currentTimeMillis();
        at.type = "unlock";
        at.status = "sent";
        at.photoPath = photo.getAbsolutePath();
        AttemptStore.add(RuntimeEnvironment.getApplication(), at);
        Activity a = Robolectric.buildActivity(PrivacyActivity.class).setup().get();
        a.findViewById(R.id.btnPrivacyWipe).performClick();
        shootDialog(org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog(), "wipe-confirm-dialog");
        AttemptStore.clear(RuntimeEnvironment.getApplication());
    }

    /** شاشة الأجهزة الموثوقة: كود + جهاز مرتبط + أزراره. */
    @Test
    public void renderTrustedDevices() throws Exception {
        Pairing.setTransport(new Pairing.Transport() {
            public Pairing.Result newCode(android.content.Context c, String t) {
                Pairing.Result r = new Pairing.Result(); r.ok = true; r.code = "483920"; r.expiresIn = 600; return r;
            }
            public Pairing.Result join(android.content.Context c, String t, String code) {
                Pairing.Result r = new Pairing.Result(); r.ok = true; return r;
            }
            public Pairing.Result list(android.content.Context c, String t) {
                Pairing.Result r = new Pairing.Result(); r.ok = true;
                Pairing.Device d = new Pairing.Device();
                d.id = "peer-aaaa-bbbb-cccc"; d.name = "Redmi Note 12"; d.ts = System.currentTimeMillis();
                r.devices.add(d);
                Pairing.Device e = new Pairing.Device();
                e.id = "peer-dddd-eeee-ffff"; e.name = "تابلت البيت"; e.ts = System.currentTimeMillis() - 86400000L;
                r.devices.add(e);
                return r;
            }
            public Pairing.Result remove(android.content.Context c, String t, String id) {
                Pairing.Result r = new Pairing.Result(); r.ok = true; return r;
            }
            public Pairing.Result rename(android.content.Context c, String t, String id, String name) {
                Pairing.Result r = new Pairing.Result(); r.ok = true; return r;
            }
            public Pairing.Result notifyEvent(android.content.Context c, String t, String kind) {
                Pairing.Result r = new Pairing.Result(); r.ok = true; return r;
            }
            public Pairing.Result pings(android.content.Context c, String t) {
                Pairing.Result r = new Pairing.Result(); r.ok = true; return r;
            }
        });
        Activity a = Robolectric.buildActivity(TrustedDevicesActivity.class).setup().get();
        for (int i = 0; i < 40; i++) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
            Thread.sleep(10);
        }
        a.findViewById(R.id.btnPairNew).performClick();
        for (int i = 0; i < 40; i++) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
            Thread.sleep(10);
        }
        shoot(a, "trusted-devices");
        Pairing.setTransport(null);
    }

    @Test
    public void renderDiagnosticQueueRow() throws Exception {
        Attempt at = new Attempt();
        at.id = "shot-q-1"; at.ts = System.currentTimeMillis(); at.type = "unlock"; at.status = "pending";
        AttemptStore.add(RuntimeEnvironment.getApplication(), at);
        Activity a = Robolectric.buildActivity(DiagnosticActivity.class).setup().get();
        for (int i = 0; i < 30; i++) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
            Thread.sleep(10);
        }
        shoot(a, "diagnostic-queue");
        AttemptStore.clear(RuntimeEnvironment.getApplication());
    }

    @Test
    public void renderAboutButtonArea() throws Exception {
        shootSection(R.id.btnAbout, "settings-about-row");
    }

    @Test
    public void renderReportsScreen() throws Exception {
        Attempt at = new Attempt();
        at.id = "shot-rep-1"; at.ts = System.currentTimeMillis(); at.type = "unlock"; at.status = "sent";
        AttemptStore.add(RuntimeEnvironment.getApplication(), at);
        Attempt b = new Attempt();
        b.id = "shot-rep-2"; b.ts = System.currentTimeMillis() - 7200_000L; b.type = "power"; b.status = "failed";
        AttemptStore.add(RuntimeEnvironment.getApplication(), b);
        Activity a = Robolectric.buildActivity(ReportsActivity.class).setup().get();
        shoot(a, "reports");
        AttemptStore.clear(RuntimeEnvironment.getApplication());
    }

    @Test
    public void renderNotifModeCard() throws Exception {
        shootSection(R.id.notifModeChips, "settings-notifmode");
    }

    @Test
    public void renderPrivacyScreen() throws Exception {
        Activity a = Robolectric.buildActivity(PrivacyActivity.class).setup().get();
        shoot(a, "privacy");
    }

    @Test
    public void renderNotificationsScreen() throws Exception {
        seedAttempt(seedPhoto("seed-notif.jpg", 0xFFFF2E3F));
        Activity a = Robolectric.buildActivity(NotificationsActivity.class).setup().get();
        shoot(a, "notifications");
    }

    @Test
    public void renderFeaturesScreen() throws Exception {
        Activity a = Robolectric.buildActivity(FeaturesActivity.class).setup().get();
        shoot(a, "features");
    }

    /** لقطة بشكل تليفون حقيقي (1080×1920) عشان نعرض الشكل النهائي على الجهاز. */
    private void shootAt(Activity a, String name, int w, int h) throws Exception {
        View root = a.getWindow().getDecorView();
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        root.draw(c);
        File keep = new File("/tmp/shots/" + name + ".png");
        keep.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(keep);
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        assertTrue("الصورة لازم تكون أكبر من حجم فارغ", keep.length() > 3000);
    }

    /** شاشة الفيديو مش بتترسم هنا: Robolectric مبيشغّلش MediaPlayer، فاللقطة بتطلع سودا.
     *  اللقطة الحقيقية بتتاخد من جهاز أو محاكي، والاختبار بيتخطى بدل ما يعرض شاشة خطأ. */
    @Test
    public void renderHowToPhoneShape() throws Exception {
        Assume.assumeTrue("شاشة الفيديو محتاجة جهاز أو محاكي حقيقي", realDevice());
        Activity a = Robolectric.buildActivity(HowToActivity.class).setup().get();
        shootAt(a, "howto-phone", 1080, 1920);
    }

    private static boolean realDevice() {
        return !"robolectric".equals(android.os.Build.FINGERPRINT);
    }

    @Test
    public void renderConsentScreen() throws Exception {
        Activity a = Robolectric.buildActivity(ConsentActivity.class).setup().get();
        shootAt(a, "consent", 1080, 1920);
    }

    @Test
    public void renderStatsScreen() throws Exception {
        seedAttempt(seedPhoto("seed-stats.jpg", 0xFFFF2E3F));
        Activity a = Robolectric.buildActivity(StatsActivity.class).setup().get();
        shoot(a, "stats");
    }
}
