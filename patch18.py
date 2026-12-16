import io

# ---------- A) auto weekly backup rule + hook on app open
p = 'app/src/main/java/com/moffr77/guardcam/Backup.java'
s = io.open(p, encoding='utf-8').read()
if 'shouldAutoBackup' not in s:
    s = s.replace('''    /** استرجاع: بيقرا events.json''', '''    public static final long AUTO_EVERY_MS = 7L * 24L * 60L * 60L * 1000L;

    /** نسخة تلقائية كل أسبوع، بس لو فيه أحداث ومعملهاش قبل كده. */
    public static boolean shouldAutoBackup(Prefs p, int events, long now) {
        if (events <= 0) return false;
        long last = p.lastBackupAt();
        return last <= 0L || now - last > AUTO_EVERY_MS;
    }

    /** بيرجع أحدث ملف نسخة احتياطية موجود، أو null. */
    public static File latest(Context c) {
        try {
            File dir = Store.attemptsDir(c);
            File[] files = dir.listFiles();
            if (files == null) return null;
            File best = null;
            for (File f : files) {
                if (f == null || !f.isFile()) continue;
                String n = f.getName();
                if (!n.startsWith("guardcam-backup-") || !n.endsWith(".zip")) continue;
                if (best == null || f.lastModified() > best.lastModified()) best = f;
            }
            return best;
        } catch (Throwable t) {
            return null;
        }
    }

    /** استرجاع: بيقرا events.json''', 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('backup ok')

p = 'app/src/main/java/com/moffr77/guardcam/MainActivity.java'
s = io.open(p, encoding='utf-8').read()
old = '''        // محاولة إرسال أي حدث معلّق أول ما المستخدم يفتح التطبيق
        new Thread(new Runnable() {
            public void run() { try { Queue.drain(MainActivity.this); } catch (Throwable t) { } }
        }).start();'''
new = old + '''

        // نسخة احتياطية تلقائية كل أسبوع (في الخلفية)
        new Thread(new Runnable() {
            public void run() {
                try {
                    Prefs q = new Prefs(MainActivity.this);
                    int n = AttemptStore.load(MainActivity.this).size();
                    if (Backup.shouldAutoBackup(q, n, System.currentTimeMillis())) Backup.create(MainActivity.this);
                } catch (Throwable t) { }
            }
        }).start();'''
assert old in s
s = s.replace(old, new, 1)
io.open(p, 'w', encoding='utf-8').write(s)
print('main ok')

# ---------- B) remove dead saveOne
p = 'app/src/main/java/com/moffr77/guardcam/SettingsActivity.java'
s = io.open(p, encoding='utf-8').read()
old = '''    private static boolean saveOne(android.content.Context c, String path) {
        try {
            if (path == null || path.length() == 0) return false;
            File f = new File(path);
            if (!f.exists() || f.length() == 0) return false;
            return MediaSaver.save(c, f);
        } catch (Throwable t) {
            return false;
        }
    }

'''
if old in s:
    s = s.replace(old, '', 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('dead code removed')

# ---------- C) share latest backup button
p = 'app/src/main/res/layout/activity_settings.xml'
s = io.open(p, encoding='utf-8').read()
if 'btnShareBackup' not in s:
    old = '''            <Button
                android:id="@+id/btnRestore"'''
    new = '''            <Button
                android:id="@+id/btnShareBackup"
                android:layout_width="match_parent"
                android:layout_height="48dp"
                android:layout_marginTop="10dp"
                android:background="@drawable/btn_dark"
                android:stateListAnimator="@null"
                android:text="مشاركة آخر نسخة احتياطية"
                android:textColor="@color/accent"
                android:textSize="14sp" />

            <Button
                android:id="@+id/btnRestore"'''
    assert old in s
    s = s.replace(old, new, 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('layout ok')

p = 'app/src/main/java/com/moffr77/guardcam/SettingsActivity.java'
s = io.open(p, encoding='utf-8').read()
if 'btnShareBackup' not in s:
    old = '''        findViewById(R.id.btnRestore).setOnClickListener(new View.OnClickListener() {'''
    new = '''        findViewById(R.id.btnShareBackup).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                File zip = Backup.latest(SettingsActivity.this);
                if (zip == null) {
                    Toast.makeText(SettingsActivity.this, "مفيش نسخة احتياطية بعد — اعمل تصدير الأول", Toast.LENGTH_LONG).show();
                    return;
                }
                try {
                    Intent i = new Intent(Intent.ACTION_SEND);
                    i.setType("application/zip");
                    i.putExtra(Intent.EXTRA_STREAM, MediaProvider.uriFor(zip));
                    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(Intent.createChooser(i, "ابعت النسخة الاحتياطية"));
                } catch (Throwable t) {
                    Toast.makeText(SettingsActivity.this, "مفيش تطبيق يقدر يستقبل الملف", Toast.LENGTH_LONG).show();
                }
            }
        });

        findViewById(R.id.btnRestore).setOnClickListener(new View.OnClickListener() {'''
    assert old in s
    s = s.replace(old, new, 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('settings ok')
