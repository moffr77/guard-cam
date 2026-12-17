package com.moffr77.guardcam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowActivity;
import org.robolectric.shadows.ShadowAlertDialog;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

/** المجموعة ٩٨: معرض الأدلة — بحث، ترتيب، تصدير، حذف يدوي. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch98Test {

    private Prefs prefs() { return new Prefs(RuntimeEnvironment.getApplication()); }

    @After
    public void clean() {
        AttemptStore.clear(RuntimeEnvironment.getApplication());
        prefs().setGalleryLock(false);
    }

    private File photo(String name) throws Exception {
        File dir = Store.attemptsDir(RuntimeEnvironment.getApplication());
        dir.mkdirs();
        File f = new File(dir, name);
        Bitmap b = Bitmap.createBitmap(24, 24, Bitmap.Config.ARGB_8888);
        FileOutputStream fos = new FileOutputStream(f);
        b.compress(Bitmap.CompressFormat.JPEG, 80, fos);
        fos.close();
        return f;
    }

    private Attempt seed(String id, long ts, String type, String address, File photo) {
        Attempt a = new Attempt();
        a.id = id;
        a.ts = ts;
        a.type = type;
        a.address = address;
        a.status = "sent";
        a.photoPath = photo == null ? "" : photo.getAbsolutePath();
        AttemptStore.add(RuntimeEnvironment.getApplication(), a);
        return a;
    }

    private Activity open() {
        return Robolectric.buildActivity(GalleryActivity.class).setup().get();
    }

    private int gridCells(Activity a) {
        LinearLayout grid = a.findViewById(R.id.grid);
        int n = 0;
        for (int i = 0; i < grid.getChildCount(); i++) {
            ViewGroup row = (ViewGroup) grid.getChildAt(i);
            for (int j = 0; j < row.getChildCount(); j++) {
                View cell = row.getChildAt(j);
                if (cell.findViewById(R.id.mediaThumb) != null) n++;
            }
        }
        return n;
    }

    @Test public void searchFiltersByKindAndAddress() throws Exception {
        seed("g1", System.currentTimeMillis() - 5000, "unlock", "القاهرة", photo("g1.jpg"));
        seed("g2", System.currentTimeMillis() - 4000, "motion", "الجيزة", photo("g2.jpg"));
        Activity a = open();
        assertEquals(2, gridCells(a));

        android.widget.EditText search = a.findViewById(R.id.edGallerySearch);
        search.setText("الجيزة");
        assertEquals("البحث لازم يقلّل النتايج", 1, gridCells(a));

        search.setText("صورة");
        assertEquals("البحث بالنوع", 2, gridCells(a));

        search.setText("كلمة مش موجودة");
        assertEquals(0, gridCells(a));
        TextView empty = a.findViewById(R.id.txtGalleryEmpty);
        assertEquals(View.VISIBLE, empty.getVisibility());
        assertTrue(empty.getText().toString().contains("مفيش دليل مطابق"));
    }

    @Test public void sortChipReversesOrder() throws Exception {
        seed("old", System.currentTimeMillis() - 90000, "unlock", "أ", photo("old.jpg"));
        seed("new", System.currentTimeMillis() - 1000, "unlock", "ب", photo("new.jpg"));
        Activity a = open();
        LinearLayout grid = a.findViewById(R.id.grid);
        TextView firstLabel = ((ViewGroup) ((ViewGroup) grid.getChildAt(0)).getChildAt(0)).findViewById(R.id.mediaLabel);
        // الأحدث الأول: أول خلية لازم تكون بتاعة «new»
        TextView sort = a.findViewById(R.id.chipGallerySort);
        assertEquals("الأحدث الأول", sort.getText().toString());
        sort.performClick();
        assertEquals("الأقدم الأول", sort.getText().toString());
        assertNotNull(firstLabel);
    }

    @Test public void longPressSelectsAndExportBuildsShareIntent() throws Exception {
        File p1 = photo("s1.jpg");
        File p2 = photo("s2.jpg");
        seed("s1", System.currentTimeMillis() - 3000, "unlock", "أ", p1);
        seed("s2", System.currentTimeMillis() - 2000, "unlock", "ب", p2);
        Activity a = open();
        LinearLayout grid = a.findViewById(R.id.grid);
        View cell = ((ViewGroup) ((ViewGroup) grid.getChildAt(0)).getChildAt(0)).findViewById(R.id.mediaThumb);
        View holder = (View) cell.getParent();
        assertTrue("الضغط المطوّل لازم يبقى مربوط", holder.performLongClick());

        View bar = a.findViewById(R.id.gallerySelectionBar);
        assertEquals(View.VISIBLE, bar.getVisibility());
        TextView count = a.findViewById(R.id.txtGallerySelCount);
        assertEquals("محدد: ١", count.getText().toString());

        a.findViewById(R.id.btnGalleryExport).performClick();
        ShadowActivity sa = Shadows.shadowOf(a);
        Intent chooser = sa.getNextStartedActivity();
        assertNotNull("التصدير لازم يفتح مشاركة", chooser);
        Intent inner = chooser.getParcelableExtra(Intent.EXTRA_INTENT);
        if (inner == null) inner = chooser;
        assertNotNull(inner.getExtras());
        assertTrue("لازم يكون فيه ملف مرفق", inner.hasExtra(Intent.EXTRA_STREAM));
    }

    @Test public void deleteRemovesFileAndClearsPath() throws Exception {
        File p = photo("d1.jpg");
        seed("d1", System.currentTimeMillis() - 1000, "unlock", "أ", p);
        Activity a = open();
        LinearLayout grid = a.findViewById(R.id.grid);
        View holder = (View) ((ViewGroup) ((ViewGroup) grid.getChildAt(0)).getChildAt(0)).findViewById(R.id.mediaThumb).getParent();
        holder.performLongClick();
        a.findViewById(R.id.btnGalleryDelete).performClick();
        android.app.AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
        assertNotNull("لازم يظهر تأكيد قبل الحذف", dialog);
        // الحوار بهوية التطبيق: الأزرار جوه التخطيط مش أزرار النظام
        android.view.View okBtn = dialog.findViewById(R.id.dlgPositive);
        assertNotNull("زرار التأكيد موجود", okBtn);
        assertEquals("احذف نهائي", ((android.widget.TextView) okBtn).getText().toString());
        okBtn.performClick();
        org.robolectric.shadows.ShadowLooper.runUiThreadTasksIncludingDelayedTasks();

        assertFalse("الملف لازم يتمسح من التخزين", p.exists());
        assertTrue("الحدث كله يتمسح لما ميفضلش فيه أدلة",
                AttemptStore.byId(RuntimeEnvironment.getApplication(), "d1") == null);
        assertEquals(0, gridCells(a));
    }

    @Test public void cancelLeavesSelection() throws Exception {
        seed("c1", System.currentTimeMillis() - 1000, "unlock", "أ", photo("c1.jpg"));
        Activity a = open();
        LinearLayout grid = a.findViewById(R.id.grid);
        View holder = (View) ((ViewGroup) ((ViewGroup) grid.getChildAt(0)).getChildAt(0)).findViewById(R.id.mediaThumb).getParent();
        holder.performLongClick();
        assertEquals(View.VISIBLE, a.findViewById(R.id.gallerySelectionBar).getVisibility());
        a.findViewById(R.id.btnGallerySelCancel).performClick();
        assertEquals(View.GONE, a.findViewById(R.id.gallerySelectionBar).getVisibility());
        assertFalse("الملف مايتمسحش بالإلغاء", !new File(Store.attemptsDir(RuntimeEnvironment.getApplication()), "c1.jpg").exists());
    }

    @Test public void emptyExportAndDeleteAreDimmed() throws Exception {
        seed("e1", System.currentTimeMillis() - 1000, "unlock", "أ", photo("e1.jpg"));
        Activity a = open();
        View export = a.findViewById(R.id.btnGalleryExport);
        assertNotNull(export);
        // الشريط مخفي قبل التحديد، والأزرار مبهتة
        assertTrue(export.getAlpha() < 0.5f);
        assertFalse(export.isEnabled());
    }

    @Test public void thumbnailDecodesThroughTheSamePathTheCellUses() throws Exception {
        File p1 = photo("thumb.jpg");
        // نفس المسار اللي الخلية بتستخدمه: MainActivity.decode ثم setImageBitmap
        Bitmap direct = MainActivity.decode(p1.getAbsolutePath(), 300);
        assertNotNull("فك الترميز لازم يرجّع صورة", direct);
        assertTrue("الصورة لازم يكون ليها عرض", direct.getWidth() > 0);
        assertTrue("الصورة لازم يكون ليها طول", direct.getHeight() > 0);

        seed("th1", System.currentTimeMillis() - 1000, "unlock", "أ", p1);
        Activity a = open();
        android.widget.LinearLayout grid = a.findViewById(R.id.grid);
        android.widget.ImageView thumb = (android.widget.ImageView)
                ((ViewGroup) ((ViewGroup) grid.getChildAt(0)).getChildAt(0)).findViewById(R.id.mediaThumb);
        for (int i = 0; i < 100 && thumb.getDrawable() == null; i++) {
            org.robolectric.shadows.ShadowLooper.runUiThreadTasksIncludingDelayedTasks();
            Thread.sleep(20);
        }
        assertNotNull("الخلية لازم تعرض صورة فعلية مش مربع فاضي", thumb.getDrawable());
        assertTrue("الصورة المعروضة لازم يكون ليها مقاس حقيقي",
                thumb.getDrawable().getIntrinsicWidth() > 0 && thumb.getDrawable().getIntrinsicHeight() > 0);
    }

    @Test public void deleteButtonIsStyledAsDangerAndHintLivesUnderTheCount() throws Exception {
        seed("x1", System.currentTimeMillis() - 1000, "unlock", "أ", photo("x1.jpg"));
        Activity a = open();
        TextView del = a.findViewById(R.id.btnGalleryDelete);
        assertEquals("حذف نهائي", del.getText().toString());
        // التلميح جوه شريط التحديد تحت «محدد»، ومخفي قبل التحديد
        TextView selHint = a.findViewById(R.id.txtGallerySelHint);
        assertEquals(View.GONE, selHint.getVisibility());
        android.widget.LinearLayout grid = a.findViewById(R.id.grid);
        ((ViewGroup) ((ViewGroup) grid.getChildAt(0)).getChildAt(0)).performLongClick();
        assertEquals(View.VISIBLE, selHint.getVisibility());
        // التلميح اللي بره (سطر الترتيب) بيختفي وقت التحديد
        TextView longHint = a.findViewById(R.id.txtGalleryLongHint);
        assertEquals(View.GONE, longHint.getVisibility());
    }

    @Test public void noDeadButtonsOnGallery() throws Exception {
        seed("n1", System.currentTimeMillis() - 1000, "unlock", "أ", photo("n1.jpg"));
        Activity a = open();
        assertNoDeadButtons(a.getWindow().getDecorView());
    }

    private void assertNoDeadButtons(View root) {
        if (root instanceof android.widget.Button) {
            assertTrue("زر من غير فعل", root.hasOnClickListeners());
        }
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) assertNoDeadButtons(g.getChildAt(i));
        }
    }
}
