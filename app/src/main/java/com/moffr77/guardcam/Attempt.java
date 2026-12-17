package com.moffr77.guardcam;

import org.json.JSONObject;

public class Attempt {
    public String id = "";
    public long ts = 0L;
    public String type = "unlock"; // unlock | sim | motion | charger | locate
    public String note = "";
    public double lat = 0, lon = 0;
    public boolean hasLoc = false;
    public boolean locMissing = false;
    public String address = "";
    public String photoPath = "";
    public String photoBackPath = "";
    public String photoPath2 = "";
    public String photoPath3 = "";
    public int battery = -1;
    public String wifi = "";
    public String videoPath = "";
    public String audioPath = "";
    public String locSource = "";
    public long locAgeMs = 0L;
    public boolean sms = false;
    public String status = "pending"; // pending | sent | failed | sms
    public int mode = -1;             // وضع الحماية وقت الحدث (٠/١/٢) أو -١ لو مش معروف
    public int retries = 0;
    public long nextAt = 0L;
    public String error = "";

    /** كل صور الحدث بالترتيب (الأمامية المتعددة + صورة المحيط). */
    public java.util.List<String> allPhotos() {
        java.util.List<String> out = new java.util.ArrayList<String>();
        if (photoPath != null && photoPath.length() > 0) out.add(photoPath);
        if (photoPath2 != null && photoPath2.length() > 0) out.add(photoPath2);
        if (photoPath3 != null && photoPath3.length() > 0) out.add(photoPath3);
        if (photoBackPath != null && photoBackPath.length() > 0) out.add(photoBackPath);
        return out;
    }

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("id", id);
            o.put("ts", ts);
            o.put("type", type);
            o.put("note", note);
            o.put("lat", lat);
            o.put("lon", lon);
            o.put("hasLoc", hasLoc);
            o.put("locMissing", locMissing);
            o.put("address", address);
            o.put("photo", photoPath);
            o.put("photoBack", photoBackPath);
            o.put("photo2", photoPath2);
            o.put("photo3", photoPath3);
            o.put("battery", battery);
            o.put("wifi", wifi);
            o.put("video", videoPath);
            o.put("audio", audioPath);
            o.put("locSource", locSource);
            o.put("locAgeMs", locAgeMs);
            o.put("sms", sms);
            o.put("mode", mode);
            o.put("status", status);
            o.put("retries", retries);
            o.put("nextAt", nextAt);
            o.put("error", error);
        } catch (Exception e) { }
        return o;
    }

    public static Attempt fromJson(JSONObject o) {
        Attempt a = new Attempt();
        a.id = o.optString("id", "");
        a.ts = o.optLong("ts", 0L);
        a.type = o.optString("type", "unlock");
        a.note = o.optString("note", "");
        a.lat = o.optDouble("lat", 0);
        a.lon = o.optDouble("lon", 0);
        a.hasLoc = o.optBoolean("hasLoc", false);
        a.locMissing = o.optBoolean("locMissing", false);
        a.address = o.optString("address", "");
        a.photoPath = o.optString("photo", "");
        a.photoBackPath = o.optString("photoBack", "");
        a.photoPath2 = o.optString("photo2", "");
        a.photoPath3 = o.optString("photo3", "");
        a.battery = o.optInt("battery", -1);
        a.wifi = o.optString("wifi", "");
        a.videoPath = o.optString("video", "");
        a.audioPath = o.optString("audio", "");
        a.locSource = o.optString("locSource", "");
        a.locAgeMs = o.optLong("locAgeMs", 0L);
        a.sms = o.optBoolean("sms", false);
        a.status = o.optString("status", "pending");
        a.mode = o.optInt("mode", -1);
        a.retries = o.optInt("retries", 0);
        a.nextAt = o.optLong("nextAt", 0L);
        a.error = o.optString("error", "");
        return a;
    }
}
