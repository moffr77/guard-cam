import io, os, sys
os.chdir('/home/sandbox/guardcam')
B = 'app/src/main/java/com/moffr77/guardcam/'

def rd(p): return io.open(p, encoding='utf-8').read()
def wr(p, s): io.open(p, 'w', encoding='utf-8').write(s)
def sub1(s, old, new, label):
    if old not in s: print('MISS', label); sys.exit(1)
    if s.count(old) != 1: print('DUP', label); sys.exit(1)
    print('ok', label); return s.replace(old, new)

# 1) Util.ago — صياغة عربية للوقت اللي فات
p = B + 'Util.java'; s = rd(p)
if 'public static String ago' not in s:
    s = sub1(s, '    /** هل النظام مستثني التطبيق من توفير البطارية؟ */',
'''    /** «قبل ٧ دقايق» / «قبل ٣ ساعات» — صياغة عربية قصيرة للوقت اللي فات. */
    public static String ago(long ts) {
        if (ts <= 0L) return "";
        long mins = Math.max(0L, (System.currentTimeMillis() - ts) / 60000L);
        if (mins < 1) return "دلوقتي";
        if (mins < 60) return "قبل " + mins + " دقيقة";
        if (mins < 60 * 24) return "قبل " + (mins / 60) + " ساعة";
        return "قبل " + (mins / (60 * 24)) + " يوم";
    }

    /** هل النظام مستثني التطبيق من توفير البطارية؟ */''', 'util ago')
    wr(p, s)
else: print('util skip')

# 2) AttemptStore.lastSentAt
p = B + 'AttemptStore.java'; s = rd(p)
if 'lastSentAt' not in s:
    s = sub1(s, '    public static int pendingCount(Context c) {',
'''    /** وقت آخر إرسال نجح فعلًا (بريد أو SMS)، أو 0 لو مفيش. */
    public static long lastSentAt(Context c) {
        long best = 0L;
        List<Attempt> list = load(c);
        for (int i = 0; i < list.size(); i++) {
            Attempt a = list.get(i);
            if (a == null) continue;
            boolean ok = "sent".equals(a.status) || "sms".equals(a.status);
            if (ok && a.ts > best) best = a.ts;
        }
        return best;
    }

    public static int pendingCount(Context c) {''', 'store lastSentAt')
    wr(p, s)
else: print('store skip')

# 3) Diagnostic storage row: آخر إرسال ناجح
p = B + 'DiagnosticActivity.java'; s = rd(p)
if 'lastSentAt' not in s:
    s = sub1(s, '''            return list.size() + " حدث محفوظ • " + String.format(Locale.US, "%.1f", bytes / 1048576.0) + " ميجا";''',
'''            String base = list.size() + " حدث محفوظ • " + String.format(Locale.US, "%.1f", bytes / 1048576.0) + " ميجا";
            long sentAt = AttemptStore.lastSentAt(this);
            base += sentAt > 0L ? (" • آخر إرسال ناجح " + Util.ago(sentAt)) : " • لسه مفيش إرسال ناجح";
            return base;''', 'diag storage')
    wr(p, s)
else: print('diag skip')

# 4) MainActivity: سطر الحالة يوضّح آخر إرسال ناجح
p = B + 'MainActivity.java'; s = rd(p)
if 'lastSentAt' not in s:
    s = sub1(s, '    static String uptimeLine(Prefs prefs, String mail) {',
'''    static String uptimeLine(Prefs prefs, String mail) {
        return uptimeLine(prefs, mail, 0L);
    }

    /** سطر الحالة تحت «الحماية مُفعّلة» — وقت التشغيل + آخر إرسال ناجح. */
    static String uptimeLine(Prefs prefs, String mail, long lastSentAt) {''', 'main uptime sig')
    s = sub1(s, '        String base = "التنبيهات تصل إلى " + mail;',
                 '        String base = "التنبيهات تصل إلى " + mail;\n        if (lastSentAt > 0L) base += " \\u2022 آخر إرسال ناجح " + Util.ago(lastSentAt);', 'main base')
    s = sub1(s, '            txtStatusSub.setText(uptimeLine(prefs, mail));',
                 '            txtStatusSub.setText(uptimeLine(prefs, mail, AttemptStore.lastSentAt(this)));', 'main call')
    wr(p, s)
else: print('main skip')
print('DONE')
