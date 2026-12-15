import io

# ---------- main layout: paused banner after bannerSetup
p = 'app/src/main/res/layout/activity_main.xml'
s = io.open(p, encoding='utf-8').read()
if 'bannerPaused' not in s:
    anchor = 'android:id="@+id/bannerSetup"'
    i = s.index(anchor)
    end = s.index('/>', i) + 2
    banner = '''

        <TextView
            android:id="@+id/bannerPaused"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginTop="12dp"
            android:background="@drawable/card_alert"
            android:padding="14dp"
            android:text="الحماية موقوفة مؤقتًا"
            android:textColor="@color/accent_light"
            android:textSize="13sp"
            android:visibility="gone" />'''
    s = s[:end] + banner + s[end:]
    io.open(p, 'w', encoding='utf-8').write(s)
    print('banner added')

# ---------- MainActivity: paused banner + clear-search empty state
p = 'app/src/main/java/com/moffr77/guardcam/MainActivity.java'
s = io.open(p, encoding='utf-8').read()

old = '''        if (shown.isEmpty()) {
            txtEmpty.setVisibility(View.VISIBLE);
            return;
        }'''
new = '''        if (shown.isEmpty()) {
            txtEmpty.setVisibility(View.VISIBLE);
            final boolean searching = query != null && query.trim().length() > 0;
            txtEmpty.setText(searching ? "مفيش نتائج للبحث — اضغط هنا لمسح البحث" : "لا توجد أحداث بعد");
            txtEmpty.setOnClickListener(searching ? new View.OnClickListener() {
                public void onClick(View v) {
                    query = "";
                    android.widget.EditText ed = (android.widget.EditText) findViewById(R.id.edSearch);
                    if (ed != null) ed.setText("");
                    buildTimeline();
                }
            } : null);
            return;
        }'''
assert old in s
s = s.replace(old, new, 1)

# paused banner refresh: hook into refresh() via a helper called from refresh
old2 = '''    private void buildFilters() {'''
new2 = '''    private void refreshPausedBanner() {
        try {
            final TextView b = (TextView) findViewById(R.id.bannerPaused);
            if (b == null) return;
            Prefs p = new Prefs(this);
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
            }
        } catch (Throwable t) { }
    }

    private void buildFilters() {'''
assert old2 in s
s = s.replace(old2, new2, 1)
io.open(p, 'w', encoding='utf-8').write(s)
print('main ok')
