package com.moffr77.guardcam;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** لما الشبكة ترجع والتطبيق مش شغال: نفرّغ الطابور برضه. */
public class QueueReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(final Context context, Intent intent) {
        if (intent == null) return;
        final PendingResult res = goAsync();
        new Thread(new Runnable() {
            public void run() {
                try { Queue.schedule(context); } catch (Throwable t) { }
                try { Queue.drain(context); } catch (Throwable t) { }
                try { res.finish(); } catch (Throwable t) { }
            }
        }).start();
    }
}
