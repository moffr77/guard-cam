package com.moffr77.guardcam;

import android.app.job.JobParameters;
import android.app.job.JobService;

/**
 * إرسال مؤجّل في الخلفية: النظام بيشغّله لما يكون فيه نت، حتى لو التطبيق مقفول.
 * كده أي تقرير محفوظ على الجهاز بيتحاول يتبعت لوحده أول ما النت يرجع.
 */
public class QueueJobService extends JobService {

    @Override
    public boolean onStartJob(final JobParameters params) {
        new Thread(new Runnable() {
            public void run() {
                try { Queue.drain(QueueJobService.this); } catch (Throwable t) { }
                try { jobFinished(params, false); } catch (Throwable t) { }
            }
        }).start();
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return false;
    }
}
