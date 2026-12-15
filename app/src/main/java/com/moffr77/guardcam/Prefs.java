package com.moffr77.guardcam;

import android.content.Context;
import android.content.SharedPreferences;

public class Prefs {
    private static final String NAME = "guardcam";
    private final SharedPreferences sp;

    public Prefs(Context c) {
        sp = c.getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public boolean enabled() { return sp.getBoolean("enabled", false); }
    public void setEnabled(boolean v) { sp.edit().putBoolean("enabled", v).apply(); }

    public boolean video() { return sp.getBoolean("video", false); }
    public void setVideo(boolean v) { sp.edit().putBoolean("video", v).apply(); }

    public int threshold() { return sp.getInt("threshold", 1); }
    public void setThreshold(int v) { sp.edit().putInt("threshold", v).apply(); }

    public int failCount() { return sp.getInt("failCount", 0); }
    public void setFailCount(int v) { sp.edit().putInt("failCount", v).apply(); }

    public String endpoint() {
        String e = sp.getString("endpoint", Config.ENDPOINT);
        if (e == null || e.length() == 0 || e.startsWith("__")) return Config.ENDPOINT;
        return e;
    }
}
