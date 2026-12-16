import io, os, sys
os.chdir('/home/sandbox/guardcam')
B = 'app/src/main/java/com/moffr77/guardcam/'

def rd(p): return io.open(p, encoding='utf-8').read()
def wr(p, s): io.open(p, 'w', encoding='utf-8').write(s)
def sub1(s, old, new, label):
    if old not in s: print('MISS', label); sys.exit(1)
    if s.count(old) != 1: print('DUP', label); sys.exit(1)
    print('ok', label); return s.replace(old, new)

# 1) Watchdog.runNow — نفس مسار الـreceiver، بيتنادى كمان من الزرار
p = B + 'Watchdog.java'; s = rd(p)
if 'runNow' not in s:
    s = sub1(s, '''    public static void schedule(Context c) {''',
'''    /** بيحاول يرجّع الحماية لو واقعة، وبيسجّل وقت التأكيد. بيرجّع true لو حاول يشغّلها. */
    public static boolean runNow(Context c) {
        try {
            Prefs p = new Prefs(c);
            p.setWatchdogAt(System.currentTimeMillis());
            try { schedule(c); } catch (Throwable t) { }
            if (!shouldRestart(p, GuardService.isAlive(c))) return false;
            Intent svc = new Intent(c, GuardService.class);
            svc.setAction(GuardService.ACTION_START);
            if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(svc);
            else c.startService(svc);
            Store.logBoot(c, "watchdog-restart");
            return true;
        } catch (Throwable t) {
            // مش قادرين نرجّعها من الخلفية — بانر الرئيسية بيبلّغ المستخدم
            return false;
        }
    }

    public static void schedule(Context c) {''', 'watchdog runNow')
    wr(p, s)
else: print('watchdog skip')

# 2) WatchdogReceiver يفوّض لـrunNow
p = B + 'WatchdogReceiver.java'; s = rd(p)
if 'runNow' not in s:
    s = sub1(s, '''    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            Prefs p = new Prefs(context);
            p.setWatchdogAt(System.currentTimeMillis());
            try { Watchdog.schedule(context); } catch (Throwable t) { }
            if (!Watchdog.shouldRestart(p, GuardService.isAlive(context))) return;
            Intent svc = new Intent(context, GuardService.class);
            svc.setAction(GuardService.ACTION_START);
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(svc);
            else context.startService(svc);
            Store.logBoot(context, "watchdog-restart");
        } catch (Throwable t) {
            // مش قادرين نرجّعها من الخلفية — هنبلّغ المستخدم لما يفتح التطبيق (بانر الرئيسية)
        }
    }''',
'''    @Override
    public void onReceive(Context context, Intent intent) {
        Watchdog.runNow(context);
    }''', 'receiver delegate')
    wr(p, s)
else: print('receiver skip')

# 3) Diagnostic: زرار «شغّل الحرس الآن» على صف الخدمة
p = B + 'DiagnosticActivity.java'; s = rd(p)
if 'runNow' not in s:
    s = sub1(s, '''        addRow("▶ الخدمة تعمل", "خدمة الحماية في الخلفية", serviceRunning(), null, null);''',
'''        addRow("▶ الخدمة تعمل", "خدمة الحماية في الخلفية", serviceRunning(), "شغّل الحرس الآن", new View.OnClickListener() {
            public void onClick(View v) {
                boolean started = Watchdog.runNow(DiagnosticActivity.this);
                Toast.makeText(DiagnosticActivity.this,
                        started ? "بنجهّز الحماية…" : "الحماية شغالة أو متوقفة عمدًا — مفيش حاجة محتاجة إعادة تشغيل",
                        Toast.LENGTH_LONG).show();
                refreshStates();
            }
        });''', 'diag watchdog button')
    wr(p, s)
else: print('diag skip')

# 4) AutoCheck: بند الحرس
p = B + 'AutoCheck.java'; s = rd(p)
if 'add(out, "الحرس"' not in s:
    s = sub1(s, '''        add(out, "إصدار التطبيق", true, BuildConfig.VERSION_NAME + " (بناء " + BuildConfig.VERSION_CODE + ")");''',
'''        add(out, "إصدار التطبيق", true, BuildConfig.VERSION_NAME + " (بناء " + BuildConfig.VERSION_CODE + ")");
        long wd = p.watchdogAt();
        add(out, "الحرس", wd > 0L, wd > 0L ? ("آخر تأكيد " + Util.ago(wd)) : "لسه ما اشتغلش");''', 'autocheck watchdog')
    wr(p, s)
else: print('autocheck skip')
print('DONE')
