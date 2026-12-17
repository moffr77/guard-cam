package com.moffr77.guardcam;

import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.os.Build;

import java.util.ArrayList;
import java.util.List;

/** بيسأل الخدمة كل ربع ساعة لو فيه إشارات من الأجهزة المرتبطة، ويعرضها في إشعار واحد. */
public final class PairPoller {

    public static final int JOB_ID = 7102;
    public static final long INTERVAL_MS = 15L * 60L * 1000L;

    private PairPoller() { }

    /** السحب الفعلي. بيرجع عدد الإشارات اللي اتعرضت. */
    public static int poll(Context c) {
        try {
            String token = new Prefs(c).deviceToken();
            if (token == null || token.length() < 8) return 0;
            Pairing.Result r = Pairing.transport().pings(c, token);
            if (!r.ok || r.pings.isEmpty()) return 0;
            List<Long> times = new ArrayList<Long>();
            for (int i = 0; i < r.pings.size(); i++) times.add(r.pings.get(i)[0]);
            PairNotifier.show(c, times);
            return times.size();
        } catch (Throwable t) {
            return 0;
        }
    }

    public static void pollAsync(final Context c) {
        new Thread(new Runnable() {
            public void run() { poll(c); }
        }).start();
    }

    /** جدولة السحب كل ربع ساعة (أندرويد ٨+ بيفرض حد أدنى ١٥ دقيقة). */
    public static void schedule(Context c) {
        try {
            if (Build.VERSION.SDK_INT < 21) return;
            JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            if (js == null) return;
            JobInfo.Builder b = new JobInfo.Builder(JOB_ID, new ComponentName(c, PairJobService.class))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPeriodic(INTERVAL_MS)
                    .setPersisted(true);
            js.schedule(b.build());
        } catch (Throwable t) { }
    }

    public static void cancel(Context c) {
        try {
            JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            if (js != null) js.cancel(JOB_ID);
        } catch (Throwable t) { }
    }

    /** لو فيه أجهزة مرتبطة بنشط السحب، ولو مفيش نقفله. */
    public static void syncSchedule(Context c, int linkedCount) {
        if (linkedCount > 0) schedule(c); else cancel(c);
    }
}
