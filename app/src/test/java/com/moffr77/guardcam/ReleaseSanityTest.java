package com.moffr77.guardcam;

import android.app.Activity;
import android.content.ComponentName;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** فحص إصدار: كل شاشة في الكود لازم تكون مسجّلة في المانيفست، وكل زرار جديد ليه فعل. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class ReleaseSanityTest {

    private static final Class<?>[] SCREENS = {
            MainActivity.class, SettingsActivity.class, SetupActivity.class, SplashActivity.class,
            ConsentActivity.class, StatsActivity.class, AboutActivity.class, DetailActivity.class,
            CaptureResultActivity.class, GalleryActivity.class, NotificationsActivity.class,
            FeaturesActivity.class, MapActivity.class, HowToActivity.class, DiagnosticActivity.class,
            LockActivity.class
    };

    @Test
    public void everyScreenIsDeclaredInTheManifest() {
        PackageManager pm = RuntimeEnvironment.getApplication().getPackageManager();
        List<String> missing = new ArrayList<String>();
        for (Class<?> c : SCREENS) {
            try {
                ActivityInfo info = pm.getActivityInfo(new ComponentName(RuntimeEnvironment.getApplication(), c), 0);
                if (info == null) missing.add(c.getSimpleName());
            } catch (Throwable t) {
                missing.add(c.getSimpleName());
            }
        }
        assertTrue("شاشات مش مسجّلة في المانيفست: " + missing, missing.isEmpty());
    }

    @Test
    public void shortcutsPointToARealActivity() throws Exception {
        PackageManager pm = RuntimeEnvironment.getApplication().getPackageManager();
        PackageInfo pi = pm.getPackageInfo(RuntimeEnvironment.getApplication().getPackageName(),
                PackageManager.GET_ACTIVITIES);
        boolean hasMain = false;
        if (pi.activities != null) {
            for (ActivityInfo ai : pi.activities) {
                if (ai.name != null && ai.name.endsWith("MainActivity")) hasMain = true;
            }
        }
        assertTrue("الاختصارات بتفتح MainActivity ولازم تكون موجودة", hasMain);
    }

    @Test
    public void consentScreenIsTheFirstThingForANewInstall() {
        Prefs p = new Prefs(RuntimeEnvironment.getApplication());
        p.setConsent(false);
        Activity a = Robolectric.buildActivity(ConsentActivity.class).setup().get();
        assertNotNull("شاشة الموافقة بتفتح", a.findViewById(R.id.btnAgree));
        assertNotNull("وفيها زرار رفض", a.findViewById(R.id.btnDecline));
        assertTrue("ومفيش تصوير من غير موافقة", !Rules.recordSession(p));
    }

    @Test
    public void privacyAndContactTargetsAreSet() {
        assertTrue(AboutActivity.PRIVACY_URL.startsWith("https://github.com/moffr77/guard-cam/"));
        assertTrue(AboutActivity.CONTACT_EMAIL.contains("@"));
    }
}
