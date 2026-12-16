import io

# ---------- A) confirm before disabling protection + notify when it stops
p = 'app/src/main/java/com/moffr77/guardcam/MainActivity.java'
s = io.open(p, encoding='utf-8').read()
old = '''        if (prefs.enabled()) {
            prefs.setEnabled(false);
            stopService(new Intent(this, GuardService.class));
            refresh();
            return;
        }'''
new = '''        if (prefs.enabled()) {
            new android.app.AlertDialog.Builder(this)
                    .setTitle("إيقاف الحماية؟")
                    .setMessage("مش هيحصل أي تصوير أو تنبيه لحد ما تشغّلها تاني. لو محتاج توقفها شوية بس، استخدم «إيقاف مؤقت ساعة».")
                    .setPositiveButton("إيقاف", new android.content.DialogInterface.OnClickListener() {
                        public void onClick(android.content.DialogInterface d, int w) {
                            prefs.setEnabled(false);
                            stopService(new Intent(MainActivity.this, GuardService.class));
                            notifyProtectionOff();
                            refresh();
                        }
                    })
                    .setNegativeButton("رجوع", null)
                    .show();
            return;
        }'''
assert old in s
s = s.replace(old, new, 1)

helper = '''    /** إشعار تأكيد إن الحماية اتوقفت — عشان محدش يوقفها ويخبّي. */
    private void notifyProtectionOff() {
        try {
            android.app.NotificationManager nm =
                    (android.app.NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (Build.VERSION.SDK_INT >= 26) {
                nm.createNotificationChannel(new android.app.NotificationChannel(
                        GuardService.CHANNEL_ID, "كاشف اللصوص", android.app.NotificationManager.IMPORTANCE_HIGH));
            }
            android.app.Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new android.app.Notification.Builder(this, GuardService.CHANNEL_ID)
                    : new android.app.Notification.Builder(this);
            b.setContentTitle("الحماية اتوقفت")
                    .setContentText("اضغط لتشغيلها تاني")
                    .setSmallIcon(android.R.drawable.ic_menu_camera)
                    .setAutoCancel(true);
            nm.notify(6000, b.build());
        } catch (Throwable t) { }
    }

    private void onToggle() {'''
s = s.replace('    private void onToggle() {', helper, 1)
io.open(p, 'w', encoding='utf-8').write(s)
print('main ok')

# ---------- B) About: show last protection activity
p = 'app/src/main/java/com/moffr77/guardcam/AboutActivity.java'
s = io.open(p, encoding='utf-8').read()
if 'lastBoot' not in s:
    s = s.replace('''        ((TextView) findViewById(R.id.txtAboutStorage)).setText(storageText(this));''',
                  '''        ((TextView) findViewById(R.id.txtAboutStorage)).setText(storageText(this) + "\\nآخر نشاط للحماية: " + lastActivity(this));''', 1)
    helper = '''    /** آخر نشاط مسجّل للحماية (تشغيل/إيقاف/إعادة تشغيل). */
    public static String lastActivity(Activity a) {
        try {
            String last = Store.lastBoot(a);
            if (last == null || last.trim().length() == 0) return "مفيش سجل بعد";
            return last.trim();
        } catch (Throwable t) {
            return "مفيش سجل بعد";
        }
    }

    /** «١٢ حدث • ٣.٤ ميجابايت على الجهاز». */'''
    s = s.replace('    /** «١٢ حدث • ٣.٤ ميجابايت على الجهاز». */', helper, 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('about ok')
