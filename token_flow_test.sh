#!/usr/bin/env bash
set -e
T="$(cat /tmp/devtoken.txt)"
E="https://guardcam-mail.moffr77.workers.dev"
CODE="$1"
echo "== verify with code $CODE"
curl -s -m 60 -X POST "$E/verify" -H "content-type: application/json" -H "x-device-token: $T" -d "{\"code\":\"$CODE\"}"
echo
echo "== send to the bound email"
curl -s -m 60 -X POST "$E/" -H "content-type: application/json" -H "x-device-token: $T" -d '{"to":"moffr77@gmail.com","id":"tok-ok-1","kind":"locate","time":1765800000000,"note":"اختبار توكن الجهاز — تجاهل"}'
echo
echo "== send to a DIFFERENT email with the same token (must be 403)"
curl -s -m 60 -o /tmp/bound403.json -w "%{http_code} " -X POST "$E/" -H "content-type: application/json" -H "x-device-token: $T" -d '{"to":"moffr77+other@gmail.com","id":"tok-bad-1","kind":"locate","time":1765800000000}'
cat /tmp/bound403.json
echo
echo "== legacy (no token) still allowed"
curl -s -m 60 -X POST "$E/" -H "content-type: application/json" -d '{"to":"moffr77+legacy@gmail.com","id":"legacy-ok-1","kind":"locate","time":1765800000000,"note":"legacy"}'
echo
