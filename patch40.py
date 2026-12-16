import io, os, sys
os.chdir('/home/sandbox/guardcam')
B = 'app/src/main/java/com/moffr77/guardcam/'
L = 'app/src/main/res/layout/'

def rd(p): return io.open(p, encoding='utf-8').read()
def wr(p, s): io.open(p, 'w', encoding='utf-8').write(s)
def sub1(s, old, new, label):
    if old not in s: print('MISS', label); sys.exit(1)
    if s.count(old) != 1: print('DUP', label); sys.exit(1)
    print('ok', label); return s.replace(old, new)

# 1) Prefs
p = B + 'Prefs.java'; s = rd(p)
if 'bioUnlock' not in s:
    s = sub1(s, '    public boolean appGate() { return sp.getBoolean("appGate", false); }',
'''    public boolean appGate() { return sp.getBoolean("appGate", false); }
    public boolean bioUnlock() { return sp.getBoolean("bioUnlock", false); }
    public void setBioUnlock(boolean v) { sp.edit().putBoolean("bioUnlock", v).apply(); }''', 'prefs bio')
    wr(p, s)
else: print('prefs skip')

# 2) Manifest permissions
p = 'app/src/main/AndroidManifest.xml'; s = rd(p)
if 'USE_BIOMETRIC' not in s:
    s = sub1(s, '    <uses-permission android:name="android.permission.WAKE_LOCK" />',
'''    <uses-permission android:name="android.permission.WAKE_LOCK" />
    <uses-permission android:name="android.permission.USE_BIOMETRIC" />
    <uses-permission android:name="android.permission.USE_FINGERPRINT" />''', 'manifest bio')
    wr(p, s)
else: print('manifest skip')

# 3) LockActivity layout: زر البصمة
p = L + 'activity_lock.xml'; s = rd(p)
if 'btnBio' not in s:
    s = sub1(s, '''    <Button
        android:id="@+id/btnLockBack"''',
'''    <Button
        android:id="@+id/btnBio"
        android:layout_width="match_parent"
        android:layout_height="50dp"
        android:layout_marginTop="10dp"
        android:background="@drawable/btn_outline"
        android:stateListAnimator="@null"
        android:text="فتح بالبصمة"
        android:textColor="@color/accent_light"
        android:textSize="14sp"
        android:visibility="gone" />

    <Button
        android:id="@+id/btnLockBack"''', 'lock layout bio')
    wr(p, s)
else: print('lock layout skip')

# 4) LockActivity: منطق البصمة + دالة النجاح المشتركة
p = B + 'LockActivity.java'; s = rd(p)
if 'startBiometric' not in s:
    s = sub1(s, '    private boolean capturing = false;',
                 '    private boolean capturing = false;\n    private boolean bioRunning = false;', 'lock field')
    s = sub1(s, '''                if (Util.checkPassword(prefs, pass.getText().toString())) {
                    gateFails = 0; // نجح — العدّاد يرجع من الأول
                    prefs.setUnlockAt(System.currentTimeMillis());
                    if (gate) {
                        Intent back = new Intent(LockActivity.this, MainActivity.class);
                        back.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                        startActivity(back);
                    }
                    finish();
                } else {''',
'''                if (Util.checkPassword(prefs, pass.getText().toString())) {
                    unlocked(prefs, gate);
                } else {''', 'lock success path')
    s = sub1(s, '''        findViewById(R.id.btnLockBack).setOnClickListener(new View.OnClickListener() {''',
'''        Button bioBtn = (Button) findViewById(R.id.btnBio);
        boolean bioOn = prefs.bioUnlock() && Biometrics.available(this);
        if (bioBtn != null) {
            bioBtn.setVisibility(bioOn ? View.VISIBLE : View.GONE);
            bioBtn.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { startBiometric(prefs, gate); }
            });
        }
        if (bioOn) startBiometric(prefs, gate);

        findViewById(R.id.btnLockBack).setOnClickListener(new View.OnClickListener() {''', 'lock bio wiring')
    s = sub1(s, '''    @Override
    public void onBackPressed() {''',
'''    /** فتح ناجح — بالبصمة أو بكلمة المرور. */
    private void unlocked(Prefs prefs, boolean gate) {
        gateFails = 0;
        prefs.setUnlockAt(System.currentTimeMillis());
        if (gate) {
            Intent back = new Intent(this, MainActivity.class);
            back.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(back);
        }
        finish();
    }

    /** طلب البصمة. لو الجهاز مش داعم أو المستخدم لغى، كلمة المرور بديل. */
    private void startBiometric(final Prefs prefs, final boolean gate) {
        if (bioRunning) return;
        bioRunning = true;
        Biometrics.prompt(this, "فتح كاشف اللصوص", new Biometrics.Callback() {
            public void onSuccess() {
                bioRunning = false;
                unlocked(prefs, gate);
            }

            public void onFailed() {
                bioRunning = false;
            }
        });
    }

    @Override
    public void onBackPressed() {''', 'lock bio methods')
    wr(p, s)
