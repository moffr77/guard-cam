package com.moffr77.guardcam;

import android.content.Context;
import android.os.Build;
import android.util.Base64;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** Sends one attempt to the user's Cloudflare Worker, which emails it. */
public final class Uploader {

    public static String send(Context ctx, Attempt a) {
        return send(ctx, a, 20000, 60000);
    }

    /** نفس الإرسال بمهل مخصصة (بنستخدمها وقت إطفاء التليفون: ثواني بس). */
    public static String send(Context ctx, Attempt a, int connectMs, int readMs) {
        String endpoint = new Prefs(ctx).endpoint();
        if (endpoint == null || endpoint.length() == 0 || endpoint.startsWith("__")) return "مفيش عنوان سيرفر مضبوط";
        if (!endpoint.toLowerCase(java.util.Locale.US).startsWith("https://")) return "عنوان السيرفر لازم يكون https";
        HttpURLConnection conn = null;
        try {
            JSONObject body = new JSONObject();
            Prefs prefs = new Prefs(ctx);
            String to = prefs.email();
            if (to == null || to.trim().length() == 0) return "مفيش إيميل مسجّل في التطبيق";
            body.put("app", "guardcam");
            body.put("version", Config.VERSION);
            body.put("to", to.trim());
            body.put("kind", a.type == null || a.type.length() == 0 ? "unlock" : a.type);
            body.put("note", a.note == null ? "" : a.note);
            body.put("id", a.id);
            body.put("time", a.ts);
            body.put("device", Build.MANUFACTURER + " " + Build.MODEL);
            body.put("android", Build.VERSION.RELEASE);
            body.put("lat", a.hasLoc ? a.lat : JSONObject.NULL);
            body.put("lon", a.hasLoc ? a.lon : JSONObject.NULL);
            body.put("address", a.address == null ? "" : a.address);
            body.put("locSource", a.locSource == null ? "" : a.locSource);
            body.put("locAgeMin", a.locAgeMs <= 0 ? 0 : (a.locAgeMs / 60000L));
            body.put("network", Net.describe(ctx));
            body.put("smsFallback", a.sms);
            if (a.photoPath != null && a.photoPath.length() > 0) {
                byte[] jpeg = readFile(a.photoPath);
                if (jpeg != null && jpeg.length > 0) body.put("photo", Base64.encodeToString(jpeg, Base64.NO_WRAP));
            }
            if (a.audioPath != null && a.audioPath.length() > 0) {
                byte[] m4a = readFile(a.audioPath);
                if (m4a != null && m4a.length > 0) body.put("audio", Base64.encodeToString(m4a, Base64.NO_WRAP));
            }
            if (a.videoPath != null && a.videoPath.length() > 0) {
                byte[] mp4 = readFile(a.videoPath);
                if (mp4 != null && mp4.length > 0) {
                    if (mp4.length > 4 * 1024 * 1024) {
                        String link = uploadLarge(ctx, endpoint, mp4, new File(a.videoPath).getName());
                        if (link != null) body.put("videoUrl", link);
                        else body.put("video", Base64.encodeToString(mp4, Base64.NO_WRAP));
                    } else {
                        body.put("video", Base64.encodeToString(mp4, Base64.NO_WRAP));
                    }
                }
            }
            byte[] payload = body.toString().getBytes("UTF-8");

            URL url = new URL(endpoint);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(connectMs);
            conn.setReadTimeout(readMs);
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            conn.setRequestProperty("x-device-token", new Prefs(ctx).deviceToken());
            conn.setFixedLengthStreamingMode(payload.length);
            OutputStream os = conn.getOutputStream();
            os.write(payload);
            os.flush();
            os.close();

            int code = conn.getResponseCode();
            InputStream is = code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream();
            String text = readAll(is);
            if (code >= 200 && code < 300) return null;
            return "HTTP " + code + ": " + trim(text);
        } catch (Throwable t) {
            return String.valueOf(t.getMessage() == null ? t.toString() : t.getMessage());
        } finally {
            try { if (conn != null) conn.disconnect(); } catch (Throwable t) { }
        }
    }

    /** بيسجّل توكن الجهاز على الإيميل: السيرفر بيبعت كود على الإيميل. null معناها تمام. */
    public static String register(Context ctx, String email) {
        return postJson(ctx, "/register", "{\"email\":\"" + clean(email) + "\"}");
    }

    /** تأكيد الكود: التوكن بيتقفل على الإيميل. null معناها تمام. */
    public static String verify(Context ctx, String code) {
        return postJson(ctx, "/verify", "{\"code\":\"" + clean(code) + "\"}");
    }

