/**
 * كاشف اللصوص — mail relay.
 * Receives one event from the app (photo / audio / video / location / kind)
 * and emails it to the address the user registered inside the app.
 * No secrets live in the app or in the repository: the mail API key is a Worker secret.
 */
const EMAIL_RE = /^[A-Za-z0-9._%+-]{1,64}@[A-Za-z0-9.-]{2,190}\.[A-Za-z]{2,}$/;
const hits = new Map();
const LIMIT_PER_HOUR = 30;          // لكل IP
const DAILY_MAIL_CAP = 90;          // حماية حصة جيميل اليومية
const VIDEO_PER_HOUR = 10;          // لكل IP
const DAILY_VIDEO_CAP = 60;
const MAX_BODY_BYTES = 12 * 1024 * 1024;
const DEFAULT_ALLOWED = ""; // فاضي = مفيش قايمة صارمة (الأمان بيجي من حدود الإرسال)

/* ===================== الأجهزة الموثوقة =====================
 * كل اللي بيتخزن: معرّفين اتنين للأجهزة + وقت الربط. مفيش صور ولا أدلة ولا
 * أي بيانات عن صاحب الجهاز التاني.
 * - كود ٦ أرقام، صلاحية ١٠ دقايق، استخدام واحد بس.
 * - ٥ محاولات دخول غلط كحد أقصى لكل جهاز كل ١٠ دقايق.
 * - أقصى ٥ أجهزة مرتبطة لكل جهاز.
 */
const PAIR_TTL_DEFAULT = 600;    // ١٠ دقايق
const pairTtl = (env) => {
  const v = parseInt((env && env.PAIR_TTL) || "", 10);
  return Number.isFinite(v) && v >= 1 ? v : PAIR_TTL_DEFAULT;
};
const PAIR_MAX_TRIES = 5;
const PAIR_MAX_DEVICES = 5;

function sixDigits() {
  const n = crypto.getRandomValues(new Uint32Array(1))[0] % 1000000;
  return String(n).padStart(6, "0");
}

function cleanName(v) {
  let n = String(v || "").replace(/[\u0000-\u001f\u007f]/g, "").trim();
  if (n.length > 40) n = n.substring(0, 40);
  return n;
}

function cleanToken(v) {
  const t = String(v || "").trim();
  if (t.length < 8 || t.length > 128) return "";
  return t;
}

async function pairNew(request, env) {
  if (!env.VIDEOS) return json({ ok: false, error: "kv missing" }, 500);
  let body;
  try { body = await request.json(); } catch (e) { return json({ ok: false, error: "bad json" }, 400); }
  const token = cleanToken(body.token);
  if (!token) return json({ ok: false, error: "token required" }, 400);
  // حد أقصى للأكواد: ٥ في الساعة لكل جهاز
  const rlKey = `pair:rl:${token}`;
  const made = parseInt((await env.VIDEOS.get(rlKey)) || "0", 10) || 0;
  if (made >= PAIR_MAX_TRIES) return json({ ok: false, error: "too many codes" }, 429);
  await env.VIDEOS.put(rlKey, String(made + 1), { expirationTtl: 3600 });

  let code = sixDigits();
  for (let i = 0; i < 5; i++) {
    const exists = await env.VIDEOS.get(`pair:code:${code}`);
    if (!exists) break;
    code = sixDigits();
  }
  const name = cleanName(body.name);
  await env.VIDEOS.put(`pair:code:${code}`, JSON.stringify({ a: token, name: name, ts: Date.now() }),
    { expirationTtl: pairTtl(env) });
  return json({ ok: true, code: code, expiresIn: pairTtl(env) }, 200);
}

