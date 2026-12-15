import io

# ---- settings layout: CSV button after restore button
p = 'app/src/main/res/layout/activity_settings.xml'
s = io.open(p, encoding='utf-8').read()
old = '''                android:text="\u2b06 \u0627\u0633\u062a\u0631\u062c\u0627\u0639 \u0646\u0633\u062e\u0629 \u0627\u062d\u062a\u064a\u0627\u0637\u064a\u0629"
                android:textColor="@color/accent"
                android:textSize="14sp" />'''
new = old + '''
            <Button
                android:id="@+id/btnExportCsv"
                android:layout_width="match_parent"
                android:layout_height="48dp"
                android:layout_marginTop="10dp"
                android:background="@drawable/btn_dark"
                android:stateListAnimator="@null"
                android:text="\u062a\u0635\u062f\u064a\u0631 \u062c\u062f\u0648\u0644 \u0627\u0644\u0623\u062d\u062f\u0627\u062b (CSV)"
                android:textColor="@color/accent"
                android:textSize="14sp" />'''
assert old in s, 'restore button not found'
s = s.replace(old, new, 1)
io.open(p, 'w', encoding='utf-8').write(s)
print('layout ok')

# ---- MediaProvider: csv type
p = 'app/src/main/java/com/moffr77/guardcam/MediaProvider.java'
s = io.open(p, encoding='utf-8').read()
if '.csv' not in s:
    s = s.replace('        if (n.endsWith(".zip")) return "application/zip";',
                  '        if (n.endsWith(".zip")) return "application/zip";\n        if (n.endsWith(".csv")) return "text/csv";', 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('provider ok')

# ---- SettingsActivity: wire export
p = 'app/src/main/java/com/moffr77/guardcam/SettingsActivity.java'
s = io.open(p, encoding='utf-8').read()
anchor = '''        findViewById(R.id.btnAbout).setOnClickListener(new View.OnClickListener() {'''
assert anchor in s
block = '''        findViewById(R.id.btnExportCsv).setOnClickListener(new View.OnClickListener() {
            public void onClick(final View v) {
                v.setEnabled(false);
                new Thread(new Runnable() {
                    public void run() {
                        final File out;
                        try {
                            String stamp = new java.text.SimpleDateFormat("yyyy-MM-dd-HHmm", java.util.Locale.US)
                                    .format(new java.util.Date());
                            out = new File(Store.attemptsDir(SettingsActivity.this), "guardcam-events-" + stamp + ".csv");
                            java.io.FileOutputStream fos = new java.io.FileOutputStream(out);
                            fos.write(Csv.build(AttemptStore.load(SettingsActivity.this)).getBytes("UTF-8"));
                            fos.close();
                        } catch (Throwable t) {
                            runOnUiThread(new Runnable() {
                                public void run() {
                                    v.setEnabled(true);
                                    Toast.makeText(SettingsActivity.this, "مش قادر أعمل الجدول", Toast.LENGTH_LONG).show();
                                }
                            });
                            return;
                        }
                        runOnUiThread(new Runnable() {
                            public void run() {
                                v.setEnabled(true);
                                try {
                                    Intent i = new Intent(Intent.ACTION_SEND);
                                    i.setType("text/csv");
                                    i.putExtra(Intent.EXTRA_STREAM, MediaProvider.uriFor(out));
                                    i.putExtra(Intent.EXTRA_SUBJECT, "\u062c\u062f\u0648\u0644 \u0623\u062d\u062f\u0627\u062b \u0643\u0627\u0634\u0641 \u0627\u0644\u0644\u0635\u0648\u0635");
                                    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                                    startActivity(Intent.createChooser(i, "\u0627\u0628\u0639\u062a \u0627\u0644\u062c\u062f\u0648\u0644"));
                                } catch (Throwable t) {
                                    Toast.makeText(SettingsActivity.this, "\u0645\u0641\u064a\u0634 \u062a\u0637\u0628\u064a\u0642 \u064a\u0642\u062f\u0631 \u064a\u0633\u062a\u0642\u0628\u0644 \u0627\u0644\u0645\u0644\u0641", Toast.LENGTH_LONG).show();
                                }
                            }
                        });
                    }
                }).start();
            }
        });

'''
s = s.replace(anchor, block + anchor, 1)
io.open(p, 'w', encoding='utf-8').write(s)
print('settings ok')
