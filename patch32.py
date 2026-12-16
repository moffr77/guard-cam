import io, os, sys
os.chdir('/home/sandbox/guardcam')
B = 'app/src/main/java/com/moffr77/guardcam/'

def rd(p): return io.open(p, encoding='utf-8').read()
def wr(p, s): io.open(p, 'w', encoding='utf-8').write(s)
def sub1(s, old, new, label):
    if old not in s: print('MISS', label); sys.exit(1)
    if s.count(old) != 1: print('DUP', label); sys.exit(1)
    print('ok', label); return s.replace(old, new)

p = B + 'DiagnosticActivity.java'; s = rd(p)
if 'statusStart' not in s:
    # حقول تثبّت بداية كل مجموعة صفوف
    s = sub1(s, '    private final List<Row> rows = new ArrayList<Row>();',
'''    private final List<Row> rows = new ArrayList<Row>();
    private int statusStart = 0;
    private int tailStart = 0;''', 'fields')
    # بداية صفوف الحالة
    s = sub1(s, '        addRow("◎ صلاحية الكاميرا",',
'''        statusStart = rows.size();
        addRow("◎ صلاحية الكاميرا",''', 'statusStart set')
    # بداية صفوف المعلومات
    s = sub1(s, '        addRow("▣ بيانات الشريحة",',
'''        tailStart = rows.size();
        addRow("▣ بيانات الشريحة",''', 'tailStart set')
    # صف الإصدار في الآخر
    s = sub1(s, '''        addRow("⇄ الشبكة", "نوع الاتصال الحالي", null, null, null);

        refreshStates();''',
'''        addRow("⇄ الشبكة", "نوع الاتصال الحالي", null, null, null);
        addRow("◈ إصدار التطبيق", "الإصدار المثبّت على الجهاز", null, null, null);

        refreshStates();''', 'version row')
    # refreshStates بالفهارس الصح
    old_refresh = '''    private void refreshStates() {
        try {
            int i = 0;
            paint(rows.get(i++), has(Manifest.permission.CAMERA));'''
    new_refresh = '''    private void refreshStates() {
        try {
            int i = statusStart;
            if (rows.size() < i + 9) return;
            paint(rows.get(i++), has(Manifest.permission.CAMERA));'''
    s = sub1(s, old_refresh, new_refresh, 'refresh start')
    s = sub1(s, '''            paint(rows.get(i++), prefs.smsFallback() ? Boolean.valueOf(SmsFallback.canSend(this)) : null);
            i += 5; // صفوف التجربة اليدوية

            Row sim = rows.get(i++);
            sim.detail.setText(simInfo());
            Row store = rows.get(i++);
            store.detail.setText(storageInfo());
            Row net = rows.get(i++);
            boolean online = Net.online(this);
            net.detail.setText(online ? ("متصل • " + Net.describe(this)) : "لا يوجد إنترنت الآن");
            paint(net, online);
        } catch (Throwable t) { }
    }''',
'''            paint(rows.get(i++), prefs.smsFallback() ? Boolean.valueOf(SmsFallback.canSend(this)) : null);

            int t = tailStart;
            if (rows.size() < t + 4) return;
            Row sim = rows.get(t++);
            sim.detail.setText(simInfo());
            Row store = rows.get(t++);
            store.detail.setText(storageInfo());
            Row net = rows.get(t++);
            boolean online = Net.online(this);
            net.detail.setText(online ? ("متصل • " + Net.describe(this)) : "لا يوجد إنترنت الآن");
            paint(net, online);
            Row ver = rows.get(t);
            ver.detail.setText(versionInfo());
        } catch (Throwable t) { }
    }

    /** الإصدار المثبّت فعلًا على الجهاز. */
    private String versionInfo() {
        String ed = BuildConfig.STORE_EDITION ? "نسخة المتجر" : "النسخة الكاملة";
        return "الإصدار " + BuildConfig.VERSION_NAME + " • بناء " + BuildConfig.VERSION_CODE + " • " + ed;
    }''', 'refresh tail')
    wr(p, s)
else:
    print('diag skip')

# AutoCheck: الإصدار يتبعت مع الفحص التلقائي
p = B + 'AutoCheck.java'; s = rd(p)
if 'إصدار التطبيق' not in s:
    s = sub1(s, '''        add(out, "مدير الجهاز", admin, admin ? "مفعّل" : "غير مفعّل");''',
'''        add(out, "مدير الجهاز", admin, admin ? "مفعّل" : "غير مفعّل");
        add(out, "إصدار التطبيق", true, BuildConfig.VERSION_NAME + " (بناء " + BuildConfig.VERSION_CODE + ")");''', 'autocheck version')
    wr(p, s)
else:
    print('autocheck skip')
print('DONE')
