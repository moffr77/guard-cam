package com.moffr77.guardcam;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class DetailActivity extends Activity {
    private Attempt attempt;
    private Prefs prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail);
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);

        try {
            final android.widget.TextView coords = (android.widget.TextView) findViewById(R.id.txtCoords);
            if (coords != null) {
                coords.setOnClickListener(new android.view.View.OnClickListener() {
                    public void onClick(android.view.View v) {
                        String txt = coords.getText() == null ? "" : coords.getText().toString();
                        if (txt.length() == 0) return;
                        android.content.ClipboardManager cm =
                                (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                        cm.setPrimaryClip(android.content.ClipData.newPlainText("coords", txt));
                        android.widget.Toast.makeText(DetailActivity.this, "اتنسخت الإحداثيات", android.widget.Toast.LENGTH_SHORT).show();
                    }
                });
            }
        } catch (Throwable t) { }

        View backbtnBackDetail = findViewById(R.id.btnBackDetail);
        if (backbtnBackDetail != null) backbtnBackDetail.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        prefs = new Prefs(this);

        String id = getIntent().getStringExtra("id");
        attempt = id == null ? null : AttemptStore.byId(this, id);
        if (attempt == null) {
            // بدل ما الشاشة تقفل في نص ثانية من غير تفسير
            android.widget.Toast.makeText(this, "الحدث ده مش موجود، يمكن اتمسح من السجل",
                    android.widget.Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        TextView time = (TextView) findViewById(R.id.txtTime);
        TextView place = (TextView) findViewById(R.id.txtPlace);
        TextView coords = (TextView) findViewById(R.id.txtCoords);
        TextView state = (TextView) findViewById(R.id.txtState);
        ImageView photo = (ImageView) findViewById(R.id.imgPhoto);
        ImageView map = (ImageView) findViewById(R.id.imgMap);
        Button btnMap = (Button) findViewById(R.id.btnMap);
        Button btnVideo = (Button) findViewById(R.id.btnVideo);
        Button btnResend = (Button) findViewById(R.id.btnResend);
        Button btnDelete = (Button) findViewById(R.id.btnDelete);

        SimpleDateFormat fmt = new SimpleDateFormat("EEEE dd/MM/yyyy  HH:mm:ss", Util.AR_LOCALE);
        time.setText(MainActivity.typeLabel(attempt.type) + "\n" + fmt.format(new Date(attempt.ts)));
        if (attempt.note != null && attempt.note.length() > 0) {
            place.setText(attempt.note);
        }

        if (attempt.address != null && attempt.address.length() > 0) {
            String note = attempt.note == null || attempt.note.length() == 0 ? "" : attempt.note + "\n";
            place.setText(note + attempt.address);
        } else if (attempt.note == null || attempt.note.length() == 0) {
            place.setText(attempt.hasLoc ? "العنوان التقديري غير متاح" : "مكان غير معروف");
        }

        if (attempt.hasLoc) {
            String extra = "";
            if (attempt.locSource != null && attempt.locSource.length() > 0) {
                extra = " • المصدر: " + attempt.locSource;
                if (attempt.locAgeMs > 60000L) extra += " (قديم " + Util.ar(attempt.locAgeMs / 60000L) + " دقيقة)";
            }
            coords.setText(Util.ar(String.format(Locale.US, "الإحداثيات: %.6f, %.6f", attempt.lat, attempt.lon)) + extra);
        } else {
            coords.setText("الإحداثيات: غير متاحة");
        }

        if ("sms".equals(attempt.status)) state.setText("الحالة: أُرسلت رسالة نصية لرقم الأمان (لا يوجد إنترنت)، " + attempt.error);
        else if ("sent".equals(attempt.status)) state.setText("الحالة: أُرسلت إلى البريد الإلكتروني"
                + (attempt.error != null && attempt.error.length() > 0 ? "، " + attempt.error : ""));
        else if ("failed".equals(attempt.status)) state.setText("الحالة: " + Queue.statusText(attempt)
                + "\nآخر خطأ: " + (attempt.error == null || attempt.error.length() == 0 ? "غير معروف" : attempt.error));
        else state.setText("الحالة: " + Queue.statusText(attempt));
        if (attempt.mode >= 0) state.setText(state.getText() + "\nوضع الحماية وقت الحدث: " + ProtectionModes.label(attempt.mode));

        final String bigPath = attempt.photoPath;
        final ImageView bigView = photo;
        if (bigPath != null && bigPath.length() > 0) {
            bigView.setTag(bigPath);
            MainActivity.THUMBS.execute(new Runnable() {
                public void run() {
                    final Bitmap bmp = MainActivity.decode(bigPath, 1600);
                    if (bmp == null) return;
                    bigView.post(new Runnable() {
                        public void run() {
                            if (bigPath.equals(bigView.getTag())) bigView.setImageBitmap(bmp);
                        }
                    });
                }
            });
        }

        Button btnSave = (Button) findViewById(R.id.btnSavePhoto);
        Button btnShare = (Button) findViewById(R.id.btnSharePhoto);
        final File photoFile = attempt.photoPath == null ? null : new File(attempt.photoPath);
        if (photoFile == null || !photoFile.exists()) {
            btnSave.setVisibility(View.GONE);
            btnShare.setVisibility(View.GONE);
            photo.setVisibility(View.GONE);
        } else {
            btnSave.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    boolean ok = MediaSaver.save(DetailActivity.this, photoFile);
                    Toast.makeText(DetailActivity.this, ok ? "تم الحفظ في المعرض" : "فشل الحفظ", Toast.LENGTH_SHORT).show();
                }
            });
            btnShare.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    try {
                        Intent share = new Intent(Intent.ACTION_SEND);
                        share.setType("image/jpeg");
                        share.putExtra(Intent.EXTRA_STREAM, MediaProvider.uriFor(photoFile));
                        share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        startActivity(Intent.createChooser(share, "مشاركة الصورة"));
                    } catch (Throwable t) { }
                }
            });
        }

        final String lat = String.valueOf(attempt.lat);
        final String lon = String.valueOf(attempt.lon);
        final Button btnLoadMap = (Button) findViewById(R.id.btnLoadMap);
        if (attempt.hasLoc) {
            // مفيش أي طلب لخدمة خرائط إلا لما المستخدم يدوس بنفسه (خصوصية)
            btnLoadMap.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    btnLoadMap.setEnabled(false);
                    btnLoadMap.setText("جارٍ تحميل الخريطة...");
                    new Thread(new Runnable() {
                        public void run() {
                            final Bitmap m = loadStaticMap(attempt.lat, attempt.lon);
                            runOnUiThread(new Runnable() {
                                public void run() {
                                    if (m == null) {
                                        btnLoadMap.setText("تعذّر تحميل الخريطة، حاول مرة أخرى");
                                        btnLoadMap.setEnabled(true);
                                        return;
                                    }
                                    ImageView iv = (ImageView) findViewById(R.id.imgMap);
                                    iv.setImageBitmap(m);
                                    iv.setVisibility(View.VISIBLE);
                                    btnLoadMap.setVisibility(View.GONE);
                                }
                            });
                        }
                    }).start();
                }
            });
            Button btnShareLoc = (Button) findViewById(R.id.btnShareLoc);
            if (btnShareLoc != null) {
                btnShareLoc.setVisibility(View.VISIBLE);
                btnShareLoc.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        try {
                            android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_SEND);
                            i.setType("text/plain");
                            i.putExtra(android.content.Intent.EXTRA_SUBJECT, "موقع محاولة فتح");
                            i.putExtra(android.content.Intent.EXTRA_TEXT, ShareText.location(attempt));
                            startActivity(android.content.Intent.createChooser(i, "ابعت الموقع"));
                        } catch (Throwable t) {
                            android.widget.Toast.makeText(DetailActivity.this,
                                    "مش قادر أفتح المشاركة دلوقتي", android.widget.Toast.LENGTH_LONG).show();
                        }
                    }
                });
            }
            btnMap.setEnabled(true);
            btnMap.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    try {
                        Uri uri = Uri.parse("geo:" + lat + "," + lon + "?q=" + lat + "," + lon + "(محاولة فتح)");
                        startActivity(new Intent(Intent.ACTION_VIEW, uri));
                    } catch (Throwable t) { }
                }
            });
        } else {
            btnMap.setEnabled(false);
            btnLoadMap.setVisibility(View.GONE);
            map.setVisibility(View.GONE);
        }

        File video = attempt.videoPath == null ? null : new File(attempt.videoPath);
        if (video != null && video.exists()) {
            btnVideo.setVisibility(View.VISIBLE);
            btnVideo.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    try {
                        Intent i = new Intent(Intent.ACTION_VIEW);
                        i.setDataAndType(Uri.fromFile(new File(attempt.videoPath)), "video/mp4");
                        startActivity(i);
                    } catch (Throwable t) { }
                }
            });
        } else {
            btnVideo.setVisibility(View.GONE);
        }

        Button btnAudio = (Button) findViewById(R.id.btnAudio);
        File audio = attempt.audioPath == null ? null : new File(attempt.audioPath);
        if (audio != null && audio.exists()) {
            btnAudio.setVisibility(View.VISIBLE);
            btnAudio.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    try {
                        Intent i = new Intent(Intent.ACTION_VIEW);
                        i.setDataAndType(Uri.fromFile(new File(attempt.audioPath)), "audio/mp4");
                        startActivity(i);
                    } catch (Throwable t) { }
                }
            });
        } else {
            btnAudio.setVisibility(View.GONE);
        }

        btnResend.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Toast.makeText(DetailActivity.this, "جارٍ إعادة الإرسال...", Toast.LENGTH_SHORT).show();
                new Thread(new Runnable() {
                    public void run() {
                        String err = Uploader.send(DetailActivity.this, attempt);
                        attempt.status = err == null ? "sent" : "failed";
                        attempt.error = err == null ? "" : err;
                        AttemptStore.update(DetailActivity.this, attempt);
                        runOnUiThread(new Runnable() {
                            public void run() {
                                Toast.makeText(DetailActivity.this,
                                        "sent".equals(attempt.status) ? "اتبعتت" : "فشلت: " + attempt.error,
                                        Toast.LENGTH_LONG).show();
                                finish();
                            }
                        });
                    }
                }).start();
            }
        });

        Button btnShareEvent = (Button) findViewById(R.id.btnShareEvent);
        if (btnShareEvent != null) {
            btnShareEvent.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    try {
                        Intent i = new Intent(Intent.ACTION_SEND);
                        i.setType("text/plain");
                        i.putExtra(Intent.EXTRA_SUBJECT, "حدث كاشف اللصوص");
                        i.putExtra(Intent.EXTRA_TEXT, AttemptFilter.summary(attempt));
                        startActivity(Intent.createChooser(i, "ابعت الحدث"));
                    } catch (Throwable t) { }
                }
            });
        }

        Button btnDeletePhoto = (Button) findViewById(R.id.btnDeletePhoto);
        if (btnDeletePhoto != null) {
            btnDeletePhoto.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    new android.app.AlertDialog.Builder(DetailActivity.this)
                            .setTitle("حذف الصور؟")
                            .setMessage("هتتمسح صور الحدث من الجهاز، والحدث نفسه هيفضل في السجل.")
                            .setPositiveButton("احذف", new android.content.DialogInterface.OnClickListener() {
                                public void onClick(android.content.DialogInterface d, int w) {
                                    AttemptStore.deleteFiles(attempt);
                                    attempt.photoPath = "";
                                    attempt.photoBackPath = "";
                                    AttemptStore.update(DetailActivity.this, attempt);
                                    android.widget.Toast.makeText(DetailActivity.this, "اتمسحت الصور", android.widget.Toast.LENGTH_SHORT).show();
                                    recreate();
                                }
                            })
                            .setNegativeButton("إلغاء", null)
                            .show();
                }
            });
        }

        btnDelete.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                new AlertDialog.Builder(DetailActivity.this)
                        .setMessage("هل تريد حذف هذه المحاولة؟")
                        .setPositiveButton("حذف", new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d, int w) {
                                AttemptStore.remove(DetailActivity.this, attempt);
                                finish();
                            }
                        })
                        .setNegativeButton("إلغاء", null)
                        .show();
            }
        });
    }

    private Bitmap loadStaticMap(double lat, double lon) {
        try {
            String u = "https://staticmap.openstreetmap.de/staticmap.php?center=" + lat + "," + lon
                    + "&zoom=15&size=600x320&maptype=mapnik&markers=" + lat + "," + lon + ",red-pushpin";
            HttpURLConnection c = (HttpURLConnection) new URL(u).openConnection();
            c.setConnectTimeout(10000);
            c.setReadTimeout(15000);
            c.setRequestProperty("User-Agent", "GuardCam/1.0");
            return BitmapFactory.decodeStream(c.getInputStream());
        } catch (Throwable t) {
            return null;
        }
    }
}
