import io

# ---------- LockActivity: gate attempts don't capture; temporary lockout after 3 tries
p = 'app/src/main/java/com/moffr77/guardcam/LockActivity.java'
s = io.open(p, encoding='utf-8').read()
old = '''                } else {
                    Toast.makeText(LockActivity.this, "كلمة المرور غير صحيحة", Toast.LENGTH_SHORT).show();
                    pass.setText("");
                    onWrongPassword();
                }'''
new = '''                } else {
                    pass.setText("");
                    if (gate) {
                        // محاولة فتح التطبيق نفسه: مفيش تصوير ولا إرسال — بس عدّاد وقفل مؤقت
                        gateFails++;
                        if (gateFails >= 3) {
                            lockUntil = System.currentTimeMillis() + 30000L;
                            gateFails = 0;
                            Toast.makeText(LockActivity.this, "٣ محاولات غلط — استنى ٣٠ ثانية", Toast.LENGTH_LONG).show();
                            lockBtnFor(30000L);
                        } else {
                            Toast.makeText(LockActivity.this, "كلمة المرور غير صحيحة — فاضل "
                                    + (3 - gateFails) + " محاولة", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Toast.makeText(LockActivity.this, "كلمة المرور غير صحيحة", Toast.LENGTH_SHORT).show();
                        onWrongPassword();
                    }
                }'''
assert old in s
s = s.replace(old, new, 1)

# fields + helper
s = s.replace('    private TextView shotMsg;', '    private TextView shotMsg;\n    private int gateFails = 0;\n    private long lockUntil = 0L;', 1)
helper = '''    /** قفل زر الفتح مؤقتًا بعد محاولات غلط متكررة. */
    private void lockBtnFor(final long ms) {
        try {
            final View b = findViewById(R.id.btnUnlock);
            if (b == null) return;
            b.setEnabled(false);
            b.postDelayed(new Runnable() {
                public void run() {
                    try { b.setEnabled(true); } catch (Throwable t) { }
                }
            }, ms);
        } catch (Throwable t) { }
    }

    /** تصوير + عرض الصورة ٤ ثواني + حفظ وإرسال في نفس مسار صور الاختراق. */'''
s = s.replace('    /** تصوير + عرض الصورة ٤ ثواني + حفظ وإرسال في نفس مسار صور الاختراق. */', helper, 1)
io.open(p, 'w', encoding='utf-8').write(s)
print('lock ok')

# ---------- saveAllPhotos: count each missing file
p = 'app/src/main/java/com/moffr77/guardcam/SettingsActivity.java'
s = io.open(p, encoding='utf-8').read()
old = '''            for (Attempt a : AttemptStore.load(c)) {
                ok += saveOne(c, a.photoPath) ? 1 : 0;
                ok += saveOne(c, a.photoBackPath) ? 1 : 0;
                if (a.photoPath != null && a.photoPath.length() > 0 && !new File(a.photoPath).exists()) bad++;
            }'''
new = '''            for (Attempt a : AttemptStore.load(c)) {
                int[] r1 = saveOneCounted(c, a.photoPath);
                ok += r1[0];
                bad += r1[1];
                int[] r2 = saveOneCounted(c, a.photoBackPath);
                ok += r2[0];
                bad += r2[1];
            }'''
assert old in s
s = s.replace(old, new, 1)
helper2 = '''    /** بيرجع {اتحفظ، فشل} لملف واحد. */
    private static int[] saveOneCounted(android.content.Context c, String path) {
        try {
            if (path == null || path.length() == 0) return new int[] { 0, 0 };
            File f = new File(path);
            if (!f.exists() || f.length() == 0) return new int[] { 0, 1 };
            return new int[] { MediaSaver.save(c, f) ? 1 : 0, 0 };
        } catch (Throwable t) {
            return new int[] { 0, 1 };
        }
    }

    private static boolean saveOne(android.content.Context c, String path) {'''
s = s.replace('    private static boolean saveOne(android.content.Context c, String path) {', helper2, 1)
io.open(p, 'w', encoding='utf-8').write(s)
print('settings ok')
