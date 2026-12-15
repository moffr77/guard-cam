package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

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

        String existing = prefs.email();
        if (existing != null && existing.length() > 0) edEmail.setText(existing);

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
                    prefs.setPass(salt, Util.sha256(salt + p1));
                }
                error.setVisibility(View.GONE);
                startActivity(new Intent(SetupActivity.this, MainActivity.class));
                finish();
            }
        });
    }

    private void show(TextView v, String msg) {
        v.setText(msg);
        v.setVisibility(View.VISIBLE);
    }
}
