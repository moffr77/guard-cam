import io, os, sys
os.chdir('/home/sandbox/guardcam')
B = 'app/src/main/java/com/moffr77/guardcam/'

def rd(p): return io.open(p, encoding='utf-8').read()
def wr(p, s): io.open(p, 'w', encoding='utf-8').write(s)
def sub1(s, old, new, label):
    if old not in s: print('MISS', label); sys.exit(1)
    if s.count(old) != 1: print('DUP', label); sys.exit(1)
    print('ok', label); return s.replace(old, new)

# 1) GuardService: الحماية ترجع لو المستخدم شال التطبيق من قائمة التطبيقات
p = B + 'GuardService.java'; s = rd(p)
if 'onTaskRemoved' not in s:
    s = sub1(s, '''    private void createChannel() {''',
'''    /** لو المستخدم شال التطبيق من «التطبيقات الأخيرة»: نجدول الحرس ونحاول نرجّع الحماية. */
    @Override
    public void onTaskRemoved(Intent rootIntent) {
        try {
            Prefs p = new Prefs(this);
            Watchdog.schedule(this);
            if (Watchdog.shouldRestart(p, isAlive(this))) Watchdog.runNow(this);
        } catch (Throwable t) { }
        super.onTaskRemoved(rootIntent);
    }

    private void createChannel() {''', 'guard onTaskRemoved')
    wr(p, s)
else: print('guard skip')

# 2) AutoCheck: آخر نسخة احتياطية
p = B + 'AutoCheck.java'; s = rd(p)
if 'آخر نسخة احتياطية' not in s:
    s = sub1(s, '''        long wd = p.watchdogAt();''',
'''        long bk = p.lastBackupAt();
        add(out, "النسخة الاحتياطية", bk > 0L, bk > 0L ? ("آخر نسخة " + Util.ago(bk)) : "لسه مفيش نسخة احتياطية");

        long wd = p.watchdogAt();''', 'autocheck backup')
    wr(p, s)
else: print('autocheck skip')

# 3) Diagnostic: صف الإرسال المعلّق + زر الإرسال
p = B + 'DiagnosticActivity.java'; s = rd(p)
if 'الإرسال المعلّق' not in s:
    s = sub1(s, '''        addRow("▣ بيانات الشريحة",''',
'''        addRow("⇪ الإرسال المعلّق", "الأحداث اللي مستنية الشبكة", null, "ابعت المعلّق الآن", new View.OnClickListener() {
            public void onClick(View v) {
                final int before = Queue.pendingCount(DiagnosticActivity.this);
                if (before <= 0) {
                    Toast.makeText(DiagnosticActivity.this, "مفيش حاجة معلّقة — كل حاجة اتبعتت", Toast.LENGTH_SHORT).show();
                    return;
                }
                Toast.makeText(DiagnosticActivity.this, "بنحاول نبعت " + before + " حدث…", Toast.LENGTH_SHORT).show();
                final DiagnosticActivity self = DiagnosticActivity.this;
                new Thread(new Runnable() {
                    public void run() {
                        String res = "";
                        try { res = Queue.drain(self); } catch (Throwable t) { res = ""; }
                        final String out = res;
                        runOnUiThread(new Runnable() {
                            public void run() {
                                Toast.makeText(self, out != null && out.length() > 0 ? out : "خلصنا المحاولة", Toast.LENGTH_LONG).show();
                                try {
                                    box.removeAllViews();
                                    rows.clear();
                                    buildStatic();
                                } catch (Throwable t) { }
                            }
                        });
                    }
                }).start();
            }
        });
        tailStart = rows.size();
        addRow("▣ بيانات الشريحة",''', 'diag queue row')
    s = sub1(s, '''            Row ver = rows.get(t);
            ver.detail.setText(versionInfo());''',
'''            Row ver = rows.get(t);
            ver.detail.setText(versionInfo());
            int qc = Queue.pendingCount(this);
            Row qr = rows.get(tailStart - 1);
            qr.detail.setText(qc <= 0 ? "مفيش حاجة معلّقة — كل حاجة اتبعتت" : (qc + " حدث مستني الإرسال — اضغط الزرار تحت"));''', 'diag queue detail')
    wr(p, s)
else: print('diag skip')
print('DONE')
