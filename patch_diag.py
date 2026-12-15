import sys

def patch(p, pairs):
    s = open(p, encoding='utf-8').read()
    for a, b in pairs:
        if a not in s:
            print("MISS", p, a[:80]); sys.exit(1)
        s = s.replace(a, b, 1)
    open(p, 'w', encoding='utf-8').write(s)
    print("ok", p)

# ---------- Worker: مسار /diag + مفتاح التكرار بيميز وجود الوسائط
patch('worker/src/index.js', [
("""    if (request.method === "POST" && path === "/verify") {
      return verifyDevice(request, env);
    }""",
 """    if (request.method === "POST" && path === "/verify") {
      return verifyDevice(request, env);
    }
    if (request.method === "POST" && path === "/diag") {
      return storeDiag(request, env);
    }"""),

("""    // منع تكرار نفس الحدث (نفس الـid) لو التطبيق حاول يبعته مرتين
    const evId = typeof data.id === "string" ? data.id.slice(0, 64) : "";
    if (evId && env.VIDEOS) {
      try {
        if (await env.VIDEOS.get(`seen:${evId}`)) return json({ ok: true, duplicate: true }, 200);
      } catch (e) { }
    }""",
 """    // منع تكرار نفس الحدث (نفس الـid + نفس الوسائط) لو التطبيق حاول يبعته مرتين.
    // بنفرّق بين «حدث بصور» و«نفس الحدث بالفيديو» عشان الفيديو اللي بيخلص بعدين يوصل.
    const evId = typeof data.id === "string" ? data.id.slice(0, 64) : "";
    const evKey = evId ? evId + (attachments.length ? ":m" + attachments.length : ":n") : "";
    if (evKey && env.VIDEOS) {
      try {
        if (await env.VIDEOS.get(`seen:${evKey}`)) return json({ ok: true, duplicate: true }, 200);
      } catch (e) { }
    }"""),

("""    if (evId && env.VIDEOS) {
      try { await env.VIDEOS.put(`seen:${evId}`, "1", { expirationTtl: 3600 }); } catch (e) { }
    }""",
 """    if (evKey && env.VIDEOS) {
      try { await env.VIDEOS.put(`seen:${evKey}`, "1", { expirationTtl: 3600 }); } catch (e) { }
    }"""),

("""async function remember(env, key) {""",
 """/** بيخزّن نتيجة الفحص التلقائي بتاع الجهاز عشان نقدر نراجعها. */
async function storeDiag(request, env) {
  const token = deviceToken(request);
  if (!token) return json({ ok: false, error: "missing device token" }, 400);
  if (!(await allowKV(env, "diag", token, 6))) return json({ ok: false, error: "too many diag uploads" }, 429);
  let data;
  try { data = await request.json(); } catch (e) { return json({ ok: false, error: "bad json" }, 400); }
  const items = Array.isArray(data.items) ? data.items.slice(0, 40).map((it) => ({
    n: String((it && it.n) || "").slice(0, 60),
    ok: !!(it && it.ok),
    d: String((it && it.d) || "").slice(0, 160),
  })) : [];
  const rec = JSON.stringify({ at: Date.now(), app: String(data.app || "").slice(0, 20), items });
  try {
    await env.VIDEOS.put("diag:" + token, rec, { expirationTtl: 60 * 60 * 24 * 30 });
  } catch (e) {
    return json({ ok: false, error: "storage error" }, 502);
  }
  return json({ ok: true }, 200);
}

async function remember(env, key) {"""),
])

# ---------- Uploader: إرسال نتيجة الفحص للسيرفر
patch('app/src/main/java/com/moffr77/guardcam/Uploader.java', [
("""    /** بيتأكد إن سيرفر الإرسال بيرد. null معناها تمام. */""",
 """    /** بيبعت نتيجة الفحص التلقائي للسيرفر (عشان نقدر نراجعها من غير سكرين شوت). */
    public static void postDiag(Context ctx, java.util.List<AutoCheck.Item> items) {
        try {
            org.json.JSONArray arr = new org.json.JSONArray();
            for (int i = 0; i < items.size(); i++) {
                org.json.JSONObject o = new org.json.JSONObject();
                o.put("n", items.get(i).name);
                o.put("ok", items.get(i).ok);
                o.put("d", items.get(i).detail);
                arr.put(o);
            }
            org.json.JSONObject body = new org.json.JSONObject();
            body.put("app", Config.VERSION);
            body.put("items", arr);
            postJson(ctx, "/diag", body.toString());
        } catch (Throwable t) { }
    }

    /** بيتأكد إن سيرفر الإرسال بيرد. null معناها تمام. */"""),
])

# ---------- AutoCheck: يبعت النتيجة بعد ما يخلص
patch('app/src/main/java/com/moffr77/guardcam/AutoCheck.java', [
("""        save(ctx, out);
        return out;""",
 """        save(ctx, out);
        try { Uploader.postDiag(ctx, out); } catch (Throwable t) { }
        return out;"""),
])
