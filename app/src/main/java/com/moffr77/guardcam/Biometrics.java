package com.moffr77.guardcam;

import android.app.Activity;
import android.content.Context;
import android.os.Build;

/**
 * فتح التطبيق بالبصمة. بيستخدم BiometricPrompt على أندرويد ٩+
 * (بيغطي بصمة الإصبع وبصمة الوش)، و FingerprintManager على الأجهزة الأقدم.
 * كلمة المرور بتفضل بديل احتياطي دايمًا.
 */
public final class Biometrics {

    /** نتيجة المحاولة: نجحت أو لأ (المستخدم لغى أو فشلت). */
    public interface Callback {
        void onSuccess();
        void onFailed();
    }

    private Biometrics() { }

    /** هل الجهاز فيه مستشعر وبصمة مسجّلة؟ */
    public static boolean available(Context c) {
        try {
            if (Build.VERSION.SDK_INT < 23) return false;
            android.hardware.fingerprint.FingerprintManager fm =
                    (android.hardware.fingerprint.FingerprintManager) c.getSystemService(Context.FINGERPRINT_SERVICE);
            return fm != null && fm.isHardwareDetected() && fm.hasEnrolledFingerprints();
        } catch (Throwable t) {
            return false;
        }
    }

    /** بيفتح طلب البصمة. لازم يتنادى من الـmain thread. */
    public static void prompt(final Activity a, String title, final Callback cb) {
        try {
            if (Build.VERSION.SDK_INT >= 28) promptModern(a, title, cb);
            else promptLegacy(a, cb);
        } catch (Throwable t) {
            cb.onFailed();
        }
    }

    private static void promptModern(final Activity a, String title, final Callback cb) {
        android.hardware.biometrics.BiometricPrompt.Builder builder =
                new android.hardware.biometrics.BiometricPrompt.Builder(a)
                        .setTitle(title)
                        .setSubtitle("حط صباعك على المستشعر")
                        .setNegativeButton("استخدم كلمة المرور", a.getMainExecutor(),
                                new android.content.DialogInterface.OnClickListener() {
                                    public void onClick(android.content.DialogInterface d, int which) {
                                        cb.onFailed();
                                    }
                                });
        android.hardware.biometrics.BiometricPrompt prompt = builder.build();
        prompt.authenticate(new android.os.CancellationSignal(), a.getMainExecutor(),
                new android.hardware.biometrics.BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(android.hardware.biometrics.BiometricPrompt.AuthenticationResult result) {
                        cb.onSuccess();
                    }

                    @Override
                    public void onAuthenticationError(int code, CharSequence msg) {
                        cb.onFailed();
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        // صباع مش معروف — الطلب بيفضل مفتوح، مش بنقفل الشاشة
                    }
                });
    }

    @SuppressWarnings("deprecation")
    private static void promptLegacy(final Activity a, final Callback cb) {
        if (Build.VERSION.SDK_INT < 23) { cb.onFailed(); return; }
        android.hardware.fingerprint.FingerprintManager fm =
                (android.hardware.fingerprint.FingerprintManager) a.getSystemService(Context.FINGERPRINT_SERVICE);
        if (fm == null || !fm.isHardwareDetected() || !fm.hasEnrolledFingerprints()) { cb.onFailed(); return; }
        fm.authenticate(null, null, 0, new android.hardware.fingerprint.FingerprintManager.AuthenticationCallback() {
            @Override
            public void onAuthenticationSucceeded(android.hardware.fingerprint.FingerprintManager.AuthenticationResult result) {
                cb.onSuccess();
            }

            @Override
            public void onAuthenticationError(int errorCode, CharSequence errString) {
                cb.onFailed();
            }
        }, null);
    }
}
