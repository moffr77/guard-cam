import io

# ---------- A) Cleanup: delete stale backup ZIPs
p = 'app/src/main/java/com/moffr77/guardcam/Cleanup.java'
s = io.open(p, encoding='utf-8').read()
if 'BACKUP_KEEP_MS' not in s:
    s = s.replace('''    public static final long KEEP_UNSENT_MS = 7L * 24L * 60L * 60L * 1000L;''',
                  '''    public static final long KEEP_UNSENT_MS = 7L * 24L * 60L * 60L * 1000L;
    /** ملفات النسخ الاحتياطية القديمة بتتشال بعد ٧ أيام. */
    public static final long BACKUP_KEEP_MS = 7L * 24L * 60L * 60L * 1000L;''', 1)
    s = s.replace('''    public static int[] runNow(Context c, int days, int max) {
        List<Attempt> list = AttemptStore.load(c);''',
                  '''    public static int[] runNow(Context c, int days, int max) {
        deleteOldBackups(c);
        List<Attempt> list = AttemptStore.load(c);''', 1)
    s = s.replace('''    static long sizeOf(Attempt a) {''',
                  '''    /** بيمسح ملفات النسخ الاحتياطية اللي عدّت ٧ أيام عشان مكلّفش مساحة. */
    static int deleteOldBackups(Context c) {
        int n = 0;
        try {
            File dir = Store.attemptsDir(c);
            File[] files = dir.listFiles();
            if (files == null) return 0;
            long cutoff = System.currentTimeMillis() - BACKUP_KEEP_MS;
            for (File f : files) {
                if (f == null || !f.isFile()) continue;
                String name = f.getName();
                if (!name.startsWith("guardcam-backup-") || !name.endsWith(".zip")) continue;
                if (f.lastModified() < cutoff && f.delete()) n++;
            }
        } catch (Throwable t) { }
        return n;
    }

    static long sizeOf(Attempt a) {''', 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('cleanup ok')

# ---------- B) DetailActivity: delete-photo button in the layout
p = 'app/src/main/res/layout/activity_detail.xml'
s = io.open(p, encoding='utf-8').read()
if 'btnDeletePhoto' not in s:
    old = '''                <Button
                    android:id="@+id/btnSharePhoto"
                    android:layout_width="0dp"
                    android:layout_height="48dp"
                    android:layout_marginStart="5dp"
                    android:layout_weight="1"
                    android:background="@drawable/btn_outline"
                    android:stateListAnimator="@null"
                    android:text="مشاركة"
                    android:textColor="@color/accent"
                    android:textSize="13sp" />'''
    new = old + '''

                <Button
                    android:id="@+id/btnDeletePhoto"
                    android:layout_width="0dp"
                    android:layout_height="48dp"
                    android:layout_marginStart="5dp"
                    android:layout_weight="1"
                    android:background="@drawable/btn_dark"
                    android:stateListAnimator="@null"
                    android:text="حذف الصورة"
                    android:textColor="@color/red"
                    android:textSize="13sp" />'''
    assert old in s
    s = s.replace(old, new, 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('detail layout ok')

# ---------- B) DetailActivity: wire it
p = 'app/src/main/java/com/moffr77/guardcam/DetailActivity.java'
s = io.open(p, encoding='utf-8').read()
if 'btnDeletePhoto' not in s:
    old = '''        btnDelete.setOnClickListener(new View.OnClickListener() {'''
    new = '''        Button btnDeletePhoto = (Button) findViewById(R.id.btnDeletePhoto);
        if (btnDeletePhoto != null) {
            btnDeletePhoto.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    new android.app.AlertDialog.Builder(DetailActivity.this)
                            .setTitle("حذف الصور؟")
                            .setMessage("هتتمسح صور الحدث من الجهاز، والحدث نفسه هيفضل في السجل.")
                            .setPositiveButton("احذف", new android.content.DialogInterface.OnClickListener() {
                                public void onClick(android.content.DialogInterface d, int w) {
                                    AttemptStore.deleteFiles(attempt);
                                    attempt.photoPath = "";
                                    attempt.photoBackPath = "";
                                    AttemptStore.update(DetailActivity.this, attempt);
                                    android.widget.Toast.makeText(DetailActivity.this, "اتمسحت الصور", android.widget.Toast.LENGTH_SHORT).show();
                                    recreate();
                                }
                            })
                            .setNegativeButton("إلغاء", null)
                            .show();
                }
            });
        }

        btnDelete.setOnClickListener(new View.OnClickListener() {'''
    assert old in s
    s = s.replace(old, new, 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('detail code ok')
