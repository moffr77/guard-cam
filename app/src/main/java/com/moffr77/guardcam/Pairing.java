package com.moffr77.guardcam;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

/**
 * عميل الأجهزة الموثوقة: بيكلم نفس الـWorker اللي بيبعت التنبيهات.
 * اللي بيتبادل: معرّفات الأجهزة بس — مفيش أي محتوى أدلة ولا صور.
 */
public final class Pairing {

    /** جهاز مرتبط زي ما بيجي من الخدمة. */
    public static final class Device {
        public String id = "";
        public String name = "";
        public long ts = 0L;

        /** الاسم اللي بيتعرض: الاسم اللي المستخدم كتبه أو موديل الجهاز، وإلا آخر ٤ حروف. */
        public String display() {
            if (name != null && name.trim().length() > 0) return name.trim();
            return "جهاز " + shortId();
        }

        /** آخر ٤ حروف من المعرّف — اللي بيتعرض للمستخدم. */
        public String shortId() {
            if (id == null) return "";
            return id.length() <= 4 ? id : id.substring(id.length() - 4);
        }
    }

    /** نتيجة أي عملية: نجاح/فشل + رسالة عربية جاهزة للعرض. */
    public static final class Result {
        public boolean ok = false;
        public String error = "";
        public String code = "";
        public int expiresIn = 0;
        public List<Device> devices = new ArrayList<Device>();
        public List<long[]> pings = new ArrayList<long[]>();   // [ts] لكل إشارة + النوع في kinds
        public List<String> kinds = new ArrayList<String>();
    }

    /** واجهة النقل — عشان نقدر نختبر الشاشة من غير شبكة. */
    public interface Transport {
        Result newCode(android.content.Context c, String token) throws Exception;
        Result join(android.content.Context c, String token, String code) throws Exception;
        Result list(android.content.Context c, String token) throws Exception;
        Result remove(android.content.Context c, String token, String id) throws Exception;
        Result rename(android.content.Context c, String token, String id, String name) throws Exception;
        Result notifyEvent(android.content.Context c, String token, String kind) throws Exception;
        Result pings(android.content.Context c, String token) throws Exception;
    }

    private static Transport transport = null;

    /** بيستخدمه الاختبار. null = الشبكة الحقيقية. */
    public static void setTransport(Transport t) { transport = t; }

    public static Transport transport() { return transport == null ? HTTP : transport; }

    /** بيرجع رسالة عربية مفهومة لكل خطأ من الخدمة. */
    public static String arabicError(String code, int status) {
        if ("code expired or used".equals(code)) return "الكود غلط أو انتهت صلاحيته — اطلب كود جديد من الجهاز التاني";
        if ("too many attempts".equals(code)) return "محاولات كتير غلط — استنى ١٠ دقايق وجرب تاني";
        if ("same device".equals(code)) return "ده نفس الجهاز — الكود لازم يتكتب على الجهاز التاني";
        if ("device limit".equals(code)) return "وصلت لحد ٥ أجهزة مرتبطة — الغي ربط جهاز الأول";
        if ("too many codes".equals(code)) return "عملت أكواد كتير في وقت قصير — استنى شوية";
        if ("bad code".equals(code)) return "الكود ٦ أرقام";
        if ("name required".equals(code)) return "اكتب اسم للجهاز الأول";
        if ("not linked".equals(code)) return "الجهاز ده مش مرتبط";
        if ("token required".equals(code)) return "الجهاز مش مسجل على الخدمة لسه";
        if (status == 429) return "محاولات كتير — استنى شوية وجرب تاني";
        return "مش قادر أكلم الخدمة دلوقتي — اتأكد من النت";
    }