async function pairJoin(request, env) {
  if (!env.VIDEOS) return json({ ok: false, error: "kv missing" }, 500);
  let body;
  try { body = await request.json(); } catch (e) { return json({ ok: false, error: "bad json" }, 400); }
  const token = cleanToken(body.token);
  const code = String(body.code || "").replace(/\D/g, "");
  if (!token) return json({ ok: false, error: "token required" }, 400);
  if (code.length !== 6) return json({ ok: false, error: "bad code" }, 400);

  const triesKey = `pair:tries:${token}`;
  const tries = parseInt((await env.VIDEOS.get(triesKey)) || "0", 10) || 0;
  if (tries >= PAIR_MAX_TRIES) return json({ ok: false, error: "too many attempts" }, 429);

  const raw = await env.VIDEOS.get(`pair:code:${code}`);
  if (!raw) {
    await env.VIDEOS.put(triesKey, String(tries + 1), { expirationTtl: pairTtl(env) });
    return json({ ok: false, error: "code expired or used", left: PAIR_MAX_TRIES - tries - 1 }, 404);
  }
  let rec;
  try { rec = JSON.parse(raw); } catch (e) { rec = null; }
  if (!rec || !rec.a) return json({ ok: false, error: "code expired or used" }, 404);
  if (rec.a === token) return json({ ok: false, error: "same device" }, 400);

  const other = rec.a;
  const joinerName = cleanName(body.name);
  const ownerName = cleanName(rec.name);
  const mine = await readLinks(env, token);
  const theirs = await readLinks(env, other);
  if (mine.length >= PAIR_MAX_DEVICES || theirs.length >= PAIR_MAX_DEVICES) {
    return json({ ok: false, error: "device limit" }, 409);
  }
  // mine = قايمة اللي داخل بالكود (token) وفيه بيتسجل اسم صاحب الكود (other)
  // theirs = قايمة صاحب الكود وفيه بيتسجل اسم اللي دخل
  const mineEntry = mine.find((d) => d.id === other);
  if (mineEntry) { if (ownerName) mineEntry.name = ownerName; }
  else mine.push({ id: other, name: ownerName, ts: Date.now() });
  const theirsEntry = theirs.find((d) => d.id === token);
  if (theirsEntry) { if (joinerName) theirsEntry.name = joinerName; }
  else theirs.push({ id: token, name: joinerName, ts: Date.now() });
  await writeLinks(env, token, mine);
  await writeLinks(env, other, theirs);

  await env.VIDEOS.delete(`pair:code:${code}`);   // استخدام واحد
  await env.VIDEOS.delete(triesKey);
  return json({ ok: true, devices: mine.length }, 200);
}

async function readLinks(env, token) {
  try {
    const raw = await env.VIDEOS.get(`pair:link:${token}`);
    const arr = raw ? JSON.parse(raw) : [];
    return Array.isArray(arr) ? arr.filter((d) => d && typeof d.id === "string").slice(0, PAIR_MAX_DEVICES) : [];
  } catch (e) { return []; }
}

async function writeLinks(env, token, list) {
  await env.VIDEOS.put(`pair:link:${token}`, JSON.stringify(list.slice(0, PAIR_MAX_DEVICES)));
}

async function pairList(request, env) {
  if (!env.VIDEOS) return json({ ok: false, error: "kv missing" }, 500);
  const token = cleanToken(new URL(request.url).searchParams.get("token"));
  if (!token) return json({ ok: false, error: "token required" }, 400);
  const list = await readLinks(env, token);
  return json({ ok: true, devices: list.map((d) => ({ id: d.id, name: d.name || "", ts: d.ts })) }, 200);
}

/* إشارة حدث للأجهزة المرتبطة: نوع الحدث ووقته بس — مفيش صور ولا محتوى. */
const PING_TTL = 3600;
const PING_MAX = 5;

async function pairNotify(request, env) {
  if (!env.VIDEOS) return json({ ok: false, error: "kv missing" }, 500);
  let body;
  try { body = await request.json(); } catch (e) { return json({ ok: false, error: "bad json" }, 400); }
  const token = cleanToken(body.token);
  const kind = cleanName(body.kind).substring(0, 24) || "event";
  if (!token) return json({ ok: false, error: "token required" }, 400);

  const links = await readLinks(env, token);
  if (links.length === 0) return json({ ok: true, delivered: 0 }, 200);

  // حد بسيط: ٢٠ إشارة في الساعة لكل جهاز
  const rlKey = `ping:rl:${token}`;
  const sent = parseInt((await env.VIDEOS.get(rlKey)) || "0", 10) || 0;
  if (sent >= 20) return json({ ok: false, error: "too many events" }, 429);
  await env.VIDEOS.put(rlKey, String(sent + 1), { expirationTtl: 3600 });

  let delivered = 0;
  for (const d of links) {
    const key = `ping:${d.id}`;
    let list = [];
    try {
      const raw = await env.VIDEOS.get(key);
      const parsed = raw ? JSON.parse(raw) : [];
      if (Array.isArray(parsed)) list = parsed;
    } catch (e) { list = []; }
    list.push({ kind: kind, ts: Date.now() });
    if (list.length > PING_MAX) list = list.slice(list.length - PING_MAX);
    await env.VIDEOS.put(key, JSON.stringify(list), { expirationTtl: PING_TTL });
    delivered++;
  }
  return json({ ok: true, delivered: delivered }, 200);
}

