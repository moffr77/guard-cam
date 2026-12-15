package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

/** شاشة «تم التقاط الصور بنجاح»: الوش + المحيط + رسالة لطيفة. */
public class CaptureResultActivity extends Activity {

    private static Bitmap load(String path, int max) {
        try {
            if (path == null || path.length() == 0) return null;
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inSampleSize = 2;
            Bitmap b = BitmapFactory.decodeFile(path, o);
            if (b == null) return null;
            int w = b.getWidth(), h = b.getHeight();
            float scale = Math.min(1f, (float) max / Math.max(w, h));
            if (scale < 1f) b = Bitmap.createScaledBitmap(b, Math.max(1, (int) (w * scale)), Math.max(1, (int) (h * scale)), true);
            return b;
        } catch (Throwable t) {
            return null;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_capture);
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        String id = getIntent().getStringExtra("id");
        final Attempt a = id == null ? null : AttemptStore.byId(this, id);

        ImageView front = (ImageView) findViewById(R.id.imgCaptureFront);
        ImageView back = (ImageView) findViewById(R.id.imgCaptureBack);
        TextView state = (TextView) findViewById(R.id.txtCaptureState);
        TextView praise = (TextView) findViewById(R.id.txtCapturePraise);

        if (a != null) {
            Bitmap bf = load(a.photoPath, 900);
            if (bf != null) front.setImageBitmap(bf);
            Bitmap bb = load(a.photoBackPath, 900);
            if (bb != null) back.setImageBitmap(bb);
            boolean sent = "sent".equals(a.status);
            state.setText(sent ? "تم حفظ الصور وإرسالها بنجاح" : ("تم حفظ الصور — " + Queue.statusText(a)));
            if (bf != null || bb != null) {
                praise.setText("صورتك حلوة يا معلم 😎");
                praise.setVisibility(View.VISIBLE);
            }
        }

        Button open = (Button) findViewById(R.id.btnCaptureOpen);
        open.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (a != null) {
                    Intent i = new Intent(CaptureResultActivity.this, DetailActivity.class);
                    i.putExtra("id", a.id);
                    startActivity(i);
                }
                finish();
            }
        });
        findViewById(R.id.btnCaptureOk).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });
    }
}
