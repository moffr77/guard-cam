import io

# ---------- GuardService: RUNNING flag + notification tick when pause expires
p = 'app/src/main/java/com/moffr77/guardcam/GuardService.java'
s = io.open(p, encoding='utf-8').read()
if 'public static volatile boolean RUNNING' not in s:
    s = s.replace('    public static final String ACTION_REFRESH_NOTIF = "com.moffr77.guardcam.REFRESH_NOTIF";',
                  '    public static final String ACTION_REFRESH_NOTIF = "com.moffr77.guardcam.REFRESH_NOTIF";\n'
                  '    /** الخدمة شغالة دلوقتي؟ (نفس العملية) */\n'
                  '    public static volatile boolean RUNNING = false;', 1)
    # set RUNNING in onCreate / onDestroy
    if 'protected void onCreate()' in s:
        s = s.replace('    public void onCreate() {', '    public void onCreate() {\n        RUNNING = true;', 1)
    if 'public void onDestroy()' in s:
        s = s.replace('    public void onDestroy() {', '    public void onDestroy() {\n        RUNNING = false;', 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('running flag ok')