async function pairPings(request, env) {
  if (!env.VIDEOS) return json({ ok: false, error: "kv missing" }, 500);
  const token = cleanToken(new URL(request.url).searchParams.get("token"));
  if (!token) return json({ ok: false, error: "token required" }, 400);
  const key = `ping:${token}`;
  let list = [];
  try {
    const raw = await env.VIDEOS.get(key);
    const parsed = raw ? JSON.parse(raw) : [];
    if (Array.isArray(parsed)) list = parsed;
  } catch (e) { list = []; }
  if (list.length > 0) { try { await env.VIDEOS.delete(key); } catch (e) { } }   // تتقرا مرة واحدة
  return json({ ok: true, pings: list.map((p) => ({ kind: String(p.kind || ""), ts: p.ts || 0 })) }, 200);
}

async function pairRename(request, env) {
  if (!env.VIDEOS) return json({ ok: false, error: "kv missing" }, 500);
  let body;
  try { body = await request.json(); } catch (e) { return json({ ok: false, error: "bad json" }, 400); }
  const token = cleanToken(body.token);
  const id = cleanToken(body.id);
  const name = cleanName(body.name);
  if (!token || !id) return json({ ok: false, error: "token and id required" }, 400);
  if (!name) return json({ ok: false, error: "name required" }, 400);
  const mine = await readLinks(env, token);
  let found = false;
  for (const d of mine) if (d.id === id) { d.name = name; found = true; }
  if (!found) return json({ ok: false, error: "not linked" }, 404);
  await writeLinks(env, token, mine);
  return json({ ok: true, devices: mine.length }, 200);
}

async function pairRemove(request, env) {
  if (!env.VIDEOS) return json({ ok: false, error: "kv missing" }, 500);
  let body;
  try { body = await request.json(); } catch (e) { return json({ ok: false, error: "bad json" }, 400); }
  const token = cleanToken(body.token);
  const id = cleanToken(body.id);
  if (!token || !id) return json({ ok: false, error: "token and id required" }, 400);
  const mine = (await readLinks(env, token)).filter((d) => d.id !== id);
  const theirs = (await readLinks(env, id)).filter((d) => d.id !== token);
  await writeLinks(env, token, mine);
  await writeLinks(env, id, theirs);
  return json({ ok: true, devices: mine.length }, 200);
}

