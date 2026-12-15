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
    private View topBar, bottomBar;
    private FrameLayout host;
    private boolean fullscreen = false;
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
            public void onClick(View v) {
                if (fullscreen) setFullscreen(false);
                else finish();
            }
        });

        msg = (TextView) findViewById(R.id.txtHowToMsg);
        play = (Button) findViewById(R.id.btnHowToPlay);
        topBar = findViewById(R.id.howtoTop);
        bottomBar = findViewById(R.id.howtoBottom);
        host = (FrameLayout) findViewById(R.id.videoHost);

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

        // لمس الفيديو نفسه بيدخل ويخرج من ملء الشاشة
        texture.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { setFullscreen(!fullscreen); }
        });
        Button full = (Button) findViewById(R.id.btnHowToFull);
        if (full != null) full.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { setFullscreen(!fullscreen); }
        });

        texture.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
            public void onSurfaceTextureAvailable(SurfaceTexture st, int w, int h) {
                surfaceReady = true;
                attachSurface();
            }
            public void onSurfaceTextureSizeChanged(SurfaceTexture st, int w, int h) { }
            public boolean onSurfaceTextureDestroyed(SurfaceTexture st) { surfaceReady = false; return true; }
            public void onSurfaceTextureUpdated(SurfaceTexture st) { }
        });

        if (!"robolectric".equals(android.os.Build.FINGERPRINT)) prepare();
        updatePlayLabel();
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
            if (f.length() < 100000) throw new IOException("ملف الفيديو غير مكتمل");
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
                    showError();
                    return true;
                }
            });
            player.prepareAsync();
        } catch (Throwable t) {
            showError();
        }
    }

    /** رسالة عربية واضحة بس — مفيش أي تفاصيل تقنية للمستخدم. */
    private void showError() {
        try {
            msg.setText("مش قادر يشغّل الفيديو دلوقتي. جرّب تاني.");
            msg.setVisibility(View.VISIBLE);
            if (play != null) {
                play.setEnabled(true);
                play.setText("إعادة المحاولة");
            }
        } catch (Throwable t) { }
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
            if (player == null || !prepared) { prepare(); return; }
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

    /** ملء الشاشة: يخفي الأشرطة ويوسّع الفيديو على الشاشة كلها، ونفس المشغل بيكمل. */
    private void setFullscreen(boolean on) {
        fullscreen = on;
        try {
            if (topBar != null) topBar.setVisibility(on ? View.GONE : View.VISIBLE);
            if (bottomBar != null) bottomBar.setVisibility(on ? View.GONE : View.VISIBLE);
            if (on) {
                getWindow().getDecorView().setSystemUiVisibility(
                        View.SYSTEM_UI_FLAG_FULLSCREEN
                                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
            } else {
                getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);
            }
            if (host != null) {
                FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) host.getLayoutParams();
                lp.height = FrameLayout.LayoutParams.MATCH_PARENT;
                host.setLayoutParams(lp);
            }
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
