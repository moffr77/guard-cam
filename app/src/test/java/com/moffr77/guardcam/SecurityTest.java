package com.moffr77.guardcam;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** كلمة السر والـWorker والإعدادات: فحوصات منطقية مش محتاجة جهاز. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class SecurityTest {

    private Context ctx() {
        return RuntimeEnvironment.getApplication();
    }

    @Test
    public void passwordIsStoredHashedNotPlain() {
        Prefs p = new Prefs(ctx());
        p.setPassRaw(Util.hashPassword("s3cret-pass"));
        String stored = p.pass();
        assertTrue("لازم PBKDF2", stored.startsWith("pbkdf2$"));
        assertFalse("ممنوع نص صريح", stored.contains("s3cret-pass"));
        assertTrue(Util.checkPassword(p, "s3cret-pass"));
        assertFalse(Util.checkPassword(p, "wrong"));
    }

    @Test
    public void legacyHashIsUpgradedOnSuccessfulLogin() {
        Prefs p = new Prefs(ctx());
        String salt = Util.newSalt();
        p.setPass(salt, Util.sha256(salt + "old-pass"));
        assertTrue(p.pass().contains(":"));

        assertTrue(Util.checkPassword(p, "old-pass"));
        assertTrue("لازم يترقّى لـPBKDF2 بعد الدخول", p.pass().startsWith("pbkdf2$"));
        assertTrue(Util.checkPassword(p, "old-pass"));
    }

    @Test
    public void twoHashesOfSamePasswordDiffer() {
        String a = Util.hashPassword("same");
        String b = Util.hashPassword("same");
        assertFalse("الملح لازم يختلف", a.equals(b));
        Prefs p = new Prefs(ctx());
        p.setPassRaw(a);
        assertTrue(Util.checkPassword(p, "same"));
        p.setPassRaw(b);
        assertTrue(Util.checkPassword(p, "same"));
    }

    @Test
    public void endpointMustBeHttps() {
        Prefs p = new Prefs(ctx());
        p.endpoint();
        assertTrue("رابط السيرفر لازم https", p.endpoint().toLowerCase().startsWith("https://"));
    }

    @Test
    public void storageGoesToDeviceProtectedContext() {
        Context de = Store.ctx(ctx());
        assertNotNull(de);
        File dir = Store.attemptsDir(ctx());
        assertNotNull(dir);
        assertTrue("مجلد التسجيلات لازم يتعمل", dir.exists() || dir.mkdirs());
    }

    @Test
    public void attemptStoreRoundTrip() {
        Attempt a = new Attempt();
        a.id = "roundtrip1";
        a.ts = 123L;
        a.type = "unlock";
        a.hasLoc = true;
        a.lat = 1.5;
        a.lon = 2.5;
        a.locSource = "شبكة";
        a.sms = true;
        AttemptStore.add(ctx(), a);

        Attempt back = AttemptStore.byId(ctx(), "roundtrip1");
        assertNotNull(back);
        assertEquals("unlock", back.type);
        assertTrue(back.hasLoc);
        assertEquals("شبكة", back.locSource);
        assertTrue(back.sms);
    }

    @Test
    public void smsBodyContainsMapsLink() {
        Prefs p = new Prefs(ctx());
        p.setSmsNumber("01000000000");
        Attempt a = new Attempt();
        a.id = "sms1";
        a.ts = System.currentTimeMillis();
        a.type = "unlock";
        a.hasLoc = true;
        a.lat = 31.04;
        a.lon = 31.38;
        String body = SmsFallback.body(ctx(), a);
        assertTrue(body.contains("maps.google.com"));
        // الإحداثيات بتتكتب بأرقام عربية، والرابط بيفضل لاتيني عشان يفتح
        assertTrue(body.contains(Util.ar("31.0400")));
    }

    @Test
    public void smsCannotSendWithoutNumber() {
        Prefs p = new Prefs(ctx());
        p.setSmsNumber("");
        assertFalse(SmsFallback.canSend(ctx()));
        p.setSmsNumber("01000000000");
        // الصلاحية مش ممنوحة في بيئة الاختبار
        assertFalse(SmsFallback.canSend(ctx()));
    }
}
