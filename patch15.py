import io

# ---------- A) AttemptStore.add: never trim unsent events
p = 'app/src/main/java/com/moffr77/guardcam/AttemptStore.java'
s = io.open(p, encoding='utf-8').read()
old = '''        if (list.size() > Cleanup.MAX_EVENTS) {
            for (int i = Cleanup.MAX_EVENTS; i < list.size(); i++) deleteFiles(list.get(i));
            list = new ArrayList<Attempt>(list.subList(0, Cleanup.MAX_EVENTS));
        }'''
new = '''        if (list.size() > Cleanup.MAX_EVENTS) {
            // بنقصّر العدد من الأقدم، وبنسيب أي حدث لسه مااتبعتش عشان مفيش بيانات تتبعت تضيع
            List<Attempt> keep = new ArrayList<Attempt>();
            int dropped = 0;
            for (Attempt x : list) {
                boolean unsent = "pending".equals(x.status) || "failed".equals(x.status);
                if (dropped < list.size() - Cleanup.MAX_EVENTS && !unsent) {
                    deleteFiles(x);
                    dropped++;
                    continue;
                }
                keep.add(x);
            }
            list = keep;
        }'''
assert old in s
s = s.replace(old, new, 1)
io.open(p, 'w', encoding='utf-8').write(s)
print('store ok')

# ---------- B) CSV: Arabic status
p = 'app/src/main/java/com/moffr77/guardcam/Csv.java'
s = io.open(p, encoding='utf-8').read()
old = '''              .append(cell(a.status)).append(',')'''
new = '''              .append(cell(AttemptFilter.statusLabel(a.status))).append(',')'''
assert old in s
s = s.replace(old, new, 1)
io.open(p, 'w', encoding='utf-8').write(s)
print('csv ok')

# ---------- C) "show more" in the log
p = 'app/src/main/res/layout/activity_main.xml'
s = io.open(p, encoding='utf-8').read()
if 'btnMoreEvents' not in s:
    anchor = 'android:id="@+id/listContainer"'
    i = s.index(anchor)
    end = s.index('/>', i) + 2
    btn = '''

        <Button
            android:id="@+id/btnMoreEvents"
            android:layout_width="match_parent"
            android:layout_height="46dp"
            android:layout_marginTop="10dp"
            android:background="@drawable/btn_outline"
            android:stateListAnimator="@null"
            android:text="عرض المزيد"
            android:textColor="@color/accent"
            android:textSize="14sp"
            android:visibility="gone" />'''
    s = s[:end] + btn + s[end:]
    io.open(p, 'w', encoding='utf-8').write(s)
    print('layout ok')

p = 'app/src/main/java/com/moffr77/guardcam/MainActivity.java'
s = io.open(p, encoding='utf-8').read()
if 'btnMoreEvents' not in s:
    s = s.replace('    private boolean sortOldest = false;',
                  '    private boolean sortOldest = false;\n    private int listLimit = 40;', 1)
    s = s.replace('        for (int i = 0; i < list.size() && shown.size() < 40; i++) {',
                  '        for (int i = 0; i < list.size() && shown.size() < listLimit; i++) {', 1)
    old = '''        TextView count = (TextView) findViewById(R.id.txtResultCount);'''
    new = '''        View more = findViewById(R.id.btnMoreEvents);
        if (more != null) {
            boolean hasMore = shown.size() >= listLimit && list.size() > listLimit;
            more.setVisibility(hasMore ? View.VISIBLE : View.GONE);
            more.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    listLimit += 40;
                    buildTimeline();
                }
            });
        }

        TextView count = (TextView) findViewById(R.id.txtResultCount);'''
    assert old in s
    s = s.replace(old, new, 1)
    io.open(p, 'w', encoding='utf-8').write(s)
    print('main ok')
