import io, re, sys, os
os.chdir('/home/sandbox/guardcam')
BASE='app/src/main/java/com/moffr77/guardcam/'

def rd(p):
    return io.open(p, encoding='utf-8').read()

def wr(p, s):
    io.open(p, 'w', encoding='utf-8').write(s)

def sub1(s, old, new, label):
    if old not in s:
        print('MISS', label); sys.exit(1)
    if s.count(old) != 1:
        print('DUP', label); sys.exit(1)
    print('ok', label)
    return s.replace(old, new)

# ---------- 1) Util: helpers ----------
p = BASE + 'Util.java'
s = rd(p)
if 'batteryExempt' not in s:
    s = s.rstrip()
    assert s.endswith('}')
    s = s[:-1].rstrip('\n') + '''

    /** هل النظام مستثني التطبيق من توفير البطارية؟ */
    public static boolean batteryExempt(android.content.Context c) {
        try {
            android.os.PowerManager pm = (android.os.PowerManager) c.getSystemService(android.content.Context.POWER_SERVICE);
            return pm != null && pm.isIgnoringBatteryOptimizations(c.getPackageName());
        } catch (Throwable t) {
            return false;
        }
    }

    /** بيفتح شاشة النظام لاستثناء التطبيق. بيرجّع false لو مفيش شاشة تفتح. */
    public static boolean requestBatteryExemption(android.app.Activity a) {
        try {
            android.content.Intent i = new android.content.Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
            i.setData(android.net.Uri.parse("package:" + a.getPackageName()));
            a.startActivity(i);
            return true;
        } catch (Throwable t) {
            try {
                a.startActivity(new android.content.Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
                return true;
            } catch (Throwable t2) {
                return false;
            }
        }
    }
}
'''
    wr(p, s)
    print('util ok')
else:
    print('util already')

# ---------- 2) layout: bannerBattery ----------
p = 'app/src/main/res/layout/activity_main.xml'
s = rd(p)
if 'bannerBattery' not in s:
    anchor = '''            android:text="الحماية موقوفة مؤقتًا"
            android:textColor="@color/accent_light"
            android:textSize="13sp"
            android:visibility="gone" />'''
    add = anchor + '''

        <TextView
            android:id="@+id/bannerBattery"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginTop="12dp"
            android:background="@drawable/card_alert"
            android:padding="14dp"
            android:text="النظام ممكن يوقف الحماية لتوفير البطارية — اضغط للسماح بالتشغيل الدائم"
            android:textColor="@color/accent_light"
            android:textSize="13sp"
            android:visibility="gone" />'''
    s = sub1(s, anchor, add, 'layout banner')
    wr(p, s)
else:
    print('layout already')

# ---------- 3) MainActivity ----------
p = BASE + 'MainActivity.java'
s = rd(p)
if 'bannerBattery' not in s:
    s = sub1(s,
        '    private TextView txtStatus, txtStatusSub, txtEmpty, txtEmail, txtLastLoc, bannerSetup, txtAutoCheck, txtPill, txtPraise;',
        '    private TextView txtStatus, txtStatusSub, txtEmpty, txtEmail, txtLastLoc, bannerSetup, txtAutoCheck, txtPill, txtPraise;\n    private TextView bannerBattery;',
        'main field')
    s = sub1(s,
        '        bannerSetup = (TextView) findViewById(R.id.bannerSetup);',
        '        bannerSetup = (TextView) findViewById(R.id.bannerSetup);\n        bannerBattery = (TextView) findViewById(R.id.bannerBattery);',
        'main bind')
    s = sub1(s,
        '            refreshPausedBanner();\n',
        '            refreshPausedBanner();\n            refreshBatteryBanner();\n',
        'main refresh call')
    s = sub1(s,
        '    private void buildFilters() {',
        '''    /** تنبيه إن النظام ممكن يوقف الحماية لتوفير البطارية، وزر يفتح شاشة السماح. */
    private void refreshBatteryBanner() {
        try {
            final TextView bb = bannerBattery;
            if (bb == null) return;
            Prefs p = new Prefs(this);
            if (p.enabled() && !p.paused() && !Util.batteryExempt(this)) {
                bb.setVisibility(View.VISIBLE);
                bb.setText("\\u26a0 النظام ممكن يوقف الحماية لتوفير البطارية. اضغط للسماح بالتشغيل الدائم.");
                bb.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        if (Util.requestBatteryExemption(MainActivity.this)) {
                            Toast.makeText(MainActivity.this, "من الشاشة اللي فتحت: اختار «السماح» وارجع للتطبيق", Toast.LENGTH_LONG).show();
                        } else {
                            Toast.makeText(MainActivity.this, "مش قادر أفتح شاشة البطارية — افتحها من إعدادات الجهاز", Toast.LENGTH_LONG).show();
                        }
                    }
                });
            } else {
                bb.setVisibility(View.GONE);
                bb.setOnClickListener(null);
            }
        } catch (Throwable t) { }
    }

    private void buildFilters() {''',
        'main method')
    wr(p, s)
else:
    print('main already')

# ---------- 4) DiagnosticActivity ----------
p = BASE + 'DiagnosticActivity.java'
s = rd(p)
if 'requestBatteryExemption' not in s:
    s = sub1(s,
        '        addRow("◷ استثناء البطارية", "لمنع النظام من إيقاف الخدمة", batteryOk(), null, null);',
        '''        addRow("◷ استثناء البطارية", "لمنع النظام من إيقاف الخدمة", batteryOk(), "السماح بالتشغيل الدائم", new View.OnClickListener() {
            public void onClick(View v) {
                if (Util.requestBatteryExemption(DiagnosticActivity.this)) {
                    Toast.makeText(DiagnosticActivity.this, "من الشاشة اللي فتحت: اختار «السماح» وارجع هنا تاني", Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(DiagnosticActivity.this, "مش قادر أفتح شاشة البطارية — افتحها من إعدادات الجهاز", Toast.LENGTH_LONG).show();
                }
            }
        });''',
        'diag row')
    s = sub1(s,
        '''    private Boolean batteryOk() {
        try {
            PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
            return Boolean.valueOf(pm != null && pm.isIgnoringBatteryOptimizations(getPackageName()));
        } catch (Throwable t) {
            return Boolean.FALSE;
        }
    }''',
        '''    private Boolean batteryOk() {
        return Boolean.valueOf(Util.batteryExempt(this));
    }''',
        'diag batteryOk')
    wr(p, s)
else:
    print('diag already')

# ---------- 5) AutoCheck: سبب واضح لصف الخدمة ----------
p = BASE + 'AutoCheck.java'
s = rd(p)
old = '        add(out, "خدمة الحماية", svc, svc ? "تعمل في الخلفية" : "مقفلة");'
if old in s:
    new = '''        String svcDetail;
        if (svc) svcDetail = "تعمل في الخلفية";
        else if (!p.enabled()) svcDetail = "مقفلة — الحماية غير مفعّلة";
        else if (p.paused()) svcDetail = "مقفلة — إيقاف مؤقت";
        else svcDetail = "مقفلة — افتح التطبيق ودوس تشغيل الحماية";
        add(out, "خدمة الحماية", svc, svcDetail);'''
    s = sub1(s, old, new, 'autocheck svc')
    wr(p, s)
else:
    print('autocheck already/skip')
print('DONE')
