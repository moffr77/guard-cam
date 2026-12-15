import re, sys, io

p = 'SetupActivity.java'
s = open(p, encoding='utf-8').read()

def rep(a, b):
    global s
    if a not in s:
        print("MISS:", a[:70]); sys.exit(1)
    s = s.replace(a, b, 1)

rep("""        String existing = prefs.email();""",
"""        final LinearLayout boxVerify = (LinearLayout) findViewById(R.id.boxVerify);
        final TextView txtVerifyHint = (TextView) findViewById(R.id.txtVerifyHint);
        final EditText edCode = (EditText) findViewById(R.id.edVerifyCode);
        final Button btnVerify = (Button) findViewById(R.id.btnVerify);
        final Button btnResend = (Button) findViewById(R.id.btnResend);

        String existing = prefs.email();""")

rep("""                error.setVisibility(View.GONE);
                startActivity(new Intent(SetupActivity.this, MainActivity.class));
                finish();""",
"""                error.setVisibility(View.GONE);
                if (prefs.tokenVerified() && mail.equalsIgnoreCase(prefs.tokenEmail())) {
                    startActivity(new Intent(SetupActivity.this, MainActivity.class));
                    finish();
                    return;
                }
                boxVerify.setVisibility(View.VISIBLE);
                txtVerifyHint.setText("بنبعت كود على " + mail + " ...");
                sendCode(mail, txtVerifyHint);""")

rep("""        if (existing != null && existing.length() > 0) edEmail.setText(existing);""",
"""        if (existing != null && existing.length() > 0) edEmail.setText(existing);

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
        });""")

rep("""    private void show(TextView v, String msg) {""",
"""    private void sendCode(final String mail, final TextView hint) {
        new Thread(new Runnable() {
            public void run() {
                final String err = Uploader.register(SetupActivity.this, mail);
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (err == null) {
                            hint.setText("بعتنالك كود ٦ أرقام على " + mail + " — اكتبه تحت. لو مش لاقيه، دوس «ابعت الكود تاني».");
                        } else {
                            hint.setText("مقدرتش أبعت الكود: " + err + "\\nلو النت شغال جرّب «ابعت الكود تاني».");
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

    private void show(TextView v, String msg) {""")

rep("""import android.widget.EditText;""",
"""import android.widget.EditText;
import android.widget.LinearLayout;""")
rep("""import android.widget.TextView;""",
"""import android.widget.TextView;
import android.widget.Toast;""")

open(p, 'w', encoding='utf-8').write(s)
print("setup activity ok")
