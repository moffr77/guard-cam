import io

# ---------- manifest: watchdog receiver
p = 'app/src/main/AndroidManifest.xml'
s = io.open(p, encoding='utf-8').read()
if 'WatchdogReceiver' not in s:
    s = s.replace('''        <receiver
            android:name=".LockNowReceiver"''', '''        <receiver
            android:name=".WatchdogReceiver"
            android:exported="false" />

        <receiver
            android:name=".LockNowReceiver"''', 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('manifest ok')

# ---------- BootReceiver: arm the watchdog after boot
p = 'app/src/main/java/com/moffr77/guardcam/BootReceiver.java'
s = io.open(p, encoding='utf-8').read()
if 'Watchdog.schedule' not in s:
    s = s.replace('''            if (!Rules.bootStart(p)) return;''',
                  '''            if (!Rules.bootStart(p)) return;

            try { Watchdog.schedule(context); } catch (Throwable t) { }''', 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('boot ok')

# ---------- MainActivity: arm when enabling, cancel when disabling
p = 'app/src/main/java/com/moffr77/guardcam/MainActivity.java'
s = io.open(p, encoding='utf-8').read()
old = '''                            prefs.setEnabled(false);
                            stopService(new Intent(MainActivity.this, GuardService.class));
                            notifyProtectionOff();'''
new = '''                            prefs.setEnabled(false);
                            stopService(new Intent(MainActivity.this, GuardService.class));
                            Watchdog.cancel(MainActivity.this);
                            notifyProtectionOff();'''
assert old in s
s = s.replace(old, new, 1)
old2 = '''        if (!batteryOk()) askBattery();
        refresh();'''
new2 = '''        Watchdog.schedule(this);
        if (!batteryOk()) askBattery();
        refresh();'''
assert old2 in s
s = s.replace(old2, new2, 1)
io.open(p, 'w', encoding='utf-8').write(s)
print('main ok')

# ---------- GuardService: visible message if the foreground start keeps failing
p = 'app/src/main/java/com/moffr77/guardcam/GuardService.java'
s = io.open(p, encoding='utf-8').read()
old = '''            try {
                if (type == 0) startForeground(NOTIF_FG, n);
                else startForeground(NOTIF_FG, n, type);
                return;
            } catch (Throwable t) { }
        }
        try { startForeground(NOTIF_FG, n); } catch (Throwable t) { }
    }'''
new = '''            try {
                if (type == 0) startForeground(NOTIF_FG, n);
                else startForeground(NOTIF_FG, n, type);
                return;
            } catch (Throwable t) { }
        }
        try { startForeground(NOTIF_FG, n); } catch (Throwable t) { notifyForegroundBlocked(); }
    }

    /** لو النظام رفض يشغّل الخدمة في الخلفية، بنقول للمستخدم صريح بدل فشل صامت. */
    private void notifyForegroundBlocked() {
        try {
            Prefs p = new Prefs(this);
            long now = System.currentTimeMillis();
            if (now - p.lastFgWarn() < 60L * 60L * 1000L) return;
            p.setLastFgWarn(now);
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (Build.VERSION.SDK_INT >= 26) {
                nm.createNotificationChannel(new NotificationChannel(CHANNEL_ID, "كاشف اللصوص", NotificationManager.IMPORTANCE_HIGH));
            }
            Intent open = new Intent(this, MainActivity.class);
            PendingIntent pi = PendingIntent.getActivity(this, 11, open, pendingFlags());
            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(this, CHANNEL_ID)
                    : new Notification.Builder(this);
            b.setContentTitle("الحماية محتاجة تفتح التطبيق")
                .setContentText("النظام منع تشغيلها في الخلفية — افتح التطبيق ودوس «تشغيل الحماية».")
                .setSmallIcon(android.R.drawable.ic_menu_camera)
                .setContentIntent(pi)
                .setAutoCancel(true);
            nm.notify(7000, b.build());
        } catch (Throwable t) { }
    }'''
assert old in s
s = s.replace(old, new, 1)
io.open(p, 'w', encoding='utf-8').write(s)
print('service ok')

# ---------- Prefs: last foreground warning
p = 'app/src/main/java/com/moffr77/guardcam/Prefs.java'
s = io.open(p, encoding='utf-8').read()
if 'lastFgWarn' not in s:
    s = s.replace('''    /** نافذة إشعارات المحاولات''', '''    /** آخر مرة بلّغنا المستخدم إن النظام منع تشغيل الخدمة. */
    public long lastFgWarn() { return sp.getLong("lastFgWarn", 0L); }
    public void setLastFgWarn(long v) { sp.edit().putLong("lastFgWarn", v).apply(); }

    /** نافذة إشعارات المحاولات''', 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('prefs ok')
