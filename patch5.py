import io

files = [
    'app/src/main/java/com/moffr77/guardcam/DetailActivity.java',
    'app/src/main/java/com/moffr77/guardcam/CaptureResultActivity.java',
    'app/src/main/java/com/moffr77/guardcam/GalleryActivity.java',
    'app/src/main/java/com/moffr77/guardcam/LockActivity.java',
]
line = '        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);'

for p in files:
    s = io.open(p, encoding='utf-8').read()
    if 'FLAG_SECURE' in s:
        print('skip', p)
        continue
    anchor = '        setContentView(R.layout.'
    i = s.index(anchor)
    j = s.index('\n', i)
    s = s[:j + 1] + line + '\n' + s[j + 1:]
    io.open(p, 'w', encoding='utf-8').write(s)
    print('patched', p)

# failure notification in GuardService.sendWithFallback
p = 'app/src/main/java/com/moffr77/guardcam/GuardService.java'
s = io.open(p, encoding='utf-8').read()
old = '''        a.status = "failed";
        a.error = err;
        try {
            Prefs p = new Prefs(this);
            if (!p.smsFallback() || a.sms) return;'''
new = '''        a.status = "failed";
        a.error = err;
        try {
            if (Net.online(this)) warnSendFailed(a);
        } catch (Throwable t) { }
        try {
            Prefs p = new Prefs(this);
            if (!p.smsFallback() || a.sms) return;'''
assert old in s
s = s.replace(old, new, 1)

method = '''    /** تنبيه مرة واحدة إن السيرفر مش بيقبل الإرسال، والحدث هيتعاد لوحده. */
    private void warnSendFailed(Attempt a) {
        try {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (Build.VERSION.SDK_INT >= 26) {
                nm.createNotificationChannel(new NotificationChannel(CHANNEL_ID, "كاشف اللصوص", NotificationManager.IMPORTANCE_HIGH));
            }
            Intent open = new Intent(this, DetailActivity.class);
            open.putExtra("id", a.id);
            open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent pi = PendingIntent.getActivity(this, 9, open, pendingFlags());
            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(this, CHANNEL_ID)
                    : new Notification.Builder(this);
            b.setContentTitle("الحدث لسه مااتبعتش")
                .setContentText("هيعيد المحاولة لوحده. لو استمر، اتأكد من الإعدادات والبريد.")
                .setSmallIcon(android.R.drawable.ic_menu_send)
                .setContentIntent(pi)
                .setAutoCancel(true);
            nm.notify(9000 + (a.id == null ? 0 : Math.abs(a.id.hashCode() % 1000)), b.build());
        } catch (Throwable t) { }
    }

    private void sendWithFallback(Attempt a) {'''
s = s.replace('    private void sendWithFallback(Attempt a) {', method, 1)
io.open(p, 'w', encoding='utf-8').write(s)
print('guard patched')
