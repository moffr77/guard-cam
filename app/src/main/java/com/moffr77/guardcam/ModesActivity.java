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
    private LinearLayout cards, sourceChips;
    private TextView now, sourceNote;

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

        findViewById(R.id.btnModeBack).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        int active = ProtectionModes.active(prefs);
        boolean manual = prefs.modeManual() >= 0;

        now.setText("الوضع الشغال دلوقتي: " + ProtectionModes.label(active)
                + " — " + (manual ? "اختيار يدوي" : "مفيش جدولة لسه"));

        // مصدر الاختيار
        sourceChips.removeAllViews();
        String[] labels = new String[] { "حسب الجدولة", "يدوي" };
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
                ? "الوضع اللي تختاره شغال مهما كان الوقت، ويفضل شغال لحد ما ترجع لـ«حسب الجدولة»."
                : "مفيش جدولة متظبطة لسه، فالأساسي هو الشغال. الجدولة الأسبوعية في تحديث جاي — تقدر تختار وضع يدوي من فوق في أي وقت.");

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
                    ProtectionModes.apply(prefs, mode);
                    render();
                }
            });
            cards.addView(card);
        }
    }
}
