package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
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

    private final java.util.List<Cell> allCells = new java.util.ArrayList<Cell>();
    private final java.util.LinkedHashSet<String> selected = new java.util.LinkedHashSet<String>();
    private String filter = "all";
    private String query = "";
    private boolean newestFirst = true;
    private boolean selecting = false;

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
        setupGalleryLock();
        setupTools();
        loadCells();
    }

    /** قراءة كل الأدلة من التخزين وبناء الشبكة. */
    void loadCells() {
        selected.clear();
        selecting = false;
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
            for (String extra : new String[] { a.photoPath2, a.photoPath3 }) {
                if (extra != null && extra.length() > 0 && new File(extra).exists()) {
                    Cell c = new Cell();
                    c.attempt = a;
                    c.file = new File(extra);
                    c.kind = "photo";
                    cells.add(c);
                }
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
            if (grid != null) grid.removeAllViews();
            allCells.clear();
            if (countLine != null) countLine.setVisibility(View.GONE);
            if (empty != null) {
                empty.setVisibility(View.VISIBLE);
                empty.setText("لسه مفيش أدلة محفوظة، أول ما حد يدخل كلمة سر غلط هتلاقي الدليل هنا");
            }
            buildFilters();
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
                if (sb.length() > 0) sb.append("، ");
                sb.append(Util.span(clips, "فيديو واحد", "فيديوين", "فيديوهات", "فيديو"));
            }
            if (sounds > 0) {
                if (sb.length() > 0) sb.append("، ");
                sb.append(Util.span(sounds, "تسجيل صوتي واحد", "تسجيلين", "تسجيلات صوتية", "تسجيل صوتي"));
            }
            countLine.setText(sb.toString());
        }

        allCells.clear();
        allCells.addAll(cells);
        buildFilters();
        renderTools();
        renderGrid();
    }

    /** شريط البحث والترتيب والاختيار. */
    private void setupTools() {
        android.widget.EditText search = (android.widget.EditText) findViewById(R.id.edGallerySearch);
        if (search != null) {
            search.addTextChangedListener(new android.text.TextWatcher() {
                public void beforeTextChanged(CharSequence s2, int a, int b, int c) { }
                public void onTextChanged(CharSequence s2, int a, int b, int c) { }
                public void afterTextChanged(android.text.Editable e) {
                    query = e == null ? "" : e.toString().trim();
                    renderGrid();
                }
            });
        }
        TextView sort = (TextView) findViewById(R.id.chipGallerySort);
        if (sort != null) {
            sort.setText(newestFirst ? "الأحدث الأول" : "الأقدم الأول");
            sort.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    newestFirst = !newestFirst;
                    renderTools();
                    renderGrid();
                }
            });
        }
        View cancel = findViewById(R.id.btnGallerySelCancel);
        if (cancel != null) cancel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { exitSelection(); }
        });
        View export = findViewById(R.id.btnGalleryExport);
        if (export != null) export.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { exportSelected(); }
        });
        View delete = findViewById(R.id.btnGalleryDelete);
        if (delete != null) delete.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { confirmDeleteSelected(); }
        });
        renderTools();
    }

    /** حالة شريط الأدوات: الترتيب وعدد المحدد. */
    private void renderTools() {
        TextView sort = (TextView) findViewById(R.id.chipGallerySort);
        if (sort != null) sort.setText(newestFirst ? "الأحدث الأول" : "الأقدم الأول");
        View bar = findViewById(R.id.gallerySelectionBar);
        if (bar != null) bar.setVisibility(selecting ? View.VISIBLE : View.GONE);
        TextView count = (TextView) findViewById(R.id.txtGallerySelCount);
        if (count != null) {
            count.setText(selected.isEmpty()
                    ? "اختار دليل واحد على الأقل من الشبكة"
                    : "محدد: " + Util.ar(selected.size()));
        }
        View export = findViewById(R.id.btnGalleryExport);
        View delete = findViewById(R.id.btnGalleryDelete);
        boolean any = !selected.isEmpty();
        if (export != null) { export.setEnabled(any); export.setAlpha(any ? 1f : 0.4f); }
        if (delete != null) { delete.setEnabled(any); delete.setAlpha(any ? 1f : 0.4f); }
        // تلميح الاختيار: تحت «محدد» وبس وقت ما فيه تحديد فعلًا
        TextView selHint = (TextView) findViewById(R.id.txtGallerySelHint);
        if (selHint != null) {
            boolean show = selecting && !selected.isEmpty();
            selHint.setVisibility(show ? View.VISIBLE : View.GONE);
            selHint.setText(show ? "دوس على أي دليل تاني عشان تشيله من التحديد" : "");
        }
        TextView longHint = (TextView) findViewById(R.id.txtGalleryLongHint);
        if (longHint != null) {
            longHint.setVisibility(selecting ? View.GONE : View.VISIBLE);
        }
    }

    private void toggleSelect(Cell c) {
        String key = c.file.getAbsolutePath();
        if (selected.contains(key)) selected.remove(key);
        else selected.add(key);
        if (selected.isEmpty()) selecting = false;
        renderTools();
        renderGrid();
    }

    private void exitSelection() {
        selecting = false;
        selected.clear();
        renderTools();
        renderGrid();
    }

    private java.util.List<Cell> selectedCells() {
        java.util.List<Cell> out = new java.util.ArrayList<Cell>();
        for (int i = 0; i < allCells.size(); i++) {
            if (selected.contains(allCells.get(i).file.getAbsolutePath())) out.add(allCells.get(i));
        }
        return out;
    }

    /** تصدير: مشاركة الأدلة المحددة بره التطبيق. */
    private void exportSelected() {
        java.util.List<Cell> cells = selectedCells();
        if (cells.isEmpty()) return;
        ArrayList<android.net.Uri> uris = new ArrayList<android.net.Uri>();
        boolean anyVideo = false;
        for (int i = 0; i < cells.size(); i++) {
            uris.add(MediaProvider.uriFor(cells.get(i).file));
            if (!"photo".equals(cells.get(i).kind)) anyVideo = true;
        }
        Intent send = new Intent(uris.size() > 1 ? Intent.ACTION_SEND_MULTIPLE : Intent.ACTION_SEND);
        send.setType(anyVideo ? "*/*" : "image/jpeg");
        if (uris.size() > 1) send.putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris);
        else send.putExtra(Intent.EXTRA_STREAM, uris.get(0));
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(Intent.createChooser(send, "تصدير الأدلة"));
    }

    /** حذف يدوي بعد تأكيد — بيمسح الملف والمسار من الحدث. */
    private void confirmDeleteSelected() {
        final java.util.List<Cell> cells = selectedCells();
        if (cells.isEmpty()) return;
        Dialogs.confirm(this, "حذف الأدلة",
                "هتحذف " + Util.count(cells.size()) + " دليل نهائي من الجهاز. مش هينفع ترجعهم تاني.",
                "احذف نهائي", true, new Runnable() {
                    public void run() { deleteCells(cells); }
                });
    }

    /** الحذف الفعلي: الملف من التخزين والمسار من الحدث. */
    void deleteCells(java.util.List<Cell> cells) {
        for (int i = 0; i < cells.size(); i++) {
            Cell c = cells.get(i);
            String path = c.file.getAbsolutePath();
            boolean gone = c.file.delete() || !c.file.exists();
            Attempt a = c.attempt;
            if (gone) {
                if (path.equals(a.photoPath)) a.photoPath = "";
                if (path.equals(a.photoPath2)) a.photoPath2 = "";
                if (path.equals(a.photoPath3)) a.photoPath3 = "";
                if (path.equals(a.videoPath)) a.videoPath = "";
                if (path.equals(a.audioPath)) a.audioPath = "";
                boolean empty = (a.photoPath == null || a.photoPath.length() == 0)
                        && (a.photoPath2 == null || a.photoPath2.length() == 0)
                        && (a.photoPath3 == null || a.photoPath3.length() == 0)
                        && (a.videoPath == null || a.videoPath.length() == 0)
                        && (a.audioPath == null || a.audioPath.length() == 0);
                if (empty) AttemptStore.remove(this, a);
                else AttemptStore.update(this, a);
            }
        }
        exitSelection();
        loadCells();
    }

    /** شريط الفلاتر: الكل / صور / فيديو / صوت — بالعدد. */
    private void buildFilters() {
        LinearLayout bar = (LinearLayout) findViewById(R.id.galleryFilters);
        if (bar == null) return;
        bar.removeAllViews();
        int photos = 0, videos = 0, sounds = 0;
        for (int i = 0; i < allCells.size(); i++) {
            String k = allCells.get(i).kind;
            if ("photo".equals(k)) photos++;
            else if ("video".equals(k)) videos++;
            else sounds++;
        }
        addChip(bar, "all", "الكل (" + Util.count(allCells.size()) + ")");
        if (photos > 0) addChip(bar, "photo", "صور (" + Util.count(photos) + ")");
        if (videos > 0) addChip(bar, "video", "فيديو (" + Util.count(videos) + ")");
        if (sounds > 0) addChip(bar, "audio", "صوت (" + Util.count(sounds) + ")");
    }

    private void addChip(LinearLayout bar, final String key, String label) {
        TextView chip = new TextView(this);
        chip.setText(label);
        chip.setTextSize(13);
        chip.setGravity(android.view.Gravity.CENTER);
        chip.setPadding(dp(12), dp(7), dp(12), dp(7));
        boolean on = key.equals(filter);
        chip.setBackgroundResource(on ? R.drawable.chip_on : R.drawable.chip_off);
        chip.setTextColor(android.graphics.Color.parseColor(on ? "#0B0B0E" : "#D4AF37"));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(dp(6));
        chip.setLayoutParams(lp);
        chip.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                filter = key;
                buildFilters();
                renderGrid();
            }
        });
        bar.addView(chip);
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    /** بيرسم الشبكة حسب الفلتر الحالي. */
    private void renderGrid() {
        LinearLayout grid = (LinearLayout) findViewById(R.id.grid);
        TextView empty = (TextView) findViewById(R.id.txtGalleryEmpty);
        if (grid == null) return;
        grid.removeAllViews();

        java.util.List<Cell> cells = new java.util.ArrayList<Cell>();
        for (int i = 0; i < allCells.size(); i++) {
            Cell c = allCells.get(i);
            if (!"all".equals(filter) && !filter.equals(c.kind)) continue;
            if (query.length() > 0 && !matches(c, query)) continue;
            cells.add(c);
        }
        if (!newestFirst) java.util.Collections.reverse(cells);
        if (cells.isEmpty()) {
            empty.setVisibility(View.VISIBLE);
            if (query.length() > 0) empty.setText("مفيش دليل مطابق لـ«" + query + "»، جرّب كلمة تانية");
            else if ("all".equals(filter)) empty.setText("مفيش أدلة في القسم ده، دوس «الكل» تشوف كل الأدلة");
            else empty.setText("مفيش حاجة في القسم ده، دوس «الكل» تشوف كل الأدلة");
            return;
        }
        empty.setVisibility(View.GONE);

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
                        if (bmp2 == null) {
                            // ملف مش مقروء: شارة دهبية بدل مربع فاضي
                            gImg.post(new Runnable() {
                                public void run() {
                                    if (gPath.equals(gImg.getTag())) {
                                        gImg.setScaleType(ImageView.ScaleType.CENTER);
                                        gImg.setImageResource(R.drawable.ic_badge_photo);
                                    }
                                }
                            });
                            return;
                        }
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
                thumb.setImageResource(R.drawable.ic_badge_play);
                label.setText("فيديو • " + fmt.format(new Date(c.attempt.ts)));
            } else {
                thumb.setScaleType(ImageView.ScaleType.CENTER);
                thumb.setImageResource(R.drawable.ic_badge_audio);
                label.setText("صوت • " + fmt.format(new Date(c.attempt.ts)));
            }

            final Cell fc = c;
            if (selected.contains(c.file.getAbsolutePath())) {
                label.setText("✓ " + label.getText());
                label.setTextColor(android.graphics.Color.parseColor("#D4AF37"));
            }
            cell.setOnLongClickListener(new View.OnLongClickListener() {
                public boolean onLongClick(View v) {
                    selecting = true;
                    toggleSelect(fc);
                    return true;
                }
            });
            cell.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (selecting) { toggleSelect(fc); return; }
                    if ("photo".equals(c.kind)) {
                        Intent i = new Intent(GalleryActivity.this, DetailActivity.class);
                        i.putExtra("id", c.attempt.id);
                        startActivity(i);
                    } else {
                        // تشغيل جوه التطبيق (تصميم ٨): مش بنفتح مشغّل برّه
                        Intent i = new Intent(GalleryActivity.this, PlayerActivity.class);
                        i.putExtra("path", c.file.getAbsolutePath());
                        i.putExtra("kind", c.kind);
                        i.putExtra("ts", c.attempt.ts);
                        startActivity(i);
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

    /** البحث بيطابق التاريخ أو نوع الدليل أو عنوان الحدث. */
    boolean matches(Cell c, String q) {
        String s2 = q.toLowerCase(Locale.US);
        SimpleDateFormat fmt = new SimpleDateFormat("dd/MM/yyyy HH:mm", Util.AR_LOCALE);
        String date = fmt.format(new Date(c.attempt.ts));
        String kind = "photo".equals(c.kind) ? "صورة" : ("video".equals(c.kind) ? "فيديو" : "صوت");
        String title = AttemptFilter.typeLabel(c.attempt.type);
        String where = c.attempt.address == null ? "" : c.attempt.address;
        String hay = (date + " " + kind + " " + title + " " + where).toLowerCase(Locale.US);
        return hay.contains(s2);
    }

    /** قفل المعرض: البصمة أو كلمة المرور قبل ما الصور تبان. */
    private void setupGalleryLock() {
        final Prefs prefs = new Prefs(this);
        final View gate = findViewById(R.id.galleryGate);
        final View body = findViewById(R.id.galleryBody);
        if (gate == null || body == null) return;

        // شريحة في الهيدر: تشغيل/إطفاء قفل المعرض
        TextView chip = (TextView) findViewById(R.id.chipGalleryLock);
        if (chip != null) {
            chip.setText(prefs.galleryLock() ? "المعرض مقفول" : "قفل المعرض");
            chip.setBackgroundResource(prefs.galleryLock() ? R.drawable.chip_on : R.drawable.chip_off);
            chip.setTextColor(prefs.galleryLock()
                    ? android.graphics.Color.parseColor("#1A0303")
                    : android.graphics.Color.parseColor("#B0A4A4"));
            chip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    boolean now = !prefs.galleryLock();
                    prefs.setGalleryLock(now);
                    android.widget.Toast.makeText(GalleryActivity.this,
                            now ? "قفل المعرض اتفعّل، هيتقفل أول ما تخرج" : "قفل المعرض اتشال",
                            android.widget.Toast.LENGTH_SHORT).show();
                    setupGalleryLock();
                }
            });
        }


        Button bio = (Button) findViewById(R.id.btnGateBio);
        Button ok = (Button) findViewById(R.id.btnGatePass);
        boolean bioOk = Biometrics.available(this);
        // الـprimary واحد بس: البصمة لو موجودة، وإلا كلمة المرور
        if (ok != null) {
            if (bioOk) {
                ok.setBackgroundResource(R.drawable.btn_outline);
                ok.setTextColor(android.graphics.Color.parseColor("#F7F2F3"));
            } else {
                ok.setBackgroundResource(R.drawable.btn_primary);
                ok.setTextColor(android.graphics.Color.parseColor("#0B0B0E"));
            }
        }
        if (bio != null) {
            if (bioOk) {
                bio.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        Biometrics.prompt(GalleryActivity.this, "فتح المعرض", new Biometrics.Callback() {
                            public void onSuccess() { openGallery(); }
                            public void onFailed() { }
                        });
                    }
                });
            } else {
                // الجهاز مش بيدعم البصمة: الزرار مخفي، ولسه مربوط برسالة واضحة لو ظهر يوم
                bio.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        android.widget.Toast.makeText(GalleryActivity.this,
                                "البصمة مش متاحة على الجهاز ده، استخدم كلمة المرور",
                                android.widget.Toast.LENGTH_SHORT).show();
                    }
                });
                bio.setVisibility(View.GONE);
            }
        }

        Button gateBack = (Button) findViewById(R.id.btnGateBack);
        if (gateBack != null) {
            gateBack.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { finish(); }
            });
        }

        final android.widget.EditText pass = (android.widget.EditText) findViewById(R.id.edGatePass);
        if (ok != null && pass != null) {
            ok.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    String typed = pass.getText() == null ? "" : pass.getText().toString();
                    if (typed.length() > 0 && Util.checkPassword(prefs, typed)) {
                        pass.setText("");
                        openGallery();
                    } else {
                        pass.setText("");
                        android.widget.Toast.makeText(GalleryActivity.this, "كلمة المرور غلط",
                                android.widget.Toast.LENGTH_SHORT).show();
                    }
                }
            });
        }

        // الزراير متوصّلة دايمًا (حتى لو القفل مقفول) عشان ما يبقاش فيه زرار ميت
        if (!prefs.galleryLock()) {
            gate.setVisibility(View.GONE);
            body.setVisibility(View.VISIBLE);
            return;
        }
        gate.setVisibility(View.VISIBLE);
        body.setVisibility(View.GONE);
    }

    /** بعد ما القفل يتفتح: نخفي شاشة القفل ونعرض الصور. */
    void openGallery() {
        View gate = findViewById(R.id.galleryGate);
        View body = findViewById(R.id.galleryBody);
        if (gate != null) gate.setVisibility(View.GONE);
        if (body != null) body.setVisibility(View.VISIBLE);
    }
}
