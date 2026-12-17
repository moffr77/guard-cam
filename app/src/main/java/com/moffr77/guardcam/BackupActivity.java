package com.moffr77.guardcam;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;

/** النسخة الاحتياطية: كل حاجة على جهاز المستخدم، ومفيش أي تخزين عندنا. */
public class BackupActivity extends Activity {

    private static final int REQ_RESTORE = 91;

    private TextView status, space;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_backup);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        status = (TextView) findViewById(R.id.txtBackupStatus);
        space = (TextView) findViewById(R.id.txtBackupSpace);

        findViewById(R.id.btnBackupBack).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });
        findViewById(R.id.btnBackupNow).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { makeBackup(null); }
        });
        findViewById(R.id.btnBackupEncrypted).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { askPassword(); }
        });
        findViewById(R.id.btnBackupExport).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { exportLatest(); }
        });
        findViewById(R.id.btnBackupRestore).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { pickFile(); }
        });
        findViewById(R.id.btnBackupCleanup).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { confirmCleanup(); }
        });
        refresh();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    /** حالة النسخة بصراحة: لو مفيش نسخة بنقول كده، مش بنلمّح إن فيه حاجة آمنة. */
    void refresh() {
        File latest = Backup.latest(this);
        if (latest == null) {
            status.setText("لسه مفيش نسخة احتياطية. الأدلة موجودة على الجهاز بس، ومفيش نسخة تانية في أي مكان.");
        } else {
            status.setText(Backup.statusText(this));
        }
        File[] files = backupFiles();
        long total = 0;
        for (int i = 0; i < files.length; i++) total += files[i].length();
        space.setText(files.length == 0
                ? "مفيش ملفات نسخ على الجهاز"
                : "عدد النسخ: " + Util.count(files.length) + "، الحجم الكلي: " + sizeText(total));
    }

    private String sizeText(long bytes) {
        long kb = Math.max(1L, bytes / 1024L);
        return kb >= 1024 ? Util.ar(Math.round(kb / 1024f)) + " ميجا" : Util.ar(kb) + " كيلوبايت";
    }

    File[] backupFiles() {
        File dir = Store.attemptsDir(this);
        File[] all = dir.listFiles();
        if (all == null) return new File[0];
        java.util.List<File> out = new java.util.ArrayList<File>();
        for (int i = 0; i < all.length; i++) {
            String n = all[i].getName();
            if (!all[i].isFile()) continue;
            if (n.startsWith("guardcam-backup-") && (n.endsWith(".zip") || n.endsWith(BackupCrypto.EXT))) {
                out.add(all[i]);
            }
        }
        return out.toArray(new File[0]);
    }

    private void askPassword() {
        Dialogs.prompt(this, "نسخة بكلمة سر",
                "النسخة هتتشفر قبل ما تتكتب على الجهاز. من غير الكلمة دي مش هتقدر تسترجعها.",
                "كلمة سر النسخة", true, "اعمل النسخة", new Dialogs.OnOk() {
                    public void run(String pw) {
                        if (pw.length() < 4) {
                            Toast.makeText(BackupActivity.this, "كلمة السر لازم ٤ حروف على الأقل",
                                    Toast.LENGTH_LONG).show();
                            return;
                        }
                        makeBackup(pw);
                    }
                });
    }

    private void makeBackup(final String password) {
        Toast.makeText(this, "بنجهّز النسخة…", Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            public void run() {
                try {
                    final File f = Backup.create(BackupActivity.this, password);
                    runOnUiThread(new Runnable() {
                        public void run() {
                            Toast.makeText(BackupActivity.this,
                                    "النسخة اتعملت: " + f.getName(), Toast.LENGTH_LONG).show();
                            refresh();
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            Toast.makeText(BackupActivity.this,
                                    "النسخة ماعملتش: " + Health.saveFailureReason(BackupActivity.this),
                                    Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }
        }).start();
    }

    /** تصدير: مشاركة ملف النسخة مع أي تطبيق تاني. */
    void exportLatest() {
        File f = Backup.latest(this);
        if (f == null) {
            Toast.makeText(this, "مفيش نسخة تتصدّر لسه، اعمل نسخة الأول", Toast.LENGTH_LONG).show();
            return;
        }
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("application/zip");
        send.putExtra(Intent.EXTRA_STREAM, MediaProvider.uriFor(f));
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(Intent.createChooser(send, "تصدير النسخة"));
    }

    private void pickFile() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        startActivityForResult(i, REQ_RESTORE);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != REQ_RESTORE || res != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        try {
            InputStream in = getContentResolver().openInputStream(uri);
            // محتاجين بايتات كفاية عشان نعرف الملف مشفّر ولا لأ
            byte[] head = new byte[64];
            int got = in.read(head);
            if (got > 0 && got < head.length) {
                byte[] cut = new byte[got];
                System.arraycopy(head, 0, cut, 0, got);
                head = cut;
            }
            in.close();
            boolean enc = BackupCrypto.looksEncrypted(head);
            if (enc) askRestorePassword(uri);
            else restoreFrom(uri, null);
        } catch (Exception e) {
            Toast.makeText(this, "مش قادر أقرا الملف ده", Toast.LENGTH_LONG).show();
        }
    }

    private void askRestorePassword(final Uri uri) {
        Dialogs.prompt(this, "النسخة مشفرة", "اكتب كلمة السر اللي عملت بيها النسخة.",
                "كلمة سر النسخة", true, "استرجع", new Dialogs.OnOk() {
                    public void run(String pw) { restoreFrom(uri, pw); }
                });
    }

    void restoreFrom(final Uri uri, final String password) {
        new Thread(new Runnable() {
            public void run() {
                try {
                    InputStream in = getContentResolver().openInputStream(uri);
                    final int[] res = Backup.restore(BackupActivity.this, in, password);
                    in.close();
                    runOnUiThread(new Runnable() {
                        public void run() {
                            Toast.makeText(BackupActivity.this,
                                    "اترجّع " + Util.ar(res[0]) + " حدث و" + Util.ar(res[1]) + " ملف",
                                    Toast.LENGTH_LONG).show();
                            refresh();
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            Toast.makeText(BackupActivity.this,
                                    "الاستعادة مافيش: الملف تالف أو كلمة السر غلط", Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }
        }).start();
    }

    private void confirmCleanup() {
        final File[] files = backupFiles();
        if (files.length <= 1) {
            Toast.makeText(this, "مفيش نسخ قديمة تتمسح", Toast.LENGTH_SHORT).show();
            return;
        }
        Dialogs.confirm(this, "مسح النسخ القديمة",
                "هنسيب أحدث نسخة ونمسح " + Util.count(files.length - 1) + " نسخة قديمة.",
                "امسح", true, new Runnable() {
                    public void run() {
                        File keep = Backup.latest(BackupActivity.this);
                        int removed = 0;
                        for (int i = 0; i < files.length; i++) {
                            if (keep != null && files[i].getAbsolutePath().equals(keep.getAbsolutePath())) continue;
                            if (files[i].delete()) removed++;
                        }
                        Toast.makeText(BackupActivity.this,
                                "اتمسح " + Util.count(removed) + " نسخة قديمة", Toast.LENGTH_SHORT).show();
                        refresh();
                    }
                });
    }
}
