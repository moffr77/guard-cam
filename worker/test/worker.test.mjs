/**
 * اختبارات الـWorker: بتشغّل نفس الكود بمخزن KV وهمي وبريد وهمي،
 * وبتتأكد من قواعد الأمان (التوكن، تقييد الإيميل، الحدود، التكرار).
 * التشغيل: node test/worker.test.mjs
 */
import assert from "node:assert/strict";

const store = new Map();
const kv = {
  async get(k) { return store.has(k) ? store.get(k) : null; },
  async put(k, v) { store.set(k, v); },
  async delete(k) { store.delete(k); },
};

const sent = [];
globalThis.fetch = async (url, init) => {
  sent.push({ url: String(url), body: init && init.body ? JSON.parse(init.body) : null });
  return new Response(JSON.stringify({ ok: true }), { status: 200, headers: { "content-type": "application/json" } });
};

const mod = await import("../src/index.js");
const worker = mod.default;

const env = { VIDEOS: kv, APPS_SCRIPT_URL: "https://example.invalid/apps", ALLOWED_TO: "" };

function req(path, { method = "POST", body, token, ip = "1.2.3.4", headers = {} } = {}) {
  const h = Object.assign({ "content-type": "application/json", "cf-connecting-ip": ip }, headers);
  if (token) h["x-device-token"] = token;
  return new Request("https://w.dev" + path, {
    method,
    headers: h,
    body: body === undefined ? undefined : JSON.stringify(body),
  });
}

let pass = 0;
async function test(name, fn) {
  try {
    await fn();
    console.log("✓ " + name);
    pass++;
  } catch (e) {
    console.log("✗ " + name + " → " + e.message);
    process.exitCode = 1;
  }
}

const TOKEN = "a".repeat(32);
const TOKEN2 = "b".repeat(32);

await test("health", async () => {
  const r = await worker.fetch(req("/", { method: "GET" }), env);
  assert.equal(r.status, 200);
  assert.equal((await r.json()).ok, true);
});

await test("register rejects bad email", async () => {
  const r = await worker.fetch(req("/register", { token: TOKEN, body: { email: "nope" } }), env);
  assert.equal(r.status, 400);
});

await test("register sends a code to the email", async () => {
  sent.length = 0;
  const r = await worker.fetch(req("/register", { token: TOKEN, body: { email: "User@Example.com" } }), env);
  assert.equal(r.status, 200);
  assert.equal(sent.length, 1);
  assert.equal(sent[0].body.to, "user@example.com");
  assert.match(sent[0].body.html, /[0-9]{6}/);
  const pend = JSON.parse(store.get("pend:" + TOKEN));
  assert.equal(pend.email, "user@example.com");
});

await test("verify rejects a wrong code", async () => {
  const r = await worker.fetch(req("/verify", { token: TOKEN, body: { code: "000000" } }), env);
  assert.equal(r.status, 403);
});

await test("verify binds the token to the email", async () => {
  const code = JSON.parse(store.get("pend:" + TOKEN)).code;
  const r = await worker.fetch(req("/verify", { token: TOKEN, body: { code } }), env);
  assert.equal(r.status, 200);
  assert.equal(store.get("dev:" + TOKEN), "user@example.com");
  assert.equal(store.get("pend:" + TOKEN), undefined);
});

await test("bound token can send to its own email", async () => {
  const r = await worker.fetch(req("/", { token: TOKEN, body: { to: "user@example.com", id: "e1", kind: "unlock" } }), env);
  assert.equal(r.status, 200);
  assert.equal((await r.json()).ok, true);
});

await test("bound token CANNOT send to another email", async () => {
  const r = await worker.fetch(req("/", { token: TOKEN, body: { to: "victim@example.org", id: "e2" } }), env);
  assert.equal(r.status, 403);
  assert.match((await r.json()).error, /bound to a different email/);
});

await test("legacy request without a token still works (old installed apps)", async () => {
  const r = await worker.fetch(req("/", { body: { to: "legacy@example.net", id: "e3" } }), env);
  assert.equal(r.status, 200);
});

await test("unverified token falls back to legacy rules", async () => {
  const r = await worker.fetch(req("/", { token: TOKEN2, body: { to: "someone@example.net", id: "e4" } }), env);
  assert.equal(r.status, 200);
});

await test("duplicate event id is not mailed twice", async () => {
  sent.length = 0;
  await worker.fetch(req("/", { token: TOKEN, body: { to: "user@example.com", id: "dup1" } }), env);
  const r2 = await worker.fetch(req("/", { token: TOKEN, body: { to: "user@example.com", id: "dup1" } }), env);
  assert.equal((await r2.json()).duplicate, true);
  assert.equal(sent.length, 1);
});

await test("per-recipient hourly limit kicks in", async () => {
  let last = 200;
  for (let i = 0; i < 20; i++) {
    const r = await worker.fetch(req("/", { ip: "9.9.9." + i, body: { to: "cap@example.com", id: "cap" + i } }), env);
    last = r.status;
    if (last === 429) break;
  }
  assert.equal(last, 429);
});

await test("invalid email is rejected", async () => {
  const r = await worker.fetch(req("/", { body: { to: "bad", id: "bad1" } }), env);
  assert.equal(r.status, 400);
});

await test("ALLOWED_TO can be re-enabled explicitly", async () => {
  const env2 = Object.assign({}, env, { ALLOWED_TO: "only@example.com" });
  const ok = await worker.fetch(req("/", { body: { to: "only@example.com", id: "allow1" } }), env2);
  assert.equal(ok.status, 200);
  const bad = await worker.fetch(req("/", { body: { to: "other@example.com", id: "allow2" } }), env2);
  assert.equal(bad.status, 403);
});

await test("video upload requires a sane id and caps size", async () => {
  const big = "A".repeat(9 * 1024 * 1024);
  const r = await worker.fetch(req("/video", { body: { name: "clip.mp4", content: big } }), env);
  assert.equal(r.status, 413);
});


await test("same event with new media is NOT deduped (video arrives later)", async () => {
  sent.length = 0;
  const photoOnly = { to: "user@example.com", id: "ev-media-1", photo: "A".repeat(300) };
  const withVideo = { to: "user@example.com", id: "ev-media-1", photo: "A".repeat(300), video: "B".repeat(300) };
  const r1 = await worker.fetch(req("/", { token: TOKEN, body: photoOnly }), env);
  assert.equal(r1.status, 200);
  const r2 = await worker.fetch(req("/", { token: TOKEN, body: withVideo }), env);
  assert.equal(r2.status, 200);
  assert.notEqual((await r2.json()).duplicate, true);
  assert.equal(sent.length, 2);
});

await test("diag upload stores the result and needs a token", async () => {
  const noTok = await worker.fetch(req("/diag", { body: { items: [] } }), env);
  assert.equal(noTok.status, 400);
  const r = await worker.fetch(req("/diag", {
    token: TOKEN,
    body: { app: "2.5.4", items: [{ n: "الكاميرا", ok: true, d: "صورة 120 كيلو" }, { n: "البطارية", ok: false, d: "مش مفعّل" }] },
  }), env);
  assert.equal(r.status, 200);
  const stored = JSON.parse(store.get("diag:" + TOKEN));
  assert.equal(stored.items.length, 2);
  assert.equal(stored.items[1].ok, false);
  assert.equal(stored.items[1].n, "البطارية");
});

console.log("\n" + pass + " اختبار عدّى");
