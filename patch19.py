import io

# ---------- Prefs: notification window counters
p = 'app/src/main/java/com/moffr77/guardcam/Prefs.java'
s = io.open(p, encoding='utf-8').read()
if 'notifWindowStart' not in s:
    s = s.replace('''    /** وقت آخر نسخة احتياطية ناجحة. */''',
                  '''    /** نافذة إشعارات المحاولات (لمنع زحمة الإشعارات). */
    public long notifWindowStart() { return sp.getLong("notifWindowStart", 0L); }
    public int notifWindowCount() { return sp.getInt("notifWindowCount", 0); }
    public void setNotifWindow(long start, int count) {
        sp.edit().putLong("notifWindowStart", start).putInt("notifWindowCount", count).apply();
    }

    /** وقت آخر نسخة احتياطية ناجحة. */''', 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('prefs ok')

# ---------- GuardService: apply the policy inside notifyAlert
p = 'app/src/main/java/com/moffr77/guardcam/GuardService.java'
s = io.open(p, encoding='utf-8').read()
old = '''    private void notifyAlert(Attempt a, boolean test) {
        try {'''
new = '''    private void notifyAlert(Attempt a, boolean test) {
        try {
            if (!test) {
                Prefs np = new Prefs(this);
                long now = System.currentTimeMillis();
                long start = np.notifWindowStart();
                boolean fresh = start <= 0L || now - start > Notify.WINDOW_MS;
                int count = (fresh ? 0 : np.notifWindowCount()) + 1;
                np.setNotifWindow(fresh ? now : start, count);
                Notify.Kind kind = Notify.decide(count, fresh ? 0L : start, now);
                if (kind == Notify.Kind.SILENT) return;
                if (kind == Notify.Kind.SUMMARY) {
                    notifySummary(count);
                    return;
                }
            }'''
assert old in s
s = s.replace(old, new, 1)

helper = '''    /** إشعار واحد مجمّع بدل زحمة إشعارات. */
    private void notifySummary(int count) {
        try {
            Intent open = new Intent(this, MainActivity.class);
            open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent pi = PendingIntent.getActivity(this, 4, open, pendingFlags());
            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(this, CHANNEL_ID)
                    : new Notification.Builder(this);
            b.setContentTitle(count + " محاولات في آخر ١٠ دقايق")
                .setContentText("افتح السجل تشوف التفاصيل")
                .setSmallIcon(android.R.drawable.ic_menu_camera)
                .setContentIntent(pi)
                .setAutoCancel(true);
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            nm.notify(5000, b.build());
        } catch (Throwable t) { }
    }

    private void notifyAlert(Attempt a, boolean test) {'''
s = s.replace('    private void notifyAlert(Attempt a, boolean test) {', helper, 1)
io.open(p, 'w', encoding='utf-8').write(s)
print('service ok')

# ---------- B) About: copy diagnostics
p = 'app/src/main/res/layout/activity_about.xml'
s = io.open(p, encoding='utf-8').read()
if 'btnCopyDiag' not in s:
    old = '''        <Button
            android:id="@+id/btnContact"'''
    new = '''        <Button
            android:id="@+id/btnCopyDiag"
            android:layout_width="match_parent"
            android:layout_height="50dp"
            android:layout_marginTop="10dp"
            android:background="@drawable/btn_dark"
            android:stateListAnimator="@null"
            android:text="نسخ معلومات التشخيص"
            android:textColor="@color/text_primary"
            android:textSize="14sp" />

        <Button
            android:id="@+id/btnContact"'''
    assert old in s
    s = s.replace(old, new, 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('about layout ok')

p = 'app/src/main/java/com/moffr77/guardcam/AboutActivity.java'
s = io.open(p, encoding='utf-8').read()
if 'btnCopyDiag' not in s:
    old = '''        findViewById(R.id.btnContact).setOnClickListener(new View.OnClickListener() {'''
    new = '''        findViewById(R.id.btnCopyDiag).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    android.content.ClipboardManager cm =
                            (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                    cm.setPrimaryClip(android.content.ClipData.newPlainText("diag", diag(AboutActivity.this)));
                    Toast.makeText(AboutActivity.this, "اتنسخت معلومات التشخيص", Toast.LENGTH_SHORT).show();
                } catch (Throwable t) { }
            }
        });

        findViewById(R.id.btnContact).setOnClickListener(new View.OnClickListener() {'''
    assert old in s
    s = s.replace(old, new, 1)

    helper = '''    /** ملخص تشخيصي نصي (نسخة التطبيق، الجهاز، الأندرويد، الأذونات، عدد الأحداث). */
    public static String diag(Activity a) {
        StringBuilder sb = new StringBuilder();
        sb.append("كاشف اللصوص ").append(BuildConfig.VERSION_NAME).append('\\n');
        sb.append("الجهاز: ").append(android.os.Build.MANUFACTURER).append(' ')
                .append(android.os.Build.MODEL).append('\\n');
        sb.append("أندرويد: ").append(android.os.Build.VERSION.RELEASE)
                .append(" (SDK ").append(android.os.Build.VERSION.SDK_INT).append(")\\n");
        sb.append("الحماية مفعّلة: ").append(new Prefs(a).enabled() ? "نعم" : "لا").append('\\n');
        sb.append("الموافقة: ").append(new Prefs(a).consent() ? "نعم" : "لا").append('\\n');
        String[] perms = { android.Manifest.permission.CAMERA,
                android.Manifest.permission.RECORD_AUDIO,
                android.Manifest.permission.ACCESS_FINE_LOCATION };
        String[] names = { "الكاميرا", "الميكروفون", "الموقع" };
        for (int i = 0; i < perms.length; i++) {
            boolean ok = a.checkSelfPermission(perms[i]) == android.content.pm.PackageManager.PERMISSION_GRANTED;
            sb.append(names[i]).append(": ").append(ok ? "ممنوحة" : "مرفوضة").append('\\n');
        }
        sb.append("عدد الأحداث: ").append(AttemptStore.load(a).size()).append('\\n');
        sb.append("التخزين: ").append(storageText(a));
        return sb.toString();
    }

    /** «١٢ حدث • ٣.٤ ميجابايت على الجهاز». */'''
    s = s.replace('    /** «١٢ حدث • ٣.٤ ميجابايت على الجهاز». */', helper, 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('about ok')

# ---------- C) stats label: "مش متبعتة" instead of "في الانتظار"
p = 'app/src/main/java/com/moffr77/guardcam/StatsActivity.java'
s = io.open(p, encoding='utf-8').read()
s = s.replace('"في الانتظار: " + s.waiting', '"مش متبعتة: " + s.waiting', 1)
io.open(p, 'w', encoding='utf-8').write(s)
print('stats ok')
