import io, os, sys
os.chdir('/home/sandbox/guardcam')
B = 'app/src/main/java/com/moffr77/guardcam/'

def rd(p): return io.open(p, encoding='utf-8').read()
def wr(p, s): io.open(p, 'w', encoding='utf-8').write(s)
def sub1(s, old, new, label):
    if old not in s: print('MISS', label); sys.exit(1)
    if s.count(old) != 1: print('DUP', label); sys.exit(1)
    print('ok', label); return s.replace(old, new)

# 1) Util.postTestNotification
p = B + 'Util.java'; s = rd(p)
if 'postTestNotification' not in s:
    s = sub1(s, '    /** سطر المساحة الفاضية، مع تحذير لو قربت تخلص. */',
'''    /** إشعار تجريبي عشان المستخدم يتأكد إن التنبيهات بتوصله فعلًا. */
    public static boolean postTestNotification(android.content.Context c) {
        try {
            android.app.NotificationManager nm =
                    (android.app.NotificationManager) c.getSystemService(android.content.Context.NOTIFICATION_SERVICE);
            if (nm == null) return false;
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                nm.createNotificationChannel(new android.app.NotificationChannel(
                        GuardService.CHANNEL_ID, "كاشف اللصوص",
                        android.app.NotificationManager.IMPORTANCE_HIGH));
            }
            android.content.Intent open = new android.content.Intent(c, MainActivity.class);
            int flags = android.app.PendingIntent.FLAG_UPDATE_CURRENT;
            if (android.os.Build.VERSION.SDK_INT >= 23) flags |= android.app.PendingIntent.FLAG_IMMUTABLE;
            android.app.PendingIntent pi = android.app.PendingIntent.getActivity(c, 21, open, flags);
            android.app.Notification.Builder b = android.os.Build.VERSION.SDK_INT >= 26
                    ? new android.app.Notification.Builder(c, GuardService.CHANNEL_ID)
                    : new android.app.Notification.Builder(c);
            b.setContentTitle("إشعار تجريبي")
                    .setContentText("كده التنبيهات بتوصلك — لو مش شايفه، اسمح بالإشعارات من الإعدادات")
                    .setSmallIcon(android.R.drawable.ic_menu_camera)
                    .setContentIntent(pi)
                    .setAutoCancel(true);
            nm.notify(8001, b.build());
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** سطر المساحة الفاضية، مع تحذير لو قربت تخلص. */''', 'util test notif')
    wr(p, s)
else: print('util skip')

# 2) Diagnostic: صف تجربة الإشعار جوه التجارب اليدوية
p = B + 'DiagnosticActivity.java'; s = rd(p)
if 'postTestNotification' not in s:
    s = sub1(s, '''        addRow("➤ تجربة الإرسال الكامل", "يرسل بريداً تجريبياً مع صورة إن التُقطت", null, "إرسال تجربة", new View.OnClickListener() {
            public void onClick(View v) { testSend(); }
        });''',
'''        addRow("➤ تجربة الإرسال الكامل", "يرسل بريداً تجريبياً مع صورة إن التُقطت", null, "إرسال تجربة", new View.OnClickListener() {
            public void onClick(View v) { testSend(); }
        });
        addRow("✉ تجربة الإشعار", "يتأكد إن التنبيه بيظهر على الجهاز فعلًا", null, "ابعت إشعار تجريبي", new View.OnClickListener() {
            public void onClick(View v) {
                boolean ok = Util.postTestNotification(DiagnosticActivity.this);
                Toast.makeText(DiagnosticActivity.this,
                        ok ? "بعتنا إشعار تجريبي — بص على شريط الإشعارات" : "مش قادر أبعت إشعار دلوقتي",
                        Toast.LENGTH_LONG).show();
                refreshStates();
            }
        });''', 'diag test notif row')
    # سطر الإصدار يشمل آخر نسخة احتياطية
    s = sub1(s, '''    private String versionInfo() {
        String ed = BuildConfig.STORE_EDITION ? "نسخة المتجر" : "النسخة الكاملة";
        return "الإصدار " + BuildConfig.VERSION_NAME + " • بناء " + BuildConfig.VERSION_CODE + " • " + ed;
    }''',
'''    private String versionInfo() {
        String ed = BuildConfig.STORE_EDITION ? "نسخة المتجر" : "النسخة الكاملة";
        String s = "الإصدار " + BuildConfig.VERSION_NAME + " • بناء " + BuildConfig.VERSION_CODE + " • " + ed;
        long bk = prefs.lastBackupAt();
        s += bk > 0L ? (" • آخر نسخة احتياطية " + Util.ago(bk)) : " • مفيش نسخة احتياطية بعد";
        return s;
    }''', 'diag version backup')
    wr(p, s)
else: print('diag skip')
print('DONE')