else: print('lock skip')

# 5) SettingsActivity: سويتش البصمة
p = B + 'SettingsActivity.java'; s = rd(p)
if 'swBio' not in s:
    s = sub1(s, '''        findViewById(R.id.btnAbout).setOnClickListener(new View.OnClickListener() {''',
'''        Switch bio = (Switch) findViewById(R.id.swBio);
        View bioRow = findViewById(R.id.rowBio);
        if (bio != null && bioRow != null) {
            bioRow.setVisibility(Biometrics.available(this) ? View.VISIBLE : View.GONE);
            bio.setChecked(p.bioUnlock());
            bio.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                public void onCheckedChanged(CompoundButton b, boolean checked) {
                    if (binding) return;
                    Prefs q = new Prefs(SettingsActivity.this);
                    if (checked && !q.appGate()) {
                        Toast.makeText(SettingsActivity.this, "فعّل «كلمة المرور عند فتح التطبيق» الأول", Toast.LENGTH_LONG).show();
                        binding = true;
                        b.setChecked(false);
                        binding = false;
                        return;
                    }
                    q.setBioUnlock(checked);
                }
            });
        }

        findViewById(R.id.btnAbout).setOnClickListener(new View.OnClickListener() {''', 'settings bio')
    wr(p, s)
else: print('settings skip')

# 6) Settings layout: صف البصمة
p = L + 'activity_settings.xml'; s = rd(p)
if 'swBio' not in s:
    s = sub1(s, '''                <Switch
                    android:id="@+id/swAppGate"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:layout_marginStart="10dp"
                    android:thumbTint="@color/switch_thumb"
                    android:trackTint="@color/switch_track" />
            </LinearLayout>
        </LinearLayout>''',
'''                <Switch
                    android:id="@+id/swAppGate"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:layout_marginStart="10dp"
                    android:thumbTint="@color/switch_thumb"
                    android:trackTint="@color/switch_track" />
            </LinearLayout>

            <LinearLayout
                android:id="@+id/rowBio"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginTop="14dp"
                android:gravity="center_vertical"
                android:orientation="horizontal"
                android:visibility="gone">

                <LinearLayout
                    android:layout_width="0dp"
                    android:layout_height="wrap_content"
                    android:layout_weight="1"
                    android:orientation="vertical">

                    <TextView
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:gravity="right"
                        android:text="فتح التطبيق بالبصمة"
                        android:textColor="@color/text_primary"
                        android:textSize="15sp" />

                    <TextView
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:layout_marginTop="3dp"
                        android:gravity="right"
                        android:lineSpacingExtra="2dp"
                        android:text="بدل كتابة كلمة المرور — وكلمة المرور تفضل بديل احتياطي"
                        android:textColor="@color/text_secondary"
                        android:textSize="12sp" />
                </LinearLayout>

                <Switch
                    android:id="@+id/swBio"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:layout_marginStart="10dp"
                    android:thumbTint="@color/switch_thumb"
                    android:trackTint="@color/switch_track" />
            </LinearLayout>
        </LinearLayout>''', 'settings layout bio')
    wr(p, s)
else: print('settings layout skip')
print('DONE')
