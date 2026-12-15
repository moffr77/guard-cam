import sys

def patch(p, pairs):
    s = open(p, encoding='utf-8').read()
    for a, b in pairs:
        if a not in s:
            print("MISS", p, a[:80]); sys.exit(1)
        s = s.replace(a, b, 1)
    open(p, 'w', encoding='utf-8').write(s)
    print("ok", p)

# ---------- 1) كل الميزات مفعّلة افتراضيًا (SMS كمان)
patch('app/src/main/java/com/moffr77/guardcam/Prefs.java', [
("""    public boolean smsFallback() { return sp.getBoolean("smsFallback", false); }""",
 """    public boolean smsFallback() { return sp.getBoolean("smsFallback", true); }"""),
])

# ---------- 2) بعد الإعداد: الحماية تبقى شغالة تلقائيًا
patch('app/src/main/java/com/moffr77/guardcam/SetupActivity.java', [
("""                        if (err == null) {
                            // Uploader.verify ظبّط الإيميل والتوكن على نفس القيمة""",
 """                        if (err == null) {
                            // كل حاجة مفعّلة من أول تشغيل: نشغّل الحماية على طول
                            prefs.setEnabled(true);
                            try {
                                Intent svc = new Intent(SetupActivity.this, GuardService.class);
                                svc.setAction(GuardService.ACTION_START);
                                if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(svc);
                                else startService(svc);
                            } catch (Throwable t) { }
                            // Uploader.verify ظبّط الإيميل والتوكن على نفس القيمة"""),
])

# ---------- 3) GuardService: بدء التسجيل في الخلفية + إيقافه عند فتح الشاشة + صورة من الفيديو
patch('app/src/main/java/com/moffr77/guardcam/GuardService.java', [
# 3.1 استقبال فتح الشاشة (ACTION_USER_PRESENT) لإيقاف التسجيل فورًا
("""    private final BroadcastReceiver screenReceiver = new BroadcastReceiver() {""",
 """    /** المستخدم فتح الشاشة: نوقف التسجيل على طول عشان الفيديو يتبعت بسرعة. */
    private final BroadcastReceiver presentReceiver = new BroadcastReceiver() {
        public void onReceive(Context context, Intent intent) {
            try {
                if (videoSession != null || (recorder != null && recorder.isRecording())) stopAudioAndAttach();
            } catch (Throwable t) { }
        }
    };

    private final BroadcastReceiver screenReceiver = new BroadcastReceiver() {"""),
("""            IntentFilter off = new IntentFilter();
            off.addAction(Intent.ACTION_SHUTDOWN);
            off.addAction(Intent.ACTION_REBOOT);
            registerReceiver(shutdownReceiver, off);""",
 """            IntentFilter off = new IntentFilter();
            off.addAction(Intent.ACTION_SHUTDOWN);
            off.addAction(Intent.ACTION_REBOOT);
            registerReceiver(shutdownReceiver, off);
            IntentFilter present = new IntentFilter();
            present.addAction(Intent.ACTION_USER_PRESENT);
            present.addAction(Intent.ACTION_SCREEN_ON);
            registerReceiver(presentReceiver, present);"""),
("""        try { if (receiversOn) unregisterReceiver(shutdownReceiver); } catch (Throwable t) { }""",
 """        try { if (receiversOn) unregisterReceiver(shutdownReceiver); } catch (Throwable t) { }
        try { if (receiversOn) unregisterReceiver(presentReceiver); } catch (Throwable t) { }"""),
# 3.2 بدء التسجيل في ثريد منفصل (ما يعطّلش الواجهة ويسمح للكاميرا تفتح)
("""        if (ACTION_AUDIO_START.equals(action)) {
            startAudio();
            return START_STICKY;
        }""",
 """        if (ACTION_AUDIO_START.equals(action)) {
            new Thread(new Runnable() {
                public void run() {
                    try { startAudio(); } catch (Throwable t) { }
                }
            }, "guardcam-audio-start").start();
            return START_STICKY;
        }"""),
# 3.3 لو الكاميرا كانت مشغولة بالتصوير: ناخد فريم من الفيديو كصورة
("""                    if (isVideo) target.videoPath = mediaFile.getAbsolutePath();
                    else target.audioPath = mediaFile.getAbsolutePath();
                    AttemptStore.add(GuardService.this, target);""",
 """                    if (isVideo) {
                        target.videoPath = mediaFile.getAbsolutePath();
                        if (target.photoPath == null || target.photoPath.length() == 0) {
                            File frame = frameFromVideo(mediaFile, target.id);
                            if (frame != null) target.photoPath = frame.getAbsolutePath();
                        }
                    } else target.audioPath = mediaFile.getAbsolutePath();
                    AttemptStore.add(GuardService.this, target);"""),
("""    private void broadcastRefresh() {""",
 """    /** بياخد فريم من الفيديو ويحفظه كصورة لو التصوير فشل وقت الحدث (الكاميرا كانت مشغولة بالتسجيل). */
    private File frameFromVideo(File video, String attemptId) {
        android.media.MediaMetadataRetriever r = new android.media.MediaMetadataRetriever();
        try {
            r.setDataSource(video.getAbsolutePath());
            android.graphics.Bitmap bmp = r.getFrameAtTime(500000L, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
            if (bmp == null) bmp = r.getFrameAtTime(0);
            if (bmp == null) return null;
            File out = new File(Store.attemptsDir(this), attemptId + ".jpg");
            java.io.FileOutputStream fos = new java.io.FileOutputStream(out);
            bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, fos);
            fos.close();
            return out;
        } catch (Throwable t) {
            return null;
        } finally {
            try { r.release(); } catch (Throwable t) { }
        }
    }

    private void broadcastRefresh() {"""),
])
