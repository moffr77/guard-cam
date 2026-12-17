// اختبار دورة الربط كاملة على الـWorker محليًا (miniflare عبر wrangler dev --local)
const RUN = Date.now().toString(36);
const BASE = process.env.BASE || "http://127.0.0.1:8799";
const A = "devtoken-a-" + RUN;
const B = "devtoken-b-" + RUN;
const C = "devtoken-c-" + RUN;
let pass = 0, fail = 0;
function ok(name, cond, extra) {
  if (cond) { pass++; console.log("PASS", name); }
  else { fail++; console.log("FAIL", name, extra === undefined ? "" : JSON.stringify(extra)); }
}
async function post(path, body) {
  const r = await fetch(BASE + path, { method: "POST", headers: { "content-type": "application/json" }, body: JSON.stringify(body) });
  let j = null; try { j = await r.json(); } catch (e) {}
  return { status: r.status, body: j };
}
async function get(path) {
  const r = await fetch(BASE + path);
  let j = null; try { j = await r.json(); } catch (e) {}
  return { status: r.status, body: j };
}

// 1) كود جديد
let r = await post("/pair/new", { token: A });
ok("new code returns 6 digits", r.status === 200 && /^\d{6}$/.test(r.body.code), r.body);
const code = r.body.code;

// 2) ربط الجهاز التاني
r = await post("/pair/join", { token: B, code });
ok("join ok", r.status === 200 && r.body.ok === true, r.body);

// 3) القائمة عند الاتنين
r = await get("/pair/list?token=" + A);
ok("A sees B", r.status === 200 && r.body.devices.length === 1 && r.body.devices[0].id === B, r.body);
r = await get("/pair/list?token=" + B);
ok("B sees A", r.status === 200 && r.body.devices.length === 1 && r.body.devices[0].id === A, r.body);

// 4) الكود مايتستخدمش مرتين
r = await post("/pair/join", { token: C, code });
ok("code is single use", r.status === 404, r.body);

// 5) نفس الجهاز مايربطش نفسه
r = await post("/pair/new", { token: A });
const code2 = r.body.code;
r = await post("/pair/join", { token: A, code: code2 });
ok("same device rejected", r.status === 400, r.body);

// 6) إلغاء الربط من ناحية واحدة بينزل من الاتنين
r = await post("/pair/remove", { token: A, id: B });
ok("remove ok", r.status === 200, r.body);
r = await get("/pair/list?token=" + B);
ok("B list empty after remove", r.status === 200 && r.body.devices.length === 0, r.body);

// 7) محاولات غلط محدودة (٥)
let last = null;
for (let i = 0; i < 6; i++) last = await post("/pair/join", { token: C, code: "000000" });
ok("too many attempts blocked", last.status === 429, last.body);

// 8) كود غلط بيرجع 404 مع عدد المحاولات المتبقية
r = await post("/pair/join", { token: "devtoken-dddddddddddd-4444", code: "111111" });
ok("wrong code 404 + left counter", r.status === 404 && typeof r.body.left === "number", r.body);

// 9) توكن ناقص
r = await post("/pair/new", {});
ok("missing token 400", r.status === 400, r.body);
r = await get("/pair/list");
ok("list without token 400", r.status === 400, r.body);

console.log(`\nRESULT pass=${pass} fail=${fail}`);
process.exit(fail === 0 ? 0 : 1);