export default {
  async fetch(request, env) {
    const path = new URL(request.url).pathname;

    if (request.method === "GET" && path.startsWith("/v/")) {
      return serveVideo(path.substring(3), env);
    }
    if (request.method === "POST" && path === "/video") {
      return uploadVideo(request, env);
    }
    if (request.method === "POST" && path === "/register") {
      return registerDevice(request, env);
    }
    if (request.method === "POST" && path === "/verify") {
      return verifyDevice(request, env);
    }
    if (request.method === "POST" && path === "/diag") {
      return storeDiag(request, env);
    }
    if (request.method === "GET" && path === "/preview") {
      const sample = {
        kind: "unlock", time: Date.now(), battery: 34, wifi: "اتصال واي فاي",
        address: "شارع الجمهورية، المنصورة", note: "محاولة فتح بكلمة سر غلط ٣ مرات",
        lat: 31.0379, lon: 31.3815, smsFallback: false,
      };
      return new Response(htmlFor("unlock", sample, 2, ""),
        { status: 200, headers: { "content-type": "text/html; charset=utf-8" } });
    }
    if (request.method === "GET" && path === "/whoami") {
      return whoami(request, env);
    }
    if (request.method === "POST" && path === "/pair/new") {
      return pairNew(request, env);
    }
    if (request.method === "POST" && path === "/pair/join") {
      return pairJoin(request, env);
    }
    if (request.method === "GET" && path === "/pair/list") {
      return pairList(request, env);
    }
    if (request.method === "POST" && path === "/pair/notify") {
      return pairNotify(request, env);
    }
    if (request.method === "GET" && path === "/pair/pings") {
      return pairPings(request, env);
    }
    if (request.method === "POST" && path === "/pair/rename") {
      return pairRename(request, env);
    }
    if (request.method === "POST" && path === "/pair/remove") {
      return pairRemove(request, env);
    }
    if (request.method === "GET") return json({ ok: true, service: "kashef-ellosoos-mail", v: "token-4-pair", path: path }, 200);
    if (request.method !== "POST") return json({ ok: false, error: "method not allowed" }, 405);

    const ip = request.headers.get("cf-connecting-ip") || "unknown";
    if (!allow(ip)) return json({ ok: false, error: "too many requests" }, 429);
    const clen = parseInt(request.headers.get("content-length") || "0", 10) || 0;
    if (clen > MAX_BODY_BYTES) return json({ ok: false, error: "payload too large" }, 413);
    if (!(await allowKV(env, "mail", ip, LIMIT_PER_HOUR))) {
      return json({ ok: false, error: "too many requests (hour)" }, 429);
    }

    let data;
    try {
      data = await request.json();
    } catch (e) {
      return json({ ok: false, error: "bad json" }, 400);
    }

    const to = typeof data.to === "string" ? data.to.trim().toLowerCase() : "";
    if (!to || !EMAIL_RE.test(to)) {
      return json({ ok: false, error: "invalid recipient email" }, 400);
    }
    // التوكن: لو الجهاز متحقق، مسموح يبعت لإيميله هو بس
    const token = deviceToken(request);
    const bound = await boundEmail(env, token);
    if (bound && bound !== to) {
      await remember(env, "rej:" + to);
      return json({ ok: false, error: "device token is bound to a different email" }, 403);
    }
    // قايمة اختيارية لصاحب التطبيق (لو ظبّطها)
    const allowed = allowedRecipients(env);
    if (allowed.length > 0 && allowed.indexOf(to) === -1) {
      await remember(env, "rej:" + to);
      return json({ ok: false, error: "recipient not registered for this app" }, 403);
    }
    // حد لكل مستلم على حدة، عشان محدش يستخدم السيرفر كـrelay لبعت رسايل كتير
    if (!(await allowKV(env, "to-h:" + to, "all", 12))) {
      return json({ ok: false, error: "too many messages to this recipient (hour)" }, 429);
    }
    if (!(await underDailyCap(env, "to-d:" + to, 30))) {
      return json({ ok: false, error: "too many messages to this recipient (day)" }, 429);
    }
    // معاينة شكل الإيميل من غير إرسال: نفس الـHTML اللي بيتبعت بالظبط.
    if (data.dry === true) {
      let n = 0;
      if (typeof data.photo === "string" && data.photo.length > 100) n++;
      if (typeof data.photoBack === "string" && data.photoBack.length > 100) n++;
      if (typeof data.audio === "string" && data.audio.length > 100) n++;
      if (typeof data.video === "string" && data.video.length > 100) n++;
      const dryUrl = typeof data.videoUrl === "string" && /^https:\/\//.test(data.videoUrl) ? data.videoUrl : "";
      const dryKind = typeof data.kind === "string" ? data.kind.slice(0, 40) : "unlock";
      return new Response(htmlFor(dryKind, data, n, dryUrl),
        { status: 200, headers: { "content-type": "text/html; charset=utf-8" } });
    }

    await remember(env, "to:" + to);
    if (!(await underDailyCap(env, "mail", DAILY_MAIL_CAP))) {
      return json({ ok: false, error: "daily mail cap reached" }, 429);
    }


    const kind = typeof data.kind === "string" ? data.kind.slice(0, 40) : "unlock";
    if (typeof data.note === "string" && data.note.length > 600) data.note = data.note.slice(0, 600);
    const attachments = [];
    if (typeof data.photo === "string" && data.photo.length > 100) {
      attachments.push({ name: `photo-${stamp(data.time)}.jpg`, content: data.photo });
    }
    if (typeof data.photoBack === "string" && data.photoBack.length > 100) {
      attachments.push({ name: `photo-back-${stamp(data.time)}.jpg`, content: data.photoBack });
    }
    if (typeof data.audio === "string" && data.audio.length > 100) {
      attachments.push({ name: `voice-${stamp(data.time)}.m4a`, content: data.audio });
    }
    if (typeof data.video === "string" && data.video.length > 100) {
      attachments.push({ name: `clip-${stamp(data.time)}.mp4`, content: data.video });
    }
    const videoUrl = typeof data.videoUrl === "string" && /^https:\/\//.test(data.videoUrl) ? data.videoUrl : "";

    const subject = subjectFor(kind, data.time);
    const html = htmlFor(kind, data, attachments.length, videoUrl);

    // منع تكرار نفس الحدث (نفس الـid + نفس الوسائط) لو التطبيق حاول يبعته مرتين.
    // بنفرّق بين «حدث بصور» و«نفس الحدث بالفيديو» عشان الفيديو اللي بيخلص بعدين يوصل.
    const evId = typeof data.id === "string" ? data.id.slice(0, 64) : "";
    const evKey = evId ? evId + (attachments.length ? ":m" + attachments.length : ":n") : "";
    if (evKey && env.VIDEOS) {
      try {
        if (await env.VIDEOS.get(`seen:${evKey}`)) return json({ ok: true, duplicate: true }, 200);
      } catch (e) { }
    }

    const sent = await sendMail(env, to, subject, html, `${subject}\n${data.address || ""}`, attachments);
    if (!sent.ok) return json({ ok: false, error: sent.error }, 502);
    if (evKey && env.VIDEOS) {
      try { await env.VIDEOS.put(`seen:${evKey}`, "1", { expirationTtl: 3600 }); } catch (e) { }
    }
    return json({ ok: true, via: sent.via, id: sent.id || null }, 200);
  },
};

