import io

# ---------- A) search also matches coordinates
p = 'app/src/main/java/com/moffr77/guardcam/AttemptFilter.java'
s = io.open(p, encoding='utf-8').read()
old = '''        String hay = nz(a.address) + " " + nz(a.note) + " " + typeLabel(a.type) + " "
                + dateText(a.ts) + " " + nz(a.error) + " " + nz(a.locSource);'''
new = '''        String coords = a.hasLoc ? String.format(Locale.US, "%.5f %.5f", a.lat, a.lon) : "";
        String hay = nz(a.address) + " " + nz(a.note) + " " + typeLabel(a.type) + " "
                + dateText(a.ts) + " " + nz(a.error) + " " + nz(a.locSource) + " " + coords;'''
assert old in s
s = s.replace(old, new, 1)
io.open(p, 'w', encoding='utf-8').write(s)
print('filter ok')

# ---------- B) lock screen: attempt counter
p = 'app/src/main/java/com/moffr77/guardcam/LockActivity.java'
s = io.open(p, encoding='utf-8').read()
old = '''        title.setText(gate ? "كاشف اللصوص مقفل" : (name + " مقفل"));'''
new = '''        title.setText(gate ? "كاشف اللصوص مقفل" : (name + " مقفل"));
        try {
            int fails = prefs.failCount();
            if (!gate && fails > 0) {
                TextView sub = new TextView(this);
                sub.setText("محاولة فاشلة رقم " + (fails + 1));
                sub.setTextSize(12);
                sub.setTextColor(0xFFFF8A95);
                sub.setGravity(android.view.Gravity.CENTER);
                sub.setPadding(0, 6, 0, 0);
                if (title.getParent() instanceof android.widget.LinearLayout) {
                    ((android.widget.LinearLayout) title.getParent()).addView(sub);
                }
            }
        } catch (Throwable t) { }'''
assert old in s
s = s.replace(old, new, 1)
io.open(p, 'w', encoding='utf-8').write(s)
print('lock ok')

# ---------- C) share event summary
p = 'app/src/main/res/layout/activity_detail.xml'
s = io.open(p, encoding='utf-8').read()
if 'btnShareEvent' not in s:
    old = '''        <Button
            android:id="@+id/btnDelete"'''
    new = '''        <Button
            android:id="@+id/btnShareEvent"
            android:layout_width="match_parent"
            android:layout_height="50dp"
            android:layout_marginTop="8dp"
            android:background="@drawable/btn_outline"
            android:stateListAnimator="@null"
            android:text="مشاركة الحدث كنص"
            android:textColor="@color/accent"
            android:textSize="14sp" />

        <Button
            android:id="@+id/btnDelete"'''
    assert old in s
    s = s.replace(old, new, 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('detail layout ok')

p = 'app/src/main/java/com/moffr77/guardcam/DetailActivity.java'
s = io.open(p, encoding='utf-8').read()
if 'btnShareEvent' not in s:
    old = '''        Button btnDeletePhoto = (Button) findViewById(R.id.btnDeletePhoto);'''
    new = '''        Button btnShareEvent = (Button) findViewById(R.id.btnShareEvent);
        if (btnShareEvent != null) {
            btnShareEvent.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    try {
                        Intent i = new Intent(Intent.ACTION_SEND);
                        i.setType("text/plain");
                        i.putExtra(Intent.EXTRA_SUBJECT, "حدث كاشف اللصوص");
                        i.putExtra(Intent.EXTRA_TEXT, AttemptFilter.summary(attempt));
                        startActivity(Intent.createChooser(i, "ابعت الحدث"));
                    } catch (Throwable t) { }
                }
            });
        }

        Button btnDeletePhoto = (Button) findViewById(R.id.btnDeletePhoto);'''
    assert old in s
    s = s.replace(old, new, 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('detail code ok')

# ---------- summary helper in AttemptFilter
p = 'app/src/main/java/com/moffr77/guardcam/AttemptFilter.java'
s = io.open(p, encoding='utf-8').read()
if 'public static String summary' not in s:
    helper = '''    /** ملخص نصي لحدث واحد، للمشاركة. */
    public static String summary(Attempt a) {
        if (a == null) return "";
        StringBuilder sb = new StringBuilder();
        sb.append("حدث كاشف اللصوص\\n");
        sb.append("النوع: ").append(typeLabel(a.type)).append('\\n');
        sb.append("الوقت: ").append(dateText(a.ts)).append('\\n');
        if (a.address != null && a.address.length() > 0) sb.append("المكان: ").append(a.address).append('\\n');
        if (a.hasLoc) sb.append(String.format(Locale.US, "الإحداثيات: %.6f, %.6f%n", a.lat, a.lon));
        sb.append("الحالة: ").append(a.status).append('\\n');
        sb.append("صور: ").append(a.photoPath != null && a.photoPath.length() > 0 ? "نعم" : "لا");
        return sb.toString();
    }

    private static String nz(String s) {'''
    s = s.replace('    private static String nz(String s) {', helper, 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('summary ok')
