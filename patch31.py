import io, os, sys
os.chdir('/home/sandbox/guardcam')
B = 'app/src/main/java/com/moffr77/guardcam/'

def rd(p): return io.open(p, encoding='utf-8').read()
def wr(p, s): io.open(p, 'w', encoding='utf-8').write(s)
def sub1(s, old, new, label):
    if old not in s: print('MISS', label); sys.exit(1)
    if s.count(old) != 1: print('DUP', label); sys.exit(1)
    print('ok', label); return s.replace(old, new)

# 1) NotificationsActivity: سطر فاضي مفيد + دالة قابلة للاختبار
p = B + 'NotificationsActivity.java'; s = rd(p)
if 'emptyLine' not in s:
    s = sub1(s, '    private static String iconFor(String type) {',
'''    /** نص الشاشة وهي فاضية — بيقول آخر إرسال ناجح إمتى. */
    static String emptyLine(long lastSentAt) {
        if (lastSentAt > 0L) return "لسه مفيش تنبيهات هنا. آخر إرسال ناجح " + Util.ago(lastSentAt) + ".";
        return "لسه مفيش تنبيهات. أول ما يحصل حدث على الجهاز هيظهر هنا على طول.";
    }

    private static String iconFor(String type) {''', 'notif emptyLine')
    s = sub1(s, '''        if (all.isEmpty()) {
            empty.setVisibility(View.VISIBLE);''',
'''        if (all.isEmpty()) {
            empty.setText(emptyLine(AttemptStore.lastSentAt(this)));
            empty.setVisibility(View.VISIBLE);''', 'notif empty set')
    wr(p, s)
else: print('notif skip')

# 2) AutoCheck: بند «آخر إرسال ناجح»
p = B + 'AutoCheck.java'; s = rd(p)
if 'آخر إرسال ناجح' not in s:
    s = sub1(s, '''        add(out, "خادم الإرسال", perr == null, perr == null ? "يستجيب بنجاح" : perr);''',
'''        add(out, "خادم الإرسال", perr == null, perr == null ? "يستجيب بنجاح" : perr);

        long sentAt = AttemptStore.lastSentAt(ctx);
        add(out, "آخر إرسال ناجح", sentAt > 0L, sentAt > 0L ? Util.ago(sentAt) : "لسه مفيش إرسال ناجح");''', 'autocheck lastSent')
    wr(p, s)
else: print('autocheck skip')

# 3) DiagnosticActivity: زر «أعد الفحص التلقائي»
p = B + 'DiagnosticActivity.java'; s = rd(p)
if 'rerunAutoCheck' not in s:
    s = sub1(s, '''            addRow("◷ الفحص التلقائي", "نُفِّذ تلقائياً عند فتح التطبيق — النتائج أدناه", null, null, null);''',
'''            addRow("◷ الفحص التلقائي", "نُفِّذ تلقائياً عند فتح التطبيق — النتائج أدناه", null, "أعد الفحص التلقائي", new View.OnClickListener() {
                public void onClick(View v) { rerunAutoCheck(); }
            });''', 'diag rerun row')
    s = sub1(s, '    /** بيحدّث الصفوف اللي بتتغير من غير تجربة يدوية. */',
'''    /** بيعيد الفحص التلقائي (الكاميرا والمايك والموقع والإرسال) ويحدّث الشاشة. */
    private void rerunAutoCheck() {
        Toast.makeText(this, "بنجرّب الكاميرا والمايك والموقع… ممكن ياخد ثواني", Toast.LENGTH_SHORT).show();
        final DiagnosticActivity self = this;
        new Thread(new Runnable() {
            public void run() {
                try { AutoCheck.run(self); } catch (Throwable t) { }
                runOnUiThread(new Runnable() {
                    public void run() {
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

    /** بيحدّث الصفوف اللي بتتغير من غير تجربة يدوية. */''', 'diag rerun method')
    wr(p, s)
else: print('diag skip')
print('DONE')
