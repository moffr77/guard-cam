#!/usr/bin/env bash
set -e
cd "$(dirname "$0")"
export CLOUDFLARE_API_TOKEN="$(cat .cf_token)"
cd worker
npx wrangler deploy 2>&1 | tail -2
sleep 4
T="$(cat /tmp/devtoken.txt)"
echo "== GET /"
curl -s -m 30 https://guardcam-mail.moffr77.workers.dev/
echo
echo "== POST /register"
curl -s -m 60 -X POST "https://guardcam-mail.moffr77.workers.dev/register" \
  -H "content-type: application/json" -H "x-device-token: $T" \
  -d '{"email":"moffr77@gmail.com"}'
echo
