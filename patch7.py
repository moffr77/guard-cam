import io

# ---------- A) GuardService: refresh-notification action
p = 'app/src/main/java/com/moffr77/guardcam/GuardService.java'
s = io.open(p, encoding='utf-8').read()
if 'ACTION_REFRESH_NOTIF' not in s:
    s = s.replace('    public static final String CHANNEL_ID = "guardcam";',
                  '    public static final String CHANNEL_ID = "guardcam";\n    public static final String ACTION_REFRESH_NOTIF = "com.moffr77.guardcam.REFRESH_NOTIF";', 1)
    old = '''        if (ACTION_CAPTURE.equals(action)) {'''
    new = '''        if (ACTION_REFRESH_NOTIF.equals(action)) {
            // تحديث الإشعار بس (بعد إيقاف/رجوع الحماية) من غير أي تصوير
            return START_STICKY;
        }
        if (ACTION_CAPTURE.equals(action)) {'''
    assert old in s
    s = s.replace(old, new, 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('service ok')

# ---------- A2) PauseReceiver: refresh the ongoing notification
p = 'app/src/main/java/com/moffr77/guardcam/PauseReceiver.java'
s = io.open(p, encoding='utf-8').read()
if 'ACTION_REFRESH_NOTIF' not in s:
    s = s.replace('''            Store.logBoot(context, ACTION_RESUME.equals(action) ? "resume" : "pause-" + MINUTES);''',
                  '''            Store.logBoot(context, ACTION_RESUME.equals(action) ? "resume" : "pause-" + MINUTES);
            try {
                Intent refresh = new Intent(context, GuardService.class);
                refresh.setAction(GuardService.ACTION_REFRESH_NOTIF);
                context.startService(refresh);
            } catch (Throwable t) { }''', 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('receiver ok')

# ---------- B) day group headers in the log
p = 'app/src/main/java/com/moffr77/guardcam/MainActivity.java'
s = io.open(p, encoding='utf-8').read()
old = '''        LayoutInflater inf = LayoutInflater.from(this);
        SimpleDateFormat fmt = new SimpleDateFormat("dd/MM  HH:mm", Locale.US);
        for (int i = 0; i < shown.size(); i++) {
            final Attempt a = shown.get(i);'''
new = '''        LayoutInflater inf = LayoutInflater.from(this);
        SimpleDateFormat fmt = new SimpleDateFormat("dd/MM  HH:mm", Locale.US);
        String lastGroup = "";
        for (int i = 0; i < shown.size(); i++) {
            final Attempt a = shown.get(i);
            String group = dayGroup(a.ts);
            if (!group.equals(lastGroup)) {
                lastGroup = group;
                TextView head = new TextView(this);
                head.setText(group);
                head.setTextSize(12);
                head.setTextColor(Color.parseColor("#FF8A95"));
                head.setGravity(Gravity.RIGHT);
                head.setPadding(6, 14, 6, 6);
                listContainer.addView(head);
            }'''
assert old in s
s = s.replace(old, new, 1)

helper = '''    /** عنوان المجموعة في السجل: اليوم / أمس / التاريخ. */
    private String dayGroup(long ts) {
        java.util.Calendar today = java.util.Calendar.getInstance();
        java.util.Calendar day = java.util.Calendar.getInstance();
        day.setTimeInMillis(ts);
        boolean sameDay = today.get(java.util.Calendar.YEAR) == day.get(java.util.Calendar.YEAR)
                && today.get(java.util.Calendar.DAY_OF_YEAR) == day.get(java.util.Calendar.DAY_OF_YEAR);
        if (sameDay) return "اليوم";
        today.add(java.util.Calendar.DAY_OF_YEAR, -1);
        boolean yesterday = today.get(java.util.Calendar.YEAR) == day.get(java.util.Calendar.YEAR)
                && today.get(java.util.Calendar.DAY_OF_YEAR) == day.get(java.util.Calendar.DAY_OF_YEAR);
        if (yesterday) return "أمس";
        return new SimpleDateFormat("dd/MM/yyyy", Locale.US).format(new java.util.Date(ts));
    }

    private void refreshPausedBanner() {'''
s = s.replace('    private void refreshPausedBanner() {', helper, 1)
io.open(p, 'w', encoding='utf-8').write(s)
print('main ok')

# ---------- C) DetailActivity: tap the coordinates to copy them
p = 'app/src/main/java/com/moffr77/guardcam/DetailActivity.java'
s = io.open(p, encoding='utf-8').read()
if 'ClipboardManager' not in s:
    anchor = '        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);'
    add = anchor + '''

        try {
            final android.widget.TextView coords = (android.widget.TextView) findViewById(R.id.txtCoords);
            if (coords != null) {
                coords.setOnClickListener(new android.view.View.OnClickListener() {
                    public void onClick(android.view.View v) {
                        String txt = coords.getText() == null ? "" : coords.getText().toString();
                        if (txt.length() == 0) return;
                        android.content.ClipboardManager cm =
                                (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                        cm.setPrimaryClip(android.content.ClipData.newPlainText("coords", txt));
                        android.widget.Toast.makeText(DetailActivity.this, "اتنسخت الإحداثيات", android.widget.Toast.LENGTH_SHORT).show();
                    }
                });
            }
        } catch (Throwable t) { }'''
    assert anchor in s
    s = s.replace(anchor, add, 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('detail ok')
