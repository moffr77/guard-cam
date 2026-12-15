package com.moffr77.guardcam;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class GuardService extends Service {
    public static final String ACTION_START = "com.moffr77.guardcam.action.START";
    public static final String ACTION_STOP = "com.moffr77.guardcam.action.STOP";
    public static final String ACTION_CAPTURE = "com.moffr77.guardcam.action.CAPTURE";
    public static final String ACTION_AUDIO_START = "com.moffr77.guardcam.action.AUDIO_START";
    public static final String ACTION_AUDIO_STOP = "com.moffr77.guardcam.action.AUDIO_STOP";
    private static final long MAX_AUDIO_MS = 10L * 60L * 1000L;
    public static final String EXTRA_TEST = "test";
    public static final String CHANNEL_ID = "guardcam";
    private static final int NOTIF_FG = 1001;
    private static final int NOTIF_ALERT = 1002;

    private volatile boolean busy = false;
    private AudioRecorder recorder;
    private long audioSessionStart = 0L;
    private android.os.Handler mainHandler;
    private final Runnable audioTimeout = new Runnable() {
        public void run() { stopAudioAndAttach(); }
    };

    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public void onCreate() {
        super.onCreate();
        createChannel();
        mainHandler = new android.os.Handler(getMainLooper());
    }

    @Override
    public void onDestroy() {
        try { stopAudioAndAttach(); } catch (Throwable t) { }
        super.onDestroy();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null || intent.getAction() == null ? ACTION_START : intent.getAction();
        startForegroundCompat();

        if (ACTION_STOP.equals(action)) {
            try { stopForeground(true); } catch (Throwable t) { }
            stopSelf();
            return START_NOT_STICKY;
        }

        if (ACTION_AUDIO_START.equals(action)) {
            startAudio();
            return START_STICKY;
        }
        if (ACTION_AUDIO_STOP.equals(action)) {
            stopAudioAndAttach();
            return START_STICKY;
        }

        if (ACTION_CAPTURE.equals(action)) {
            boolean test = intent != null && intent.getBooleanExtra(EXTRA_TEST, false);
            runCapture(test);
        } else {
            retryPending();
        }
        return START_STICKY;
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "حارس الكاميرا", NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("تنبيهات محاولات فتح القفل");
            nm.createNotificationChannel(ch);
        }
    }

    private Notification ongoingNotification() {
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open, pendingFlags());
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, CHANNEL_ID) : new Notification.Builder(this);
        b.setContentTitle("حارس الكاميرا شغال")
            .setContentText("بيراقب محاولات فتح القفل")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setContentIntent(pi)
            .setOngoing(true);
        return b.build();
    }

    private int pendingFlags() {
        int f = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) f |= PendingIntent.FLAG_IMMUTABLE;
        return f;
    }

    private void startForegroundCompat() {
        Notification n = ongoingNotification();
        if (Build.VERSION.SDK_INT >= 29) {
            int type = 0;
            if (checkSelfPermission(android.Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                type |= ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA;
            }
            if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                type |= ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION;
            }
            if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                type |= ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE;
            }
            try {
                if (type == 0) startForeground(NOTIF_FG, n);
                else startForeground(NOTIF_FG, n, type);
                return;
            } catch (Throwable t) { }
        }
        try { startForeground(NOTIF_FG, n); } catch (Throwable t) { }
    }

    private void runCapture(final boolean test) {
        if (busy) return;
        busy = true;
        Thread t = new Thread(new Runnable() {
            public void run() {
                PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
                PowerManager.WakeLock wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "guardcam:capture");
                try { wl.acquire(90000); } catch (Throwable t) { }
                try {
                    Prefs prefs = new Prefs(GuardService.this);
                    Attempt a = new Attempt();
                    a.id = "a" + System.currentTimeMillis();
                    a.ts = System.currentTimeMillis();
                    a.status = "pending";
                    File dir = new File(getFilesDir(), "attempts");
                    dir.mkdirs();

                    if (checkSelfPermission(android.Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                        try {
                            byte[] jpeg = CameraCapture.captureFront(GuardService.this, 9000);
                            File f = new File(dir, a.id + ".jpg");
                            FileOutputStream fos = new FileOutputStream(f);
                            fos.write(jpeg);
                            fos.close();
                            a.photoPath = f.getAbsolutePath();
                        } catch (Throwable t) {
                            a.error = "كاميرا: " + shortMsg(t);
                        }
                    } else {
                        a.error = "مفيش إذن كاميرا";
                    }

                    if (prefs.video()) {
                        try {
                            File v = new File(dir, a.id + ".mp4");
                            VideoCapture.recordFront(GuardService.this, v, 3, 6000);
                            if (v.exists() && v.length() > 2000) a.videoPath = v.getAbsolutePath();
                        } catch (Throwable t) { }
                    }

                    try {
                        LocationCapture.Loc loc = LocationCapture.get(GuardService.this, 7000);
                        if (loc != null) {
                            a.hasLoc = loc.hasFix;
                            a.lat = loc.lat;
                            a.lon = loc.lon;
                            a.address = loc.address == null ? "" : loc.address;
                        }
                    } catch (Throwable t) { }

                    AttemptStore.add(GuardService.this, a);
                    notifyAlert(a, test);
                    broadcastRefresh();

                    String err = Uploader.send(GuardService.this, a);
                    if (err == null) {
                        a.status = "sent";
                        a.error = "";
                        // photo already emailed; keep a local copy only when the user asked for video
                        if (a.videoPath == null || a.videoPath.length() == 0) {
                            try { new File(a.photoPath).delete(); } catch (Throwable t) { }
                        }
                    } else {
                        a.status = "failed";
                        a.error = err;
                    }
                    AttemptStore.update(GuardService.this, a);
                    broadcastRefresh();
                } catch (Throwable t) {
                } finally {
                    try { wl.release(); } catch (Throwable t) { }
                    busy = false;
                }
            }
        }, "guardcam-capture");
        t.start();
    }


    private synchronized void startAudio() {
        if (recorder != null && recorder.isRecording()) return;
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) return;
        try {
            recorder = new AudioRecorder();
            recorder.start(this);
            audioSessionStart = System.currentTimeMillis();
            mainHandler.postDelayed(audioTimeout, MAX_AUDIO_MS);
        } catch (Throwable t) {
            recorder = null;
        }
    }

    private synchronized void stopAudioAndAttach() {
        if (recorder == null || !recorder.isRecording()) {
            recorder = null;
            return;
        }
        File f = null;
        try { f = recorder.stop(); } catch (Throwable t) { }
        recorder = null;
        try { mainHandler.removeCallbacks(audioTimeout); } catch (Throwable t) { }
        if (f == null || !f.exists() || f.length() < 2000) {
            try { if (f != null) f.delete(); } catch (Throwable t) { }
            return;
        }
        attachAudio(f);
    }

    private void attachAudio(final File audioFile) {
        new Thread(new Runnable() {
            public void run() {
                try {
                    Attempt target = null;
                    List<Attempt> list = AttemptStore.load(GuardService.this);
                    for (int i = 0; i < list.size(); i++) {
                        Attempt a = list.get(i);
                        if (a.ts >= audioSessionStart - 2000L && (a.audioPath == null || a.audioPath.length() == 0)) {
                            target = a;
                            break;
                        }
                    }
                    if (target == null) {
                        target = new Attempt();
                        target.id = "a" + System.currentTimeMillis();
                        target.ts = System.currentTimeMillis();
                        target.status = "pending";
                        LocationCapture.Loc loc = LocationCapture.get(GuardService.this, 5000);
                        if (loc != null && loc.hasFix) {
                            target.hasLoc = true;
                            target.lat = loc.lat;
                            target.lon = loc.lon;
                            target.address = loc.address == null ? "" : loc.address;
                        }
                        target.audioPath = audioFile.getAbsolutePath();
                        AttemptStore.add(GuardService.this, target);
                    } else {
                        target.audioPath = audioFile.getAbsolutePath();
                        AttemptStore.update(GuardService.this, target);
                    }
                    broadcastRefresh();
                    String err = Uploader.send(GuardService.this, target);
                    if (err == null) {
                        target.status = "sent";
                        target.error = "";
                    } else {
                        target.status = "failed";
                        target.error = err;
                    }
                    AttemptStore.update(GuardService.this, target);
                    broadcastRefresh();
                } catch (Throwable t) {
                }
            }
        }, "guardcam-audio-upload").start();
    }

    private void retryPending() {
        Thread t = new Thread(new Runnable() {
            public void run() {
                List<Attempt> list = AttemptStore.load(GuardService.this);
                boolean changed = false;
                for (int i = 0; i < list.size(); i++) {
                    Attempt a = list.get(i);
                    if ("sent".equals(a.status)) continue;
                    String err = Uploader.send(GuardService.this, a);
                    if (err == null) { a.status = "sent"; a.error = ""; changed = true; AttemptStore.update(GuardService.this, a); }
                }
                if (changed) broadcastRefresh();
            }
        }, "guardcam-retry");
        t.start();
    }

    private void notifyAlert(Attempt a, boolean test) {
        try {
            SimpleDateFormat f = new SimpleDateFormat("HH:mm", Locale.US);
            String when = f.format(new Date(a.ts));
            String place = a.address == null || a.address.length() == 0
                    ? (a.hasLoc ? String.format(Locale.US, "%.5f, %.5f", a.lat, a.lon) : "مكان غير معروف")
                    : a.address;
            Intent open = new Intent(this, MainActivity.class);
            PendingIntent pi = PendingIntent.getActivity(this, 1, open, pendingFlags());
            Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, CHANNEL_ID) : new Notification.Builder(this);
            b.setContentTitle(test ? "تجربة: محاولة فتح خاطئة" : "محاولة فتح خاطئة " + when)
                .setContentText(place)
                .setSmallIcon(android.R.drawable.ic_menu_camera)
                .setContentIntent(pi)
                .setAutoCancel(true);
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            nm.notify(NOTIF_ALERT, b.build());
        } catch (Throwable t) { }
    }

    private void broadcastRefresh() {
        try {
            Intent i = new Intent(MainActivity.REFRESH_ACTION);
            i.setPackage(getPackageName());
            sendBroadcast(i);
        } catch (Throwable t) { }
    }

    private static String shortMsg(Throwable t) {
        String m = t.getMessage();
        if (m == null) m = t.toString();
        return m.length() > 120 ? m.substring(0, 120) : m;
    }
}
