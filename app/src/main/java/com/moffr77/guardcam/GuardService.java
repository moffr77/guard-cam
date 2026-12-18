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
import android.net.ConnectivityManager;
import android.net.Network;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.BatteryManager;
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
    public static final String ACTION_REFRESH_NOTIF = "com.moffr77.guardcam.REFRESH_NOTIF";
    /** الخدمة شغالة دلوقتي؟ (نفس العملية) */
    public static volatile boolean RUNNING = false;

    /** هل خدمة الحماية شغالة فعلًا؟ علامة داخلية أو إشعار الخدمة الظاهر. */
    public static boolean isAlive(android.content.Context c) {
        if (RUNNING) return true;
        try {
            android.app.NotificationManager nm = (android.app.NotificationManager) c.getSystemService(android.content.Context.NOTIFICATION_SERVICE);
            if (android.os.Build.VERSION.SDK_INT >= 23 && nm != null) {
                android.service.notification.StatusBarNotification[] act = nm.getActiveNotifications();
                if (act != null) {
                    for (int i = 0; i < act.length; i++) if (act[i] != null && act[i].getId() == 1001) return true;
                }
            }
        } catch (Throwable t) { }
        return false;
    }
    private static final int NOTIF_FG = 1001;
    private static final int NOTIF_ALERT = 1002;
    private static final long MAX_AUDIO_MS = 10L * 60L * 1000L;
    private static final long MOTION_COOLDOWN_MS = 60000L;
    private static final long LOCATION_PERIOD_MS = 15L * 60L * 1000L;
    private static final long RETRY_PERIOD_MS = 5L * 60L * 1000L;

    private volatile boolean busy = false;
    private volatile int audioDeferCount = 0;
    private File pausedVideoPart = null;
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
    private Object netCallback = null;
    private boolean netRegistered = false;

    private final Runnable audioTimeout = new Runnable() {
        public void run() { stopAudioAndAttach(); }
    };
    private final Runnable retryTick = new Runnable() {
        public void run() {
            try {
                // نبضة الحرس: بنسجّل إن الخدمة عايشة، وفحص الحالة بيعرض آخر تأكيد
                new Prefs(GuardService.this).setWatchdogAt(System.currentTimeMillis());
                if (Net.online(GuardService.this)) retryPending();
                warnStuckQueue();
            } catch (Throwable t) { }
            try { mainHandler.postDelayed(this, RETRY_PERIOD_MS); } catch (Throwable t) { }
        }
    };

    /** كل دقيقة: لو حالة الإيقاف المؤقت اتغيرت (خلصت أو اتعملت)، نحدّث الإشعار الدائم. */
    private volatile boolean lastPaused = false;
    private final Runnable pauseTick = new Runnable() {
        public void run() {
            try {
                boolean paused = new Prefs(GuardService.this).paused();
                if (paused != lastPaused) {
                    boolean wasPaused = lastPaused;
                    lastPaused = paused;
                    startForegroundCompat();
                    if (wasPaused && !paused) notifyResumed();
                }
            } catch (Throwable t) { }
            try { mainHandler.postDelayed(this, 60000); } catch (Throwable t) { }
        }
    };

    /** لحظة إطفاء التليفون: بنلحق نحفظ آخر موقع وصورة ونحاول نبعت بسرعة. */
    private final BroadcastReceiver shutdownReceiver = new BroadcastReceiver() {
        public void onReceive(Context context, Intent intent) {
            try {
                Prefs p = new Prefs(GuardService.this);
                if (!p.enabled() || !p.shutdownAlert()) return;
                captureShutdown();
            } catch (Throwable t) { }
        }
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
                if (!Rules.simAlert(p)) return;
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
                String action = intent == null ? "" : String.valueOf(intent.getAction());
                // «آخر نفس»: البطارية على وشك تخلص — نبعت آخر موقع قبل ما الجهاز يقفل
                if (Intent.ACTION_BATTERY_LOW.equals(action) || Intent.ACTION_BATTERY_CHANGED.equals(action)) {
                    if (!Rules.batteryAlert(p)) return;
                    int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                    int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                    int pct = (level >= 0 && scale > 0) ? (level * 100 / scale) : Device.batteryPct(GuardService.this);
                    boolean low = Intent.ACTION_BATTERY_LOW.equals(action) || (pct >= 0 && pct <= 3);
                    if (!low) {
                        if (pct > 15) p.setBatteryAlertSent(false);
                        return;
                    }
                    if (p.batteryAlertSent()) return;
                    p.setBatteryAlertSent(true);
                    capture("battery", "البطارية " + (pct >= 0 ? pct + "%" : "منخفضة") + "، آخر موقع قبل الإغلاق", false, false);
                    return;
                }
                if (!Rules.chargerAlert(p)) return;
                if (Intent.ACTION_POWER_DISCONNECTED.equals(action)) {
                    capture("charger", "الشاحن اتفصل", true, false);
                }
            } catch (Throwable t) { }
        }
    };

    /** المستخدم فتح الشاشة: نوقف التسجيل على طول عشان الفيديو يتبعت بسرعة. */
    private final BroadcastReceiver presentReceiver = new BroadcastReceiver() {
        public void onReceive(Context context, Intent intent) {
            try {
                if (videoSession != null || (recorder != null && recorder.isRecording())) stopAudioAndAttach();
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
        RUNNING = true;
        createChannel();
        Store.migrate(this);
        mainHandler = new Handler(getMainLooper());
        registerWatchers();
        registerNetworkWatch();
        try { new Prefs(this).setWatchdogAt(System.currentTimeMillis()); } catch (Throwable t) { }
        mainHandler.postDelayed(locationTick, 5000);
        mainHandler.postDelayed(retryTick, RETRY_PERIOD_MS);
        mainHandler.postDelayed(pauseTick, 60000);
    }

    @Override
    public void onDestroy() {
        RUNNING = false;
        try { stopAudioAndAttach(); } catch (Throwable t) { }
        try { armMotion(false); } catch (Throwable t) { }
        try { if (receiversOn) unregisterReceiver(simReceiver); } catch (Throwable t) { }
        try { if (receiversOn) unregisterReceiver(powerReceiver); } catch (Throwable t) { }
        try { if (receiversOn) unregisterReceiver(screenReceiver); } catch (Throwable t) { }
        try { if (receiversOn) unregisterReceiver(shutdownReceiver); } catch (Throwable t) { }
        try { if (receiversOn) unregisterReceiver(presentReceiver); } catch (Throwable t) { }
        try { unregisterNetworkWatch(); } catch (Throwable t) { }
        try { mainHandler.removeCallbacksAndMessages(null); } catch (Throwable t) { }
        super.onDestroy();
    }

    private void registerWatchers() {        try {
            IntentFilter sim = new IntentFilter("android.intent.action.SIM_STATE_CHANGED");
            registerReceiver(simReceiver, sim);
            IntentFilter power = new IntentFilter();
            power.addAction(Intent.ACTION_POWER_DISCONNECTED);
            power.addAction(Intent.ACTION_POWER_CONNECTED);
            power.addAction(Intent.ACTION_BATTERY_LOW);
            power.addAction(Intent.ACTION_BATTERY_CHANGED);
            registerReceiver(powerReceiver, power);
            IntentFilter screen = new IntentFilter();
            screen.addAction(Intent.ACTION_SCREEN_OFF);
            screen.addAction(Intent.ACTION_SCREEN_ON);
            registerReceiver(screenReceiver, screen);
            IntentFilter off = new IntentFilter();
            off.addAction(Intent.ACTION_SHUTDOWN);
            off.addAction(Intent.ACTION_REBOOT);
            registerReceiver(shutdownReceiver, off);
            IntentFilter present = new IntentFilter();
            present.addAction(Intent.ACTION_USER_PRESENT);
            present.addAction(Intent.ACTION_SCREEN_ON);
            registerReceiver(presentReceiver, present);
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
            new Thread(new Runnable() {
                public void run() {
                    try { startAudio(); } catch (Throwable t) { }
                }
            }, "guardcam-audio-start").start();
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
        if (ACTION_REFRESH_NOTIF.equals(action)) {
            // تحديث الإشعار بس (بعد إيقاف/رجوع الحماية) من غير أي تصوير
            return START_STICKY;
        }
        if (ACTION_CAPTURE.equals(action)) {
            boolean test = intent != null && intent.getBooleanExtra(EXTRA_TEST, false);
            String kind = intent == null ? null : intent.getStringExtra("kind");
            String note = intent == null ? null : intent.getStringExtra("note");
            if (kind == null || kind.length() == 0) kind = "unlock";
            if (note == null) note = test ? "تجربة من داخل التطبيق" : "";
            capture(kind, note, true, test);
            return START_STICKY;
        }
        retryPending();
        try { Weekly.maybePost(this); } catch (Throwable t) { }
        return START_STICKY;
    }

    /** لو المستخدم شال التطبيق من «التطبيقات الأخيرة»: نجدول الحرس ونحاول نرجّع الحماية. */
    @Override
    public void onTaskRemoved(Intent rootIntent) {
        try {
            Prefs p = new Prefs(this);
            Watchdog.schedule(this);
            if (Watchdog.shouldRestart(p, isAlive(this))) Watchdog.runNow(this);
        } catch (Throwable t) { }
        super.onTaskRemoved(rootIntent);
    }

    /** قناة الإشعارات — مكان واحد بس، بأهمية عالية. أهمية القناة بتتثبّت أول مرة بتتعمل فيها،
     *  فلو مكان تاني عملها بأهمية أقل، تنبيهات الحماية كلها تبقى أهدى من اللازم. */
    public static void ensureChannel(Context c) {
        try {
            if (Build.VERSION.SDK_INT < 26) return;
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "كاشف اللصوص", NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("تنبيهات الحماية واللصوص");
            nm.createNotificationChannel(ch);
        } catch (Throwable t) { }
    }

    private void createChannel() {
        ensureChannel(this);
    }

    /** هل صلاحية مدير الجهاز مفعّلة؟ (زرار «اقفل الجهاز» بيظهر بس لو مفعّلة) */
    private boolean adminReady() {
        try {
            android.app.admin.DevicePolicyManager dpm =
                    (android.app.admin.DevicePolicyManager) getSystemService(Context.DEVICE_POLICY_SERVICE);
            return dpm != null && dpm.isAdminActive(new android.content.ComponentName(this, AdminReceiver.class));
        } catch (Throwable t) {
            return false;
        }
    }

    private Notification ongoingNotification() {
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open, pendingFlags());
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, CHANNEL_ID) : new Notification.Builder(this);
        b.setContentTitle("الحماية شغالة")
            .setContentText("بيصوّر لما حد يحاول يفتح الجهاز بكلمة سر غلط")
            .setSmallIcon(R.drawable.ic_notif)
                    .setLargeIcon(Notify.large(this))
            .setContentIntent(pi)
            .setOngoing(true);
        try {
            Prefs p = new Prefs(this);
            Intent pause = new Intent(this, PauseReceiver.class);
            pause.setAction(p.paused() ? PauseReceiver.ACTION_RESUME : PauseReceiver.ACTION_PAUSE);
            PendingIntent pp = PendingIntent.getBroadcast(this, 2, pause, pendingFlags());
            b.addAction(0, p.paused() ? "تشغيل الآن" : ("إيقاف مؤقت " + Util.duration(p.pauseMinutes())), pp);
            if (adminReady()) {
                Intent lock = new Intent(this, LockNowReceiver.class);
                lock.setAction(LockNowReceiver.ACTION);
                PendingIntent lp = PendingIntent.getBroadcast(this, 3, lock, pendingFlags());
                b.addAction(0, "اقفل الجهاز", lp);
            }
            if (p.paused()) b.setContentText("الحماية موقوفة مؤقتًا، فاضل " + Util.duration(p.pauseMinutesLeft()));
            String lastAlert = lastAlertLine();
            if (lastAlert.length() > 0) {
                // السطر المطوي بيوري آخر تنبيه من غير ما يفتح الإشعار
                if (!p.paused()) b.setContentText(lastAlert);
                b.setStyle(new Notification.BigTextStyle().bigText(
                        "بيصوّر لما حد يحاول يفتح الجهاز بكلمة سر غلط • " + lastAlert));
            }
        } catch (Throwable t) { }
        return b.build();
    }

    private int pendingFlags() {
        int f = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) f |= PendingIntent.FLAG_IMMUTABLE;
        return f;
    }

    /** إشعار قصير: الإيقاف المؤقت خلص والحماية رجعت. */
    /** «آخر تنبيه قبل ٣ ساعات» — بيظهر في الإشعار الدائم. */
    private String lastAlertLine() {
        try {
            long at = AttemptStore.lastSentAt(this);
            if (at <= 0L) {
                java.util.List<Attempt> all = AttemptStore.load(this);
                long newest = 0L;
                for (int i = 0; i < all.size(); i++) {
                    Attempt a = all.get(i);
                    if (a != null && a.ts > newest) newest = a.ts;
                }
                at = newest;
            }
            if (at <= 0L) return "";
            return "آخر تنبيه " + Util.ago(at);
        } catch (Throwable t) {
            return "";
        }
    }

    /** لو فيه أحداث مستنية الإرسال بقالها أكتر من ساعة، بننبّه المستخدم مرة كل ٦ ساعات. */
    private void warnStuckQueue() {
        try {
            Prefs p = new Prefs(this);
            int pending = Queue.pendingCount(this);
            long oldest = Queue.oldestPendingTs(this);
            long now = System.currentTimeMillis();
            if (!Queue.shouldWarnStuck(pending, oldest, p.queueWarnAt(), now)) return;
            p.setQueueWarnAt(now);
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            Intent open = new Intent(this, NotificationsActivity.class);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
            PendingIntent pi = PendingIntent.getActivity(this, 23, open, flags);
            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(this, CHANNEL_ID)
                    : new Notification.Builder(this);
            b.setContentTitle(Util.pendingTitle(pending))
                    .setContentText("التنبيهات محفوظة على الجهاز بس مش بتتبعت، اضغط للمراجعة")
                    .setSmallIcon(R.drawable.ic_notif)
                    .setLargeIcon(Notify.large(this))
                    .setContentIntent(pi)
                    .setAutoCancel(true);
            nm.notify(8003, b.build());
        } catch (Throwable t) { }
    }

    private void notifyResumed() {
        try {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            Intent open = new Intent(this, MainActivity.class);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
            PendingIntent pi = PendingIntent.getActivity(this, 22, open, flags);
            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(this, CHANNEL_ID)
                    : new Notification.Builder(this);
            b.setContentTitle("الحماية شغالة")
                    .setContentText("الإيقاف المؤقت خلص ورجعت لوحدها")
                    .setSmallIcon(R.drawable.ic_notif)
                    .setLargeIcon(Notify.large(this))
                    .setContentIntent(pi)
                    .setAutoCancel(true);
            nm.notify(8002, b.build());
        } catch (Throwable t) { }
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
                clearFgWarning();
                return;
            } catch (Throwable t) { }
        }
        try {
            startForeground(NOTIF_FG, n);
            clearFgWarning();
        } catch (Throwable t) { notifyForegroundBlocked(); }
    }

    /** بيشيل إشعار «افتح التطبيق» بعد ما الخدمة تشتغل. */
    private void clearFgWarning() {
        try {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            nm.cancel(7000);
        } catch (Throwable t) { }
    }

    /** لو النظام رفض يشغّل الخدمة في الخلفية، بنقول للمستخدم صريح بدل فشل صامت. */
    private void notifyForegroundBlocked() {
        try {
            Prefs p = new Prefs(this);
            long now = System.currentTimeMillis();
            if (now - p.lastFgWarn() < 60L * 60L * 1000L) return;
            p.setLastFgWarn(now);
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            ensureChannel(this);
            Intent open = new Intent(this, MainActivity.class);
            PendingIntent pi = PendingIntent.getActivity(this, 11, open, pendingFlags());
            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(this, CHANNEL_ID)
                    : new Notification.Builder(this);
            b.setContentTitle("الحماية محتاجة تفتح التطبيق")
                .setContentText("النظام منع تشغيلها في الخلفية، افتح التطبيق ودوس «تشغيل الحماية».")
                .setSmallIcon(R.drawable.ic_notif)
                    .setLargeIcon(Notify.large(this))
                .setContentIntent(pi)
                .setAutoCancel(true);
            nm.notify(7000, b.build());
        } catch (Throwable t) { }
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
                    a.mode = ProtectionModes.active(prefs);
                    a.id = "a" + System.currentTimeMillis();
                    a.ts = System.currentTimeMillis();
                    a.type = kind;
                    a.note = note == null ? "" : note;
                    a.status = "pending";
                    File dir = Store.attemptsDir(GuardService.this);

                    boolean resumeVideo = false;
                    if (takePhoto && Rules.photo(prefs)) {
                        // الفيديو بياخد الكاميرا: نوقفه لحظة عشان الصور تطلع، وبعدها نرجّعه
                        if (Rules.pauseVideoForPhoto(videoSession != null && videoSession.isRunning(), takePhoto, true)) {
                            try {
                                File part = videoSession.stop();
                                if (part != null && part.exists() && part.length() > 5000) pausedVideoPart = part;
                            } catch (Throwable t) { }
                            videoSession = null;
                            resumeVideo = true;
                            try { Thread.sleep(300); } catch (Throwable t) { }
                        }
                        if (checkSelfPermission(android.Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                            a.error = "الكاميرا: الإذن غير ممنوح";
                        } else if (Rules.clipMode(prefs)) {
                            // مقطع صامت قصير بدل الصورة الثابتة
                            File clip = new File(dir, a.id + "-clip.mp4");
                            VideoSession vs = new VideoSession();
                            try {
                                vs.start(GuardService.this, clip, false);
                                Thread.sleep(Math.max(3, prefs.clipSeconds()) * 1000L);
                                File done = vs.stop();
                                if (done != null && done.exists() && done.length() > 5000) {
                                    a.videoPath = done.getAbsolutePath();
                                    a.error = "";
                                } else {
                                    a.error = "الفيديو: الملف طلع صغير";
                                }
                            } catch (Throwable t) {
                                try { vs.stop(); } catch (Throwable t2) { }
                                a.error = "الفيديو: " + shortMsg(t);
                            }
                        } else {
                            // ١) الكاميرا الأمامية: وش المتطفل
                            if (!Rules.frontCamera(prefs)) {
                                a.error = "الكاميرا الأمامية متوقفة من الإعدادات";
                            } else {
                                byte[] front = shoot(9000);
                                if (front != null) {
                                    File f = new File(dir, a.id + ".jpg");
                                    writeFile(f, ImageQuality.apply(Light.boost(front), Rules.photoQuality(prefs)));
                                    a.photoPath = f.getAbsolutePath();
                                    a.error = "";
                                    // لقطات زيادة (٢ أو ٣ صور لكل حدث) — كل واحدة بعد وقفة قصيرة
                                    int want = Rules.maxPhotos(prefs);
                                    for (int n = 2; n <= want; n++) {
                                        try { Thread.sleep(700); } catch (Throwable t) { }
                                        byte[] more = shoot(6000);
                                        if (more == null) break;
                                        File extra = new File(dir, a.id + "-" + n + ".jpg");
                                        writeFile(extra, ImageQuality.apply(Light.boost(more), Rules.photoQuality(prefs)));
                                        if (n == 2) a.photoPath2 = extra.getAbsolutePath();
                                        else a.photoPath3 = extra.getAbsolutePath();
                                    }
                                } else {
                                    a.error = "الكاميرا الأمامية: " + lastShootError;
                                }
                            }
                            // ٢) الكاميرا الخلفية: المكان المحيط
                            if (Rules.backCamera(prefs)) {
                                byte[] back = shootBack(9000);
                                if (back != null) {
                                    File f2 = new File(dir, a.id + "-back.jpg");
                                    writeFile(f2, ImageQuality.apply(Light.boost(back), Rules.photoQuality(prefs)));
                                    a.photoBackPath = f2.getAbsolutePath();
                                } else if (a.error.length() == 0) {
                                    a.error = "الكاميرا الخلفية: " + lastShootError;
                                }
                            }
                        }
                        if (pausedVideoPart != null) {
                            if (a.videoPath == null || a.videoPath.length() == 0) a.videoPath = pausedVideoPart.getAbsolutePath();
                            pausedVideoPart = null;
                        }
                        // ٣) صوت محيطي قصير لو مفيش فيديو شغال (المايك مش بيتشارك)
                        if (Rules.ambientAudio(prefs) && (a.videoPath == null || a.videoPath.length() == 0)) {
                            File voice = AudioRecorder.recordFor(GuardService.this, prefs.ambientSeconds());
                            if (voice != null) a.audioPath = voice.getAbsolutePath();
                        }
                        if (resumeVideo) {
                            mainHandler.postDelayed(new Runnable() {
                                public void run() { startAudio(); }
                            }, 700);
                        }
                    }
                    // ٤) بطارية + شبكة مع كل حدث
                    try {
                        a.battery = Device.batteryPct(GuardService.this);
                        a.wifi = Device.wifiName(GuardService.this);
                    } catch (Throwable t) { }

                    try {
                        LocationCapture.Loc loc = Rules.location(prefs) ? LocationCapture.get(GuardService.this, 9000) : null;
                        if (loc != null && loc.hasFix) {
                            a.hasLoc = true;
                            a.lat = loc.lat;
                            a.lon = loc.lon;
                            a.address = loc.address == null ? "" : loc.address;
                            a.locSource = loc.sourceText();
                            a.locAgeMs = loc.ageMs;
                            prefs.setLastLocation(loc.lat, loc.lon, loc.address);
                        } else if (Rules.location(prefs)) {
                            // GPS مقفول ومفيش شبكة: آخر موقع معروف على التليفون
                            long ts = prefs.lastLocTs();
                            if (ts > 0) {
                                a.hasLoc = true;
                                a.lat = prefs.lastLat();
                                a.lon = prefs.lastLon();
                                a.address = prefs.lastAddr();
                                a.locSource = "آخر موقع معروف";
                                a.locAgeMs = System.currentTimeMillis() - ts;
                            }
                        }
                    } catch (Throwable t) { }

                    // الموقع مطلوب في الإعدادات بس مفيش أي إحداثيات (لا GPS ولا آخر موقع معروف)
                    if (Rules.location(prefs) && !a.hasLoc) a.locMissing = true;

                    AttemptStore.add(GuardService.this, a);
                    notifyAlert(a, test);
                    broadcastRefresh();
                    refreshOngoingSoon();

                    sendWithFallback(a);
                    AttemptStore.update(GuardService.this, a);
                    broadcastRefresh();
                    refreshOngoingSoon();
                } catch (Throwable t) {
                } finally {
                    try { wl.release(); } catch (Throwable t) { }
                    busy = false;
                }
            }
        }, "guardcam-capture");
        t.start();
    }

    /** بيحدّث الإشعار الدائم على الـmain thread (بعد كل حدث عشان «آخر تنبيه» يبقى صح). */
    private void refreshOngoingSoon() {
        try {
            mainHandler.post(new Runnable() {
                public void run() {
                    try { startForegroundCompat(); } catch (Throwable t) { }
                }
            });
        } catch (Throwable t) { }
    }

    private void retryPending() {
        Thread t = new Thread(new Runnable() {
            public void run() {
                try {
                    Queue.drain(GuardService.this);
                } catch (Throwable t) { }
                try { broadcastRefresh(); } catch (Throwable t) { }
            }
        }, "guardcam-retry");
        t.start();
    }

    // ---------------- audio ----------------

    private synchronized void startAudio() {
        if (videoSession != null && videoSession.isRunning()) return;
        if (recorder != null && recorder.isRecording()) return;
        // الكاميرا مشغولة بتصوير صورة دلوقتي: نستنى لحد ما تخلص (الفيديو بياخد الكاميرا)
        if (busy) {
            if (audioDeferCount < 40) {
                audioDeferCount++;
                mainHandler.postDelayed(new Runnable() {
                    public void run() { startAudio(); }
                }, 400);
            }
            return;
        }
        audioDeferCount = 0;
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            new Prefs(this).setMediaError("يلزم إذن الميكروفون لتسجيل الصوت والفيديو");
            return;
        }
        Prefs prefs = new Prefs(this);
        if (!Rules.recordSession(prefs)) return; // الصوت والفيديو مقفولين من الشاشة الرئيسية
        audioSessionStart = System.currentTimeMillis();

        if (prefs.video()) {
            try {
                File dir = Store.attemptsDir(GuardService.this);
                dir.mkdirs();
                File out = new File(dir, "video-" + System.currentTimeMillis() + ".mp4");
                VideoSession vs = new VideoSession();
                vs.start(this, out);
                videoSession = vs;
                prefs.setMediaError("");
                mainHandler.postDelayed(audioTimeout, Math.max(15000, prefs.videoSeconds() * 1000L));
                return;
            } catch (Throwable t) {
                videoSession = null;
                prefs.setMediaError("فيديو: " + shortMsg(t));
            }
        }

        try {
            recorder = new AudioRecorder();
            recorder.start(this);
            prefs.setMediaError(prefs.video() ? prefs.mediaError() + " • الصوت يعمل" : "");
            mainHandler.postDelayed(audioTimeout, MAX_AUDIO_MS);
        } catch (Throwable t) {
            recorder = null;
            prefs.setMediaError(prefs.mediaError() + " • صوت: " + shortMsg(t));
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

    private String lastShootError = "";

    /** صورة أمامية بمحاولتين (الكاميرا بتاخد لحظة تتحرر بعد الفيديو). */
    private byte[] shoot(long timeoutMs) {
        byte[] out = null;
        for (int attempt = 0; attempt < 2 && out == null; attempt++) {
            if (attempt > 0) { try { Thread.sleep(900); } catch (Throwable t) { } }
            try {
                out = CameraCapture.captureFront(GuardService.this, timeoutMs);
                if (out != null && out.length > 0) return out;
            } catch (Throwable t) {
                lastShootError = shortMsg(t);
            }
        }
        if (out != null && out.length == 0) lastShootError = "صورة فارغة";
        return out != null && out.length > 0 ? out : null;
    }

    /** صورة خلفية (المكان المحيط). */
    private byte[] shootBack(long timeoutMs) {
        try {
            byte[] out = CameraCapture.captureBack(GuardService.this, timeoutMs);
            return out != null && out.length > 0 ? out : null;
        } catch (Throwable t) {
            lastShootError = shortMsg(t);
            return null;
        }
    }

    private void writeFile(File f, byte[] data) throws Exception {
        try {
            FileOutputStream fos = new FileOutputStream(f);
            fos.write(data);
            fos.close();
            new Prefs(this).setLastSaveError("");
        } catch (Exception e) {
            // سجّل السبب بصياغة عربية وبلّغ المستخدم مرة واحدة كل فترة
            String why = Health.saveFailureReason(this);
            new Prefs(this).setLastSaveError(why);
            Health.saveFailedAlert(this, why);
            throw e;
        }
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
                        if (isVideo) {
                            target.videoPath = mediaFile.getAbsolutePath();
                            if (target.photoPath == null || target.photoPath.length() == 0) {
                                File frame = frameFromVideo(mediaFile, target.id);
                                if (frame != null) target.photoPath = frame.getAbsolutePath();
                            }
                        } else target.audioPath = mediaFile.getAbsolutePath();
                        AttemptStore.add(GuardService.this, target);
                    } else {
                        if (isVideo) target.videoPath = mediaFile.getAbsolutePath();
                        else target.audioPath = mediaFile.getAbsolutePath();
                        AttemptStore.update(GuardService.this, target);
                    }
                    broadcastRefresh();
                    sendWithFallback(target);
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
            if (on && Rules.motion(p)) {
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
            if (!Rules.motion(p)) return;
            capture("motion", "تحرّك الجهاز أثناء القفل", true, false);
        } catch (Throwable t) { }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) { }

    // ---------------- location + sim helpers ----------------

    private void saveLastLocation() {
        try {
            Prefs p = new Prefs(this);
            if (!Rules.location(p)) return;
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
                    // مبنقراش رقم التليفون نفسه (أقل صلاحيات ممكنة) — المشغّل + آخر ٦ من الشريحة كفاية لبصمة الشريحة
                    String number = "";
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

    /** إشعار واحد مجمّع بدل زحمة إشعارات. */
    private void notifySummary(int count) {
        try {
            Intent open = new Intent(this, NotificationsActivity.class);
            open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent pi = PendingIntent.getActivity(this, 4, open, pendingFlags());
            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(this, CHANNEL_ID)
                    : new Notification.Builder(this);
            b.setContentTitle(Util.ar(count) + " محاولات في آخر ١٠ دقايق")
                .setContentText("افتح السجل تشوف التفاصيل")
                .setSmallIcon(R.drawable.ic_notif)
                    .setLargeIcon(Notify.large(this))
                .setContentIntent(pi)
                .setAutoCancel(true);
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            nm.notify(5000, b.build());
        } catch (Throwable t) { }
    }

    private void notifyAlert(Attempt a, boolean test) {
        try {
            if (!test) {
                Prefs np = new Prefs(this);
                long now = System.currentTimeMillis();
                long start = np.notifWindowStart();
                boolean fresh = start <= 0L || now - start > Notify.WINDOW_MS;
                int count = (fresh ? 0 : np.notifWindowCount()) + 1;
                np.setNotifWindow(fresh ? now : start, count);
                Notify.Kind kind = Notify.decide(count, fresh ? 0L : start, now);
                if (kind == Notify.Kind.SILENT) return;
                if (kind == Notify.Kind.SUMMARY) {
                    notifySummary(count);
                    return;
                }
            }
            SimpleDateFormat f = new SimpleDateFormat("HH:mm", Util.AR_LOCALE);
            String when = f.format(new Date(a.ts));
            String place = a.address == null || a.address.length() == 0
                    ? (a.hasLoc ? String.format(Locale.US, "%.5f, %.5f", a.lat, a.lon) : "مكان مش معروف")
                    : a.address;
            if (a.hasLoc && a.locSource != null && a.locSource.length() > 0) place = place + "، " + a.locSource;
            if (a.locMissing) place = place + " • الموقع مش متاح (مفيش GPS ولا شبكة)";
            String title;
            if ("sim".equals(a.type)) title = "الشريحة اتغيرت";
            else if ("motion".equals(a.type)) title = "التليفون اتحرك";
            else if ("charger".equals(a.type)) title = "الشاحن اتفصل";
            else if ("locate".equals(a.type)) title = "موقع التليفون";
            else if ("repeat".equals(a.type)) title = "محاولة فتح متكررة";
            else if ("shutdown".equals(a.type)) title = "التليفون بيتقفل";
            else title = test ? "تجربة: محاولة فتح خاطئة" : "محاولة فتح خاطئة " + when;

            boolean hasShots = (a.photoPath != null && a.photoPath.length() > 0)
                    || (a.photoBackPath != null && a.photoBackPath.length() > 0);
            Intent open;
            if (hasShots) {
                open = new Intent(this, CaptureResultActivity.class);
                open.putExtra("id", a.id);
                open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            } else {
                open = new Intent(this, MainActivity.class);
            }
            PendingIntent pi = PendingIntent.getActivity(this, 1, open, pendingFlags());
            Intent log = new Intent(this, NotificationsActivity.class);
            log.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent logPi = PendingIntent.getActivity(this, 5, log, pendingFlags());
            int mode = new Prefs(this).notifMode();
            String alertCh = NotifChannels.ensure(this, CHANNEL_ID, "كاشف اللصوص", mode);
            Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, alertCh) : new Notification.Builder(this);
            NotifChannels.applyDefaults(b, mode);
            b.setContentTitle(title)
                .setContentText(place)
                .setSmallIcon(R.drawable.ic_notif)
                    .setLargeIcon(Notify.large(this))
                .setContentIntent(pi)
                .addAction(0, "افتح السجل", logPi)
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

    /** يبعت على الإيميل، ولو مفيش إنترنت يبعت SMS لرقم الأمان (لو المستخدم مفعّله). */
    /** تنبيه مرة واحدة إن السيرفر مش بيقبل الإرسال، والحدث هيتعاد لوحده. */
    private void warnSendFailed(Attempt a) {
        try {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            ensureChannel(this);
            Intent open = new Intent(this, DetailActivity.class);
            open.putExtra("id", a.id);
            open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent pi = PendingIntent.getActivity(this, 9, open, pendingFlags());
            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(this, CHANNEL_ID)
                    : new Notification.Builder(this);
            b.setContentTitle("الحدث لسه مااتبعتش")
                .setContentText("هيعيد المحاولة لوحده. لو استمر، اتأكد من الإعدادات والبريد.")
                .setSmallIcon(R.drawable.ic_notif)
                    .setLargeIcon(Notify.large(this))
                .setContentIntent(pi)
                .setAutoCancel(true);
            nm.notify(9000 + (a.id == null ? 0 : Math.abs(a.id.hashCode() % 1000)), b.build());
        } catch (Throwable t) { }
    }

    private void sendWithFallback(Attempt a) {
        String err = Uploader.send(this, a);
        if (err == null) {
            a.status = "sent";
            a.error = "";
            return;
        }
        a.status = "failed";
        a.error = err;
        try {
            if (Net.online(this)) warnSendFailed(a);
        } catch (Throwable t) { }
        try {
            Prefs p = new Prefs(this);
            if (!p.smsFallback() || a.sms) return;
            if (Net.online(this)) return; // النت شغال: المشكلة في السيرفر وهيتعاد الإرسال لوحده
            String serr = SmsFallback.send(this, a);
            if (serr == null) {
                a.sms = true;
                a.status = "sms";
            } else {
                a.error = err + " • الرسالة النصية: " + serr;
            }
        } catch (Throwable t) { }
    }

    /** لحظة الإطفاء: آخر موقع معروف + صورة سريعة، ومحاولة إرسال بمهل قصيرة. */
    private void captureShutdown() {
        if (busy) return;
        busy = true;
        try {
            Prefs prefs = new Prefs(this);
            Attempt a = new Attempt();
            a.mode = ProtectionModes.active(prefs);
            a.id = "a" + System.currentTimeMillis();
            a.ts = System.currentTimeMillis();
            a.type = "shutdown";
            a.note = "التليفون بيتقفل";
            a.status = "pending";

            long ts = prefs.lastLocTs();
            if (ts > 0) {
                a.hasLoc = true;
                a.lat = prefs.lastLat();
                a.lon = prefs.lastLon();
                a.address = prefs.lastAddr();
                a.locSource = "آخر موقع معروف";
                a.locAgeMs = System.currentTimeMillis() - ts;
            }

            try {
                if (checkSelfPermission(android.Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                    byte[] jpeg = CameraCapture.captureFront(this, 1500);
                    if (jpeg != null && jpeg.length > 0) {
                        File dir = Store.attemptsDir(this);
                        File f = new File(dir, a.id + ".jpg");
                        FileOutputStream fos = new FileOutputStream(f);
                        fos.write(jpeg);
                        fos.close();
                        a.photoPath = f.getAbsolutePath();
                    }
                }
            } catch (Throwable t) {
                a.error = "كاميرا: " + shortMsg(t);
            }

            AttemptStore.add(this, a);
            notifyTrusted(a);
            notifyAlert(a, false);
            broadcastRefresh();

            String err = Uploader.send(this, a, 3000, 5000);
            if (err == null) {
                a.status = "sent";
                a.error = "";
            } else {
                a.status = "failed";
                a.error = err;
            }
            AttemptStore.update(this, a);
            broadcastRefresh();
        } catch (Throwable t) {
        } finally {
            busy = false;
        }
    }

    /** أول ما الشبكة ترجع: نبعت كل الأحداث المعلّقة. */
    private void registerNetworkWatch() {
        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return;
            if (Build.VERSION.SDK_INT >= 24) {
                ConnectivityManager.NetworkCallback cb = new ConnectivityManager.NetworkCallback() {
                    public void onAvailable(Network network) {
                        try { retryPending(); } catch (Throwable t) { }
                    }
                };
                cm.registerDefaultNetworkCallback(cb);
                netCallback = cb;
                netRegistered = true;
            }
        } catch (Throwable t) {
            netRegistered = false;
            netCallback = null;
        }
    }

    private void unregisterNetworkWatch() {
        try {
            if (netRegistered && netCallback instanceof ConnectivityManager.NetworkCallback) {
                ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
                if (cm != null) cm.unregisterNetworkCallback((ConnectivityManager.NetworkCallback) netCallback);
            }
        } catch (Throwable t) { }
        netRegistered = false;
        netCallback = null;
    }

    /** فريم من الفيديو كصورة، لو التصوير فشل وقت الحدث (الكاميرا كانت مشغولة بالتسجيل). */
    private File frameFromVideo(File video, String attemptId) {
        android.media.MediaMetadataRetriever r = new android.media.MediaMetadataRetriever();
        try {
            r.setDataSource(video.getAbsolutePath());
            android.graphics.Bitmap bmp = r.getFrameAtTime(500000L, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
            if (bmp == null) bmp = r.getFrameAtTime(0);
            if (bmp == null) return null;
            File out = new File(Store.attemptsDir(this), attemptId + ".jpg");
            java.io.FileOutputStream fos = new java.io.FileOutputStream(out);
            bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, fos);
            fos.close();
            return out;
        } catch (Throwable t) {
            return null;
        } finally {
            try { r.release(); } catch (Throwable t) { }
        }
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

    /** إشارة صغيرة للأجهزة المرتبطة: نوع الحدث بس، في الخلفية ومن غير ما تعطّل أي حاجة. */
    private void notifyTrusted(final Attempt a) {
        try {
            final String token = new Prefs(this).deviceToken();
            if (token == null || token.length() < 8) return;
            final String kind = a == null || a.type == null ? "event" : a.type;
            new Thread(new Runnable() {
                public void run() {
                    try { Pairing.transport().notifyEvent(GuardService.this, token, kind); } catch (Throwable t) { }
                }
            }).start();
        } catch (Throwable t) { }
    }
}
