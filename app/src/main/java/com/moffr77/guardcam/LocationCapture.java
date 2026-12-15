package com.moffr77.guardcam;

import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Looper;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * بيجيب أفضل موقع متاح: GPS لو موجود، وإلا شبكة (Wi-Fi/أبراج)، وإلا آخر
 * موقع معروف على التليفون. وبيقول مصدر الموقع وعمره بالدقيقة.
 */
public final class LocationCapture {

    public static class Loc {
        public double lat, lon;
        public String address = "";
        public boolean hasFix = false;
        public String source = "";   // gps | network | passive | lastKnown
        public long ageMs = 0L;      // عمر القراءة
        public float accuracyM = -1f;

        public String sourceText() {
            if ("gps".equals(source)) return "GPS";
            if ("network".equals(source)) return "شبكة (Wi-Fi/أبراج)";
            if ("passive".equals(source)) return "موقع من تطبيق تاني";
            if ("lastKnown".equals(source)) return "آخر موقع معروف";
            return "غير معروف";
        }
    }

    public static Loc get(Context ctx, long timeoutMs) {
        Loc out = new Loc();
        try {
            if (ctx.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                    && ctx.checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                return out;
            }
            LocationManager lm = (LocationManager) ctx.getSystemService(Context.LOCATION_SERVICE);
            if (lm == null) return out;

            Location last = newest(lm);
            final CountDownLatch latch = new CountDownLatch(1);
            final Location[] fresh = new Location[1];
            final String[] freshProvider = new String[1];
            LocationListener listener = new LocationListener() {
                public void onLocationChanged(Location l) {
                    if (l == null) return;
                    if (fresh[0] == null || l.getTime() > fresh[0].getTime()) fresh[0] = l;
                    latch.countDown();
                }
                public void onStatusChanged(String p, int s, Bundle b) { }
                public void onProviderEnabled(String p) { }
                public void onProviderDisabled(String p) { }
            };

            // الشبكة الأول (أسرع جوه البيت) وبعدها GPS، والاتنين شغالين مع بعض
            String[] tryProviders = new String[] {
                    LocationManager.NETWORK_PROVIDER,
                    LocationManager.GPS_PROVIDER,
                    LocationManager.PASSIVE_PROVIDER
            };
            boolean any = false;
            for (int i = 0; i < tryProviders.length; i++) {
                try {
                    if (!lm.isProviderEnabled(tryProviders[i])) continue;
                    lm.requestLocationUpdates(tryProviders[i], 0L, 0f, listener, Looper.getMainLooper());
                    any = true;
                } catch (Throwable t) { }
            }
            if (!any) {
                // مفيش provider شغال (GPS مقفول والشبكة كمان): نستخدم آخر قراءة
                fill(out, last, "lastKnown");
                out.address = out.hasFix ? reverse(ctx, out.lat, out.lon) : "";
                return out;
            }

            latch.await(Math.max(1000L, timeoutMs), TimeUnit.MILLISECONDS);
            try { lm.removeUpdates(listener); } catch (Throwable t) { }

            Location best = fresh[0];
            if (best != null) {
                String prov = "";
                try { prov = best.getProvider(); } catch (Throwable t) { }
                fill(out, best, providerKey(prov));
            } else if (last != null) {
                fill(out, last, "lastKnown");
            }
            if (out.hasFix) out.address = reverse(ctx, out.lat, out.lon);
        } catch (Throwable t) {
        }
        return out;
    }

    private static String providerKey(String provider) {
        if (LocationManager.GPS_PROVIDER.equals(provider)) return "gps";
        if (LocationManager.NETWORK_PROVIDER.equals(provider)) return "network";
        if (LocationManager.PASSIVE_PROVIDER.equals(provider)) return "passive";
        return "lastKnown";
    }

    private static void fill(Loc out, Location l, String source) {
        if (l == null) return;
        out.lat = l.getLatitude();
        out.lon = l.getLongitude();
        out.hasFix = true;
        out.source = source;
        out.ageMs = Math.max(0L, System.currentTimeMillis() - l.getTime());
        try { out.accuracyM = l.hasAccuracy() ? l.getAccuracy() : -1f; } catch (Throwable t) { }
    }

    private static Location newest(LocationManager lm) {
        Location best = null;
        String[] providers = new String[] { LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER };
        for (int i = 0; i < providers.length; i++) {
            try {
                Location l = lm.getLastKnownLocation(providers[i]);
                if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
            } catch (Throwable t) { }
        }
        return best;
    }

    private static String reverse(Context ctx, double lat, double lon) {
        try {
            Geocoder gc = new Geocoder(ctx, new Locale("ar", "EG"));
            List<Address> list = gc.getFromLocation(lat, lon, 1);
            if (list != null && !list.isEmpty()) {
                Address a = list.get(0);
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i <= a.getMaxAddressLineIndex(); i++) {
                    String part = a.getAddressLine(i);
                    if (part == null || part.length() == 0) continue;
                    if (sb.length() > 0) sb.append(" - ");
                    sb.append(part);
                }
                if (sb.length() == 0) {
                    if (a.getLocality() != null) sb.append(a.getLocality());
                    if (a.getCountryName() != null) sb.append(" - ").append(a.getCountryName());
                }
                return sb.toString();
            }
        } catch (Throwable t) { }
        return "";
    }
}
