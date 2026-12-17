package com.moffr77.guardcam;

import android.app.job.JobParameters;
import android.app.job.JobService;

/** بيشغّل سحب إشارات الأجهزة المرتبطة في الخلفية. */
public class PairJobService extends JobService {

    @Override
    public boolean onStartJob(final JobParameters params) {
        new Thread(new Runnable() {
            public void run() {
                PairPoller.poll(PairJobService.this);
                jobFinished(params, false);
            }
        }).start();
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return false;
    }
}
