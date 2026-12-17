const BASE = "http://127.0.0.1:8798";
const A = "devtoken-ttl-aaaa-1111";
const B = "devtoken-ttl-bbbb-2222";
async function post(p, b) {
  const r = await fetch(BASE + p, { method: "POST", headers: { "content-type": "application/json" }, body: JSON.stringify(b) });
  return { status: r.status, body: await r.json().catch(() => null) };
}
const made = await post("/pair/new", { token: A });
console.log("code:", made.body && made.body.code, "expiresIn:", made.body && made.body.expiresIn);
const early = await post("/pair/join", { token: "devtoken-ttl-cccc-3333", code: made.body.code });
console.log("join before expiry:", early.status, JSON.stringify(early.body));
console.log("waiting 65s for KV TTL to expire...");
await new Promise((r) => setTimeout(r, 65000));
const after = await post("/pair/join", { token: B, code: made.body.code });
console.log("join after expiry:", after.status, JSON.stringify(after.body));
const pass = early.status === 200 && after.status === 404;
console.log(pass ? "PASS code really expires with KV TTL" : "FAIL expiry behaviour");
process.exit(pass ? 0 : 1);
