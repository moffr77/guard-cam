import io

# ---------- A) PauseReceiver: only refresh when the service is already running
p = 'app/src/main/java/com/moffr77/guardcam/PauseReceiver.java'
s = io.open(p, encoding='utf-8').read()
old = '''            try {
                Intent refresh = new Intent(context, GuardService.class);
                refresh.setAction(GuardService.ACTION_REFRESH_NOTIF);
                context.startService(refresh);
            } catch (Throwable t) { }'''
new = '''            try {
                // بس لو الخدمة شغالة — عشان ما نبدأهاش من غير ما المستخدم يطلب
                if (GuardService.RUNNING) {
                    Intent refresh = new Intent(context, GuardService.class);
                    refresh.setAction(GuardService.ACTION_REFRESH_NOTIF);
                    context.startService(refresh);
                }
            } catch (Throwable t) { }'''
assert old in s
s = s.replace(old, new, 1)
io.open(p, 'w', encoding='utf-8').write(s)
print('pause ok')

# ---------- B) reset list limit when filter/search changes
p = 'app/src/main/java/com/moffr77/guardcam/MainActivity.java'
s = io.open(p, encoding='utf-8').read()
old = '''                public void onClick(View v) {
                    filter = key;
                    new Prefs(MainActivity.this).setLastFilter(key);
                    buildFilters();
                    buildTimeline();
                }'''
new = '''                public void onClick(View v) {
                    filter = key;
                    listLimit = 40;
                    new Prefs(MainActivity.this).setLastFilter(key);
                    buildFilters();
                    buildTimeline();
                }'''
assert old in s
s = s.replace(old, new, 1)
old2 = '''                    query = e == null ? "" : e.toString();
                    buildTimeline();'''
new2 = '''                    query = e == null ? "" : e.toString();
                    listLimit = 40;
                    buildTimeline();'''
assert old2 in s
s = s.replace(old2, new2, 1)
io.open(p, 'w', encoding='utf-8').write(s)
print('main ok')

# ---------- C) shortcut: test capture
p = 'app/src/main/res/xml/shortcuts.xml'
s = io.open(p, encoding='utf-8').read()
if 'shortcutId="test"' not in s:
    block = '''
    <shortcut
        android:enabled="true"
        android:icon="@mipmap/ic_launcher"
        android:shortcutId="test"
        android:shortcutLongLabel="@string/sc_test_long"
        android:shortcutShortLabel="@string/sc_test">
        <intent
            android:action="android.intent.action.VIEW"
            android:targetClass="com.moffr77.guardcam.MainActivity"
            android:targetPackage="com.moffr77.guardcam">
            <extra
                android:name="open"
                android:value="test" />
        </intent>
        <categories android:name="android.shortcut.conversation" />
    </shortcut>
</shortcuts>'''
    s = s.replace('</shortcuts>', block, 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('shortcut ok')

p = 'app/src/main/res/values/strings.xml'
s = io.open(p, encoding='utf-8').read()
if 'sc_test' not in s:
    s = s.replace('</resources>', '''    <string name="sc_test">تجربة تصوير</string>
    <string name="sc_test_long">جرّب التصوير دلوقتي</string>
</resources>''', 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('strings ok')

# handle open=test in MainActivity
p = 'app/src/main/java/com/moffr77/guardcam/MainActivity.java'
s = io.open(p, encoding='utf-8').read()
old = '''        else if ("history".equals(open)) startActivity(new Intent(this, NotificationsActivity.class));'''
new = '''        else if ("history".equals(open)) startActivity(new Intent(this, NotificationsActivity.class));
        else if ("test".equals(open)) {
            try { startService(new Intent(this, GuardService.class)
                    .setAction(GuardService.ACTION_CAPTURE)
                    .putExtra(GuardService.EXTRA_TEST, true)); } catch (Throwable t) { }
        }'''
assert old in s
s = s.replace(old, new, 1)
io.open(p, 'w', encoding='utf-8').write(s)
print('main routing ok')
