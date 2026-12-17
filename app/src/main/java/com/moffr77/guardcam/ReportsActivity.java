package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.List;

/** شاشة التقارير: فترة + ملخص + تصدير PDF/نص + فتح السجل. */
public class ReportsActivity extends Activity {

    private LinearLayout chips;
    private TextView summary;
    private TextView pendingTitle;
    private TextView pendingBody;
    private View pendingRetry;
    private Prefs prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reports);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        prefs = new Prefs(this);
        chips = (LinearLayout) findViewById(R.id.reportPeriodChips2);
        summary = (TextView) findViewById(R.id.txtReportSummary);
        pendingTitle = (TextView) findViewById(R.id.txtPendingTitle);
        pendingBody = (TextView) findViewById(R.id.txtPendingBody);
        pendingRetry = findViewById(R.id.btnPendingRetry);

        if (pendingRetry != null) {
            pendingRetry.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { retryNow(); }
            });
        }
        findViewById(R.id.btnReportBack).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });
        findViewById(R.id.btnReportLog).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                startActivity(new Intent(ReportsActivity.this, NotificationsActivity.class));
            }
        });
        findViewById(R.id.btnReportPdf).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { export(true); }
        });
        findViewById(R.id.btnReportText).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { export(false); }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        buildChips();
        refresh();
        refreshPending();
    }

    /**
     * حالة الطابور على شاشة التقرير: كام تقرير مستني، وإنه محفوظ على الجهاز ومش هيضيع.
     * الزرار بيحاول يبعت دلوقتي، ولو مفيش نت بيقول كده من غير أي رسالة خطأ.
     */
    private void refreshPending() {
        int n = Queue.pendingCount(this);
        if (pendingTitle == null || pendingBody == null) return;
        if (n > 0) {
            pendingTitle.setText("في الانتظار: " + Util.ar(n) + " " + (n == 1 ? "تقرير" : "تقارير"));
            String last = "";
            try {
                java.util.List<Attempt> all = AttemptStore.load(this);
                long oldest = 0L;
                for (int i = 0; i < all.size(); i++) {
                    Attempt a = all.get(i);
                    if (a == null || "sent".equals(a.status)) continue;
                    if (oldest == 0L || a.ts < oldest) oldest = a.ts;
                }
                if (oldest > 0L) last = " أقدم واحد من " + Util.ago(oldest) + ".";
            } catch (Throwable t) { }
            String why = Net.online(this)
                    ? "هيتبعت خلال دقائق لوحده."
                    : "مفيش نت دلوقتي، وهيتبعت لوحده أول ما النت يرجع.";
            pendingBody.setText("محفوظ على الجهاز ومش هيضيع. " + why + last);
            pendingRetry.setVisibility(View.VISIBLE);
            pendingRetry.setEnabled(true);
            pendingRetry.setAlpha(1f);
        } else {
            pendingTitle.setText("مفيش حاجة في الانتظار");
            pendingBody.setText(Net.online(this)
                    ? "كل التقارير اتبعتت على بريدك."
                    : "كل التقارير اتبعتت على بريدك، ومفيش حاجة محفوظة مستنية.");
            pendingRetry.setVisibility(View.GONE);
        }
    }

    /** محاولة إرسال فورية. شغالة في الخلفية، والشاشة بتتحدّث بعدها. */
    private void retryNow() {
        if (!Net.online(this)) {
            Toast.makeText(this, "مفيش نت دلوقتي، التقارير محفوظة وهتتبعت لوحدها", Toast.LENGTH_LONG).show();
            return;
        }
        pendingTitle.setText("بجرّب الإرسال");
        pendingBody.setText("بستنى رد السيرفر");
        pendingRetry.setEnabled(false);
        pendingRetry.setAlpha(0.5f);
        new Thread(new Runnable() {
            public void run() {
                try { Queue.drain(ReportsActivity.this); } catch (Throwable t) { }
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (pendingRetry != null) { pendingRetry.setEnabled(true); pendingRetry.setAlpha(1f); }
                        refreshPending();
                        Toast.makeText(ReportsActivity.this, "تمت المحاولة", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        }).start();
    }

    private void buildChips() {
        chips.removeAllViews();
        final int[] values = new int[] { 0, 1, 7, 30 };
        int current = prefs.reportDays();
        for (int i = 0; i < values.length; i++) {
            final int days = values[i];
            TextView chip = new TextView(this);
            chip.setText(SecurityReport.periodLabel(days));
            chip.setTextSize(12);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(2, 12, 2, 12);
            chip.setSingleLine(true);
            boolean active = current == days;
            chip.setBackgroundResource(active ? R.drawable.chip_on : R.drawable.chip_off);
            chip.setTextColor(active ? Color.parseColor("#1A0303") : Color.parseColor("#B0A4A4"));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMarginEnd(6);
            chip.setLayoutParams(lp);
            chip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    prefs.setReportDays(days);
                    buildChips();
                    refresh();
                }
            });
            chips.addView(chip);
        }
    }

    /** أول سطور التقرير = ملخص مقروء على الشاشة. */
    private void refresh() {
        List<Attempt> list = AttemptStore.load(this);
        long now = System.currentTimeMillis();
        String protection = SecurityReport.protectionLine(prefs.enabled(), prefs.paused(), prefs.enabledAt(), now, modeText(prefs));
        String text = SecurityReport.build(list, now, prefs.reportDays(), protection);
        StringBuilder sb = new StringBuilder();
        String[] lines = text.split("\n");
        for (int i = 0; i < lines.length && i < 9; i++) {
            if (lines[i].trim().length() == 0) continue;
            sb.append(lines[i]).append('\n');
        }
        summary.setText(sb.toString().trim());
    }

    private void export(final boolean pdf) {
        try {
            List<Attempt> list = AttemptStore.load(this);
            long now = System.currentTimeMillis();
            int days = prefs.reportDays();
            String protection = SecurityReport.protectionLine(prefs.enabled(), prefs.paused(), prefs.enabledAt(), now, modeText(prefs));
            String text = SecurityReport.build(list, now, days, protection);
            Intent i = new Intent(Intent.ACTION_SEND);
            i.putExtra(Intent.EXTRA_SUBJECT, "تقرير أمني، كاشف اللصوص");
            i.putExtra(Intent.EXTRA_TEXT, text);
            if (pdf) {
                try {
                    File f = ReportPdf.build(this, list, now, days);
                    i.setType("application/pdf");
                    i.putExtra(Intent.EXTRA_STREAM, MediaProvider.uriFor(f));
                    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (Throwable t) {
                    i.setType("text/plain");
                }
            } else {
                i.setType("text/plain");
            }
            startActivity(Intent.createChooser(i, "ابعت التقرير"));
        } catch (Throwable t) {
            Toast.makeText(this, "مش قادر أجهّز التقرير دلوقتي", Toast.LENGTH_LONG).show();
        }
    }

    /** وصف الوضع الشغال زي ما بيظهر في التقرير. */
    private String modeText(Prefs p) {
        int m = ProtectionModes.active(p);
        String src = Schedule.statusText(p, System.currentTimeMillis());
        if (m == ProtectionModes.STRICT) return "الوضع: مشدّد (" + src + ")، صور أمامية وخلفية ولحد ٣ صور";
        if (m == ProtectionModes.SAVER) return "الوضع: موفّر (" + src + ")، بدون فيديو ولا صوت، جودة أقل، موقع تقريبي";
        return "الوضع: أساسي (" + src + ")";
    }

}
