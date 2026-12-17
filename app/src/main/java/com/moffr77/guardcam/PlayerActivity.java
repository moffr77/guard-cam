package com.moffr77.guardcam;

import android.app.Activity;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.TextView;
import android.widget.VideoView;

import java.io.File;

/** تشغيل الأدلة (فيديو أو تسجيل صوتي) جوه التطبيق من غير مشغّل خارجي. */
public class PlayerActivity extends Activity {

    private VideoView player;
    private Button playBtn;
    private TextView state;
    private boolean playing;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_player);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);

        TextView title = (TextView) findViewById(R.id.txtPlayerTitle);
        TextView sub = (TextView) findViewById(R.id.txtPlayerSub);
        state = (TextView) findViewById(R.id.txtPlayerState);
        player = (VideoView) findViewById(R.id.videoPlayer);
        playBtn = (Button) findViewById(R.id.btnPlayerPlay);
        Button close = (Button) findViewById(R.id.btnPlayerClose);

        String path = getIntent().getStringExtra("path");
        String kind = getIntent().getStringExtra("kind");
        long ts = getIntent().getLongExtra("ts", 0L);
        boolean isAudio = "audio".equals(kind);
        if (title != null) title.setText(isAudio ? "تسجيل صوتي" : "فيديو المحاولة");
        if (sub != null && ts > 0L) {
            java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("EEEE dd/MM HH:mm", Util.AR_LOCALE);
            sub.setText(f.format(new java.util.Date(ts)));
        }

        if (path == null || path.length() == 0 || !new File(path).exists()) {
            // مفيش ملف: رسالة في نص المساحة، وزرار مش ذهبي ومش بيتداس
            View emptyBox = findViewById(R.id.playerEmpty);
            if (emptyBox != null) emptyBox.setVisibility(View.VISIBLE);
            if (state != null) state.setText("");
            if (playBtn != null) {
                playBtn.setEnabled(false);
                playBtn.setAlpha(0.5f);
                playBtn.setBackgroundResource(R.drawable.btn_dark);
                playBtn.setTextColor(android.graphics.Color.parseColor("#B9B9C6"));
                playBtn.setText("مش متاح");
                playBtn.setOnClickListener(null);
                playBtn.setClickable(false);
            }
        } else {
            try {
                player.setVideoURI(Uri.fromFile(new File(path)));
                player.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                    public void onPrepared(MediaPlayer mp) {
                        playing = true;
                        player.start();
                        updatePlayLabel();
                        if (state != null) state.setText("بيتشغّل دلوقتي");
                    }
                });
                player.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                    public void onCompletion(MediaPlayer mp) {
                        playing = false;
                        updatePlayLabel();
                        if (state != null) state.setText("خلص");
                    }
                });
                player.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                    public boolean onError(MediaPlayer mp, int what, int extra) {
                        playing = false;
                        updatePlayLabel();
                        if (state != null) state.setText("مش قادر أشغّل الملف ده");
                        return true;
                    }
                });
            } catch (Throwable t) {
                if (state != null) state.setText("مش قادر أشغّل الملف ده");
            }
        }

        if (playBtn != null && playBtn.isEnabled()) {
            playBtn.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    try {
                        if (player.isPlaying()) {
                            player.pause();
                            playing = false;
                        } else {
                            player.start();
                            playing = true;
                        }
                        updatePlayLabel();
                    } catch (Throwable t) { }
                }
            });
        }
        if (close != null) close.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });
    }

    private void updatePlayLabel() {
        if (playBtn != null) playBtn.setText(playing ? "إيقاف مؤقت" : "تشغيل");
    }

    @Override
    protected void onPause() {
        super.onPause();
        try {
            if (player != null && player.isPlaying()) player.pause();
        } catch (Throwable t) { }
        playing = false;
        updatePlayLabel();
    }
}
