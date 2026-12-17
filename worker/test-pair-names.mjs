const RUN = Date.now().toString(36);
const BASE = process.env.BASE || "https://guardcam-pair-staging.moffr77.workers.dev";
const A = "devtoken-na-" + RUN;
const B = "devtoken-nb-" + RUN;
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

// A يعمل كود باسم موديله
let r = await post("/pair/new", { token: A, name: "SM-A125F" });
ok("code created with device name", r.status === 200 && /^\d{6}$/.test(r.body.code), r.body);
const code = r.body.code;

// B يربط باسم موديله
r = await post("/pair/join", { token: B, code, name: "Redmi Note 12" });
ok("join with name", r.status === 200, r.body);

r = await get("/pair/list?token=" + A);
ok("A sees B name", r.status === 200 && r.body.devices[0].name === "Redmi Note 12", r.body);
r = await get("/pair/list?token=" + B);
ok("B sees A name", r.status === 200 && r.body.devices[0].name === "SM-A125F", r.body);

// تغيير الاسم
r = await post("/pair/rename", { token: A, id: B, name: "تابلت البيت" });
ok("rename ok", r.status === 200, r.body);
r = await get("/pair/list?token=" + A);
ok("renamed visible", r.status === 200 && r.body.devices[0].name === "تابلت البيت", r.body);
r = await get("/pair/list?token=" + B);
ok("rename does not touch the other side name", r.body.devices[0].name === "SM-A125F", r.body);

// اسم طويل بيتقصّر ٤٠
r = await post("/pair/rename", { token: A, id: B, name: "ا".repeat(80) });
ok("long name truncated", r.status === 200, r.body);
r = await get("/pair/list?token=" + A);
ok("truncated to 40", r.body.devices[0].name.length === 40, r.body.devices[0].name.length);

// اسم فاضي مرفوض
r = await post("/pair/rename", { token: A, id: B, name: "   " });
ok("empty name rejected", r.status === 400, r.body);

// جهاز مش مرتبط
r = await post("/pair/rename", { token: A, id: "devtoken-unknown-9999", name: "x" });
ok("not linked rejected", r.status === 404, r.body);

// الإلغاء بيمسح الربط من الاتنين
r = await post("/pair/remove", { token: A, id: B });
r = await get("/pair/list?token=" + B);
ok("unlink clears other side", r.body.devices.length === 0, r.body);

console.log(`\nRESULT pass=${pass} fail=${fail}`);
process.exit(fail === 0 ? 0 : 1);
