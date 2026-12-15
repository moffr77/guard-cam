import io

# ---------- Stats: previous month + per-day average
p = 'app/src/main/java/com/moffr77/guardcam/Stats.java'
s = io.open(p, encoding='utf-8').read()
s = s.replace('    public int busiestHour = -1;',
              '    public int busiestHour = -1;\n    public int prevMonth = 0;\n    public double perDay = 0;', 1)
s = s.replace('''        int[] hours = new int[24];
        for (Attempt a : list) {''',
              '''        Calendar prev = Calendar.getInstance();
        prev.setTimeInMillis(now);
        prev.add(Calendar.MONTH, -1);
        int prevMonthNum = prev.get(Calendar.MONTH);
        int prevYear = prev.get(Calendar.YEAR);
        long oldest = now;

        int[] hours = new int[24];
        for (Attempt a : list) {
            if (a.ts > 0 && a.ts < oldest) oldest = a.ts;''', 1)
s = s.replace('''            if (t.get(Calendar.MONTH) == month && t.get(Calendar.YEAR) == year) s.thisMonth++;''',
              '''            if (t.get(Calendar.MONTH) == month && t.get(Calendar.YEAR) == year) s.thisMonth++;
            if (t.get(Calendar.MONTH) == prevMonthNum && t.get(Calendar.YEAR) == prevYear) s.prevMonth++;''', 1)
s = s.replace('''        s.busiestHour = bestCount > 0 ? best : -1;
        return s;''',
              '''        s.busiestHour = bestCount > 0 ? best : -1;
        long days = Math.max(1L, (now - oldest) / dayMs + 1L);
        if (days > 90L) days = 90L;
        s.perDay = s.total / (double) days;
        return s;''', 1)
io.open(p, 'w', encoding='utf-8').write(s)
print('stats ok')

# ---------- StatsActivity: show the two new numbers
p = 'app/src/main/java/com/moffr77/guardcam/StatsActivity.java'
s = io.open(p, encoding='utf-8').read()
old = '''        ((TextView) findViewById(R.id.txtStatHour)).setText(s.busiestHour < 0'''
new = '''        ((TextView) findViewById(R.id.txtStatPrev)).setText("الشهر اللي فات: " + s.prevMonth
                + " • المتوسط اليومي: " + String.format(java.util.Locale.US, "%.1f", s.perDay));
        ((TextView) findViewById(R.id.txtStatHour)).setText(s.busiestHour < 0'''
assert old in s
s = s.replace(old, new, 1)
io.open(p, 'w', encoding='utf-8').write(s)
print('stats screen ok')

# ---------- stats layout: new TextView
p = 'app/src/main/res/layout/activity_stats.xml'
s = io.open(p, encoding='utf-8').read()
old = '''            <TextView
                android:id="@+id/txtStatHour"'''
new = '''            <TextView
                android:id="@+id/txtStatPrev"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginTop="8dp"
                android:gravity="right"
                android:textColor="@color/text_secondary"
                android:textSize="13sp" />

            <TextView
                android:id="@+id/txtStatHour"'''
assert old in s
s = s.replace(old, new, 1)
io.open(p, 'w', encoding='utf-8').write(s)
print('stats layout ok')
