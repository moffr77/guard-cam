package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * آلة حاسبة حقيقية بتحسب فعلًا، وبتخفي التطبيق: لو كتبت 1234 وضغطت = تفتح التطبيق.
 * بتتفعّل من الإعدادات («التمويه»)، وساعتها أيقونة التطبيق تبقى «آلة حاسبة».
 */
public class CalculatorActivity extends Activity {

    private static final String[][] KEYS = new String[][] {
            { "C", "÷", "×", "−" },
            { "7", "8", "9", "+" },
            { "4", "5", "6", "=" },
            { "1", "2", "3", "0" },
    };

    private TextView display;
    private String expr = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_calc);
        display = (TextView) findViewById(R.id.calcDisplay);

        LinearLayout pad = (LinearLayout) findViewById(R.id.calcPad);
        int dp = (int) getResources().getDisplayMetrics().density;
        for (final String[] row : KEYS) {
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            r.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
            for (final String k : row) {
                TextView b = new TextView(this);
                b.setText(k);
                b.setTextSize(22);
                b.setGravity(Gravity.CENTER);
                b.setTextColor(0xFFF7F2F3);
                b.setBackgroundResource(R.drawable.calc_key);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.MATCH_PARENT, 1f);
                int m = 4 * dp;
                lp.setMargins(m, m, m, m);
                b.setLayoutParams(lp);
                b.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) { press(k); }
                });
                r.addView(b);
            }
            pad.addView(r);
        }
    }

    private void press(String k) {
        if ("C".equals(k)) {
            expr = "";
        } else if ("=".equals(k)) {
            if (Calc.isSecret(expr)) {
                openApp();
                return;
            }
            String r = Calc.eval(expr);
            expr = r == null ? "" : r;
        } else if ("+".equals(k) || "−".equals(k) || "×".equals(k) || "÷".equals(k)) {
            if (expr.length() == 0) return;
            char last = expr.charAt(expr.length() - 1);
            if (last == '+' || last == '-' || last == '*' || last == '/') {
                expr = expr.substring(0, expr.length() - 1);
            }
            expr = expr + ("−".equals(k) ? "-" : k);
        } else {
            if (expr.length() >= 14) return;
            expr = expr + k;
        }
        display.setText(expr.length() == 0 ? "0" : expr.replace("*", "×").replace("/", "÷").replace("-", "−"));
    }

    private void openApp() {
        try {
            expr = "";
            display.setText("0");
            Intent i = new Intent(this, MainActivity.class);
            i.putExtra("gate", true);
            startActivity(i);
            finish();
        } catch (Throwable t) { }
    }
}
