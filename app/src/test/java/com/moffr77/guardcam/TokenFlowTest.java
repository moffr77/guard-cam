package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Context;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** التوكن والإيميل: مصدر واحد للحقيقة، ورسائل عربية واضحة. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class TokenFlowTest {

    private Context ctx() {
        return RuntimeEnvironment.getApplication();
    }

    @Test
    public void serverErrorsAreTranslatedToArabic() {
        assertTrue(Uploader.human("HTTP 403: {\"ok\":false,\"error\":\"device token is bound to a different email\"}")
                .contains("تغيّر البريد"));
        assertTrue(Uploader.human("no pending code").contains("إعادة إرسال الرمز"));
        assertTrue(Uploader.human("wrong code").contains("الرمز غير صحيح"));
        assertTrue(Uploader.human("invalid code format").contains("٦ أرقام"));
        assertTrue(Uploader.human("too many requests").contains("انتظر"));
        assertEquals("", Uploader.human(null));
    }

    @Test
    public void changingTheEmailClearsTheVerification() {
        Prefs p = new Prefs(ctx());
        p.setEmail("old@example.com");
        p.setTokenEmail("old@example.com");
        p.setTokenVerified(true);
        assertTrue(p.tokenVerified());

        Activity a = Robolectric.buildActivity(SetupActivity.class).setup().get();
        EditText edEmail = (EditText) a.findViewById(R.id.edEmail);
        EditText edPass = (EditText) a.findViewById(R.id.edPass);
        EditText edPass2 = (EditText) a.findViewById(R.id.edPass2);
        edEmail.setText("new@example.com");
        edPass.setText("1234");
        edPass2.setText("1234");
        a.findViewById(R.id.btnSaveSetup).performClick();

        Prefs after = new Prefs(ctx());
        assertEquals("new@example.com", after.email());
        assertFalse("تغيير الإيميل لازم يلغي التأكيد", after.tokenVerified());
        assertEquals("", after.tokenEmail());
        View box = a.findViewById(R.id.boxVerify);
        assertEquals("خانة الكود لازم تظهر", View.VISIBLE, box.getVisibility());
    }

    @Test
    public void mainScreenShowsVerifyBannerWhenEmailIsNotVerified() {
        Prefs p = new Prefs(ctx());
        p.setEmail("someone@example.com");
        p.setTokenVerified(false);

        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        TextView banner = (TextView) a.findViewById(R.id.bannerSetup);
        assertNotNull(banner);
        assertEquals(View.VISIBLE, banner.getVisibility());
        assertTrue(String.valueOf(banner.getText()).contains("تأكيد"));
    }

    @Test
    public void mainScreenHidesBannerWhenVerified() {
        Prefs p = new Prefs(ctx());
        p.setEmail("someone@example.com");
        p.setTokenEmail("someone@example.com");
        p.setTokenVerified(true);

        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        TextView banner = (TextView) a.findViewById(R.id.bannerSetup);
        assertEquals(View.GONE, banner.getVisibility());
    }

    @Test
    public void mediaErrorIsStoredAndShownInDiagnostics() {
        Prefs p = new Prefs(ctx());
        p.setMediaError("فيديو: Camera in use");
        assertEquals("فيديو: Camera in use", new Prefs(ctx()).mediaError());

        Activity a = Robolectric.buildActivity(DiagnosticActivity.class).setup().get();
        assertNotNull(a.findViewById(R.id.diagBox));
    }

    @Test
    public void sendHeaderTokenIsStableAcrossRestarts() {
        String t = new Prefs(ctx()).deviceToken();
        String t2 = new Prefs(ctx()).deviceToken();
        assertEquals(t, t2);
        assertTrue(t.matches("[a-f0-9]{32}"));
    }
}
