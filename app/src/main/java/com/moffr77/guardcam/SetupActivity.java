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
            txtVerifyHint.setText("لو عندك كود على " + knownMail + " اكتبه تحت، أو دوس «ابعت الكود تاني».");
        }

        btnVerify.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String mail = edEmail.getText().toString().trim();
                if (!Util.validEmail(mail)) {
                    Toast.makeText(SetupActivity.this, "اكتب الإيميل الأول فوق", Toast.LENGTH_LONG).show();
                    return;
                }
                confirmCode(mail, edCode, txtVerifyHint);
            }
        });

        btnResend.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String mail = edEmail.getText().toString().trim();
                if (!Util.validEmail(mail)) {
                    Toast.makeText(SetupActivity.this, "اكتب الإيميل الأول فوق", Toast.LENGTH_LONG).show();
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
                    show(error, "اكتب إيميل صحيح زي name@gmail.com");
                    return;
                }
                boolean hasPass = prefs.pass() != null && prefs.pass().indexOf(':') > 0;
                if (!hasPass || p1.length() > 0 || p2.length() > 0) {
                    if (p1.length() < 4) { show(error, "كلمة السر ٤ حروف/أرقام على الأقل"); return; }
                    if (!p1.equals(p2)) { show(error, "كلمة السر والتأكيد مش زي بعض"); return; }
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
                txtVerifyHint.setText("بنبعت كود على " + mail + " ...");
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
                            hint.setText("بعتنالك كود ٦ أرقام على " + mail + " — اكتبه تحت. لو مش لاقيه، دوس «ابعت الكود تاني».");
                        } else {
                            hint.setText("مقدرتش أبعت الكود: " + err + "\nلو النت شغال جرّب «ابعت الكود تاني».");
                        }
                    }
                });
            }
        }, "guardcam-register").start();
    }

    private void confirmCode(final String mail, final EditText edCode, final TextView hint) {
        String code = edCode.getText().toString().trim();
        if (code.length() != 6) {
            hint.setText("اكتب الكود ٦ أرقام");
            return;
        }
        hint.setText("بتأكد الكود...");
        new Thread(new Runnable() {
            public void run() {
                final String err = Uploader.verify(SetupActivity.this, code);
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (err == null) {
                            prefs.setTokenVerified(true);
                            prefs.setTokenEmail(mail);
                            Toast.makeText(SetupActivity.this, "الإيميل اتأكد — الأحداث هتوصلك عليه", Toast.LENGTH_LONG).show();
                            startActivity(new Intent(SetupActivity.this, MainActivity.class));
                            finish();
                        } else {
                            hint.setText("الكود مش صح أو انتهت صلاحيته: " + err);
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
