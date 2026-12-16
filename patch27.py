import io

# ---------- B) notify after boot that protection is back
p = 'app/src/main/java/com/moffr77/guardcam/BootReceiver.java'
s = io.open(p, encoding='utf-8').read()
if 'notifyBackOn' not in s:
    old = '''            Intent svc = new Intent(context, GuardService.class);
            svc.setAction(GuardService.ACTION_START);
            try {
                if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(svc);
                else context.startService(svc);
            } catch (Throwable t) {'''
    new = '''            Intent svc = new Intent(context, GuardService.class);
            svc.setAction(GuardService.ACTION_START);
            try {
                if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(svc);
                else context.startService(svc);
                if (Intent.ACTION_BOOT_COMPLETED.equals(action)) notifyBackOn(context);
            } catch (Throwable t) {'''
    assert old in s
    s = s.replace(old, new, 1)

    helper = '''    /** «الحماية رجعت شغالة بعد إعادة التشغيل» — تطمين إن كل حاجة تمام. */
    private void notifyBackOn(Context context) {
        try {
            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (Build.VERSION.SDK_INT >= 26) {
                nm.createNotificationChannel(new NotificationChannel(GuardService.CHANNEL_ID, "كاشف اللصوص", NotificationManager.IMPORTANCE_DEFAULT));
            }
            Intent open = new Intent(context, MainActivity.class);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
            PendingIntent pi = PendingIntent.getActivity(context, 12, open, flags);
            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(context, GuardService.CHANNEL_ID)
                    : new Notification.Builder(context);
            b.setContentTitle("الحماية رجعت شغالة")
                .setContentText("التطبيق شغال بعد إعادة تشغيل الجهاز")
                .setSmallIcon(android.R.drawable.ic_menu_camera)
                .setContentIntent(pi)
                .setAutoCancel(true);
            nm.notify(8000, b.build());
        } catch (Throwable t) { }
    }

    private void notifyOpenApp(Context context, boolean directBoot) {'''
    s = s.replace('    private void notifyOpenApp(Context context, boolean directBoot) {', helper, 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('boot ok')

# ---------- D) summary notification opens the log
p = 'app/src/main/java/com/moffr77/guardcam/GuardService.java'
s = io.open(p, encoding='utf-8').read()
old = '''            Intent open = new Intent(this, MainActivity.class);
            open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent pi = PendingIntent.getActivity(this, 4, open, pendingFlags());'''
new = '''            Intent open = new Intent(this, NotificationsActivity.class);
            open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent pi = PendingIntent.getActivity(this, 4, open, pendingFlags());'''
assert old in s
s = s.replace(old, new, 1)
io.open(p, 'w', encoding='utf-8').write(s)
print('service ok')

# ---------- E) reset the notification window when protection is switched on
p = 'app/src/main/java/com/moffr77/guardcam/MainActivity.java'
s = io.open(p, encoding='utf-8').read()
old = '''        prefs.setEnabled(true);
        prefs.setEnabledAt(System.currentTimeMillis());'''
new = '''        prefs.setEnabled(true);
        prefs.setEnabledAt(System.currentTimeMillis());
        prefs.setNotifWindow(0L, 0);'''
assert old in s
s = s.replace(old, new, 1)
io.open(p, 'w', encoding='utf-8').write(s)
print('main ok')
