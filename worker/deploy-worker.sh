#!/usr/bin/env bash
# نشر مسارات الأجهزة الموثوقة على الـWorker المنشور (guardcam-mail) + تحقق بعد النشر.
# الاستخدام: ./deploy-worker.sh
set -e
cd "$(dirname "$0")"
export CLOUDFLARE_API_TOKEN="$(cat ../.cf_token)"

echo "== قبل النشر: تأكد إن مسار البريد شغال =="
curl -s -o /dev/null -w "home:%{http_code}\n" https://guardcam-mail.moffr77.workers.dev/

echo "== deploy =="
./node_modules/.bin/wrangler deploy --config wrangler.toml 2>&1 | grep -E "Uploaded|Deployed|Version|error" || true

sleep 4
echo "== بعد النشر: المسارات الجديدة =="
curl -s -o /dev/null -w "pair/new:%{http_code}\n" -X POST https://guardcam-mail.moffr77.workers.dev/pair/new \
  -H 'content-type: application/json' --data '{"token":"verify-token-aaaaaaaa","name":"verify"}'
curl -s -o /dev/null -w "pair/list:%{http_code}\n" "https://guardcam-mail.moffr77.workers.dev/pair/list?token=verify-token-aaaaaaaa"
curl -s -o /dev/null -w "pair/pings:%{http_code}\n" "https://guardcam-mail.moffr77.workers.dev/pair/pings?token=verify-token-aaaaaaaa"
echo "== لازم كلهم ٢٠٠ =="
