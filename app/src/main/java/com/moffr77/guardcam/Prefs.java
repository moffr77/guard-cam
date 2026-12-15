package com.moffr77.guardcam;

import android.content.Context;
import android.content.SharedPreferences;

public class Prefs {
    private static final String NAME = Store.PREFS_NAME;
    private final SharedPreferences sp;

    public Prefs(Context c) {
        // الإعدادات بتتخزن في device-protected storage عشان تتقرأ بعد البوت
        // قبل ما المستخدم يفتح الشاشة. وأول مرة بننقل بيانات النسخ القديمة.
        Store.migrate(c);
        sp = Store.prefs(c);
    }

    public boolean enabled() { return sp.getBoolean("enabled", false); }
    public void setEnabled(boolean v) { sp.edit().putBoolean("enabled", v).apply(); }

    /** تشغيل تلقائي بعد إعادة تشغيل التليفون (قبل فتح الشاشة). */
    public boolean autoStart() { return sp.getBoolean("autoStart", true); }
    public void setAutoStart(boolean v) { sp.edit().putBoolean("autoStart", v).apply(); }

    public boolean video() { return sp.getBoolean("video", true); }
    public void setVideo(boolean v) { sp.edit().putBoolean("video", v).apply(); }

    public int videoSeconds() { return sp.getInt("videoSeconds", 60); }
    public void setVideoSeconds(int v) { sp.edit().putInt("videoSeconds", v).apply(); }

    public boolean motion() { return sp.getBoolean("motion", true); }
    public void setMotion(boolean v) { sp.edit().putBoolean("motion", v).apply(); }

    public boolean chargerAlert() { return sp.getBoolean("charger", true); }
    public void setChargerAlert(boolean v) { sp.edit().putBoolean("charger", v).apply(); }

    public boolean appLock() { return sp.getBoolean("appLock", false); }
    public void setAppLock(boolean v) { sp.edit().putBoolean("appLock", v).apply(); }

    public String lockedApps() { return sp.getString("lockedApps", ""); }
    public void setLockedApps(String v) { sp.edit().putString("lockedApps", v == null ? "" : v).apply(); }

    public int threshold() { return sp.getInt("threshold", 1); }
    public void setThreshold(int v) { sp.edit().putInt("threshold", v).apply(); }

    public int failCount() { return sp.getInt("failCount", 0); }
    public void setFailCount(int v) { sp.edit().putInt("failCount", v).apply(); }

    public String email() { return sp.getString("email", ""); }
    public void setEmail(String v) { sp.edit().putString("email", v == null ? "" : v).apply(); }

    public String pass() { return sp.getString("pass", ""); }
    public void setPass(String salt, String hash) { sp.edit().putString("pass", salt + ":" + hash).apply(); }

    public long unlockAt() { return sp.getLong("unlockAt", 0L); }
    public void setUnlockAt(long v) { sp.edit().putLong("unlockAt", v).apply(); }

    public String simKey() { return sp.getString("simKey", ""); }
    public void setSimKey(String v) { sp.edit().putString("simKey", v == null ? "" : v).apply(); }

    public double lastLat() { return Double.longBitsToDouble(sp.getLong("lastLatBits", 0L)); }
    public double lastLon() { return Double.longBitsToDouble(sp.getLong("lastLonBits", 0L)); }
    public long lastLocTs() { return sp.getLong("lastLocTs", 0L); }
    public String lastAddr() { return sp.getString("lastAddr", ""); }

    public void setLastLocation(double lat, double lon, String addr) {
        sp.edit()
                .putLong("lastLatBits", Double.doubleToLongBits(lat))
                .putLong("lastLonBits", Double.doubleToLongBits(lon))
                .putString("lastAddr", addr == null ? "" : addr)
                .putLong("lastLocTs", System.currentTimeMillis())
                .apply();
    }

    public String endpoint() {
        String e = sp.getString("endpoint", Config.ENDPOINT);
        if (e == null || e.length() == 0 || e.startsWith("__")) return Config.ENDPOINT;
        return e;
    }
}
