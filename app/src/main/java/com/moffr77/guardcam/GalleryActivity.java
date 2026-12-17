package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class GalleryActivity extends Activity {

    private static class Cell {
        Attempt attempt;
        File file;
        String kind;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_gallery);
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);

        View backbtnBackGallery = findViewById(R.id.btnBackGallery);
        if (backbtnBackGallery != null) backbtnBackGallery.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout grid = (LinearLayout) findViewById(R.id.grid);
        TextView empty = (TextView) findViewById(R.id.txtGalleryEmpty);
        TextView countLine = (TextView) findViewById(R.id.txtGalleryCount);
        List<Cell> cells = new ArrayList<Cell>();

        List<Attempt> list = AttemptStore.load(this);
        for (int i = 0; i < list.size(); i++) {
            Attempt a = list.get(i);
            if (a.photoPath != null && a.photoPath.length() > 0 && new File(a.photoPath).exists()) {
                Cell c = new Cell();
                c.attempt = a;
                c.file = new File(a.photoPath);
                c.kind = "photo";
                cells.add(c);
            }
            if (a.videoPath != null && a.videoPath.length() > 0 && new File(a.videoPath).exists()) {
                Cell c = new Cell();
                c.attempt = a;
                c.file = new File(a.videoPath);
                c.kind = "video";
                cells.add(c);
            }
            if (a.audioPath != null && a.audioPath.length() > 0 && new File(a.audioPath).exists()) {
                Cell c = new Cell();
                c.attempt = a;
                c.file = new File(a.audioPath);
                c.kind = "audio";
                cells.add(c);
            }
        }

        if (cells.isEmpty()) {
            // شاشة فاضية برسالة واضحة (قبل كده كانت الرسالة بتظهر وتختفي في نفس اللحظة)
            if (countLine != null) countLine.setVisibility(View.GONE);
            empty.setVisibility(View.VISIBLE);
            return;
        }
        empty.setVisibility(View.GONE);
        if (countLine != null) {
            int photos = 0, clips = 0, sounds = 0;
            for (int i = 0; i < cells.size(); i++) {
                String k = cells.get(i).kind;
                if ("photo".equals(k)) photos++;
                else if ("audio".equals(k)) sounds++;
                else clips++;
            }
            StringBuilder sb = new StringBuilder();
            if (photos > 0) sb.append(Util.span(photos, "صورة واحدة", "صورتين", "صور", "صورة"));
            if (clips > 0) {
                if (sb.length() > 0) sb.append(" • ");
                sb.append(Util.span(clips, "فيديو واحد", "فيديوين", "فيديوهات", "فيديو"));
            }
            if (sounds > 0) {
                if (sb.length() > 0) sb.append(" • ");
                sb.append(Util.span(sounds, "تسجيل صوتي واحد", "تسجيلين", "تسجيلات صوتية", "تسجيل صوتي"));
            }
            countLine.setText(sb.toString());
        }

        SimpleDateFormat fmt = new SimpleDateFormat("dd/MM HH:mm", Util.AR_LOCALE);
        LinearLayout row = null;
        LayoutInflater inf = LayoutInflater.from(this);
        for (int i = 0; i < cells.size(); i++) {
            if (i % 3 == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setLayoutParams(new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
                grid.addView(row);
            }
            final Cell c = cells.get(i);
            View cell = inf.inflate(R.layout.item_media, row, false);
            ImageView thumb = (ImageView) cell.findViewById(R.id.mediaThumb);
            TextView label = (TextView) cell.findViewById(R.id.mediaLabel);

            if ("photo".equals(c.kind)) {
                final String gPath = c.file.getAbsolutePath();
                final ImageView gImg = thumb;
                gImg.setTag(gPath);
                MainActivity.THUMBS.execute(new Runnable() {
                    public void run() {
                        final Bitmap bmp2 = MainActivity.decode(gPath, 300);
                        if (bmp2 == null) return;
                        gImg.post(new Runnable() {
                            public void run() {
                                if (gPath.equals(gImg.getTag())) gImg.setImageBitmap(bmp2);
                            }
                        });
                    }
                });
                Bitmap bmp = null;
                label.setText(fmt.format(new Date(c.attempt.ts)));
            } else if ("video".equals(c.kind)) {
                thumb.setScaleType(ImageView.ScaleType.CENTER);
                thumb.setImageResource(android.R.drawable.ic_media_play);
                label.setText("فيديو • " + fmt.format(new Date(c.attempt.ts)));
            } else {
                thumb.setScaleType(ImageView.ScaleType.CENTER);
                thumb.setImageResource(android.R.drawable.ic_btn_speak_now);
                label.setText("صوت • " + fmt.format(new Date(c.attempt.ts)));
            }

            cell.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if ("photo".equals(c.kind)) {
                        Intent i = new Intent(GalleryActivity.this, DetailActivity.class);
                        i.putExtra("id", c.attempt.id);
                        startActivity(i);
                    } else {
                        try {
                            Intent i = new Intent(Intent.ACTION_VIEW);
                            i.setDataAndType(MediaProvider.uriFor(c.file), "video".equals(c.kind) ? "video/mp4" : "audio/mp4");
                            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                            startActivity(i);
                        } catch (Throwable t) {
                            MediaSaver.save(GalleryActivity.this, c.file);
                        }
                    }
                }
            });
            row.addView(cell);
        }
        while (row != null && row.getChildCount() < 3) {
            View filler = new View(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, 1, 1f);
            lp.setMargins(4, 4, 4, 4);
            filler.setLayoutParams(lp);
            row.addView(filler);
        }
    }
}