function allow(ip) {
  const now = Date.now();
  const arr = (hits.get(ip) || []).filter((t) => now - t < 3600000);
  if (arr.length >= LIMIT_PER_HOUR) {
    hits.set(ip, arr);
    return false;
  }
  arr.push(now);
  hits.set(ip, arr);
  if (hits.size > 5000) hits.clear();
  return true;
}

function deviceToken(request) {
  const t = request.headers.get("x-device-token") || "";
  return /^[a-f0-9]{16,64}$/i.test(t.trim()) ? t.trim().toLowerCase() : "";
}

async function boundEmail(env, token) {
  if (!token || !env.VIDEOS) return "";
  try {
    const v = await env.VIDEOS.get("dev:" + token);
    return v ? String(v).toLowerCase() : "";
  } catch (e) {
    return "";
  }
}

/** المستخدم بيسجّل إيميله: بنبعتله كود ٦ أرقام على نفس الإيميل. */
async function registerDevice(request, env) {
  const token = deviceToken(request);
  if (!token) return json({ ok: false, error: "missing device token" }, 400);
  const ip = request.headers.get("cf-connecting-ip") || "unknown";
  if (!(await allowKV(env, "reg", ip, 5))) return json({ ok: false, error: "too many registrations (hour)" }, 429);
  if (!(await allowKV(env, "reg-t:" + token, ip, 3))) return json({ ok: false, error: "too many registrations for this device" }, 429);

  let data;
  try { data = await request.json(); } catch (e) { return json({ ok: false, error: "bad json" }, 400); }
  const email = typeof data.email === "string" ? data.email.trim().toLowerCase() : "";
  if (!EMAIL_RE.test(email)) return json({ ok: false, error: "invalid email" }, 400);

  const code = String(Math.floor(100000 + Math.random() * 900000));
  try {
    await env.VIDEOS.put("pend:" + token, JSON.stringify({ email, code, ts: Date.now() }), { expirationTtl: 1800 });
  } catch (e) {
    return json({ ok: false, error: "storage error" }, 502);
  }

  const html = `<!doctype html><html dir="rtl" lang="ar"><body style="margin:0;background:#0a0a0a;padding:24px;font-family:Arial,sans-serif">
  <div style="max-width:520px;margin:0 auto;background:#151515;border:1px solid #2a2a2a;border-radius:16px;padding:20px;color:#f5f1e6">
    <h2 style="margin:0 0 6px;color:#e01b1b;font-size:20px">كاشف اللصوص</h2>
    <p style="margin:0 0 14px;color:#b0a4a4;font-size:13px">كود تأكيد الإيميل بتاعك</p>
    <p style="font-size:34px;font-weight:700;letter-spacing:8px;margin:8px 0 16px">${code}</p>
    <p style="margin:0;color:#b0a4a4;font-size:12px">اكتب الكود في التطبيق عشان الأحداث تتبعت على الإيميل ده. الكود صالح ٣٠ دقيقة. لو مش أنت اللي طلبته، تجاهل الرسالة.</p>
  </div></body></html>`;
  const sent = await sendMail(env, email, "كاشف اللصوص — كود تأكيد الإيميل", html, "كودك: " + code);
  if (!sent.ok) return json({ ok: false, error: "could not send code: " + (sent.error || "") }, 502);
  return json({ ok: true, sent: true }, 200);
}

/** تأكيد الكود: التوكن يتقفل على الإيميل ده. */
async function verifyDevice(request, env) {
  const token = deviceToken(request);
  if (!token) return json({ ok: false, error: "missing device token" }, 400);
  let data;
  try { data = await request.json(); } catch (e) { return json({ ok: false, error: "bad json" }, 400); }
  const code = typeof data.code === "string" ? data.code.trim() : String(data.code || "");
  if (!/^[0-9]{6}$/.test(code)) return json({ ok: false, error: "invalid code format" }, 400);

  let pend = null;
  try { pend = await env.VIDEOS.get("pend:" + token); } catch (e) { }
  if (!pend) return json({ ok: false, error: "no pending code for this device" }, 400);
  let p;
  try { p = JSON.parse(pend); } catch (e) { return json({ ok: false, error: "corrupt pending" }, 500); }
  if (String(p.code) !== code) return json({ ok: false, error: "wrong code" }, 403);

  try {
    await env.VIDEOS.put("dev:" + token, String(p.email).toLowerCase());
    await env.VIDEOS.put("email:" + String(p.email).toLowerCase(), token);
    await env.VIDEOS.delete("pend:" + token);
  } catch (e) {
    return json({ ok: false, error: "storage error" }, 502);
  }
  return json({ ok: true, email: p.email }, 200);
}

