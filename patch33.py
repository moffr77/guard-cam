import io, os, sys
os.chdir('/home/sandbox/guardcam')
B = 'app/src/main/java/com/moffr77/guardcam/'

def rd(p): return io.open(p, encoding='utf-8').read()
def wr(p, s): io.open(p, 'w', encoding='utf-8').write(s)
def sub1(s, old, new, label):
    if old not in s: print('MISS', label); sys.exit(1)
    if s.count(old) != 1: print('DUP', label); sys.exit(1)
    print('ok', label); return s.replace(old, new)

# 1) Util: كشف الإشعارات المقفولة + فتح إعداداتها
p = B + 'Util.java'; s = rd(p)
if 'notifBlocked' not in s:
    s = sub1(s, '    /** «قبل ٧ دقايق» / «قبل ٣ ساعات» — صياغة عربية قصيرة للوقت اللي فات. */',
'''    /** الإشعارات مقفولة؟ (صلاحية ناقصة أو قناة مطفية من إعدادات النظام) */
    public static boolean notifBlocked(android.content.Context c) {
        try {
            if (android.os.Build.VERSION.SDK_INT >= 33
                    && c.checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                        != android.content.pm.PackageManager.PERMISSION_GRANTED) return true;
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                android.app.NotificationManager nm =
                        (android.app.NotificationManager) c.getSystemService(android.content.Context.NOTIFICATION_SERVICE);
                if (nm == null) return true;
                if (!nm.areNotificationsEnabled()) return true;
                android.app.NotificationChannel ch = nm.getNotificationChannel(GuardService.CHANNEL_ID);
                if (ch != null && ch.getImportance() == android.app.NotificationManager.IMPORTANCE_NONE) return true;
            }
        } catch (Throwable t) { }
        return false;
    }

    /** بيفتح شاشة إشعارات التطبيق في إعدادات النظام. */
    public static void openNotifSettings(android.app.Activity a) {
        try {
            android.content.Intent i = new android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS);
            i.putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, a.getPackageName());
            a.startActivity(i);
        } catch (Throwable t) {
            try {
                a.startActivity(new android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        android.net.Uri.parse("package:" + a.getPackageName())));
            } catch (Throwable t2) { }
        }
    }

    /** «قبل ٧ دقايق» / «قبل ٣ ساعات» — صياغة عربية قصيرة للوقت اللي فات. */''', 'util notif')
    wr(p, s)
else: print('util skip')

# 2) Diagnostic: صف الإشعارات بيفحص القناة كمان + زرار الإعدادات
p = B + 'DiagnosticActivity.java'; s = rd(p)
if 'notifBlocked' not in s:
    s = sub1(s, '''        addRow("✉ صلاحية الإشعارات", "الإشعار الذي يصلك عند وقوع الحدث",
                Build.VERSION.SDK_INT < 33 ? Boolean.TRUE : has("android.permission.POST_NOTIFICATIONS"), null, null);''',
'''        addRow("✉ صلاحية الإشعارات", "الإشعار الذي يصلك عند وقوع الحدث", Boolean.TRUE, "إعدادات الإشعارات", new View.OnClickListener() {
            public void onClick(View v) { Util.openNotifSettings(DiagnosticActivity.this); }
        });''', 'diag notif row')
    s = sub1(s, '''            paint(rows.get(i++), Build.VERSION.SDK_INT < 33 ? Boolean.TRUE : has("android.permission.POST_NOTIFICATIONS"));''',
'''            Row notifRow = rows.get(i++);
            boolean blocked = Util.notifBlocked(this);
            paint(notifRow, blocked ? Boolean.FALSE : Boolean.TRUE);
            notifRow.detail.setText(blocked
                    ? "الإشعارات مقفولة — التنبيهات مش هتوصلك. اضغط الزرار تحت وسماح"
                    : "الإشعار الذي يصلك عند وقوع الحدث");''', 'diag notif paint')
    wr(p, s)
else: print('diag skip')

# 3) AutoCheck: بند الإشعارات بيفرّق بين الصلاحية والقناة
p = B + 'AutoCheck.java'; s = rd(p)
if 'notifBlocked' not in s:
    s = sub1(s, '''        boolean notif = Build.VERSION.SDK_INT < 33 || has(ctx, "android.permission.POST_NOTIFICATIONS");
        add(out, "الإشعارات", notif, notif ? "تعمل" : "مرفوضة");''',
'''        boolean notifPerm = Build.VERSION.SDK_INT < 33 || has(ctx, "android.permission.POST_NOTIFICATIONS");
        boolean notifOff = Util.notifBlocked(ctx);
        add(out, "الإشعارات", notifPerm && !notifOff,
                (notifPerm && !notifOff) ? "تعمل" : (notifOff ? "مقفولة من إعدادات النظام" : "مرفوضة"));''', 'autocheck notif')
    wr(p, s)
else: print('autocheck skip')
print('DONE')
