import sys

def patch(p, pairs):
    s = open(p, encoding='utf-8').read()
    for a, b in pairs:
        if a not in s:
            print("MISS", p, a[:70]); sys.exit(1)
        s = s.replace(a, b, 1)
    open(p, 'w', encoding='utf-8').write(s)
    print("ok", p)

patch('MainActivity.java', [
("""    private TextView txtStatus, txtStatusSub, txtEmpty, txtEmail, txtLastLoc, bannerSetup;""",
 """    private TextView txtStatus, txtStatusSub, txtEmpty, txtEmail, txtLastLoc, bannerSetup, txtAutoCheck;
    private static boolean autoCheckRanThisProcess = false;"""),

("""        bannerSetup = (TextView) findViewById(R.id.bannerSetup);""",
 """        bannerSetup = (TextView) findViewById(R.id.bannerSetup);
        txtAutoCheck = (TextView) findViewById(R.id.txtAutoCheck);
        if (txtAutoCheck != null) {
            txtAutoCheck.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    startActivity(new Intent(MainActivity.this, DiagnosticActivity.class));
                }
            });
        }"""),

("""        refresh();
    }

    @Override
    protected void onPause() {""",
 """        refresh();
        maybeAutoCheck();
    }

    /** فحص تلقائي أول ما التطبيق يفتح (مرة كل ١٠ دقايق على الأكثر). */
    private void maybeAutoCheck() {
        try {
            if (txtAutoCheck == null) return;
            if (autoCheckRanThisProcess) { updateAutoCheckText(); return; }
            long last = prefs.autoCheckAt();
            if (System.currentTimeMillis() - last < 10L * 60L * 1000L) { updateAutoCheckText(); return; }
            autoCheckRanThisProcess = true;
            txtAutoCheck.setText("الفحص التلقائي بيشتغل دلوقتي... (كاميرا، مايك، موقع، سيرفر)");
            new Thread(new Runnable() {
                public void run() {
                    try { AutoCheck.run(MainActivity.this); } catch (Throwable t) { }
                    runOnUiThread(new Runnable() {
                        public void run() { updateAutoCheckText(); }
                    });
                }
            }, "guardcam-autocheck").start();
        } catch (Throwable t) { }
    }

    private void updateAutoCheckText() {
        try {
            String s = AutoCheck.summary(this);
            txtAutoCheck.setText(s.length() == 0
                    ? "الفحص التلقائي: لسه ما اتعملش — دوس هنا عشان تفتح فحص شامل"
                    : ("الفحص التلقائي: " + s + " — دوس للتفاصيل"));
        } catch (Throwable t) { }
    }

    @Override
    protected void onPause() {"""),
])

patch('DiagnosticActivity.java', [
("""    private void buildStatic() {""",
 """    private void buildStatic() {
        // نتايج الفحص التلقائي اللي اشتغل أول ما التطبيق فتح
        List<AutoCheck.Item> auto = AutoCheck.last(this);
        if (!auto.isEmpty()) {
            addRow("⏱ الفحص التلقائي", "اتعمل لوحده أول ما التطبيق فتح — النتايج تحت", null, null, null);
            for (int i = 0; i < auto.size(); i++) {
                AutoCheck.Item it = auto.get(i);
                addRow(it.name, it.detail, Boolean.valueOf(it.ok), null, null);
            }
        }
        addRow("▣ توكن الجهاز",
                prefs.tokenVerified()
                        ? ("متأكد على " + prefs.tokenEmail() + " — الأحداث بتتبعت عليه بس")
                        : "لسه ما اتأكدش — من الإعدادات ← الإعداد الأولي، اكتب كود التأكيد",
                prefs.tokenVerified() ? Boolean.TRUE : null, null, null);
"""),
])
