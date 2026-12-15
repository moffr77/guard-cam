package com.moffr77.guardcam;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.PowerManager;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyManager;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class GuardService extends Service implements SensorEventListener {
    public static final String ACTION_START = "com.moffr77.guardcam.action.START";
    public static final String ACTION_STOP = "com.moffr77.guardcam.action.STOP";
    public static final String ACTION_CAPTURE = "com.moffr77.guardcam.action.CAPTURE";
    public static final String ACTION_AUDIO_START = "com.moffr77.guardcam.action.AUDIO_START";
    public static final String ACTION_AUDIO_STOP = "com.moffr77.guardcam.action.AUDIO_STOP";
    public static final String ACTION_LOCATE = "com.moffr77.guardcam.action.LOCATE";
    public static final String EXTRA_TEST = "test";
    public static final String CHANNEL_ID = "guardcam";
    private static final int NOTIF_FG = 1001;
    private static final int NOTIF_ALERT = 1002;
    private static final long MAX_AUDIO_MS = 10L * 60L * 1000L;
    private static final long MOTION_COOLDOWN_MS = 60000L;
    private static final long LOCATION_PERIOD_MS = 15L * 60L * 1000L;

    private volatile boolean busy = false;
    private AudioRecorder recorder;
    private VideoSession videoSession;
    private long audioSessionStart = 0L;
    private Handler mainHandler;
    private SensorManager sensors;
    private Sensor accelerometer;
    private boolean motionArmed = false;
    private long lastMotionAt = 0L;
    private int motionHits = 0;
    private boolean receiversOn = false;

    private final Runnable audioTimeout = new Runnable() {
        public void run() { stopAudioAndAttach(); }
    };
    private final Runnable locationTick = new Runnable() {
        public void run() {
            saveLastLocation();
            mainHandler.postDelayed(this, LOCATION_PERIOD_MS);
        }
    };

    private final BroadcastReceiver simReceiver = new BroadcastReceiver() {
        public void onReceive(Context context, Intent intent) {
            try {
                Prefs p = new Prefs(GuardService.this);
                if (!p.enabled()) return;
                String now = currentSimKey();
                String before = p.simKey();
                if (now.length() == 0) return;
                if (before != null && before.length() > 0 && !before.equals(now)) {
                    capture("sim", "شريحة جديدة: " + now, true, false);
                }
                p.setSimKey(now);
            } catch (Throwable t) { }
        }
    };

    private final BroadcastReceiver powerReceiver = new BroadcastReceiver() {
        public void onReceive(Context context, Intent intent) {
            try {
                Prefs p = new Prefs(GuardService.this);
                if (!p.enabled() || !p.chargerAlert()) return;
                if (Intent.ACTION_POWER_DISCONNECTED.equals(intent.getAction())) {
                    capture("charger", "الشاحن اتفصل", true, false);
                }
            } catch (Throwable t) { }
        }
    };

    private final BroadcastReceiver screenReceiver = new BroadcastReceiver() {
        public void onReceive(Context context, Intent intent) {
            if (Intent.ACTION_SCREEN_OFF.equals(intent.getAction())) armMotion(true);
            else if (Intent.ACTION_SCREEN_ON.equals(intent.getAction())) armMotion(false);
        }
    };

    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public void onCreate() {
        super.onCreate();
        createChannel();
        mainHandler = new Handler(getMainLooper());
        registerWatchers();
        mainHandler.postDelayed(locationTick, 5000);
    }

    @Override
    public void onDestroy() {
        try { stopAudioAndAttach(); } catch (Throwable t) { }
        try { armMotion(false); } catch (Throwable t) { }
        try { if (receiversOn) unregisterReceiver(simReceiver); } catch (Throwable t) { }
        try { if (receiversOn) unregisterReceiver(powerReceiver); } catch (Throwable t) { }
        try { if (receiversOn) unregisterReceiver(screenReceiver); } catch (Throwable t) { }
        try { mainHandler.removeCallbacksAndMessages(null); } catch (Throwable t) { }
        super.onDestroy();
    }

    private void registerWatchers() {
        try {
            IntentFilter sim = new IntentFilter("android.intent.action.SIM_STATE_CHANGED");
            registerReceiver(simReceiver, sim);
            IntentFilter power = new IntentFilter();
            power.addAction(Intent.ACTION_POWER_DISCONNECTED);
            power.addAction(Intent.ACTION_POWER_CONNECTED);
            registerReceiver(powerReceiver, power);
            IntentFilter screen = new IntentFilter();
            screen.addAction(Intent.ACTION_SCREEN_OFF);
            screen.addAction(Intent.ACTION_SCREEN_ON);
            registerReceiver(screenReceiver, screen);
            receiversOn = true;
        } catch (Throwable t) { }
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
        if (ACTION_LOCATE.equals(action)) {
            capture("locate", "طلب الموقع من التطبيق", false, false);
            return START_STICKY;
        }
        if (ACTION_CAPTURE.equals(action)) {
            boolean test = intent != null && intent.getBooleanExtra(EXTRA_TEST, false);
            capture("unlock", test ? "تجربة من داخل التطبيق" : "", true, test);
            return START_STICKY;
        }
        retryPending();
        return START_STICKY;
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "كاشف اللصوص", NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("تنبيهات الحماية واللصوص");
            nm.createNotificationChannel(ch);
        }
    }

    private Notification ongoingNotification() {
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open, pendingFlags());
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, CHANNEL_ID) : new Notification.Builder(this);
        b.setContentTitle("كاشف اللصوص شغال")
            .setContentText("بيراقب المحاولات والحركة والشريحة")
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

    // ---------------- capture ----------------

    private void capture(final String kind, final String note, final boolean takePhoto, final boolean test) {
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
                    a.type = kind;
                    a.note = note == null ? "" : note;
                    a.status = "pending";
                    File dir = new File(getFilesDir(), "attempts");
                    dir.mkdirs();

                    if (takePhoto && checkSelfPermission(android.Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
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
                    }

                    try {
                        LocationCapture.Loc loc = LocationCapture.get(GuardService.this, 8000);
                        if (loc != null) {
                            a.hasLoc = loc.hasFix;
                            a.lat = loc.lat;
                            a.lon = loc.lon;
                            a.address = loc.address == null ? "" : loc.address;
                            if (loc.hasFix) prefs.setLastLocation(loc.lat, loc.lon, loc.address);
                        }
                    } catch (Throwable t) { }

                    AttemptStore.add(GuardService.this, a);
                    notifyAlert(a, test);
                    broadcastRefresh();

                    String err = Uploader.send(GuardService.this, a);
                    if (err == null) {
                        a.status = "sent";
                        a.error = "";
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

    private void retryPending() {
        Thread t = new Thread(new Runnable() {
            public void run() {
                List<Attempt> list = AttemptStore.load(GuardService.this);
                boolean changed = false;
                for (int i = 0; i < list.size(); i++) {
                    Attempt a = list.get(i);
                    if ("sent".equals(a.status)) continue;
                    String err = Uploader.send(GuardService.this, a);
                    if (err == null) {
                        a.status = "sent";
                        a.error = "";
                        changed = true;
                        AttemptStore.update(GuardService.this, a);
                    }
                }
                if (changed) broadcastRefresh();
            }
        }, "guardcam-retry");
        t.start();
    }

    // ---------------- audio ----------------

    private synchronized void startAudio() {
        if (videoSession != null && videoSession.isRunning()) return;
        if (recorder != null && recorder.isRecording()) return;
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) return;
        Prefs prefs = new Prefs(this);
        audioSessionStart = System.currentTimeMillis();

        if (prefs.video()) {
            try {
                File dir = new File(getFilesDir(), "attempts");
                dir.mkdirs();
                File out = new File(dir, "video-" + System.currentTimeMillis() + ".mp4");
                VideoSession vs = new VideoSession();
                vs.start(this, out);
                videoSession = vs;
                mainHandler.postDelayed(audioTimeout, Math.max(15000, prefs.videoSeconds() * 1000L));
                return;
            } catch (Throwable t) {
                videoSession = null;
            }
        }

        try {
            recorder = new AudioRecorder();
            recorder.start(this);
            mainHandler.postDelayed(audioTimeout, MAX_AUDIO_MS);
        } catch (Throwable t) {
            recorder = null;
        }
    }

    private synchronized void stopAudioAndAttach() {
        try { mainHandler.removeCallbacks(audioTimeout); } catch (Throwable t) { }

        if (videoSession != null) {
            File v = null;
            try { v = videoSession.stop(); } catch (Throwable t) { }
            videoSession = null;
            if (v != null && v.exists() && v.length() > 5000) {
                attachMedia(v, true);
                return;
            }
            try { if (v != null) v.delete(); } catch (Throwable t) { }
        }

        if (recorder == null || !recorder.isRecording()) {
            recorder = null;
            return;
        }
        File f = null;
        try { f = recorder.stop(); } catch (Throwable t) { }
        recorder = null;
        if (f == null || !f.exists() || f.length() < 2000) {
            try { if (f != null) f.delete(); } catch (Throwable t) { }
            return;
        }
        attachMedia(f, false);
    }

    private void attachMedia(final File mediaFile, final boolean isVideo) {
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
                        target.type = "unlock";
                        target.note = "تسجيل صوتي";
                        target.status = "pending";
                        LocationCapture.Loc loc = LocationCapture.get(GuardService.this, 6000);
                        if (loc != null && loc.hasFix) {
                            target.hasLoc = true;
                            target.lat = loc.lat;
                            target.lon = loc.lon;
                            target.address = loc.address == null ? "" : loc.address;
                        }
                        if (isVideo) target.videoPath = mediaFile.getAbsolutePath();
                        else target.audioPath = mediaFile.getAbsolutePath();
                        AttemptStore.add(GuardService.this, target);
                    } else {
                        if (isVideo) target.videoPath = mediaFile.getAbsolutePath();
                        else target.audioPath = mediaFile.getAbsolutePath();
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

    // ---------------- motion ----------------

    private void armMotion(boolean on) {
        try {
            Prefs p = new Prefs(this);
            if (on && p.enabled() && p.motion()) {
                if (sensors == null) sensors = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
                if (accelerometer == null && sensors != null) accelerometer = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
                if (accelerometer != null && !motionArmed) {
                    sensors.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_NORMAL);
                    motionArmed = true;
                    motionHits = 0;
                }
            } else if (motionArmed && sensors != null) {
                sensors.unregisterListener(this);
                motionArmed = false;
            }
        } catch (Throwable t) { }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        try {
            if (!motionArmed || event == null || event.values == null || event.values.length < 3) return;
            float x = event.values[0], y = event.values[1], z = event.values[2];
            double mag = Math.sqrt(x * x + y * y + z * z);
            if (mag > 12.5d) motionHits++;
            else motionHits = 0;
            if (motionHits < 2) return;
            long now = System.currentTimeMillis();
            if (now - lastMotionAt < MOTION_COOLDOWN_MS) return;
            lastMotionAt = now;
            motionHits = 0;
            Prefs p = new Prefs(this);
            if (!p.enabled() || !p.motion()) return;
            capture("motion", "التليفون اتحرك وهو مقفول", true, false);
        } catch (Throwable t) { }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) { }

    // ---------------- location + sim helpers ----------------

    private void saveLastLocation() {
        try {
            Prefs p = new Prefs(this);
            if (!p.enabled()) return;
            LocationCapture.Loc loc = LocationCapture.get(this, 8000);
            if (loc != null && loc.hasFix) {
                p.setLastLocation(loc.lat, loc.lon, loc.address);
                broadcastRefresh();
            }
        } catch (Throwable t) { }
    }

    private String currentSimKey() {
        try {
            SubscriptionManager sm = (SubscriptionManager) getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE);
            if (sm != null && checkSelfPermission(android.Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) {
                List<SubscriptionInfo> subs = sm.getActiveSubscriptionInfoList();
                if (subs != null && !subs.isEmpty()) {
                    SubscriptionInfo si = subs.get(0);
                    String number = "";
                    try {
                        if (checkSelfPermission("android.permission.READ_PHONE_NUMBERS") == PackageManager.PERMISSION_GRANTED) {
                            number = sm.getPhoneNumber(si.getSubscriptionId());
                        }
                    } catch (Throwable t) { }
                    if (number == null) number = "";
                    String carrier = si.getCarrierName() == null ? "" : si.getCarrierName().toString();
                    String icc = "";
                    try { icc = si.getIccId(); } catch (Throwable t) { }
                    if (icc == null) icc = "";
                    if (icc.length() > 6) icc = icc.substring(icc.length() - 6);
                    return carrier + "|" + icc + "|" + number;
                }
            }
            TelephonyManager tm = (TelephonyManager) getSystemService(Context.TELEPHONY_SERVICE);
            if (tm != null) {
                String op = tm.getNetworkOperatorName();
                return op == null ? "" : op;
            }
        } catch (Throwable t) { }
        return "";
    }

    // ---------------- notifications ----------------

    private void notifyAlert(Attempt a, boolean test) {
        try {
            SimpleDateFormat f = new SimpleDateFormat("HH:mm", Locale.US);
            String when = f.format(new Date(a.ts));
            String place = a.address == null || a.address.length() == 0
                    ? (a.hasLoc ? String.format(Locale.US, "%.5f, %.5f", a.lat, a.lon) : "مكان غير معروف")
                    : a.address;
            String title;
            if ("sim".equals(a.type)) title = "الشريحة اتغيرت";
            else if ("motion".equals(a.type)) title = "التليفون اتحرك";
            else if ("charger".equals(a.type)) title = "الشاحن اتفصل";
            else if ("locate".equals(a.type)) title = "موقع التليفون";
            else title = test ? "تجربة: محاولة فتح خاطئة" : "محاولة فتح خاطئة " + when;

            Intent open = new Intent(this, MainActivity.class);
            PendingIntent pi = PendingIntent.getActivity(this, 1, open, pendingFlags());
            Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, CHANNEL_ID) : new Notification.Builder(this);
            b.setContentTitle(title)
                .setContentText(place)
                .setSmallIcon(android.R.drawable.ic_menu_camera)
                .setContentIntent(pi)
                .setAutoCancel(true);
            try {
                if (a.photoPath != null && a.photoPath.length() > 0) {
                    android.graphics.Bitmap shot = MainActivity.decode(a.photoPath, 900);
                    if (shot != null) {
                        Notification.BigPictureStyle style = new Notification.BigPictureStyle();
                        style.bigPicture(shot);
                        style.setBigContentTitle(title);
                        style.setSummaryText(place);
                        b.setStyle(style);
                        b.setLargeIcon(shot);
                    }
                }
            } catch (Throwable t) { }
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