/** بيخزّن نتيجة الفحص التلقائي بتاع الجهاز عشان نقدر نراجعها. */
async function whoami(request, env) {
  const token = deviceToken(request);
  if (!token) return json({ ok: false, error: "missing device token" }, 400);
  const email = await boundEmail(env, token);
  if (!email) return json({ ok: false, error: "token not registered" }, 404);
  return json({ ok: true, email: email }, 200);
}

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

async function remember(env, key) {
  if (!env.VIDEOS) return;
  try { await env.VIDEOS.put(key, String(Date.now()), { expirationTtl: 60 * 60 * 24 * 30 }); } catch (e) { }
}

function allowedRecipients(env) {
  const raw = (env.ALLOWED_TO || DEFAULT_ALLOWED).split(",");
  return raw.map((s) => s.trim().toLowerCase()).filter(Boolean);
}

/** حد لكل IP في الساعة، متخزّن في KV عشان يفضل بين الـisolates. */
async function allowKV(env, bucket, ip, limit) {
  if (!env.VIDEOS) return true;
  try {
    const hour = new Date().toISOString().slice(0, 13);
    const key = `rl:${bucket}:${ip}:${hour}`;
    const cur = parseInt((await env.VIDEOS.get(key)) || "0", 10) || 0;
    if (cur >= limit) return false;
    await env.VIDEOS.put(key, String(cur + 1), { expirationTtl: 3600 });
    return true;
  } catch (e) {
    return true;
  }
}

/** سقف يومي إجمالي، عشان الحصة اليومية لجيميل ما تتعداش. */
async function underDailyCap(env, bucket, limit) {
  if (!env.VIDEOS) return true;
  try {
    const day = new Date().toISOString().slice(0, 10);
    const key = `cap:${bucket}:${day}`;
    const cur = parseInt((await env.VIDEOS.get(key)) || "0", 10) || 0;
    if (cur >= limit) return false;
    await env.VIDEOS.put(key, String(cur + 1), { expirationTtl: 90000 });
    return true;
  } catch (e) {
    return true;
  }
}

