package com.moffr77.guardcam;

import android.app.Activity;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.VideoView;

import java.io.IOException;

/**
 * «كيفية الاستخدام»: فيديو الشرح المدمج في التطبيق.
 * الفيديو محفوظ في assets/howto.mp4 وبيشتغل من غير إنترنت.
 */
public class HowToActivity extends Activity {

    public static final String ASSET = "howto.mp4";

    private VideoView video;
    private TextView msg;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_howto);

        View backbtnBackHowTo = findViewById(R.id.btnBackHowTo);
        if (backbtnBackHowTo != null) backbtnBackHowTo.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        video = (VideoView) findViewById(R.id.videoHowTo);
        msg = (TextView) findViewById(R.id.txtHowToMsg);
        Button play = (Button) findViewById(R.id.btnHowToPlay);

        play.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (video.isPlaying()) video.pause();
                else {
                    video.start();
                    msg.setVisibility(View.GONE);
                }
            }
        });

        if (!assetExists()) {
            video.setVisibility(View.GONE);
            msg.setText("فيديو الشرح غير مُضمَّن في هذه النسخة بعد. سيُضاف في التحديث القادم.");
            msg.setVisibility(View.VISIBLE);
            play.setVisibility(View.GONE);
            return;
        }

        video.setVideoPath("android.resource://" + getPackageName() + "/" + R.raw.howto);
        video.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
            public void onPrepared(MediaPlayer mp) {
                mp.setLooping(false);
                msg.setVisibility(View.GONE);
            }
        });
        video.setOnErrorListener(new MediaPlayer.OnErrorListener() {
            public boolean onError(MediaPlayer mp, int what, int extra) {
                msg.setText("تعذّر تشغيل الفيديو على هذا الجهاز.");
                msg.setVisibility(View.VISIBLE);
                return true;
            }
        });
        video.seekTo(1);
    }

    /** هل الفيديو مدمج فعلاً في هذه النسخة؟ */
    private boolean assetExists() {
        java.io.InputStream in = null;
        try {
            in = getResources().openRawResource(R.raw.howto);
            return in.read() >= 0;
        } catch (Throwable t) {
            return false;
        } finally {
            try { if (in != null) in.close(); } catch (IOException e) { }
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        try { if (video != null && video.isPlaying()) video.pause(); } catch (Throwable t) { }
    }
}
