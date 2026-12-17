package com.moffr77.guardcam;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

/** الأجهزة الموثوقة: كود ربط، قايمة الأجهزة، تغيير الاسم، وإلغاء الربط. */
public class TrustedDevicesActivity extends Activity {

    private LinearLayout list;
    private TextView empty, code, hint;
    private EditText input;
    private Button newBtn, joinBtn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_trusted);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        list = (LinearLayout) findViewById(R.id.pairDevices);
        empty = (TextView) findViewById(R.id.txtPairEmpty);
        code = (TextView) findViewById(R.id.txtPairCode);
        hint = (TextView) findViewById(R.id.txtPairHint);
        input = (EditText) findViewById(R.id.edPairCode);
        newBtn = (Button) findViewById(R.id.btnPairNew);
        joinBtn = (Button) findViewById(R.id.btnPairJoin);

        findViewById(R.id.btnPairBack).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });
        newBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { makeCode(); }
        });
        joinBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { join(); }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        warnIfNotificationsOff();
        load();
        PairPoller.pollAsync(this);   // نفس اللحظة اللي بيفتح فيها الشاشة بنسحب الجديد
    }

    private void warnIfNotificationsOff() {
        if (hint == null) return;
        if (!PairNotifier.notificationsAllowed(this)) {
            hint.setText("الإشعارات مقفولة على الجهاز ده — من غيرها مش هيوصلك تنبيه من الأجهزة المرتبطة. افتحها من إعدادات النظام ← التطبيقات ← كاشف اللصوص ← الإشعارات.");
        } else if (hint.getText().length() == 0) {
            hint.setText("");
        }
    }

    private String token() {
        String t = new Prefs(this).deviceToken();
        return t == null ? "" : t;
    }

    private void busy(final boolean on) {
        newBtn.setEnabled(!on);
        joinBtn.setEnabled(!on);
        newBtn.setAlpha(on ? 0.38f : 1f);
        joinBtn.setAlpha(on ? 0.38f : 1f);
    }

    private void makeCode() {
        final String t = token();
        if (t.length() < 8) {
            Toast.makeText(this, "الجهاز مش مسجل على الخدمة لسه — افتح التطبيق وكمّل الإعداد الأول", Toast.LENGTH_LONG).show();
            return;
        }
        busy(true);
        new Thread(new Runnable() {
            public void run() {
                final Pairing.Result r;
                try {
                    r = Pairing.transport().newCode(TrustedDevicesActivity.this, t);
                } catch (Throwable e) {
                    runOnUiThread(new Runnable() { public void run() {
                        busy(false);
                        Toast.makeText(TrustedDevicesActivity.this, "مش قادر أكلم الخدمة دلوقتي", Toast.LENGTH_LONG).show();
                    }});
                    return;
                }
                runOnUiThread(new Runnable() {
                    public void run() {
                        busy(false);
                        if (!r.ok) {
                            Toast.makeText(TrustedDevicesActivity.this, r.error, Toast.LENGTH_LONG).show();
                            return;
                        }
                        code.setText(Util.ar(r.code));
                        code.setVisibility(View.VISIBLE);
                        int mins = Math.max(1, r.expiresIn / 60);
                        hint.setText("الكود صالح " + Util.ar(mins) + " دقايق وبعد كده بيبطل. اكتبه في التطبيق على الجهاز التاني.");
                    }
                });
            }
        }).start();
    }

    private void join() {
        String typed = String.valueOf(input.getText()).replaceAll("[^0-9٠-٩]", "");
        final String digits = toEnglishDigits(typed);
        if (digits.length() != 6) {
            Toast.makeText(this, "الكود ٦ أرقام", Toast.LENGTH_SHORT).show();
            return;
        }
        final String t = token();
        busy(true);
        new Thread(new Runnable() {
            public void run() {
                final Pairing.Result r;
                try {
                    r = Pairing.transport().join(TrustedDevicesActivity.this, t, digits);
                } catch (Throwable e) {
                    runOnUiThread(new Runnable() { public void run() {
                        busy(false);
                        Toast.makeText(TrustedDevicesActivity.this, "مش قادر أكلم الخدمة دلوقتي", Toast.LENGTH_LONG).show();
                    }});
                    return;
                }
                runOnUiThread(new Runnable() {
                    public void run() {
                        busy(false);
                        if (!r.ok) {
                            Toast.makeText(TrustedDevicesActivity.this, r.error, Toast.LENGTH_LONG).show();
                            return;
                        }
                        input.setText("");
                        code.setVisibility(View.GONE);
                        hint.setText("");
                        Toast.makeText(TrustedDevicesActivity.this, "اتربط — التنبيهات هتوصل الجهازين", Toast.LENGTH_LONG).show();
                        load();
                    }
                });
            }
        }).start();
    }

    private static String toEnglishDigits(String s) {
        StringBuilder b = new StringBuilder();
        for (char ch : s.toCharArray()) {
            if (ch >= '\u0660' && ch <= '\u0669') b.append((char) ('0' + (ch - '\u0660')));
            else if (ch >= '0' && ch <= '9') b.append(ch);
        }
        return b.toString();
    }

    private void load() {
        final String t = token();
        if (t.length() < 8) {
            render(new java.util.ArrayList<Pairing.Device>(), false);
            return;
        }
        new Thread(new Runnable() {
            public void run() {
                Pairing.Result r;
                try {
                    r = Pairing.transport().list(TrustedDevicesActivity.this, t);
                } catch (Throwable e) {
                    r = new Pairing.Result();
                    r.ok = false;
                }
                final Pairing.Result rr = r;
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (!rr.ok) {
                            empty.setVisibility(View.VISIBLE);
                            empty.setText("مش قادر أجيب قايمة الأجهزة دلوقتي — اتأكد من النت.");
                            return;
                        }
                        render(rr.devices, true);
                    }
                });
            }
        }).start();
    }

    private void render(List<Pairing.Device> devices, boolean loaded) {
        if (list == null) return;
        list.removeAllViews();
        boolean none = devices == null || devices.isEmpty();
        empty.setVisibility(none ? View.VISIBLE : View.GONE);
        if (none) {
            empty.setText(loaded ? "مفيش أجهزة مرتبطة لسه." : "مفيش أجهزة مرتبطة لسه.");
        }
        PairPoller.syncSchedule(this, none ? 0 : devices.size());
        if (none) return;
        int dp = (int) getResources().getDisplayMetrics().density;
        for (int i = 0; i < devices.size(); i++) {
            final Pairing.Device d = devices.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(0, 10 * dp, 0, 6 * dp);

            TextView name = new TextView(this);
            name.setText(d.display());
            name.setTextColor(0xFFF2EDEA);
            name.setTextSize(15);
            name.setGravity(Gravity.RIGHT);
            row.addView(name);

            TextView meta = new TextView(this);
            String when = d.ts > 0
                    ? new SimpleDateFormat("dd/MM/yyyy", Util.AR_LOCALE).format(new Date(d.ts))
                    : "";
            meta.setText("اتربط " + when);
            meta.setTextColor(0xFFB3A3A7);
            meta.setTextSize(12);
            meta.setGravity(Gravity.RIGHT);
            row.addView(meta);

            LinearLayout actions = new LinearLayout(this);
            actions.setOrientation(LinearLayout.HORIZONTAL);
            actions.setGravity(Gravity.RIGHT);
            actions.setPadding(0, 8 * dp, 0, 0);

            Button rename = new Button(this);
            rename.setText("غيّر الاسم");
            rename.setTextSize(13);
            rename.setTextColor(0xFFD4AF37);
            rename.setBackgroundResource(R.drawable.btn_dark);
            rename.setStateListAnimator(null);
            LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, 44 * dp, 1f);
            lp1.setMarginEnd(8 * dp);
            rename.setLayoutParams(lp1);
            rename.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { askRename(d); }
            });
            actions.addView(rename);

            Button remove = new Button(this);
            remove.setText("إلغاء الربط");
            remove.setTextSize(13);
            remove.setTextColor(0xFFFF2E3F);
            remove.setBackgroundResource(R.drawable.btn_dark);
            remove.setStateListAnimator(null);
            remove.setLayoutParams(new LinearLayout.LayoutParams(0, 44 * dp, 1f));
            remove.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { confirmRemove(d); }
            });
            actions.addView(remove);

            row.addView(actions);

            View divider = new View(this);
            divider.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1));
            divider.setBackgroundColor(0xFF2C2C36);
            list.addView(row);
            list.addView(divider);
        }
    }

    private void askRename(final Pairing.Device d) {
        final EditText ed = new EditText(this);
        ed.setText(d.display());
        ed.setSingleLine(true);
        ed.setBackgroundResource(R.drawable.field);
        ed.setPadding(12, 12, 12, 12);
        ed.setTextColor(0xFFF2EDEA);
        new AlertDialog.Builder(this)
                .setTitle("اسم الجهاز")
                .setMessage("اكتب الاسم اللي تعرفه بيه في القايمة.")
                .setView(ed)
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("احفظ", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dlg, int w) {
                        final String name = String.valueOf(ed.getText()).trim();
                        if (name.length() == 0) {
                            Toast.makeText(TrustedDevicesActivity.this, "اكتب اسم للجهاز الأول", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        new Thread(new Runnable() {
                            public void run() {
                                Pairing.Result r;
                                try {
                                    r = Pairing.transport().rename(TrustedDevicesActivity.this, token(), d.id, name);
                                } catch (Throwable e) {
                                    r = new Pairing.Result();
                                }
                                final Pairing.Result rr = r;
                                runOnUiThread(new Runnable() {
                                    public void run() {
                                        if (!rr.ok) {
                                            Toast.makeText(TrustedDevicesActivity.this,
                                                    rr.error.length() > 0 ? rr.error : "مش قادر أعدّل الاسم دلوقتي",
                                                    Toast.LENGTH_LONG).show();
                                            return;
                                        }
                                        load();
                                    }
                                });
                            }
                        }).start();
                    }
                })
                .show();
    }

    private void confirmRemove(final Pairing.Device d) {
        final AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle("إلغاء ربط «" + d.display() + "»؟")
                .setMessage("الجهاز ده مش هيوصله تنبيهات تاني، والسجل بيتمسح من الجهازين.")
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("الغي الربط", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface x, int w) {
                        new Thread(new Runnable() {
                            public void run() {
                                Pairing.Result r;
                                try {
                                    r = Pairing.transport().remove(TrustedDevicesActivity.this, token(), d.id);
                                } catch (Throwable e) {
                                    r = new Pairing.Result();
                                }
                                final Pairing.Result rr = r;
                                runOnUiThread(new Runnable() {
                                    public void run() {
                                        if (!rr.ok) {
                                            Toast.makeText(TrustedDevicesActivity.this,
                                                    rr.error.length() > 0 ? rr.error : "مش قادر ألغي الربط دلوقتي",
                                                    Toast.LENGTH_LONG).show();
                                            return;
                                        }
                                        PairNotifier.clear(TrustedDevicesActivity.this);
                                        load();
                                    }
                                });
                            }
                        }).start();
                    }
                })
                .create();
        dlg.show();
        Button pos = dlg.getButton(DialogInterface.BUTTON_POSITIVE);
        if (pos != null) pos.setTextColor(0xFFFF2E3F);
    }
}