/** بيبعت إيميل عن طريق Apps Script (جيميل) أو Brevo أو Resend — اللي متظبط في الـsecrets. */
async function sendMail(env, to, subject, html, text, attachments) {
  const list = attachments || [];
  if (env.APPS_SCRIPT_URL) {
    const body = {
      to,
      subject,
      html,
      text: text || subject,
      attachments: list.map((a) => ({
        name: a.name,
        mimeType: a.name.endsWith(".jpg") ? "image/jpeg" : a.name.endsWith(".mp4") ? "video/mp4" : "audio/mp4",
        content: a.content,
      })),
    };
    let res;
    try {
      res = await fetch(env.APPS_SCRIPT_URL, {
        method: "POST",
        headers: { "content-type": "application/json" },
        body: JSON.stringify(body),
        redirect: "follow",
      });
    } catch (e) {
      return { ok: false, error: `gmail relay failed: ${e}` };
    }
    const txt = await res.text();
    const parsed = safeJson(txt);
    if (!res.ok || parsed.ok === false) {
      return { ok: false, error: `gmail relay ${res.status}: ${txt.slice(0, 300)}` };
    }
    return { ok: true, via: "gmail" };
  }

  const apiKey = env.BREVO_API_KEY || env.RESEND_API_KEY;
  if (!apiKey) return { ok: false, error: "mail api key missing" };

  if (env.BREVO_API_KEY) {
    const body = {
      sender: { email: env.MAIL_FROM || "moffr77@gmail.com", name: env.MAIL_FROM_NAME || "كاشف اللصوص" },
      to: [{ email: to }],
      subject,
      htmlContent: html,
    };
    if (list.length) body.attachment = list;
    let res;
    try {
      res = await fetch("https://api.brevo.com/v3/smtp/email", {
        method: "POST",
        headers: { "api-key": apiKey, "content-type": "application/json", accept: "application/json" },
        body: JSON.stringify(body),
      });
    } catch (e) {
      return { ok: false, error: `brevo request failed: ${e}` };
    }
    const txt = await res.text();
    if (!res.ok) return { ok: false, error: `brevo ${res.status}: ${txt.slice(0, 300)}` };
    return { ok: true, via: "brevo", id: safeJson(txt).messageId || null };
  }

  const payload = {
    from: env.MAIL_FROM_RESEND || "onboarding@resend.dev",
    to: [to],
    subject,
    html,
    attachments: list.map((a) => ({ filename: a.name, content: a.content })),
  };
  if (!payload.attachments.length) delete payload.attachments;
  let res;
  try {
    res = await fetch("https://api.resend.com/emails", {
      method: "POST",
      headers: { Authorization: `Bearer ${apiKey}`, "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    });
  } catch (e) {
    return { ok: false, error: `resend request failed: ${e}` };
  }
  const txt = await res.text();
  if (!res.ok) return { ok: false, error: `resend ${res.status}: ${txt.slice(0, 300)}` };
  return { ok: true, via: "resend", id: safeJson(txt).id || null };
}

function subjectFor(kind, ms) {
  const when = formatTime(ms);
  if (kind === "sim") return `كاشف اللصوص — الشريحة اتغيرت (${when})`;
  if (kind === "motion") return `كاشف اللصوص — التليفون اتحرك (${when})`;
  if (kind === "charger") return `كاشف اللصوص — الشاحن اتفصل (${when})`;
  if (kind === "locate") return `كاشف اللصوص — موقع التليفون (${when})`;
  if (kind === "repeat") return `كاشف اللصوص — محاولات فتح متكررة (${when})`;
  if (kind === "shutdown") return `كاشف اللصوص — التليفون بيتقفل (${when})`;
  return `كاشف اللصوص — محاولة فتح خاطئة (${when})`;
}

function ar(n) {
  return String(n).replace(/[0-9]/g, (d) => "٠١٢٣٤٥٦٧٨٩"[Number(d)]);
}

function attachLine(n) {
  if (!n) return "";
  let count;
  if (n === 1) count = "مرفق واحد";
  else if (n === 2) count = "مرفقين";
  else if (n >= 3 && n <= 10) count = ar(n) + " مرفقات";
  else count = ar(n) + " مرفق";
  return "في " + count + " مع الرسالة (صورة الوجه + صورة المكان + الصوت/الفيديو).";
}

function htmlFor(kind, data, attachmentCount, videoUrl) {
  const when = formatTime(data.time);
  const place = data.address || (data.lat != null ? `${data.lat}, ${data.lon}` : "مكان غير معروف");
  const maps = data.lat != null ? `https://www.google.com/maps?q=${data.lat},${data.lon}` : "";
  const head = {
    sim: "الشريحة اتغيرت أو اتشالت",
    motion: "التليفون اتحرك وهو مقفول",
    charger: "الشاحن اتفصل",
    locate: "موقع التليفون دلوقتي",
    repeat: "فيه محاولات فتح متكررة",
    shutdown: "التليفون بيتقفل",
    battery: "البطارية على وشك النفاد — آخر موقع قبل الإغلاق",
    unlock: "محاولة فتح القفل بباسورد غلط",
  }[kind] || "تنبيه من كاشف اللصوص";

  const rows = [
    ["الوقت", when],
    ["المكان", place],
    ["الإحداثيات", data.lat != null ? `${data.lat}, ${data.lon}` : "غير متاحة"],
    ["الجهاز", `${data.device || ""} — أندرويد ${data.android ? ar(data.android) : ""}`],
  ];
  if (data.locSource) {
    const age = data.locAgeMin ? ` (قديم ${ar(data.locAgeMin)} دقيقة)` : "";
    rows.push(["مصدر الموقع", `${data.locSource}${age}`]);
  }
  if (data.network) rows.push(["الشبكة", data.network]);
  if (typeof data.battery === "number" && data.battery >= 0) rows.push(["البطارية", `${ar(data.battery)}%`]);
  if (data.wifi) rows.push(["واي فاي", data.wifi]);
  if (data.smsFallback) rows.push(["رسالة نصية", "اتبعت رسالة نصية كمان لرقم الأمان"]);
  if (data.note) rows.push(["ملاحظة", data.note]);

  return `<!doctype html><html dir="rtl" lang="ar"><body style="margin:0;background:#0a0a0a;padding:24px;font-family:Arial,Helvetica,sans-serif">
  <div style="max-width:560px;margin:0 auto;background:#151515;border:1px solid #2a2a2a;border-radius:16px;padding:20px">
    <h2 style="margin:0 0 4px;color:#d4af37;font-size:20px">كاشف اللصوص</h2>
    <p style="margin:0 0 16px;color:#a8a29a;font-size:13px">${esc(head)}</p>
    <table style="width:100%;border-collapse:collapse;color:#f5f1e6;font-size:14px">
      ${rows.map(([k, v]) => `<tr><td style="padding:6px 0;color:#a8a29a;width:90px">${esc(k)}</td><td style="padding:6px 0">${esc(v)}</td></tr>`).join("")}
    </table>
    ${maps ? `<p style="margin:14px 0 0"><a href="${maps}" style="color:#d4af37;font-size:13px">افتح المكان في خرائط جوجل</a></p>` : ""}
    ${attachmentCount ? `<p style="margin:10px 0 0;color:#a8a29a;font-size:12px">${attachLine(attachmentCount)}</p>` : ""}
    ${videoUrl ? `<p style="margin:10px 0 0"><a href="${videoUrl}" style="color:#d4af37;font-size:13px">تحميل فيديو المحاولة</a></p>` : ""}
    <p style="margin:16px 0 0;color:#6f6a63;font-size:11px">الرسالة دي جاية من تطبيق كاشف اللصوص على تليفونك.</p>
  </div>
</body></html>`;
}

function json(obj, status) {
  return new Response(JSON.stringify(obj), { status, headers: { "content-type": "application/json; charset=utf-8", "cache-control": "no-store" } });
}

function safeJson(text) {
  try { return JSON.parse(text); } catch (e) { return {}; }
}

function formatTime(ms) {
  const d = ms && typeof ms === "number" ? new Date(ms) : new Date();
  try {
    return d.toLocaleString("ar-EG", { timeZone: "Africa/Cairo", dateStyle: "medium", timeStyle: "medium" });
  } catch (e) {
    return d.toISOString();
  }
}

function stamp(ms) {
  const d = ms && typeof ms === "number" ? new Date(ms) : new Date();
  return d.toISOString().replace(/[:.]/g, "-");
}

function esc(s) {
  return String(s == null ? "" : s).replace(/[&<>"]/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;" }[c]));
}

async function uploadVideo(request, env) {
  if (!env.VIDEOS) return json({ ok: false, error: "video storage not configured" }, 500);
  const ip = request.headers.get("cf-connecting-ip") || "unknown";
  if (!allow(ip)) return json({ ok: false, error: "too many requests" }, 429);
  const clen = parseInt(request.headers.get("content-length") || "0", 10) || 0;
  if (clen > MAX_BODY_BYTES) return json({ ok: false, error: "payload too large" }, 413);
  if (!(await allowKV(env, "video", ip, VIDEO_PER_HOUR))) {
    return json({ ok: false, error: "too many requests (hour)" }, 429);
  }
  if (!(await underDailyCap(env, "video", DAILY_VIDEO_CAP))) {
    return json({ ok: false, error: "daily video cap reached" }, 429);
  }

  let data;
  try {
    data = await request.json();
  } catch (e) {
    return json({ ok: false, error: "bad json" }, 400);
  }
  const content = typeof data.content === "string" ? data.content : "";
  if (content.length < 100) return json({ ok: false, error: "empty video" }, 400);
  if (content.length > 8 * 1024 * 1024) return json({ ok: false, error: "video too large" }, 413);

  const id = randomId();
  const name = typeof data.name === "string" && data.name.length ? data.name.replace(/[^A-Za-z0-9._-]/g, "") : "clip.mp4";
  try {
    await env.VIDEOS.put("v:" + id, JSON.stringify({ name, content }), { expirationTtl: 60 * 60 * 24 * 30 });
  } catch (e) {
    return json({ ok: false, error: "store failed: " + e }, 502);
  }
  const base = new URL(request.url).origin;
  return json({ ok: true, url: `${base}/v/${id}` }, 200);
}

async function serveVideo(id, env) {
  if (!env.VIDEOS) return new Response("not configured", { status: 500 });
  if (!/^[a-z0-9]{16,40}$/.test(id)) return new Response("bad id", { status: 400 });
  const raw = await env.VIDEOS.get("v:" + id);
  if (!raw) return new Response("not found or expired", { status: 404 });
  let meta;
  try { meta = JSON.parse(raw); } catch (e) { return new Response("corrupt", { status: 500 }); }
  const bytes = base64ToBytes(meta.content);
  return new Response(bytes, {
    status: 200,
    headers: {
      "content-type": "video/mp4",
      "content-disposition": `attachment; filename="${meta.name || "clip.mp4"}"`,
      "cache-control": "private, max-age=0",
    },
  });
}

function base64ToBytes(b64) {
  const bin = atob(b64);
  const out = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
  return out;
}

function randomId() {
  const chars = "abcdefghijklmnopqrstuvwxyz0123456789";
  let s = "";
  const buf = new Uint8Array(24);
  crypto.getRandomValues(buf);
  for (let i = 0; i < buf.length; i++) s += chars[buf[i] % chars.length];
  return s;

}
