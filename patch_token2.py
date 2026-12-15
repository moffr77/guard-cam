import sys

def patch(p, pairs):
    s = open(p, encoding='utf-8').read()
    for a, b in pairs:
        if a not in s:
            print("MISS", p, a[:80]); sys.exit(1)
        s = s.replace(a, b, 1)
    open(p, 'w', encoding='utf-8').write(s)
    print("ok", p)

# ---------- SetupActivity: تأكيد بمصدر واحد + مسح التأكيد لو الإيميل اتغيّر
patch('SetupActivity.java', [
("""                prefs.setEmail(mail);""",
 """                String prev = prefs.email();
                if (prev == null || !prev.equalsIgnoreCase(mail)) {
                    // الإيميل اتغيّر: التأكيد القديم ما بقاش صالح، فلازم كود جديد
                    prefs.setTokenVerified(false);
                    prefs.setTokenEmail("");
                }
                prefs.setEmail(mail);"""),

("""                final String err = Uploader.verify(SetupActivity.this, code);
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (err == null) {
                            prefs.setTokenVerified(true);
                            prefs.setTokenEmail(mail);
                            Toast.makeText(SetupActivity.this, "الإيميل اتأكد — الأحداث هتوصلك عليه", Toast.LENGTH_LONG).show();""",
 """                final String[] res = Uploader.verify(SetupActivity.this, code);
                final String err = res[0];
                final String boundEmail = res[1];
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (err == null) {
                            // Uploader.verify ظبّط الإيميل والتوكن على نفس القيمة
                            Toast.makeText(SetupActivity.this,
                                    "الإيميل اتأكد — الأحداث هتوصلك على " + boundEmail, Toast.LENGTH_LONG).show();"""),
])

# ---------- MainActivity: شريط «الإيميل محتاج تأكيد»
patch('MainActivity.java', [
("""        txtEmail.setText(mail == null || mail.length() == 0 ? "مفيش إيميل مسجل — اضغط للإعداد" : mail);
        bannerSetup.setVisibility(mail == null || mail.length() == 0 ? View.VISIBLE : View.GONE);""",
 """        boolean noMail = mail == null || mail.length() == 0;
        boolean needVerify = !noMail && !prefs.tokenVerified();
        txtEmail.setText(noMail ? "مفيش إيميل مسجل — اضغط للإعداد" : mail);
        if (noMail) {
            bannerSetup.setText("مفيش إيميل مسجل — اضغط هنا عشان تكتبه وتأكده");
            bannerSetup.setVisibility(View.VISIBLE);
        } else if (needVerify) {
            bannerSetup.setText("الإيميل محتاج تأكيد — اضغط هنا واكتب الكود اللي وصلك");
            bannerSetup.setVisibility(View.VISIBLE);
        } else {
            bannerSetup.setVisibility(View.GONE);
        }"""),
])

# ---------- GuardService: تسجيل سبب فشل الصوت/الفيديو
patch('GuardService.java', [
("""        if (prefs.video()) {
            try {
                File dir = Store.attemptsDir(GuardService.this);
                dir.mkdirs();
                File out = new File(dir, "video-" + System.currentTimeMillis() + ".mp4");
                VideoSession vs = new VideoSession();
                vs.start(this, out);
                videoSession = vs;
                mainHandler.postDelayed(audioTimeout, Math.max(15000, prefs.videoSeconds() * 1000L));
                return;
            } catch (Throwable t) {
                videoSession = null;
            }
        }

        try {
            recorder = new AudioRecorder();
            recorder.start(this);
            mainHandler.postDelayed(audioTimeout, MAX_AUDIO_MS);
        } catch (Throwable t) {
            recorder = null;
        }""",
 """        if (prefs.video()) {
            try {
                File dir = Store.attemptsDir(GuardService.this);
                dir.mkdirs();
                File out = new File(dir, "video-" + System.currentTimeMillis() + ".mp4");
                VideoSession vs = new VideoSession();
                vs.start(this, out);
                videoSession = vs;
                prefs.setMediaError("");
                mainHandler.postDelayed(audioTimeout, Math.max(15000, prefs.videoSeconds() * 1000L));
                return;
            } catch (Throwable t) {
                videoSession = null;
                prefs.setMediaError("فيديو: " + shortMsg(t));
            }
        }

        try {
            recorder = new AudioRecorder();
            recorder.start(this);
            prefs.setMediaError(prefs.video() ? prefs.mediaError() + " • صوت شغال" : "");
            mainHandler.postDelayed(audioTimeout, MAX_AUDIO_MS);
        } catch (Throwable t) {
            recorder = null;
            prefs.setMediaError(prefs.mediaError() + " • صوت: " + shortMsg(t));
        }"""),
("""    private synchronized void startAudio() {
        if (videoSession != null && videoSession.isRunning()) return;
        if (recorder != null && recorder.isRecording()) return;
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) return;""",
 """    private synchronized void startAudio() {
        if (videoSession != null && videoSession.isRunning()) return;
        if (recorder != null && recorder.isRecording()) return;
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            new Prefs(this).setMediaError("محتاج إذن المايك عشان يسجل صوت/فيديو");
            return;
        }"""),
])

# ---------- DiagnosticActivity: صف لخطأ الوسائط
patch('DiagnosticActivity.java', [
("""        addRow("▣ توكن الجهاز",""",
 """        String mediaErr = prefs.mediaError();
        if (mediaErr != null && mediaErr.length() > 0) {
            addRow("♪ آخر خطأ تسجيل", mediaErr, Boolean.FALSE, null, null);
        }
        addRow("▣ توكن الجهاز","""),
])
