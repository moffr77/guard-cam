package com.moffr77.guardcam;

import android.app.Activity;
import android.graphics.SurfaceTexture;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * «كيفية الاستخدام»: فيديو الشرح المدمج، بيشتغل من غير إنترنت.
 * بننسخ الملف من الموارد لكاشة التطبيق ونشغّله بـ MediaPlayer على TextureView،
 * لأن VideoView جوه ScrollView كان بيطلع شاشة سودة على أجهزة كتير.
 */
public class HowToActivity extends Activity {

    private TextureView texture;
    private MediaPlayer player;
    private TextView msg;
    private Button play;
    private boolean prepared = false;
    private boolean surfaceReady = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_howto);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        View back = findViewById(R.id.btnBackHowTo);
        if (back != null) back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });

        msg = (TextView) findViewById(R.id.txtHowToMsg);
        play = (Button) findViewById(R.id.btnHowToPlay);
        FrameLayout host = (FrameLayout) findViewById(R.id.videoHost);

        play.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { toggle(); }
        });

        try {
            texture = new TextureView(this);
            host.addView(texture, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        } catch (Throwable t) {
            texture = null;
        }

        if (texture == null) {
            msg.setText("شاشة هذا الجهاز مش بتدعم عرض الفيديو داخل التطبيق.");
            msg.setVisibility(View.VISIBLE);
            play.setVisibility(View.GONE);
            return;
        }

        texture.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
            public void onSurfaceTextureAvailable(SurfaceTexture st, int w, int h) {
                surfaceReady = true;
                attachSurface();
            }
            public void onSurfaceTextureSizeChanged(SurfaceTexture st, int w, int h) { }
            public boolean onSurfaceTextureDestroyed(SurfaceTexture st) { surfaceReady = false; return true; }
            public void onSurfaceTextureUpdated(SurfaceTexture st) { }
        });

        prepare();
    }

    private File videoFile() throws IOException {
        File f = new File(getCacheDir(), "howto.mp4");
        InputStream in = null;
        FileOutputStream out = null;
        try {
            in = getResources().openRawResource(R.raw.howto);
            out = new FileOutputStream(f);
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            out.flush();
            return f;
        } finally {
            try { if (in != null) in.close(); } catch (Throwable t) { }
            try { if (out != null) out.close(); } catch (Throwable t) { }
        }
    }

    private void prepare() {
        try {
            File f = videoFile();
            if (f.length() < 100000) throw new IOException("ملف الفيديو ناقص (" + f.length() + " بايت)");
            player = new MediaPlayer();
            player.setDataSource(f.getAbsolutePath());
            player.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                public void onPrepared(MediaPlayer mp) {
                    prepared = true;
                    mp.setLooping(false);
                    msg.setVisibility(View.GONE);
                    attachSurface();
                    try { mp.start(); } catch (Throwable t) { }
                    updatePlayLabel();
                }
            });
            player.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                public void onCompletion(MediaPlayer mp) { updatePlayLabel(); }
            });
            player.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                public boolean onError(MediaPlayer mp, int what, int extra) {
                    prepared = false;
                    msg.setText("تعذّر تشغيل الفيديو على هذا الجهاز (كود " + what + "/" + extra + ").");
                    msg.setVisibility(View.VISIBLE);
                    return true;
                }
            });
            player.prepareAsync();
        } catch (Throwable t) {
            msg.setText("تعذّر تحميل فيديو الشرح: " + (t.getMessage() == null ? String.valueOf(t) : t.getMessage()));
            msg.setVisibility(View.VISIBLE);
            if (play != null) play.setEnabled(false);
        }
    }

    private void attachSurface() {
        try {
            if (player == null || !surfaceReady || !prepared) return;
            SurfaceTexture st = texture.getSurfaceTexture();
            if (st == null) return;
            player.setSurface(new Surface(st));
        } catch (Throwable t) { }
    }

    private void toggle() {
        try {
            if (player == null) { prepare(); return; }
            if (!prepared) {
                msg.setText("الفيديو لسه بيتحمّل... جرّب تاني بعد ثانية.");
                msg.setVisibility(View.VISIBLE);
                return;
            }
            if (player.isPlaying()) player.pause();
            else {
                attachSurface();
                player.start();
                msg.setVisibility(View.GONE);
            }
            updatePlayLabel();
        } catch (Throwable t) { }
    }

    private void updatePlayLabel() {
        try { play.setText(player != null && player.isPlaying() ? "إيقاف مؤقت" : "تشغيل الفيديو"); } catch (Throwable t) { }
    }

    @Override
    protected void onPause() {
        super.onPause();
        try { if (player != null && player.isPlaying()) player.pause(); } catch (Throwable t) { }
        updatePlayLabel();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try { if (player != null) { player.release(); player = null; } } catch (Throwable t) { }
    }
}
