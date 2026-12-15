import sys

p = 'app/src/main/java/com/moffr77/guardcam/GuardService.java'
s = open(p, encoding='utf-8').read()

# 1) استقبال فتح الشاشة لإيقاف التسجيل فورًا
a = """    private final BroadcastReceiver screenReceiver = new BroadcastReceiver() {"""
b = """    /** المستخدم فتح الشاشة: نوقف التسجيل على طول عشان الفيديو يتبعت بسرعة. */
    private final BroadcastReceiver presentReceiver = new BroadcastReceiver() {
        public void onReceive(Context context, Intent intent) {
            try {
                if (videoSession != null || (recorder != null && recorder.isRecording())) stopAudioAndAttach();
            } catch (Throwable t) { }
        }
    };

    private final BroadcastReceiver screenReceiver = new BroadcastReceiver() {"""
assert a in s; s = s.replace(a, b, 1)

a = """            registerReceiver(shutdownReceiver, off);"""
b = """            registerReceiver(shutdownReceiver, off);
            IntentFilter present = new IntentFilter();
            present.addAction(Intent.ACTION_USER_PRESENT);
            present.addAction(Intent.ACTION_SCREEN_ON);
            registerReceiver(presentReceiver, present);"""
assert a in s; s = s.replace(a, b, 1)

a = """        try { if (receiversOn) unregisterReceiver(shutdownReceiver); } catch (Throwable t) { }"""
b = """        try { if (receiversOn) unregisterReceiver(shutdownReceiver); } catch (Throwable t) { }
        try { if (receiversOn) unregisterReceiver(presentReceiver); } catch (Throwable t) { }"""
assert a in s; s = s.replace(a, b, 1)

# 2) بدء التسجيل في ثريد منفصل
a = """        if (ACTION_AUDIO_START.equals(action)) {
            startAudio();
            return START_STICKY;
        }"""
b = """        if (ACTION_AUDIO_START.equals(action)) {
            new Thread(new Runnable() {
                public void run() {
                    try { startAudio(); } catch (Throwable t) { }
                }
            }, "guardcam-audio-start").start();
            return START_STICKY;
        }"""
assert a in s; s = s.replace(a, b, 1)

# 3) فريم من الفيديو كصورة لو التصوير فشل
a = """                        if (isVideo) target.videoPath = mediaFile.getAbsolutePath();
                        else target.audioPath = mediaFile.getAbsolutePath();
                        AttemptStore.add(GuardService.this, target);"""
b = """                        if (isVideo) {
                            target.videoPath = mediaFile.getAbsolutePath();
                            if (target.photoPath == null || target.photoPath.length() == 0) {
                                File frame = frameFromVideo(mediaFile, target.id);
                                if (frame != null) target.photoPath = frame.getAbsolutePath();
                            }
                        } else target.audioPath = mediaFile.getAbsolutePath();
                        AttemptStore.add(GuardService.this, target);"""
assert a in s; s = s.replace(a, b, 1)

a = """    private void broadcastRefresh() {"""
b = """    /** فريم من الفيديو كصورة، لو التصوير فشل وقت الحدث (الكاميرا كانت مشغولة بالتسجيل). */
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

    private void broadcastRefresh() {"""
assert a in s; s = s.replace(a, b, 1)

open(p, 'w', encoding='utf-8').write(s)
print("guardservice ok")
