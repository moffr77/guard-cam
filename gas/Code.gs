/**
 * كاشف اللصوص — Gmail relay (Apps Script web app).
 * Receives one JSON POST from the Cloudflare Worker and sends it through Gmail.
 */
function doPost(e) {
  try {
    var d = JSON.parse(e.postData.contents);
    var to = d.to;
    if (!to) return out({ ok: false, error: 'no recipient' });
    var opts = {
      htmlBody: d.html || '',
      name: 'كاشف اللصوص'
    };
    if (d.attachments && d.attachments.length) {
      var blobs = [];
      for (var i = 0; i < d.attachments.length; i++) {
        var a = d.attachments[i];
        if (!a || !a.content) continue;
        blobs.push(Utilities.newBlob(Utilities.base64Decode(a.content), a.mimeType || 'application/octet-stream', a.name || ('file-' + i)));
      }
      if (blobs.length) opts.attachments = blobs;
    }
    GmailApp.sendEmail(to, d.subject || 'كاشف اللصوص', d.text || 'كاشف اللصوص', opts);
    return out({ ok: true });
  } catch (err) {
    return out({ ok: false, error: String(err) });
  }
}

function doGet(e) {
  return out({ ok: true, service: 'kashef-ellosoos-gmail' });
}

function out(o) {
  return ContentService.createTextOutput(JSON.stringify(o)).setMimeType(ContentService.MimeType.JSON);
}
