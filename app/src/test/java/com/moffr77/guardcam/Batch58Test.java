package com.moffr77.guardcam;

import android.app.Activity;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** سطر التنبيهات بيعرض عدد المعلّق. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class Batch58Test {

    @Test
    public void countLineMentionsPendingUploads() {
        AttemptStore.clear(RuntimeEnvironment.getApplication());
        Attempt sent = new Attempt();
        sent.id = "c1"; sent.ts = System.currentTimeMillis(); sent.status = "sent";
        AttemptStore.add(RuntimeEnvironment.getApplication(), sent);
        Attempt waiting = new Attempt();
        waiting.id = "c2"; waiting.ts = System.currentTimeMillis() - 60000L; waiting.status = "failed";
        waiting.nextAt = Long.MAX_VALUE;
        AttemptStore.add(RuntimeEnvironment.getApplication(), waiting);

        Activity a = Robolectric.buildActivity(NotificationsActivity.class).setup().get();
        TextView sub = (TextView) a.findViewById(R.id.txtNotifSub);
        assertNotNull(sub);
        assertTrue("بيقول فيه معلّق: " + sub.getText(), sub.getText().toString().contains("مستني الإرسال"));
        AttemptStore.clear(RuntimeEnvironment.getApplication());
    }
}
