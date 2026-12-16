import io, os, sys
os.chdir('/home/sandbox/guardcam')
B = 'app/src/main/java/com/moffr77/guardcam/'

def rd(p): return io.open(p, encoding='utf-8').read()
def wr(p, s): io.open(p, 'w', encoding='utf-8').write(s)
def sub1(s, old, new, label):
    if old not in s: print('MISS', label); sys.exit(1)
    if s.count(old) != 1: print('DUP', label); sys.exit(1)
    print('ok', label); return s.replace(old, new)

# 1) AutoCheck.lastVersion — آخر إصدار اتعمل عليه فحص
p = B + 'AutoCheck.java'; s = rd(p)
if 'lastVersion' not in s:
    s = sub1(s, '    private static void add(List<Item> list, String name, boolean ok, String detail) {',
'''    /** آخر إصدار اتسجل في نتيجة الفحص المحفوظة (فاضي لو مفيش). */
    public static String lastVersion(Context c) {
        List<Item> items = last(c);
        for (int i = 0; i < items.size(); i++) {
            Item it = items.get(i);
            if (it != null && "إصدار التطبيق".equals(it.name)) {
                String d = it.detail == null ? "" : it.detail;
                int sp = d.indexOf(' ');
                return sp > 0 ? d.substring(0, sp) : d;
            }
        }
        return "";
    }

    private static void add(List<Item> list, String name, boolean ok, String detail) {''', 'autocheck lastVersion')
    wr(p, s)
else: print('autocheck skip')

# 2) MainActivity: فحص جديد بعد أي تحديث للتطبيق
p = B + 'MainActivity.java'; s = rd(p)
if 'AutoCheck.lastVersion' not in s:
    s = sub1(s, '''            long last = prefs.autoCheckAt();
            if (System.currentTimeMillis() - last < 10L * 60L * 1000L) { updateAutoCheckText(); return; }''',
'''            long last = prefs.autoCheckAt();
            // بعد أي تحديث للتطبيق بنعيد الفحص حتى لو لسه فاتحين من دقايق
            boolean newVersion = !BuildConfig.VERSION_NAME.equals(AutoCheck.lastVersion(this));
            if (!newVersion && System.currentTimeMillis() - last < 10L * 60L * 1000L) { updateAutoCheckText(); return; }''', 'main autocheck version')
    wr(p, s)
else: print('main skip')

# 3) LockActivity: تصفير العدّاد بعد نجاح + صياغة «فاضل محاولتين»
p = B + 'LockActivity.java'; s = rd(p)
if 'gateFails = 0;' in s and 'Util.span' not in s:
    s = sub1(s, '''                if (Util.checkPassword(prefs, pass.getText().toString())) {
                    prefs.setUnlockAt(System.currentTimeMillis());''',
'''                if (Util.checkPassword(prefs, pass.getText().toString())) {
                    gateFails = 0; // نجح — العدّاد يرجع من الأول
                    prefs.setUnlockAt(System.currentTimeMillis());''', 'lock reset counter')
    s = sub1(s, '''                            Toast.makeText(LockActivity.this, "كلمة المرور غير صحيحة — فاضل "
                                    + (3 - gateFails) + " محاولة", Toast.LENGTH_SHORT).show();''',
'''                            Toast.makeText(LockActivity.this, "كلمة المرور غير صحيحة — فاضل "
                                    + Util.span(3 - gateFails, "محاولة", "محاولتين", "محاولات", "محاولة"),
                                    Toast.LENGTH_SHORT).show();''', 'lock span')
    wr(p, s)
else: print('lock skip')
print('DONE')
