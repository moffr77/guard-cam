import io, os, sys
os.chdir('/home/sandbox/guardcam')
B = 'app/src/main/java/com/moffr77/guardcam/'

def rd(p): return io.open(p, encoding='utf-8').read()
def wr(p, s): io.open(p, 'w', encoding='utf-8').write(s)
def sub1(s, old, new, label):
    if old not in s: print('MISS', label); sys.exit(1)
    if s.count(old) != 1: print('DUP', label); sys.exit(1)
    print('ok', label); return s.replace(old, new)

# 1) Util: صياغة عربية صحيحة للمدد + ago بيستخدمها
p = B + 'Util.java'; s = rd(p)
if 'public static String span' not in s:
    s = sub1(s, '''    public static String ago(long ts) {
        if (ts <= 0L) return "";
        long mins = Math.max(0L, (System.currentTimeMillis() - ts) / 60000L);
        if (mins < 1) return "دلوقتي";
        if (mins < 60) return "قبل " + mins + " دقيقة";
        if (mins < 60 * 24) return "قبل " + (mins / 60) + " ساعة";
        return "قبل " + (mins / (60 * 24)) + " يوم";
    }''',
'''    /** صياغة عربية صحيحة للعدد: دقيقة، دقيقتين، ٣ دقايق، ١١ دقيقة. */
    public static String span(int n, String one, String two, String few, String many) {
        if (n == 1) return one;
        if (n == 2) return two;
        if (n >= 3 && n <= 10) return n + " " + few;
        return n + " " + many;
    }

    public static String ago(long ts) {
        if (ts <= 0L) return "";
        long mins = Math.max(0L, (System.currentTimeMillis() - ts) / 60000L);
        if (mins < 1) return "دلوقتي";
        if (mins < 60) return "قبل " + span((int) mins, "دقيقة", "دقيقتين", "دقايق", "دقيقة");
        if (mins < 60 * 24) return "قبل " + span((int) (mins / 60), "ساعة", "ساعتين", "ساعات", "ساعة");
        return "قبل " + span((int) (mins / (60 * 24)), "يوم", "يومين", "أيام", "يوم");
    }

    /** مدة بصياغة عربية: ٥ دقايق / ٣ ساعات / يومين. */
    public static String duration(int mins) {
        if (mins < 1) return "أقل من دقيقة";
        if (mins < 60) return span(mins, "دقيقة", "دقيقتين", "دقايق", "دقيقة");
        if (mins < 60 * 24) return span(mins / 60, "ساعة", "ساعتين", "ساعات", "ساعة");
        return span(mins / (60 * 24), "يوم", "يومين", "أيام", "يوم");
    }''', 'util span/ago')
    wr(p, s)
else: print('util skip')

# 2) MainActivity: «شغالة من …» و«فاضل …»
p = B + 'MainActivity.java'; s = rd(p)
if 'Util.duration' not in s:
    s = sub1(s, '''            String how;
            if (mins < 60) how = mins + " دقيقة";
            else if (mins < 60 * 24) how = (mins / 60) + " ساعة";
            else how = (mins / (60 * 24)) + " يوم";
            return base + " • شغالة من " + how;''',
'''            return base + " • شغالة من " + Util.duration((int) mins);''', 'main uptime plural')
    s = sub1(s, 'b.setText("\\u23f8 الحماية موقوفة مؤقتًا — فاضل " + p.pauseMinutesLeft() + " دقيقة. اضغط للرجوع الآن.");',
                 'b.setText("\\u23f8 الحماية موقوفة مؤقتًا — فاضل " + Util.duration(p.pauseMinutesLeft()) + ". اضغط للرجوع الآن.");', 'main pause plural')
    wr(p, s)
else: print('main skip')

# 3) GuardService + SettingsActivity: نفس الصياغة في الإشعار و الإعدادات
p = B + 'GuardService.java'; s = rd(p)
if 'Util.duration' not in s:
    s = sub1(s, 'b.setContentText("الحماية موقوفة مؤقتًا — فاضل " + p.pauseMinutesLeft() + " دقيقة");',
                 'b.setContentText("الحماية موقوفة مؤقتًا — فاضل " + Util.duration(p.pauseMinutesLeft()));', 'guard pause plural')
    wr(p, s)
else: print('guard skip')

p = B + 'SettingsActivity.java'; s = rd(p)
if 'Util.duration' not in s:
    s = sub1(s, 't.setText("الحماية موقوفة مؤقتًا — فاضل " + p.pauseMinutesLeft() + " دقيقة وهترجع لوحدها.");',
                 't.setText("الحماية موقوفة مؤقتًا — فاضل " + Util.duration(p.pauseMinutesLeft()) + " وهترجع لوحدها.");', 'settings pause plural')
    wr(p, s)
else: print('settings skip')

# 4) Diagnostic: سطر الحرس يستخدم ago (صياغة موحّدة)
p = B + 'DiagnosticActivity.java'; s = rd(p)
if 'watchdogLine' in s and 'long mins = Math.max(0L, (System.currentTimeMillis() - at) / 60000L);' in s:
    s = sub1(s, '''        long mins = Math.max(0L, (System.currentTimeMillis() - at) / 60000L);
        String how;
        if (mins < 1) how = "دلوقتي";
        else if (mins < 60) how = "قبل " + mins + " دقيقة";
        else if (mins < 60 * 24) how = "قبل " + (mins / 60) + " ساعة";
        else how = "قبل " + (mins / (60 * 24)) + " يوم";
        return " • آخر تأكيد من الحرس " + how;''',
'''        return " • آخر تأكيد من الحرس " + Util.ago(at);''', 'diag watchdog ago')
    wr(p, s)
else: print('diag skip')
print('DONE')
