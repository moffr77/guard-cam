import io

# ---------- Prefs: protection start time
p = 'app/src/main/java/com/moffr77/guardcam/Prefs.java'
s = io.open(p, encoding='utf-8').read()
if 'enabledAt' not in s:
    s = s.replace('''    /** آخر مرة بلّغنا المستخدم''', '''    /** وقت تشغيل الحماية (لعرض «شغالة من كام ساعة»). */
    public long enabledAt() { return sp.getLong("enabledAt", 0L); }
    public void setEnabledAt(long v) { sp.edit().putLong("enabledAt", v).apply(); }

    /** آخر مرة بلّغنا المستخدم''', 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('prefs ok')

# ---------- MainActivity: record start time, show uptime, arm watchdog
p = 'app/src/main/java/com/moffr77/guardcam/MainActivity.java'
s = io.open(p, encoding='utf-8').read()
old = '''            txtStatusSub.setText("التنبيهات تصل إلى " + mail);'''
new = '''            txtStatusSub.setText(uptimeLine(mail));'''
assert old in s
s = s.replace(old, new, 1)

helper = '''    /** «التنبيهات تصل إلى بريدك • شغالة من ٣ ساعات». */
    private String uptimeLine(String mail) {
        String base = "التنبيهات تصل إلى " + mail;
        try {
            long at = prefs.enabledAt();
            if (at <= 0L) return base;
            long mins = (System.currentTimeMillis() - at) / 60000L;
            if (mins < 1) return base;
            String how;
            if (mins < 60) how = mins + " دقيقة";
            else if (mins < 60 * 24) how = (mins / 60) + " ساعة";
            else how = (mins / (60 * 24)) + " يوم";
            return base + " • شغالة من " + how;
        } catch (Throwable t) {
            return base;
        }
    }

    private void refreshPausedBanner() {'''
s = s.replace('    private void refreshPausedBanner() {', helper, 1)

old2 = '''        prefs.setEnabled(true);
        Intent svc = new Intent(this, GuardService.class);
        svc.setAction(GuardService.ACTION_START);'''
new2 = '''        prefs.setEnabled(true);
        prefs.setEnabledAt(System.currentTimeMillis());
        Intent svc = new Intent(this, GuardService.class);
        svc.setAction(GuardService.ACTION_START);'''
assert old2 in s
s = s.replace(old2, new2, 1)

old3 = '''        Watchdog.schedule(this);'''
new3 = '''        Watchdog.schedule(this);
        prefs.setEnabledAt(System.currentTimeMillis());'''
assert old3 in s
s = s.replace(old3, new3, 1)

# arm the watchdog on every app open when protection is on
old4 = '''        // تنظيف تلقائي في الخلفية (من غير ما يعطّل الشاشة)'''
new4 = '''        if (prefs.enabled()) Watchdog.schedule(this);

        // تنظيف تلقائي في الخلفية (من غير ما يعطّل الشاشة)'''
assert old4 in s
s = s.replace(old4, new4, 1)
io.open(p, 'w', encoding='utf-8').write(s)
print('main ok')

# ---------- GuardService: clear the "open the app" warning once running, reset notif window
p = 'app/src/main/java/com/moffr77/guardcam/GuardService.java'
s = io.open(p, encoding='utf-8').read()
old = '''            try {
                if (type == 0) startForeground(NOTIF_FG, n);
                else startForeground(NOTIF_FG, n, type);
                return;
            } catch (Throwable t) { }'''
new = '''            try {
                if (type == 0) startForeground(NOTIF_FG, n);
                else startForeground(NOTIF_FG, n, type);
                clearFgWarning();
                return;
            } catch (Throwable t) { }'''
assert old in s
s = s.replace(old, new, 1)
old2 = '''        try { startForeground(NOTIF_FG, n); } catch (Throwable t) { notifyForegroundBlocked(); }'''
new2 = '''        try {
            startForeground(NOTIF_FG, n);
            clearFgWarning();
        } catch (Throwable t) { notifyForegroundBlocked(); }'''
assert old2 in s
s = s.replace(old2, new2, 1)

helper = '''    /** بيشيل إشعار «افتح التطبيق» بعد ما الخدمة تشتغل. */
    private void clearFgWarning() {
        try {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            nm.cancel(7000);
        } catch (Throwable t) { }
    }

    /** لو النظام رفض يشغّل الخدمة في الخلفية'''
s = s.replace('    /** لو النظام رفض يشغّل الخدمة في الخلفية', helper, 1)
io.open(p, 'w', encoding='utf-8').write(s)
print('service ok')
