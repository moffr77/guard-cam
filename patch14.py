import io

# ---------- A) Arabic status label in the shared summary
p = 'app/src/main/java/com/moffr77/guardcam/AttemptFilter.java'
s = io.open(p, encoding='utf-8').read()
if 'statusLabel' not in s:
    s = s.replace('''        sb.append("الحالة: ").append(a.status).append('\\n');''',
                  '''        sb.append("الحالة: ").append(statusLabel(a.status)).append('\\n');''', 1)
    s = s.replace('''    public static String dateText(long ts) {''',
                  '''    /** حالة الإرسال بالعربي — ممنوع أي نص إنجليزي يظهر للمستخدم. */
    public static String statusLabel(String status) {
        if ("sent".equals(status)) return "اتبعت";
        if ("sms".equals(status)) return "اتبعت برسالة SMS";
        if ("failed".equals(status)) return "في الانتظار (هيعيد المحاولة)";
        if ("pending".equals(status)) return "لسه مااتبعتش";
        return "غير معروفة";
    }

    public static String dateText(long ts) {''', 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('filter ok')

# ---------- B) bulk save photos to gallery in settings storage card
p = 'app/src/main/res/layout/activity_settings.xml'
s = io.open(p, encoding='utf-8').read()
if 'btnSaveAllPhotos' not in s:
    old = '''            <Button
                android:id="@+id/btnExportCsv"'''
    new = '''            <Button
                android:id="@+id/btnSaveAllPhotos"
                android:layout_width="match_parent"
                android:layout_height="48dp"
                android:layout_marginTop="10dp"
                android:background="@drawable/btn_dark"
                android:stateListAnimator="@null"
                android:text="حفظ كل الصور في المعرض"
                android:textColor="@color/accent"
                android:textSize="14sp" />

            <Button
                android:id="@+id/btnExportCsv"'''
    assert old in s
    s = s.replace(old, new, 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('layout ok')

p = 'app/src/main/java/com/moffr77/guardcam/SettingsActivity.java'
s = io.open(p, encoding='utf-8').read()
if 'btnSaveAllPhotos' not in s:
    old = '''        findViewById(R.id.btnExportCsv).setOnClickListener(new View.OnClickListener() {'''
    new = '''        findViewById(R.id.btnSaveAllPhotos).setOnClickListener(new View.OnClickListener() {
            public void onClick(final View v) {
                v.setEnabled(false);
                Toast.makeText(SettingsActivity.this, "بنسخ الصور للمعرض…", Toast.LENGTH_SHORT).show();
                new Thread(new Runnable() {
                    public void run() {
                        final int[] res = saveAllPhotos(SettingsActivity.this);
                        runOnUiThread(new Runnable() {
                            public void run() {
                                v.setEnabled(true);
                                Toast.makeText(SettingsActivity.this,
                                        res[0] == 0 ? "مفيش صور تتحفظ" : ("اتحفظ " + res[0] + " صورة" + (res[1] > 0 ? " • فشل " + res[1] : "")),
                                        Toast.LENGTH_LONG).show();
                            }
                        });
                    }
                }).start();
            }
        });

        findViewById(R.id.btnExportCsv).setOnClickListener(new View.OnClickListener() {'''
    assert old in s
    s = s.replace(old, new, 1)

    helper = '''    /** بيحفظ كل صور الأحداث في معرض الجهاز. بيرجع {نجح، فشل}. */
    public static int[] saveAllPhotos(android.content.Context c) {
        int ok = 0, bad = 0;
        try {
            for (Attempt a : AttemptStore.load(c)) {
                ok += saveOne(c, a.photoPath) ? 1 : 0;
                ok += saveOne(c, a.photoBackPath) ? 1 : 0;
                if (a.photoPath != null && a.photoPath.length() > 0 && !new File(a.photoPath).exists()) bad++;
            }
        } catch (Throwable t) { }
        return new int[] { ok, bad };
    }

    private static boolean saveOne(android.content.Context c, String path) {
        try {
            if (path == null || path.length() == 0) return false;
            File f = new File(path);
            if (!f.exists() || f.length() == 0) return false;
            return MediaSaver.save(c, f);
        } catch (Throwable t) {
            return false;
        }
    }

    /** التخزين: تنظيف تلقائي + تنظيف الآن + تصدير نسخة احتياطية. */'''
    s = s.replace('    /** التخزين: تنظيف تلقائي + تنظيف الآن + تصدير نسخة احتياطية. */', helper, 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('settings ok')
