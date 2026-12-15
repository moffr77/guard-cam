import io

# ---------- SettingsActivity: wire swAppGate
p = 'app/src/main/java/com/moffr77/guardcam/SettingsActivity.java'
s = io.open(p, encoding='utf-8').read()
if 'swAppGate' not in s:
    old = '''        findViewById(R.id.btnAbout).setOnClickListener(new View.OnClickListener() {'''
    new = '''        Switch gate = (Switch) findViewById(R.id.swAppGate);
        if (gate != null) {
            gate.setChecked(p.appGate());
            gate.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                public void onCheckedChanged(CompoundButton b, boolean checked) {
                    if (binding) return;
                    if (checked) {
                        Prefs q = new Prefs(SettingsActivity.this);
                        boolean hasPass = q.pass() != null && q.pass().indexOf(':') > 0;
                        if (!hasPass) {
                            Toast.makeText(SettingsActivity.this, "عيّن كلمة المرور الأول من الإعداد الأولي", Toast.LENGTH_LONG).show();
                            binding = true;
                            b.setChecked(false);
                            binding = false;
                            return;
                        }
                    }
                    new Prefs(SettingsActivity.this).setAppGate(checked);
                }
            });
        }

        findViewById(R.id.btnAbout).setOnClickListener(new View.OnClickListener() {'''
    assert old in s
    s = s.replace(old, new, 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('settings ok')
