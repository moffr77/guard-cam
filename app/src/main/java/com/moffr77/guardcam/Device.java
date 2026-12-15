package com.moffr77.guardcam;

import android.content.Context;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.BatteryManager;
import android.os.Build;
import android.provider.Settings;

/** معلومات الجهاز اللي بتروح مع كل حدث: البطارية والشبكة. */
public final class Device {

    private Device() { }

    /** نسبة البطارية 0..100، أو -1 لو مش معروف. */
    public static int batteryPct(Context c) {
        try {
            BatteryManager bm = (BatteryManager) c.getSystemService(Context.BATTERY_SERVICE);
            if (bm != null) return bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
        } catch (Throwable t) { }
        return -1;
    }

    /** اسم شبكة الواي فاي المتصلة، أو نص قصير يوضّح الحالة. */
    public static String wifiName(Context c) {
        try {
            WifiManager wm = (WifiManager) c.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (wm == null) return "غير معروف";
            WifiInfo info = wm.getConnectionInfo();
            if (info == null) return "غير متصل";
            String ssid = info.getSSID();
            if (ssid == null || ssid.length() == 0) return "غير متصل";
            ssid = ssid.replace("\"", "");
            if ("<unknown ssid>".equals(ssid) || "0x".equals(ssid)) return "غير معروف";
            return ssid;
        } catch (Throwable t) {
            return "غير معروف";
        }
    }

    /** رابط خرائط جوجل لنقطة. */
    public static String mapsLink(double lat, double lon) {
        return "https://maps.google.com/?q=" + lat + "," + lon;
    }

    /** اسم الجهاز اللي بيتبعت مع الحدث. */
    public static String model() {
        return Build.MANUFACTURER + " " + Build.MODEL;
    }
}
