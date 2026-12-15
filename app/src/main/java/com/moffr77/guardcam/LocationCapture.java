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

/** Grabs the best available fix and an approximate street address. */
public final class LocationCapture {

    public static class Loc {
        public double lat, lon;
        public String address = "";
        public boolean hasFix = false;
    }

    public static Loc get(Context ctx, long timeoutMs) {
        Loc out = new Loc();
        try {
            if (ctx.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                    && ctx.checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                return out;
            }
            LocationManager lm = (LocationManager) ctx.getSystemService(Context.LOCATION_SERVICE);
            Location best = newest(lm);
            final CountDownLatch latch = new CountDownLatch(1);
            final Location[] fresh = new Location[1];
            LocationListener listener = new LocationListener() {
                public void onLocationChanged(Location l) { if (l != null) { fresh[0] = l; latch.countDown(); } }
                public void onStatusChanged(String p, int s, Bundle b) { }
                public void onProviderEnabled(String p) { }
                public void onProviderDisabled(String p) { }
            };
            try { lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0L, 0f, listener, Looper.getMainLooper()); } catch (Throwable t) { }
            try { lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 0L, 0f, listener, Looper.getMainLooper()); } catch (Throwable t) { }
            latch.await(timeoutMs, TimeUnit.MILLISECONDS);
            try { lm.removeUpdates(listener); } catch (Throwable t) { }
            if (fresh[0] != null && (best == null || fresh[0].getTime() >= best.getTime() - 5000)) best = fresh[0];
            if (best != null) {
                out.lat = best.getLatitude();
                out.lon = best.getLongitude();
                out.hasFix = true;
                out.address = reverse(ctx, out.lat, out.lon);
            }
        } catch (Throwable t) {
        }
        return out;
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
