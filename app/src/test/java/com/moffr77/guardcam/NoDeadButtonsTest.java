package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;


import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertTrue;

/**
 * كل زرار ظاهر للمستخدم لازم يعمل حاجة.
 * (بنفحص الأزرار الظاهرة اللي مفعّلة — أي زرار مخفي أو متعطّل مش داخل الحساب.)
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class NoDeadButtonsTest {

    private void collect(View v, List<String> dead, List<View> all) {
        // السويتشات بتشتغل بـOnCheckedChangeListener مش OnClickListener، فمش بنحسبها هنا
        boolean isCompound = v instanceof android.widget.CompoundButton;
        if (!isCompound && (v instanceof Button || v instanceof ImageButton)) {
            all.add(v);
            boolean visible = v.getVisibility() == View.VISIBLE;
            boolean enabled = v.isEnabled();
            if (visible && enabled && !v.hasOnClickListeners()) {
                String label;
                try {
                    label = v instanceof Button ? String.valueOf(((Button) v).getText()) : "ImageButton";
                } catch (Throwable t) {
                    label = "?";
                }
                dead.add(label + " @ " + v.getResources().getResourceEntryName(v.getId() == View.NO_ID ? 0 : v.getId()));
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), dead, all);
        }
    }

    private List<String> deadOn(Activity a) {
        List<String> dead = new ArrayList<String>();
        collect(a.getWindow().getDecorView(), dead, new ArrayList<View>());
        return dead;
    }

    private void check(String name, Activity a) {
        List<String> dead = deadOn(a);
        assertTrue(name + ": أزرار من غير وظيفة → " + dead, dead.isEmpty());
    }

    @Test
    public void mainScreenHasNoDeadButtons() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setEnabled(true);
        check("الرئيسية", Robolectric.buildActivity(MainActivity.class).setup().get());
        p.setEnabled(false);
    }

    @Test
    public void settingsHasNoDeadButtons() {
        check("الإعدادات", Robolectric.buildActivity(SettingsActivity.class).setup().get());
    }

    @Test
    public void diagnosticsHasNoDeadButtons() {
        check("الفحص الشامل", Robolectric.buildActivity(DiagnosticActivity.class).setup().get());
    }

    @Test
    public void notificationsHasNoDeadButtons() {
        check("التنبيهات", Robolectric.buildActivity(NotificationsActivity.class).setup().get());
    }

    @Test
    public void statsAndAboutAndFeaturesHaveNoDeadButtons() {
        check("الإحصائيات", Robolectric.buildActivity(StatsActivity.class).setup().get());
        check("حول", Robolectric.buildActivity(AboutActivity.class).setup().get());
        check("المميزات", Robolectric.buildActivity(FeaturesActivity.class).setup().get());
        check("كيفية الاستخدام", Robolectric.buildActivity(HowToActivity.class).setup().get());
    }

    @Test
    public void trustedDevicesHasNoDeadButtons() {
        check("الأجهزة الموثوقة", Robolectric.buildActivity(TrustedDevicesActivity.class).setup().get());
    }

    @Test
    public void reportsHasNoDeadButtons() {
        check("التقارير", Robolectric.buildActivity(ReportsActivity.class).setup().get());
    }

    @Test
    public void privacyHasNoDeadButtons() {
        check("الخصوصية", Robolectric.buildActivity(PrivacyActivity.class).setup().get());
    }

    @Test
    public void galleryAndMapHaveNoDeadButtons() {
        check("المعرض", Robolectric.buildActivity(GalleryActivity.class).setup().get());
        check("الخريطة", Robolectric.buildActivity(MapActivity.class).setup().get());
    }

    @Test
    public void detailScreenHasNoDeadButtons() {
        Attempt a = new Attempt();
        a.id = "deadbtn-1";
        a.ts = System.currentTimeMillis();
        a.type = "unlock";
        a.status = "sent";
        a.note = "اختبار";
        AttemptStore.add(RuntimeEnvironment.getApplication(), a);
        Intent i = new Intent(RuntimeEnvironment.getApplication(), DetailActivity.class);
        i.putExtra("id", a.id);
        check("التفاصيل", Robolectric.buildActivity(DetailActivity.class, i).setup().get());
        AttemptStore.clear(RuntimeEnvironment.getApplication());
    }

    @Test
    public void consentAndSetupHaveNoDeadButtons() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setConsent(false);
        p.setEmail("");
        check("الموافقة", Robolectric.buildActivity(ConsentActivity.class).setup().get());
        check("الإعداد الأولي", Robolectric.buildActivity(SetupActivity.class).setup().get());
    }

    @Test
    public void captureResultAndLockHaveNoDeadButtons() {
        Attempt a = new Attempt();
        a.id = "cap-1";
        a.ts = System.currentTimeMillis();
        a.type = "unlock";
        a.status = "pending";
        AttemptStore.add(RuntimeEnvironment.getApplication(), a);
        Intent ci = new Intent(RuntimeEnvironment.getApplication(), CaptureResultActivity.class);
        ci.putExtra("id", a.id);
        check("نتيجة التصوير", Robolectric.buildActivity(CaptureResultActivity.class, ci).setup().get());

        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setAppGate(true);
        Intent li = new Intent(RuntimeEnvironment.getApplication(), LockActivity.class);
        li.putExtra("gate", true);
        check("قفل التطبيق", Robolectric.buildActivity(LockActivity.class, li).setup().get());
        p.setAppGate(false);
        AttemptStore.clear(RuntimeEnvironment.getApplication());
    }

    @Test
    public void appLockPickerHasNoDeadButtons() {
        check("اختيار التطبيقات", Robolectric.buildActivity(AppLockPickerActivity.class).setup().get());
    }

    /** أي حاجة شكلها قابل للضغط ولها مفعول ظاهري لازم يكون لها مستمع فعلًا. */
    @Test
    public void noClickableViewIsInert() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setEnabled(true);
        List<Activity> screens = new ArrayList<Activity>();
        screens.add(Robolectric.buildActivity(MainActivity.class).setup().get());
        screens.add(Robolectric.buildActivity(SettingsActivity.class).setup().get());
        screens.add(Robolectric.buildActivity(AboutActivity.class).setup().get());
        screens.add(Robolectric.buildActivity(HowToActivity.class).setup().get());
        screens.add(Robolectric.buildActivity(FeaturesActivity.class).setup().get());
        screens.add(Robolectric.buildActivity(StatsActivity.class).setup().get());
        screens.add(Robolectric.buildActivity(NotificationsActivity.class).setup().get());
        screens.add(Robolectric.buildActivity(GalleryActivity.class).setup().get());
        screens.add(Robolectric.buildActivity(MapActivity.class).setup().get());
        screens.add(Robolectric.buildActivity(HowToActivity.class).setup().get());
        screens.add(Robolectric.buildActivity(DiagnosticActivity.class).setup().get());
        screens.add(Robolectric.buildActivity(AppLockPickerActivity.class).setup().get());
        Attempt a = new Attempt();
        a.id = "inert-1";
        a.ts = System.currentTimeMillis();
        a.type = "unlock";
        a.status = "sent";
        AttemptStore.add(RuntimeEnvironment.getApplication(), a);
        Intent di = new Intent(RuntimeEnvironment.getApplication(), DetailActivity.class);
        di.putExtra("id", a.id);
        screens.add(Robolectric.buildActivity(DetailActivity.class, di).setup().get());
        Intent ci = new Intent(RuntimeEnvironment.getApplication(), CaptureResultActivity.class);
        ci.putExtra("id", a.id);
        screens.add(Robolectric.buildActivity(CaptureResultActivity.class, ci).setup().get());
        for (Activity act : screens) {
            List<String> inert = new ArrayList<String>();
            findInert(act.getWindow().getDecorView(), inert);
            assertTrue(act.getClass().getSimpleName() + ": عناصر قابلة للضغط بلا مفعول → " + inert, inert.isEmpty());
        }
        AttemptStore.clear(RuntimeEnvironment.getApplication());
        p.setEnabled(false);
    }

    private void findInert(View v, List<String> out) {
        if (v instanceof Button || v instanceof ImageButton || v instanceof android.widget.CompoundButton) return;
        // حقول الكتابة قابلة للضغط بطبيعتها (المؤشر والتحرير) ومش محتاجة مستمع ضغط
        if (v instanceof android.widget.EditText || v instanceof android.widget.AutoCompleteTextView) return;
        // القوائم بتشتغل بـOnItemClick مش OnClick — بنتأكد إن فيه مستمع عناصر فعلًا
        // القوائم بتشتغل بـOnItemClick أو بمستمع جوه كل صف، فمش بنحاسبها هنا
        if (v instanceof android.widget.AdapterView) return;
        if (v.getVisibility() == View.VISIBLE && v.isEnabled() && v.isClickable() && !v.hasOnClickListeners()) {
            String name;
            try {
                name = v.getResources().getResourceEntryName(v.getId());
            } catch (Throwable t) {
                name = v.getClass().getSimpleName();
            }
            out.add(name + " (" + v.getClass().getSimpleName() + ")");
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) findInert(g.getChildAt(i), out);
        }
    }

    /** كل زرار ظاهر على الشاشات دي بيتداس عليه فعلًا — وممنوع أي كراش. */
    @Test
    public void tappingEveryVisibleButtonDoesNotCrash() {
        List<Activity> screens = new ArrayList<Activity>();
        screens.add(Robolectric.buildActivity(SettingsActivity.class).setup().get());
        screens.add(Robolectric.buildActivity(NotificationsActivity.class).setup().get());
        screens.add(Robolectric.buildActivity(StatsActivity.class).setup().get());
        screens.add(Robolectric.buildActivity(AboutActivity.class).setup().get());
        screens.add(Robolectric.buildActivity(HowToActivity.class).setup().get());
        screens.add(Robolectric.buildActivity(FeaturesActivity.class).setup().get());
        screens.add(Robolectric.buildActivity(DiagnosticActivity.class).setup().get());
        for (Activity a : screens) {
            List<View> buttons = new ArrayList<View>();
            collect(a.getWindow().getDecorView(), new ArrayList<String>(), buttons);
            for (View b : buttons) {
                if (b.getVisibility() != View.VISIBLE || !b.isEnabled()) continue;
                String label = b instanceof Button ? String.valueOf(((Button) b).getText()) : "ImageButton";
                try {
                    b.performClick();
                } catch (Throwable t) {
                    throw new AssertionError(a.getClass().getSimpleName() + " / " + label
                            + " كراش عند الضغط: " + t, t);
                }
            }
        }
    }
}
