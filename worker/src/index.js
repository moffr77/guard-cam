/**
 * Guard Cam mail relay.
 * Receives {photo, video, lat, lon, address, time, device} from the app
 * and forwards it to the owner's inbox through Resend.
 * No secrets live in the app; the API key is a Cloudflare secret here.
 */
export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (request.method === "GET") {
      return json({ ok: true, service: "guardcam-mail" }, 200);
    }
    if (request.method !== "POST") {
      return json({ ok: false, error: "method not allowed" }, 405);
    }

    let data;
    try {
      data = await request.json();
    } catch (e) {
      return json({ ok: false, error: "bad json" }, 400);
    }

    const to = env.MAIL_TO || "moffr77@gmail.com";
    const from = env.MAIL_FROM || "onboarding@resend.dev";
    const key = env.RESEND_API_KEY;
    if (!key) return json({ ok: false, error: "RESEND_API_KEY missing" }, 500);

    const attachments = [];
    if (typeof data.photo === "string" && data.photo.length > 100) {
      attachments.push({ filename: `attempt-${stamp(data.time)}.jpg`, content: data.photo });
    }
    if (typeof data.audio === "string" && data.audio.length > 100) {
      attachments.push({ filename: `voice-${stamp(data.time)}.m4a`, content: data.audio });
    }
    if (typeof data.video === "string" && data.video.length > 100) {
      attachments.push({ filename: `attempt-${stamp(data.time)}.mp4`, content: data.video });
    }

    const when = formatTime(data.time);
    const place = data.address || (data.lat != null ? `${data.lat}, ${data.lon}` : "مكان غير معروف");
    const maps = data.lat != null ? `https://www.google.com/maps?q=${data.lat},${data.lon}` : "";

    const rows = [
      ["الوقت", when],
      ["المكان", place],
      ["الإحداثيات", data.lat != null ? `${data.lat}, ${data.lon}` : "غير متاحة"],
      ["الجهاز", `${data.device || ""} — أندرويد ${data.android || ""}`],
      ["المعرّف", data.id || ""],
    ];

    const html = `<!doctype html><html dir="rtl" lang="ar"><body style="margin:0;background:#0a0a0a;padding:24px;font-family:Arial,Helvetica,sans-serif">
  <div style="max-width:560px;margin:0 auto;background:#151515;border:1px solid #2a2a2a;border-radius:16px;padding:20px">
    <h2 style="margin:0 0 4px;color:#d4af37;font-size:20px">حارس الكاميرا — محاولة فتح خاطئة</h2>
    <p style="margin:0 0 16px;color:#a8a29a;font-size:13px">محاولة فتح القفل بباسورد غلط على تليفونك</p>
    <table style="width:100%;border-collapse:collapse;color:#f5f1e6;font-size:14px">
      ${rows.map(([k, v]) => `<tr><td style="padding:6px 0;color:#a8a29a;width:90px">${esc(k)}</td><td style="padding:6px 0">${esc(v)}</td></tr>`).join("")}
    </table>
    ${maps ? `<p style="margin:14px 0 0"><a href="${maps}" style="color:#d4af37;font-size:13px">افتح المكان في خرائط جوجل</a></p>` : ""}
    ${typeof data.audio === "string" ? `<p style="margin:10px 0 0;color:#a8a29a;font-size:12px">التسجيل الصوتي في المرفقات (m4a).</p>` : ""}
    <p style="margin:16px 0 0;color:#6f6a63;font-size:11px">الصورة في المرفقات. الرسالة دي جاية من تطبيقك على تليفونك.</p>
  </div>
</body></html>`;

    const payload = {
      from,
      to: [to],
      subject: `حارس الكاميرا — محاولة فتح خاطئة (${when})${typeof data.audio === "string" ? " + تسجيل صوتي" : ""}`,
      html,
    };
    if (attachments.length) payload.attachments = attachments;

    let res;
    try {
      res = await fetch("https://api.resend.com/emails", {
        method: "POST",
        headers: { Authorization: `Bearer ${key}`, "Content-Type": "application/json" },
        body: JSON.stringify(payload),
      });
    } catch (e) {
      return json({ ok: false, error: `resend request failed: ${e}` }, 502);
    }

    const text = await res.text();
    if (!res.ok) {
      return json({ ok: false, error: `resend ${res.status}: ${text.slice(0, 300)}` }, 502);
    }
    return json({ ok: true, id: safeJson(text).id || null }, 200);
  },
};

function json(obj, status) {
  return new Response(JSON.stringify(obj), { status, headers: { "content-type": "application/json; charset=utf-8" } });
}

function safeJson(text) {
  try {
    return JSON.parse(text);
  } catch (e) {
    return {};
  }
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
