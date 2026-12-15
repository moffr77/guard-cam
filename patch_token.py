import sys

def patch(p, pairs):
    s = open(p, encoding='utf-8').read()
    for a, b in pairs:
        if a not in s:
            print("MISS", p, a[:80]); sys.exit(1)
        s = s.replace(a, b, 1)
    open(p, 'w', encoding='utf-8').write(s)
    print("ok", p)

# ---------- Uploader: مصدر واحد للحقيقة + رسائل عربية واضحة
patch('Uploader.java', [
("""    /** تأكيد الكود: التوكن بيتقفل على الإيميل. null معناها تمام. */
    public static String verify(Context ctx, String code) {
        return postJson(ctx, "/verify", "{\\"code\\":\\"" + clean(code) + "\\"}");
    }""",
 """    /**
     * تأكيد الكود: التوكن بيتقفل على الإيميل اللي السيرفر رجّعه.
     * بيرجّع [الخطأ, الإيميل] — الخطأ null معناها تمام.
     */
    public static String[] verify(Context ctx, String code) {
        String[] body = new String[1];
        String err = postJson(ctx, "/verify", "{\\"code\\":\\"" + clean(code) + "\\"}", body);
        if (err != null) return new String[] { human(err), "" };
        String email = "";
        try {
            JSONObject o = new JSONObject(body[0] == null ? "{}" : body[0]);
            email = o.optString("email", "");
        } catch (Throwable t) { }
        if (email.length() == 0) return new String[] { "السيرفر مارجّعش الإيميل", "" };
        // مصدر واحد للحقيقة: الإرسال يروح على نفس الإيميل اللي التوكن اتقفل عليه
        Prefs p = new Prefs(ctx);
        p.setEmail(email);
        p.setTokenEmail(email);
        p.setTokenVerified(true);
        return new String[] { null, email };
    }

    /** بيحوّل أخطاء السيرفر لنص عربي مفهوم للمستخدم. */
    public static String human(String serverError) {
        if (serverError == null) return "";
        String e = serverError;
        if (e.contains("bound to a different email")) return "الإيميل اتغير — أكّد الكود تاني من الإعدادات";
        if (e.contains("no pending code")) return "مفيش كود شغّال — دوس «ابعت الكود تاني»";
        if (e.contains("wrong code")) return "الكود غلط — جرّب تاني";
        if (e.contains("invalid code format")) return "الكود لازم ٦ أرقام";
        if (e.contains("too many")) return "محاولات كتير — استنى شوية وجرّب تاني";
        if (e.contains("invalid email") || e.contains("invalid recipient")) return "الإيميل مش صحيح";
        return e;
    }"""),

("""    private static String postJson(Context ctx, String path, String jsonBody) {""",
 """    private static String postJson(Context ctx, String path, String jsonBody) {
        return postJson(ctx, path, jsonBody, null);
    }

    private static String postJson(Context ctx, String path, String jsonBody, String[] outBody) {"""),

("""            int code = conn.getResponseCode();
            String text = readAll(code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream());
            if (code >= 200 && code < 300) return null;
            return "HTTP " + code + ": " + trim(text);""",
 """            int code = conn.getResponseCode();
            String text = readAll(code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream());
            if (code >= 200 && code < 300) {
                if (outBody != null) outBody[0] = text;
                return null;
            }
            return "HTTP " + code + ": " + trim(text);"""),

# 403 توكن متقفل على إيميل تاني → نعلّم إن الإيميل محتاج تأكيد ونرجّع رسالة عربية
("""            int code = conn.getResponseCode();
            InputStream is = code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream();
            String text = readAll(is);
            if (code >= 200 && code < 300) return null;
            return "HTTP " + code + ": " + trim(text);""",
 """            int code = conn.getResponseCode();
            InputStream is = code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream();
            String text = readAll(is);
            if (code >= 200 && code < 300) return null;
            if (code == 403 && text.contains("bound to a different email")) {
                try { new Prefs(ctx).setTokenVerified(false); } catch (Throwable t) { }
                return human("bound to a different email");
            }
            return "HTTP " + code + ": " + trim(text);"""),
])

# ---------- Prefs: خطأ الوسائط الأخير (للتشخيص)
patch('Prefs.java', [
("""    public String autoCheckJson() { return sp.getString("autoCheckJson", ""); }""",
 """    /** آخر خطأ حصل في تشغيل الكاميرا/المايك/الفيديو — بيظهر في فحص شامل. */
    public String mediaError() { return sp.getString("mediaError", ""); }
    public void setMediaError(String v) { sp.edit().putString("mediaError", v == null ? "" : v).apply(); }

    public String autoCheckJson() { return sp.getString("autoCheckJson", ""); }"""),
])
