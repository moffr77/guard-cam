const RUN = Date.now().toString(36);
const BASE = process.env.BASE || "https://guardcam-pair-staging.moffr77.workers.dev";
const A = "devtoken-pa-" + RUN;
const B = "devtoken-pb-" + RUN;
const C = "devtoken-pc-" + RUN;
let pass = 0, fail = 0;
const ok = (n, c, x) => { if (c) { pass++; console.log("PASS", n); } else { fail++; console.log("FAIL", n, JSON.stringify(x)); } };
async function post(p, b) {
  const r = await fetch(BASE + p, { method: "POST", headers: { "content-type": "application/json" }, body: JSON.stringify(b) });
  return { status: r.status, body: await r.json().catch(() => null) };
}
async function get(p) {
  const r = await fetch(BASE + p);
  return { status: r.status, body: await r.json().catch(() => null) };
}

// ربط A و B
let r = await post("/pair/new", { token: A, name: "جهاز محمد" });
const code = r.body.code;
r = await post("/pair/join", { token: B, code, name: "تابلت البيت" });
ok("paired", r.status === 200, r.body);

// A بيسجل حدث → إشارة توصل B
r = await post("/pair/notify", { token: A, kind: "unlock" });
ok("notify delivered to 1 device", r.status === 200 && r.body.delivered === 1, r.body);

r = await get("/pair/pings?token=" + B);
ok("B got the ping", r.status === 200 && r.body.pings.length === 1 && r.body.pings[0].kind === "unlock", r.body);

// قراءة تانية = فاضي (تتقرا مرة واحدة)
r = await get("/pair/pings?token=" + B);
ok("ping is read once", r.status === 200 && r.body.pings.length === 0, r.body);

// A نفسها مش بتاخد إشارة
r = await get("/pair/pings?token=" + A);
ok("source device gets nothing", r.body.pings.length === 0, r.body);

// جهاز مش مرتبط مش بياخد حاجة
r = await post("/pair/notify", { token: C, kind: "unlock" });
ok("unlinked device notifies nobody", r.status === 200 && r.body.delivered === 0, r.body);

// مفيش محتوى في الإشارة غير النوع والوقت
r = await post("/pair/notify", { token: A, kind: "photo" });
r = await get("/pair/pings?token=" + B);
const p0 = r.body.pings[0];
ok("ping has only kind+ts", Object.keys(p0).sort().join(",") === "kind,ts", p0);

// حد ٥ إشارات
for (let i = 0; i < 8; i++) await post("/pair/notify", { token: A, kind: "unlock" });
r = await get("/pair/pings?token=" + B);
ok("capped at 5", r.body.pings.length <= 5, r.body.pings.length);

// إلغاء الربط بيوقف الإشارات
await post("/pair/remove", { token: A, id: B });
r = await post("/pair/notify", { token: A, kind: "unlock" });
ok("after unlink delivered 0", r.body.delivered === 0, r.body);

console.log(`\nRESULT pass=${pass} fail=${fail}`);
process.exit(fail === 0 ? 0 : 1);
