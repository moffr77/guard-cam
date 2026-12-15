package com.moffr77.guardcam;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;

/** بيقول لنا فيه إنترنت فعلي ولا لأ (مش بس شبكة متوصلة). */
public final class Net {
    private Net() { }

    public static boolean online(Context c) {
        try {
            ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return false;
            if (android.os.Build.VERSION.SDK_INT >= 23) {
                Network n = cm.getActiveNetwork();
                if (n == null) return false;
                NetworkCapabilities caps = cm.getNetworkCapabilities(n);
                if (caps == null) return false;
                if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) return false;
                if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) return true;
                // بعض الشبكات مش بتقول validated؛ نعتبرها شغالة لو فيها نت
                return true;
            }
            NetworkInfo info = cm.getActiveNetworkInfo();
            return info != null && info.isConnected();
        } catch (Throwable t) {
            return false;
        }
    }

    /** وصف قصير للشبكة الحالية، بيتحط في الإيميل والتسجيل. */
    public static String describe(Context c) {
        try {
            ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return "";
            if (android.os.Build.VERSION.SDK_INT >= 23) {
                Network n = cm.getActiveNetwork();
                if (n == null) return "لا توجد شبكة";
                NetworkCapabilities caps = cm.getNetworkCapabilities(n);
                if (caps == null) return "شبكة غير معروفة";
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) return "Wi-Fi";
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) return "بيانات الجوال";
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) return "إيثرنت";
                return "شبكة";
            }
            NetworkInfo info = cm.getActiveNetworkInfo();
            return info == null ? "لا توجد شبكة" : String.valueOf(info.getTypeName());
        } catch (Throwable t) {
            return "";
        }
    }
}
