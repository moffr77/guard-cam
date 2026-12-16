import io, os, sys
os.chdir('/home/sandbox/guardcam')
B = 'app/src/main/java/com/moffr77/guardcam/'

def rd(p): return io.open(p, encoding='utf-8').read()
def wr(p, s): io.open(p, 'w', encoding='utf-8').write(s)
def sub1(s, old, new, label):
    if old not in s: print('MISS', label); sys.exit(1)
    if s.count(old) != 1: print('DUP', label); sys.exit(1)
    print('ok', label); return s.replace(old, new)

# 1) GuardService.isAlive
p = B + 'GuardService.java'; s = rd(p)
if 'public static boolean isAlive' not in s:
    s = sub1(s, '    public static volatile boolean RUNNING = false;',
'''    public static volatile boolean RUNNING = false;

    /** هل خدمة الحماية شغالة فعلًا؟ علامة داخلية أو إشعار الخدمة الظاهر. */
    public static boolean isAlive(android.content.Context c) {
        if (RUNNING) return true;
        try {
            android.app.NotificationManager nm = (android.app.NotificationManager) c.getSystemService(android.content.Context.NOTIFICATION_SERVICE);
            if (android.os.Build.VERSION.SDK_INT >= 23 && nm != null) {
                android.service.notification.StatusBarNotification[] act = nm.getActiveNotifications();
                if (act != null) {
                    for (int i = 0; i < act.length; i++) if (act[i] != null && act[i].getId() == 1001) return true;
                }
            }
        } catch (Throwable t) { }
        return false;
    }''', 'guard isAlive')
    wr(p, s)
else: print('guard skip')

# 2) Prefs: watchdogAt
p = B + 'Prefs.java'; s = rd(p)
if 'watchdogAt' not in s:
    s = sub1(s, '    public void setEnabledAt(long v) { sp.edit().putLong("enabledAt", v).apply(); }',
'''    public void setEnabledAt(long v) { sp.edit().putLong("enabledAt", v).apply(); }

    public long watchdogAt() { return sp.getLong("watchdogAt", 0L); }
    public void setWatchdogAt(long v) { sp.edit().putLong("watchdogAt", v).apply(); }''', 'prefs watchdogAt')
    wr(p, s)
else: print('prefs skip')

# 3) WatchdogReceiver: record time + self-heal schedule
p = B + 'WatchdogReceiver.java'; s = rd(p)
if 'setWatchdogAt' not in s:
    s = sub1(s, '''            Prefs p = new Prefs(context);
            if (!Watchdog.shouldRestart(p, GuardService.RUNNING)) return;''',
'''            Prefs p = new Prefs(context);
            p.setWatchdogAt(System.currentTimeMillis());
            try { Watchdog.schedule(context); } catch (Throwable t) { }
            if (!Watchdog.shouldRestart(p, GuardService.isAlive(context))) return;''', 'receiver record')
    wr(p, s)
else: print('receiver skip')

# 4) AutoCheck uses isAlive
p = B + 'AutoCheck.java'; s = rd(p)
if 'GuardService.isAlive' not in s:
    s = sub1(s, '''        boolean svc = false;
        try {
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (Build.VERSION.SDK_INT >= 23 && nm != null) {
                android.service.notification.StatusBarNotification[] act = nm.getActiveNotifications();
                if (act != null) for (int i = 0; i < act.length; i++) if (act[i] != null && act[i].getId() == 1001) svc = true;
            }
        } catch (Throwable t) { }''',
'''        boolean svc = GuardService.isAlive(ctx);''', 'autocheck isAlive')
    wr(p, s)
else: print('autocheck skip')

# 5) DiagnosticActivity: isAlive + watchdog line
p = B + 'DiagnosticActivity.java'; s = rd(p)
if 'GuardService.isAlive' not in s:
    s = sub1(s, '''    private Boolean serviceRunning() {
        try {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (Build.VERSION.SDK_INT >= 23 && nm != null) {
                android.service.notification.StatusBarNotification[] act = nm.getActiveNotifications();
                if (act != null) {
                    for (int i = 0; i < act.length; i++) {
                        if (act[i] != null && act[i].getId() == 1001) return Boolean.TRUE;
                    }
                }
            }
        } catch (Throwable t) { }
        return Boolean.FALSE;
    }''',
'''    private Boolean serviceRunning() {
        return Boolean.valueOf(GuardService.isAlive(this));
    }

    /** آخر مرة الحرس أكّد إن الحماية شغالة. */
    private String watchdogLine() {
        long at = prefs.watchdogAt();
        if (at <= 0L) return " • الحرس لسه ما اشتغلش";
        long mins = Math.max(0L, (System.currentTimeMillis() - at) / 60000L);
        String how;
        if (mins < 1) how = "دلوقتي";
        else if (mins < 60) how = "قبل " + mins + " دقيقة";
        else if (mins < 60 * 24) how = "قبل " + (mins / 60) + " ساعة";
        else how = "قبل " + (mins / (60 * 24)) + " يوم";
        return " • آخر تأكيد من الحرس " + how;
    }''', 'diag serviceRunning')
    s = sub1(s, '''            paint(rows.get(i++), serviceRunning());''',
'''            Row svcRow = rows.get(i++);
            paint(svcRow, serviceRunning());
            svcRow.detail.setText("خدمة الحماية في الخلفية" + watchdogLine());''', 'diag refresh svc row')
    wr(p, s)
else: print('diag skip')
print('DONE')