    private static String clean(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '"' || c == '\\' || c < 32) continue;
            sb.append(c);
        }
        return sb.toString();
    }

    private static String postJson(Context ctx, String path, String jsonBody) {
        String endpoint = new Prefs(ctx).endpoint();
        if (endpoint == null || endpoint.length() == 0 || endpoint.startsWith("__")) return "مفيش عنوان سيرفر مضبوط";
        if (!endpoint.toLowerCase(java.util.Locale.US).startsWith("https://")) return "عنوان السيرفر لازم يكون https";
        HttpURLConnection conn = null;
        try {
            String base = endpoint.endsWith("/") ? endpoint.substring(0, endpoint.length() - 1) : endpoint;
            byte[] payload = jsonBody.getBytes("UTF-8");
            conn = (HttpURLConnection) new URL(base + path).openConnection();
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(30000);
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            conn.setRequestProperty("x-device-token", new Prefs(ctx).deviceToken());
            conn.setFixedLengthStreamingMode(payload.length);
            OutputStream os = conn.getOutputStream();
            os.write(payload);
            os.flush();
            os.close();
            int code = conn.getResponseCode();
            String text = readAll(code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream());
            if (code >= 200 && code < 300) return null;
            return "HTTP " + code + ": " + trim(text);
        } catch (Throwable t) {
            return String.valueOf(t.getMessage() == null ? t.toString() : t.getMessage());
        } finally {
            try { if (conn != null) conn.disconnect(); } catch (Throwable t) { }
        }
    }

    /** بيتأكد إن سيرفر الإرسال بيرد. null معناها تمام. */
    public static String ping(Context ctx) {
        String endpoint = new Prefs(ctx).endpoint();
        if (endpoint == null || endpoint.length() == 0 || endpoint.startsWith("__")) return "مفيش عنوان سيرفر مضبوط";
        if (!endpoint.toLowerCase(java.util.Locale.US).startsWith("https://")) return "عنوان السيرفر لازم يكون https";
        HttpURLConnection conn = null;
        try {
            URL url = new URL(endpoint);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(15000);
            conn.setRequestMethod("GET");
            int code = conn.getResponseCode();
            String text = readAll(code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream());
            if (code >= 200 && code < 300) return null;
            return "HTTP " + code + ": " + trim(text);
        } catch (Throwable t) {
            return String.valueOf(t.getMessage() == null ? t.toString() : t.getMessage());
        } finally {
            try { if (conn != null) conn.disconnect(); } catch (Throwable t) { }
        }
    }

    /** Stores a big video on the Worker and returns a download link, or null. */
    private static String uploadLarge(Context ctx, String endpoint, byte[] bytes, String name) {
        HttpURLConnection conn = null;
        try {
            JSONObject body = new JSONObject();
            body.put("name", name);
            body.put("content", Base64.encodeToString(bytes, Base64.NO_WRAP));
            byte[] payload = body.toString().getBytes("UTF-8");
            String base = endpoint.endsWith("/") ? endpoint.substring(0, endpoint.length() - 1) : endpoint;
            URL url = new URL(base + "/video");
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(20000);
            conn.setReadTimeout(180000);
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            conn.setRequestProperty("x-device-token", new Prefs(ctx).deviceToken());
            conn.setFixedLengthStreamingMode(payload.length);
            OutputStream os = conn.getOutputStream();
            os.write(payload);
            os.flush();
            os.close();
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) return null;
            String text = readAll(conn.getInputStream());
            JSONObject out = new JSONObject(text);
            return out.optBoolean("ok") ? out.optString("url", null) : null;
        } catch (Throwable t) {
            return null;
        } finally {
            try { if (conn != null) conn.disconnect(); } catch (Throwable t) { }
        }
    }

    private static byte[] readFile(String path) {
        try {
            File f = new File(path);
            if (!f.exists()) return null;
            byte[] buf = new byte[(int) f.length()];
            FileInputStream in = new FileInputStream(f);
            int off = 0;
            while (off < buf.length) {
                int n = in.read(buf, off, buf.length - off);
                if (n <= 0) break;
                off += n;
            }
            in.close();
            return buf;
        } catch (Throwable t) {
            return null;
        }
    }

    private static String readAll(InputStream is) {
        if (is == null) return "";
        try {
            BufferedReader r = new BufferedReader(new InputStreamReader(is, "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
            r.close();
            return sb.toString();
        } catch (Throwable t) {
            return "";
        }
    }

    private static String trim(String s) {
        if (s == null) return "";
        return s.length() > 200 ? s.substring(0, 200) : s;
    }
}
