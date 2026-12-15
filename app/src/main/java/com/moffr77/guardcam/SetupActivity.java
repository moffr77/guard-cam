package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class SetupActivity extends Activity {
    private Prefs prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_setup);

        View backbtnBackSetup = findViewById(R.id.btnBackSetup);
        if (backbtnBackSetup != null) backbtnBackSetup.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        prefs = new Prefs(this);

        final EditText edEmail = (EditText) findViewById(R.id.edEmail);
        final EditText edPass = (EditText) findViewById(R.id.edPass);
        final EditText edPass2 = (EditText) findViewById(R.id.edPass2);
        final TextView error = (TextView) findViewById(R.id.txtSetupError);
        Button save = (Button) findViewById(R.id.btnSaveSetup);

        final LinearLayout boxVerify = (LinearLayout) findViewById(R.id.boxVerify);
        final TextView txtVerifyHint = (TextView) findViewById(R.id.txtVerifyHint);
        final EditText edCode = (EditText) findViewById(R.id.edVerifyCode);
        final Button btnVerify = (Button) findViewById(R.id.btnVerify);
        final Button btnResend = (Button) findViewById(R.id.btnResend);

        String existing = prefs.email();
        if (existing != null && existing.length() > 0) edEmail.setText(existing);

        final String knownMail = existing == null ? "" : existing.trim();
        if (knownMail.length() > 0 && !prefs.tokenVerified()) {
            boxVerify.setVisibility(View.VISIBLE);
            txtVerifyHint.setText("إذا وصلك رمز على " + knownMail + " أدخله أدناه، أو اضغط «إعادة إرسال الرمز».");
        }

        btnVerify.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String mail = edEmail.getText().toString().trim();
                if (!Util.validEmail(mail)) {
                    Toast.makeText(SetupActivity.this, "أدخل البريد الإلكتروني أولاً", Toast.LENGTH_LONG).show();
                    return;
                }
                confirmCode(mail, edCode, txtVerifyHint);
            }
        });

        btnResend.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String mail = edEmail.getText().toString().trim();
                if (!Util.validEmail(mail)) {
                    Toast.makeText(SetupActivity.this, "أدخل البريد الإلكتروني أولاً", Toast.LENGTH_LONG).show();
                    return;
                }
                sendCode(mail, txtVerifyHint);
            }
        });

        save.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String mail = edEmail.getText().toString().trim();
                String p1 = edPass.getText().toString();
                String p2 = edPass2.getText().toString();
                if (!Util.validEmail(mail)) {
                    show(error, "أدخل بريداً صحيحاً مثل name@gmail.com");
                    return;
                }
                boolean hasPass = prefs.pass() != null && prefs.pass().indexOf(':') > 0;
                if (!hasPass || p1.length() > 0 || p2.length() > 0) {
                    if (p1.length() < 4) { show(error, "كلمة المرور ٤ أحرف أو أرقام على الأقل"); return; }
                    if (!p1.equals(p2)) { show(error, "كلمة المرور والتأكيد غير متطابقين"); return; }
                }
                String prev = prefs.email();
                if (prev == null || !prev.equalsIgnoreCase(mail)) {
                    // الإيميل اتغيّر: التأكيد القديم ما بقاش صالح، فلازم كود جديد
                    prefs.setTokenVerified(false);
                    prefs.setTokenEmail("");
                }
                prefs.setEmail(mail);
                if (p1.length() > 0) {
                    String salt = Util.newSalt();
                    prefs.setPassRaw(Util.hashPassword(p1));
                }
                error.setVisibility(View.GONE);
                if (prefs.tokenVerified() && mail.equalsIgnoreCase(prefs.tokenEmail())) {
                    startActivity(new Intent(SetupActivity.this, MainActivity.class));
                    finish();
                    return;
                }
                boxVerify.setVisibility(View.VISIBLE);
                txtVerifyHint.setText("جارٍ إرسال رمز إلى " + mail + " ...");
                sendCode(mail, txtVerifyHint);
            }
        });
    }

    private void sendCode(final String mail, final TextView hint) {
        new Thread(new Runnable() {
            public void run() {
                final String err = Uploader.register(SetupActivity.this, mail);
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (err == null) {
                            hint.setText("أُرسل إليك رمز من ٦ أرقام على " + mail + " — أدخله أدناه. إن لم تجده، اضغط «إعادة إرسال الرمز».");
                        } else {
                            hint.setText("تعذّر إرسال الرمز: " + err + "\nإذا كان الاتصال يعمل فجرّب «إعادة إرسال الرمز».");
                        }
                    }
                });
            }
        }, "guardcam-register").start();
    }

    private void confirmCode(final String mail, final EditText edCode, final TextView hint) {
        String code = edCode.getText().toString().trim();
        if (code.length() != 6) {
            hint.setText("أدخل الرمز المكوّن من ٦ أرقام");
            return;
        }
        hint.setText("جارٍ التحقق من الرمز...");
        new Thread(new Runnable() {
            public void run() {
                final String[] res = Uploader.verify(SetupActivity.this, code);
                final String err = res[0];
                final String boundEmail = res[1];
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (err == null) {
                            // كل حاجة مفعّلة من أول تشغيل: نشغّل الحماية على طول
                            prefs.setEnabled(true);
                            try {
                                Intent svc = new Intent(SetupActivity.this, GuardService.class);
                                svc.setAction(GuardService.ACTION_START);
                                if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(svc);
                                else startService(svc);
                            } catch (Throwable t) { }
                            // Uploader.verify ظبّط الإيميل والتوكن على نفس القيمة
                            Toast.makeText(SetupActivity.this,
                                    "تم تأكيد البريد — ستصل الأحداث إلى " + boundEmail, Toast.LENGTH_LONG).show();
                            startActivity(new Intent(SetupActivity.this, MainActivity.class));
                            finish();
                        } else {
                            hint.setText("الرمز غير صحيح أو انتهت صلاحيته: " + err);
                        }
                    }
                });
            }
        }, "guardcam-verify").start();
    }

    private void show(TextView v, String msg) {
        v.setText(msg);
        v.setVisibility(View.VISIBLE);
    }
}
