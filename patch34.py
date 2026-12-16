import io, os, sys
os.chdir('/home/sandbox/guardcam')
B = 'app/src/main/java/com/moffr77/guardcam/'

def rd(p): return io.open(p, encoding='utf-8').read()
def wr(p, s): io.open(p, 'w', encoding='utf-8').write(s)
def sub1(s, old, new, label):
    if old not in s: print('MISS', label); sys.exit(1)
    if s.count(old) != 1: print('DUP', label); sys.exit(1)
    print('ok', label); return s.replace(old, new)

# 1) Util.spaceLine
p = B + 'Util.java'; s = rd(p)
if 'spaceLine' not in s:
    s = sub1(s, '    /** الإشعارات مقفولة؟ (صلاحية ناقصة أو قناة مطفية من إعدادات النظام) */',
'''    /** سطر المساحة الفاضية، مع تحذير لو قربت تخلص. */
    public static String spaceLine(long freeBytes) {
        if (freeBytes <= 0L) return "";
        String g = String.format(java.util.Locale.US, "%.1f", freeBytes / 1073741824.0);
        String s = "فاضي " + g + " جيجا";
        if (freeBytes < 500L * 1024L * 1024L) s += " — المساحة قربت تخلص";
        return s;
    }

    /** الإشعارات مقفولة؟ (صلاحية ناقصة أو قناة مطفية من إعدادات النظام) */''', 'util spaceLine')
    wr(p, s)
else: print('util skip')

# 2) MainActivity: بانر واحد لأهم تنبيه (إشعارات مقفولة > بطارية)
p = B + 'MainActivity.java'; s = rd(p)
if 'refreshWarnBanner' not in s:
    s = sub1(s, '''    /** تنبيه إن النظام ممكن يوقف الحماية لتوفير البطارية، وزر يفتح شاشة السماح. */
    private void refreshBatteryBanner() {
        try {
            final TextView bb = bannerBattery;
            if (bb == null) return;
            Prefs p = new Prefs(this);
            if (p.enabled() && !p.paused() && !Util.batteryExempt(this)) {''',
'''    /** بانر واحد لأهم تنبيه: الإشعارات المقفولة أهم من استثناء البطارية. */
    private void refreshWarnBanner() {
        try {
            final TextView bb = bannerBattery;
            if (bb == null) return;
            Prefs p = new Prefs(this);
            boolean on = p.enabled() && !p.paused();
            if (on && Util.notifBlocked(this)) {
                bb.setVisibility(View.VISIBLE);
                bb.setText("\\u26a0 الإشعارات مقفولة — التنبيهات مش هتوصلك. اضغط للسماح.");
                bb.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) { Util.openNotifSettings(MainActivity.this); }
                });
            } else if (on && !Util.batteryExempt(this)) {''', 'main warn banner')
    s = sub1(s, '            refreshBatteryBanner();', '            refreshWarnBanner();', 'main warn call')
    wr(p, s)
else: print('main skip')

# 3) Diagnostic: المساحة الفاضية في صف التخزين
p = B + 'DiagnosticActivity.java'; s = rd(p)
if 'spaceLine' not in s:
    s = sub1(s, '''            long sentAt = AttemptStore.lastSentAt(this);
            base += sentAt > 0L ? (" • آخر إرسال ناجح " + Util.ago(sentAt)) : " • لسه مفيش إرسال ناجح";
            return base;''',
'''            long sentAt = AttemptStore.lastSentAt(this);
            base += sentAt > 0L ? (" • آخر إرسال ناجح " + Util.ago(sentAt)) : " • لسه مفيش إرسال ناجح";
            long freeBytes = 0L;
            try { freeBytes = dir.getUsableSpace(); } catch (Throwable t) { }
            String space = Util.spaceLine(freeBytes);
            if (space.length() > 0) base += " • " + space;
            return base;''', 'diag space')
    wr(p, s)
else: print('diag skip')

# 4) AutoCheck: بند المساحة الفاضية
p = B + 'AutoCheck.java'; s = rd(p)
if 'المساحة الفاضية' not in s:
    s = sub1(s, '''        long sentAt = AttemptStore.lastSentAt(ctx);''',
'''        long freeBytes = 0L;
        try { freeBytes = Store.attemptsDir(ctx).getUsableSpace(); } catch (Throwable t) { }
        if (freeBytes > 0L) {
            boolean spaceOk = freeBytes > 500L * 1024L * 1024L;
            add(out, "المساحة الفاضية", spaceOk, Util.spaceLine(freeBytes));
        }

        long sentAt = AttemptStore.lastSentAt(ctx);''', 'autocheck space')
    wr(p, s)
else: print('autocheck skip')
print('DONE')
