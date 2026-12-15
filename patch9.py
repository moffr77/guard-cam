import io

# ---------- B) result counter above the list
p = 'app/src/main/res/layout/activity_main.xml'
s = io.open(p, encoding='utf-8').read()
if 'txtResultCount' not in s:
    anchor = 'android:id="@+id/filterContainer"'
    i = s.index(anchor)
    start = s.rindex('<LinearLayout', 0, i)
    block = '''<TextView
            android:id="@+id/txtResultCount"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginTop="10dp"
            android:gravity="right"
            android:textColor="@color/text_secondary"
            android:textSize="12sp"
            android:visibility="gone" />

        '''
    s = s[:start] + block + s[start:]
    io.open(p, 'w', encoding='utf-8').write(s)
    print('count view ok')

# ---------- B) MainActivity: fill the counter
p = 'app/src/main/java/com/moffr77/guardcam/MainActivity.java'
s = io.open(p, encoding='utf-8').read()
old = '''        if (shown.isEmpty()) {
            txtEmpty.setVisibility(View.VISIBLE);'''
new = '''        TextView count = (TextView) findViewById(R.id.txtResultCount);
        if (count != null) {
            boolean filtered = (query != null && query.trim().length() > 0) || !"all".equals(filter);
            count.setVisibility(filtered && !shown.isEmpty() ? View.VISIBLE : View.GONE);
            if (!shown.isEmpty()) count.setText(shown.size() + " نتيجة");
        }
        if (shown.isEmpty()) {
            txtEmpty.setVisibility(View.VISIBLE);'''
assert old in s
s = s.replace(old, new, 1)
io.open(p, 'w', encoding='utf-8').write(s)
print('count code ok')

# ---------- A) Stats: share summary button
p = 'app/src/main/res/layout/activity_stats.xml'
s = io.open(p, encoding='utf-8').read()
if 'btnShareStats' not in s:
    old = '''        <Button
            android:id="@+id/btnStatsBack"'''
    new = '''        <Button
            android:id="@+id/btnShareStats"
            android:layout_width="match_parent"
            android:layout_height="50dp"
            android:layout_marginTop="14dp"
            android:background="@drawable/btn_dark"
            android:stateListAnimator="@null"
            android:text="مشاركة الملخص"
            android:textColor="@color/accent"
            android:textSize="14sp" />

        <Button
            android:id="@+id/btnStatsBack"'''
    assert old in s
    s = s.replace(old, new, 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('stats button ok')

p = 'app/src/main/java/com/moffr77/guardcam/StatsActivity.java'
s = io.open(p, encoding='utf-8').read()
if 'btnShareStats' not in s:
    old = '''        findViewById(R.id.btnStatsBack).setOnClickListener(new View.OnClickListener() {'''
    new = '''        final Stats stats = s;
        findViewById(R.id.btnShareStats).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    Intent i = new Intent(Intent.ACTION_SEND);
                    i.setType("text/plain");
                    i.putExtra(Intent.EXTRA_SUBJECT, "إحصائيات كاشف اللصوص");
                    i.putExtra(Intent.EXTRA_TEXT, summary(stats));
                    startActivity(Intent.createChooser(i, "ابعت الملخص"));
                } catch (Throwable t) { }
            }
        });

        findViewById(R.id.btnStatsBack).setOnClickListener(new View.OnClickListener() {'''
    assert old in s
    s = s.replace(old, new, 1)
    helper = '''    /** ملخص نصي للمشاركة. */
    public static String summary(Stats s) {
        String hour = s.busiestHour < 0 ? "مفيش" : String.format(java.util.Locale.US, "%02d:00", s.busiestHour);
        return "إحصائيات كاشف اللصوص\\n"
                + "كل الأحداث: " + s.total + "\\n"
                + "هذا الشهر: " + s.thisMonth + "\\n"
                + "الشهر اللي فات: " + s.prevMonth + "\\n"
                + "آخر ٧ أيام: " + s.last7 + "\\n"
                + "المتوسط اليومي: " + String.format(java.util.Locale.US, "%.1f", s.perDay) + "\\n"
                + "أكتر ساعة: " + hour + "\\n"
                + "اتبعتت: " + s.sent + " • في الانتظار: " + s.waiting;
    }

    private void buildBars(Stats s) {'''
    s = s.replace('    private void buildBars(Stats s) {', helper, 1)
    if 'import android.content.Intent;' not in s:
        s = s.replace('import android.os.Bundle;', 'import android.content.Intent;\nimport android.os.Bundle;', 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('stats code ok')
