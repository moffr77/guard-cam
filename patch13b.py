import io

# ---------- MainActivity: "protection stopped" banner
p = 'app/src/main/java/com/moffr77/guardcam/MainActivity.java'
s = io.open(p, encoding='utf-8').read()
old = '''            Prefs p = new Prefs(this);
            if (p.paused()) {
                b.setVisibility(View.VISIBLE);
                b.setText("\\u23f8 الحماية موقوفة مؤقتًا — فاضل " + p.pauseMinutesLeft() + " دقيقة. اضغط للرجوع الآن.");
                b.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        new Prefs(MainActivity.this).resumeNow();
                        refresh();
                    }
                });
            } else {
                b.setVisibility(View.GONE);
                b.setOnClickListener(null);
            }'''
new = '''            Prefs p = new Prefs(this);
            if (p.paused()) {
                b.setVisibility(View.VISIBLE);
                b.setText("\\u23f8 الحماية موقوفة مؤقتًا — فاضل " + p.pauseMinutesLeft() + " دقيقة. اضغط للرجوع الآن.");
                b.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        new Prefs(MainActivity.this).resumeNow();
                        refresh();
                    }
                });
            } else if (p.enabled() && !GuardService.RUNNING) {
                b.setVisibility(View.VISIBLE);
                b.setText("\\u26a0 الحماية مفعّلة بس الخدمة مش شغالة. اضغط للتشغيل.");
                b.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        try {
                            Intent svc = new Intent(MainActivity.this, GuardService.class);
                            svc.setAction(GuardService.ACTION_START);
                            if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(svc);
                            else startService(svc);
                            Toast.makeText(MainActivity.this, "بنجهّز الحماية…", Toast.LENGTH_SHORT).show();
                        } catch (Throwable t) {
                            Toast.makeText(MainActivity.this, "مش قادر أشغّل الخدمة دلوقتي", Toast.LENGTH_LONG).show();
                        }
                    }
                });
            } else {
                b.setVisibility(View.GONE);
                b.setOnClickListener(null);
            }'''
assert old in s
s = s.replace(old, new, 1)
io.open(p, 'w', encoding='utf-8').write(s)
print('main ok')