    private static final Transport HTTP = new Transport() {
        public Result newCode(android.content.Context c, String token) throws Exception {
            return request(c, "/pair/new", "POST", "{\"token\":" + JSONObject.quote(token)
                    + ",\"name\":" + JSONObject.quote(android.os.Build.MODEL) + "}");
        }

        public Result join(android.content.Context c, String token, String code) throws Exception {
            return request(c, "/pair/join", "POST", "{\"token\":" + JSONObject.quote(token)
                    + ",\"code\":" + JSONObject.quote(code)
                    + ",\"name\":" + JSONObject.quote(android.os.Build.MODEL) + "}");
        }

        public Result list(android.content.Context c, String token) throws Exception {
            return request(c, "/pair/list?token=" + URLEncoder.encode(token, "UTF-8"), "GET", null);
        }

        public Result remove(android.content.Context c, String token, String id) throws Exception {
            return request(c, "/pair/remove", "POST", "{\"token\":" + JSONObject.quote(token)
                    + ",\"id\":" + JSONObject.quote(id) + "}");
        }

        public Result rename(android.content.Context c, String token, String id, String name) throws Exception {
            return request(c, "/pair/rename", "POST", "{\"token\":" + JSONObject.quote(token)
                    + ",\"id\":" + JSONObject.quote(id) + ",\"name\":" + JSONObject.quote(name) + "}");
        }

        public Result notifyEvent(android.content.Context c, String token, String kind) throws Exception {
            return request(c, "/pair/notify", "POST", "{\"token\":" + JSONObject.quote(token)
                    + ",\"kind\":" + JSONObject.quote(kind) + "}");
        }

        public Result pings(android.content.Context c, String token) throws Exception {
            return request(c, "/pair/pings?token=" + URLEncoder.encode(token, "UTF-8"), "GET", null);
        }
    };

    private static Result request(android.content.Context c, String path, String method, String body) throws Exception {
        Result r = new Result();
        String endpoint = new Prefs(c).endpoint();
        if (endpoint == null || endpoint.length() == 0 || endpoint.startsWith("__")
                || !endpoint.toLowerCase(java.util.Locale.US).startsWith("https://")) {
            r.error = "الخدمة مش مضبوطة على التطبيق";
            return r;
        }
        String base = endpoint.endsWith("/") ? endpoint.substring(0, endpoint.length() - 1) : endpoint;
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(base + path).openConnection();
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(20000);
            conn.setRequestMethod(method);
            if (body != null) {
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                byte[] payload = body.getBytes("UTF-8");
                conn.setFixedLengthStreamingMode(payload.length);
                OutputStream os = conn.getOutputStream();
                os.write(payload);
                os.flush();
                os.close();
            }
            int status = conn.getResponseCode();
            InputStream in = status >= 400 ? conn.getErrorStream() : conn.getInputStream();
            StringBuilder sb = new StringBuilder();
            if (in != null) {
                BufferedReader br = new BufferedReader(new InputStreamReader(in, "UTF-8"));
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
                br.close();
            }
            JSONObject o = sb.length() == 0 ? new JSONObject() : new JSONObject(sb.toString());
            r.ok = status >= 200 && status < 300 && o.optBoolean("ok", false);
            if (!r.ok) {
                r.error = arabicError(o.optString("error", ""), status);
                return r;
            }
            r.code = o.optString("code", "");
            r.expiresIn = o.optInt("expiresIn", 0);
            JSONArray pings = o.optJSONArray("pings");
            if (pings != null) {
                for (int i = 0; i < pings.length(); i++) {
                    JSONObject pg = pings.optJSONObject(i);
                    if (pg == null) continue;
                    r.pings.add(new long[] { pg.optLong("ts", 0L) });
                    r.kinds.add(pg.optString("kind", ""));
                }
            }
            JSONArray arr = o.optJSONArray("devices");
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject d = arr.optJSONObject(i);
                    if (d == null) continue;
                    Device dev = new Device();
                    dev.id = d.optString("id", "");
                    dev.name = d.optString("name", "");
                    dev.ts = d.optLong("ts", 0L);
                    if (dev.id.length() > 0) r.devices.add(dev);
                }
            }
            return r;
        } finally {
            if (conn != null) try { conn.disconnect(); } catch (Throwable t) { }
        }
    }
}
