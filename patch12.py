import io

# ---------- Prefs: last backup time
p = 'app/src/main/java/com/moffr77/guardcam/Prefs.java'
s = io.open(p, encoding='utf-8').read()
if 'lastBackupAt' not in s:
    s = s.replace('''    /** قفل التطبيق نفسه بكلمة المرور عند فتحه. */''',
                  '''    /** وقت آخر نسخة احتياطية ناجحة. */
    public long lastBackupAt() { return sp.getLong("lastBackupAt", 0L); }
    public void setLastBackupAt(long v) { sp.edit().putLong("lastBackupAt", v).apply(); }

    /** قفل التطبيق نفسه بكلمة المرور عند فتحه. */''', 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('prefs ok')

# ---------- Cleanup: orphan files
p = 'app/src/main/java/com/moffr77/guardcam/Cleanup.java'
s = io.open(p, encoding='utf-8').read()
if 'deleteOrphans' not in s:
    s = s.replace('''    public static int[] runNow(Context c, int days, int max) {
        deleteOldBackups(c);''',
                  '''    public static int[] runNow(Context c, int days, int max) {
        deleteOldBackups(c);
        deleteOrphans(c);''', 1)
    s = s.replace('''    /** بيمسح ملفات النسخ الاحتياطية اللي عدّت ٧ أيام عشان مكلّفش مساحة. */''',
                  '''    /** ملفات في مجلد التطبيق مش مرتبطة بأي حدث (باقي حذف ناقص أو كراش) بتتشال بعد يوم. */
    static int deleteOrphans(Context c) {
        int n = 0;
        try {
            java.util.Set<String> used = new java.util.HashSet<String>();
            for (Attempt a : AttemptStore.load(c)) {
                addName(used, a.photoPath);
                addName(used, a.photoBackPath);
                addName(used, a.videoPath);
                addName(used, a.audioPath);
            }
            File dir = Store.attemptsDir(c);
            File[] files = dir.listFiles();
            if (files == null) return 0;
            long cutoff = System.currentTimeMillis() - 24L * 60L * 60L * 1000L;
            for (File f : files) {
                if (f == null || !f.isFile()) continue;
                String name = f.getName();
                if (name.endsWith(".json") || name.endsWith(".zip")) continue;
                if (used.contains(name)) continue;
                if (f.lastModified() > cutoff) continue;
                if (f.delete()) n++;
            }
        } catch (Throwable t) { }
        return n;
    }

    private static void addName(java.util.Set<String> set, String path) {
        try {
            if (path == null || path.length() == 0) return;
            set.add(new File(path).getName());
        } catch (Throwable t) { }
    }

    /** بيمسح ملفات النسخ الاحتياطية اللي عدّت ٧ أيام عشان مكلّفش مساحة. */''', 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('cleanup ok')

# ---------- Backup: record the time
p = 'app/src/main/java/com/moffr77/guardcam/Backup.java'
s = io.open(p, encoding='utf-8').read()
if 'setLastBackupAt' not in s:
    s = s.replace('''        } finally {
            zip.close();
        }
        return out;''', '''        } finally {
            zip.close();
        }
        try { new Prefs(c).setLastBackupAt(System.currentTimeMillis()); } catch (Throwable t) { }
        return out;''', 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('backup ok')

# ---------- settings layout: storage info line
p = 'app/src/main/res/layout/activity_settings.xml'
s = io.open(p, encoding='utf-8').read()
if 'txtStorageInfo' not in s:
    old = '''            <LinearLayout
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:gravity="center_vertical"
                android:orientation="horizontal">

                <LinearLayout
                    android:layout_width="0dp"
                    android:layout_height="wrap_content"
                    android:layout_weight="1"
                    android:orientation="vertical">

                    <TextView
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:gravity="right"
                        android:text="تنظيف تلقائي للأحداث القديمة"'''
    new = '''            <TextView
                android:id="@+id/txtStorageInfo"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:gravity="right"
                android:lineSpacingExtra="3dp"
                android:textColor="@color/text_secondary"
                android:textSize="12sp" />

''' + old
    assert old in s
    s = s.replace(old, new, 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('layout ok')

# ---------- SettingsActivity: fill the info line
p = 'app/src/main/java/com/moffr77/guardcam/SettingsActivity.java'
s = io.open(p, encoding='utf-8').read()
if 'refreshStorageInfo' not in s:
    s = s.replace('''        refreshPause();''', '''        refreshPause();
        refreshStorageInfo();''', 1)
    helper = '''    /** سطر معلومات التخزين: الحجم، آخر نسخة احتياطية، آخر إرسال ناجح. */
    private void refreshStorageInfo() {
        try {
            TextView t = (TextView) findViewById(R.id.txtStorageInfo);
            if (t == null) return;
            Prefs p = new Prefs(this);
            List<Attempt> list = AttemptStore.load(this);
            long bytes = 0L, lastSent = 0L;
            for (Attempt a : list) {
                bytes += size(a.photoPath) + size(a.photoBackPath) + size(a.videoPath) + size(a.audioPath);
                if (("sent".equals(a.status) || "sms".equals(a.status)) && a.ts > lastSent) lastSent = a.ts;
            }
            String backup = p.lastBackupAt() > 0
                    ? new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.US).format(new java.util.Date(p.lastBackupAt()))
                    : "مفيش نسخة احتياطية بعد";
            String sent = lastSent > 0
                    ? new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.US).format(new java.util.Date(lastSent))
                    : "مفيش إرسال ناجح بعد";
            t.setText(list.size() + " حدث • " + String.format(java.util.Locale.US, "%.1f", bytes / (1024.0 * 1024.0))
                    + " ميجابايت\\nآخر نسخة احتياطية: " + backup + "\\nآخر إرسال ناجح: " + sent);
        } catch (Throwable t) { }
    }

    private static long size(String path) {
        try {
            if (path == null || path.length() == 0) return 0L;
            File f = new File(path);
            return f.exists() ? f.length() : 0L;
        } catch (Throwable t) { return 0L; }
    }

    private void refreshPause() {'''
    s = s.replace('    private void refreshPause() {', helper, 1)
    if 'import java.util.List;' not in s:
        s = s.replace('import java.io.File;', 'import java.io.File;\nimport java.util.List;', 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('settings ok')
