package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

public class LockActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lock);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        final Prefs prefs = new Prefs(this);
        final String pkg = getIntent().getStringExtra("pkg");
        final EditText pass = (EditText) findViewById(R.id.edLockPass);
        TextView title = (TextView) findViewById(R.id.txtLockApp);

        final boolean gate = getIntent().getBooleanExtra("gate", false);
        String name = pkg;
        try {
            name = getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(pkg, 0)).toString();
        } catch (Throwable t) { }
        title.setText(gate ? "كاشف اللصوص مقفل" : (name + " مقفل"));

        findViewById(R.id.btnUnlock).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (Util.checkPassword(prefs, pass.getText().toString())) {
                    prefs.setUnlockAt(System.currentTimeMillis());
                    if (gate) {
                        Intent back = new Intent(LockActivity.this, MainActivity.class);
                        back.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                        startActivity(back);
                    }
                    finish();
                } else {
                    Toast.makeText(LockActivity.this, "كلمة المرور غير صحيحة", Toast.LENGTH_SHORT).show();
                    pass.setText("");
                }
            }
        });
        findViewById(R.id.btnLockBack).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    Intent home = new Intent(Intent.ACTION_MAIN);
                    home.addCategory(Intent.CATEGORY_HOME);
                    home.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(home);
                } catch (Throwable t) { }
                finish();
            }
        });
    }

    @Override
    public void onBackPressed() {
        try {
            Intent home = new Intent(Intent.ACTION_MAIN);
            home.addCategory(Intent.CATEGORY_HOME);
            home.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(home);
        } catch (Throwable t) { }
        finish();
    }
}
