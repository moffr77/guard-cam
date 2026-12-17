package com.moffr77.guardcam;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** أوضاع الحماية: أساسي / مشدّد / موفّر + اختيار يدوي فوق الجدولة. */
public class ModesActivity extends Activity {

    private Prefs prefs;
    private LinearLayout cards, sourceChips, scheduleRows;
    private TextView now, sourceNote, scheduleNote;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_modes);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        prefs = new Prefs(this);
        cards = (LinearLayout) findViewById(R.id.modeCards);
        sourceChips = (LinearLayout) findViewById(R.id.modeSourceChips);
        now = (TextView) findViewById(R.id.txtModeNow);
        sourceNote = (TextView) findViewById(R.id.txtModeSourceNote);
        scheduleRows = (LinearLayout) findViewById(R.id.scheduleRows);
        scheduleNote = (TextView) findViewById(R.id.txtScheduleNote);

        findViewById(R.id.btnModeBack).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    /** صف لكل يوم: شارة واحدة بتقلب مفيش → أساسي → مشدّد → موفّر. */
    private void renderSchedule() {
        scheduleRows.removeAllViews();
        scheduleNote.setText("دوس على الشارة بدل الحالة. الأيام اللي مش متظبطة بتشتغل على الأساسي.");

        for (int d = 0; d < 7; d++) {
            final int day = d;
            final int mode = prefs.schMode(day);
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundResource(R.drawable.card);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.topMargin = (int) (8 * getResources().getDisplayMetrics().density);
            card.setLayoutParams(clp);
            int pad = (int) (12 * getResources().getDisplayMetrics().density);
            card.setPadding(pad, pad, pad, pad);

            LinearLayout top = new LinearLayout(this);
            top.setOrientation(LinearLayout.HORIZONTAL);
            top.setGravity(Gravity.CENTER_VERTICAL);

            TextView name = new TextView(this);
            name.setText(Schedule.DAYS[day]);
            name.setTextSize(15);
            name.setTextColor(0xFFF2EDEA);
            name.setTypeface(name.getTypeface(), android.graphics.Typeface.BOLD);
            top.addView(name, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView badge = badge(mode >= 0 ? ProtectionModes.label(mode) : "مفيش", mode >= 0);
            badge.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    int cur = prefs.schMode(day);
                    int next = cur < 0 ? ProtectionModes.BASIC
                            : (cur == ProtectionModes.BASIC ? ProtectionModes.STRICT
                            : (cur == ProtectionModes.STRICT ? ProtectionModes.SAVER : Schedule.NONE));
                    if (next < 0) Schedule.disable(prefs, day);
                    else if (cur < 0) Schedule.enable(prefs, day);
                    else prefs.setSchMode(day, next);
                    render();
                }
            });
            top.addView(badge);
            card.addView(top);

            if (mode >= 0) {
                LinearLayout times = new LinearLayout(this);
                times.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                tlp.topMargin = (int) (8 * getResources().getDisplayMetrics().density);
                times.setLayoutParams(tlp);

                TextView from = chip("من " + Schedule.time(prefs.schStart(day)), false);
                from.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) { pickTime(day, true); }
                });
                LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                flp.setMarginEnd(6);
                from.setLayoutParams(flp);
                times.addView(from);

                TextView to = chip("إلى " + Schedule.time(prefs.schEnd(day)), false);
                to.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) { pickTime(day, false); }
                });
                to.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                times.addView(to);

                card.addView(times);
            }

            if (day == Schedule.dayIndex(java.util.Calendar.getInstance())) {
                TextView hint = new TextView(this);
                hint.setTextSize(11);
                hint.setTextColor(0xFFD4AF37);
                hint.setText("النهارده");
                LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                hlp.topMargin = (int) (6 * getResources().getDisplayMetrics().density);
                hint.setLayoutParams(hlp);
                card.addView(hint);
            }
            scheduleRows.addView(card);
        }
    }

    /** شارة الوضع: حبّة مدوّرة، مش دايرة. */
    private TextView badge(String text, boolean on) {
        TextView v = new TextView(this);
        v.setText(text);
        v.setTextSize(13);
        v.setGravity(Gravity.CENTER);
        int px = (int) (12 * getResources().getDisplayMetrics().density);
        v.setPadding(px, 6, px, 6);
        v.setBackgroundResource(on ? R.drawable.chip_on : R.drawable.chip_off);
        v.setTextColor(on ? Color.parseColor("#1A0303") : Color.parseColor("#B0A4A4"));
        return v;
    }

    private TextView chip(String text, boolean on) {
        TextView chip = new TextView(this);
        chip.setText(text);
        chip.setTextSize(13);
        chip.setGravity(Gravity.CENTER);
        chip.setPadding(2, 10, 2, 10);
        chip.setBackgroundResource(on ? R.drawable.chip_on : R.drawable.chip_off);
        chip.setTextColor(on ? Color.parseColor("#1A0303") : Color.parseColor("#B0A4A4"));
        return chip;
    }

    private void pickTime(final int day, final boolean isStart) {
        int cur = isStart ? prefs.schStart(day) : prefs.schEnd(day);
        new android.app.TimePickerDialog(this, new android.app.TimePickerDialog.OnTimeSetListener() {
            public void onTimeSet(android.widget.TimePicker view, int hour, int minute) {
                if (isStart) prefs.setSchStart(day, hour * 60 + minute);
                else prefs.setSchEnd(day, hour * 60 + minute);
                render();
            }
        }, cur / 60, cur % 60, false).show();
    }

    private void render() {
        int active = ProtectionModes.active(prefs);
        boolean manual = prefs.modeManual() >= 0;

        now.setText("الوضع الشغال دلوقتي: " + ProtectionModes.label(active)
                + " — " + Schedule.statusText(prefs, System.currentTimeMillis()));

        // مصدر الاختيار
        sourceChips.removeAllViews();
        String[] labels = new String[] { "تلقائي", "يدوي" };
        for (int i = 0; i < labels.length; i++) {
            final boolean isManual = i == 1;
            boolean selected = manual == isManual;
            TextView chip = new TextView(this);
            chip.setText(labels[i]);
            chip.setTextSize(13);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(2, 12, 2, 12);
            chip.setBackgroundResource(selected ? R.drawable.chip_on : R.drawable.chip_off);
            chip.setTextColor(selected ? Color.parseColor("#1A0303") : Color.parseColor("#B0A4A4"));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMarginEnd(6);
            chip.setLayoutParams(lp);
            chip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (isManual) {
                        // أول ما يختار يدوي، بنثبّت الوضع الشغال دلوقتي
                        prefs.setModeManual(ProtectionModes.active(prefs));
                    } else {
                        prefs.setModeManual(-1);
                    }
                    render();
                }
            });
            sourceChips.addView(chip);
        }
        sourceNote.setText(manual
                ? "الوضع اللي تختاره شغال مهما كان الوقت، ويفضل شغال لحد ما ترجع لـ«تلقائي»."
                : (Schedule.hasAny(prefs)
                    ? "تلقائي: الوضع بيجي من الجدولة اللي تحت، ولو مفيش فترة مجدولة دلوقتي بيرجع للأساسي."
                    : "تلقائي: الوضع بيجي من الجدولة. مفيش جدولة متظبطة لسه، فالأساسي هو الشغال — تقدر تختار وضع يدوي من فوق في أي وقت."));

        renderSchedule();

        // كروت الأوضاع
        cards.removeAllViews();
        for (int i = 0; i < ProtectionModes.ALL.length; i++) {
            final int mode = ProtectionModes.ALL[i];
            boolean selected = mode == active;
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundResource(R.drawable.card);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.topMargin = (int) (8 * getResources().getDisplayMetrics().density);
            card.setLayoutParams(clp);
            int pad = (int) (14 * getResources().getDisplayMetrics().density);
            card.setPadding(pad, pad, pad, pad);

            LinearLayout top = new LinearLayout(this);
            top.setOrientation(LinearLayout.HORIZONTAL);
            top.setGravity(Gravity.CENTER_VERTICAL);

            TextView title = new TextView(this);
            title.setText(ProtectionModes.label(mode));
            title.setTextSize(16);
            title.setTextColor(selected ? 0xFFD4AF37 : 0xFFF2EDEA);
            title.setTypeface(title.getTypeface(), android.graphics.Typeface.BOLD);
            top.addView(title, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView mark = new TextView(this);
            mark.setTextSize(12);
            if (selected) {
                mark.setText("الشغال");
                mark.setTextColor(0xFF3FB950);
            }
            top.addView(mark);
            card.addView(top);

            TextView desc = new TextView(this);
            desc.setText(ProtectionModes.desc(mode));
            desc.setTextSize(12);
            desc.setTextColor(0xFFB3A3A4);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            dlp.topMargin = (int) (6 * getResources().getDisplayMetrics().density);
            desc.setLayoutParams(dlp);
            card.addView(desc);

            card.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    prefs.setModeManual(mode);
                    render();
                }
            });
            cards.addView(card);
        }
    }
}
