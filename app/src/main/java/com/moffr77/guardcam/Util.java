package com.moffr77.guardcam;

import java.security.MessageDigest;
import java.util.Random;

public final class Util {
    private Util() { }

    public static boolean validEmail(String e) {
        if (e == null) return false;
        String s = e.trim();
        if (s.length() < 6 || s.length() > 120) return false;
        int at = s.indexOf('@');
        if (at <= 0 || at != s.lastIndexOf('@')) return false;
        String user = s.substring(0, at);
        String host = s.substring(at + 1);
        if (user.length() == 0 || host.length() < 4) return false;
        if (host.indexOf('.') < 1 || host.endsWith(".")) return false;
        if (s.indexOf(' ') >= 0) return false;
        return host.substring(host.lastIndexOf('.') + 1).length() >= 2;
    }

    public static String sha256(String s) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] out = md.digest(s.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < out.length; i++) sb.append(String.format("%02x", out[i]));
            return sb.toString();
        } catch (Throwable t) {
            return "";
        }
    }

    public static String newSalt() {
        Random r = new Random();
        StringBuilder sb = new StringBuilder();
        String chars = "abcdefghijklmnopqrstuvwxyz0123456789";
        for (int i = 0; i < 16; i++) sb.append(chars.charAt(r.nextInt(chars.length())));
        return sb.toString();
    }

    public static boolean checkPassword(Prefs p, String entered) {
        String stored = p.pass();
        if (stored == null || stored.indexOf(':') < 0) return false;
        String salt = stored.substring(0, stored.indexOf(':'));
        String hash = stored.substring(stored.indexOf(':') + 1);
        return hash.equals(sha256(salt + entered));
    }
}
