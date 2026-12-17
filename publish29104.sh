#!/usr/bin/env bash
# نشر 2.9.104 (نسختين: المتجر + الكاملة) على GitHub.
set -e
cd "$(dirname "$0")"
TOK="$(cat .gh_token)"
BT=$HOME/sdk/build-tools/34.0.0
V=2.9.104
mkdir -p dist apk
for FLAVOR in store full; do
  $BT/zipalign -f -p 4 app/build/outputs/apk/$FLAVOR/release/app-$FLAVOR-release.apk /tmp/al$V-$FLAVOR.apk
  $BT/apksigner sign --ks keystore/guardcam.jks --ks-pass file:keystore/ks.pass --ks-key-alias guardcam --out dist/guardcam-$V-$FLAVOR.apk /tmp/al$V-$FLAVOR.apk 2>/dev/null
  $BT/apksigner verify dist/guardcam-$V-$FLAVOR.apk && echo "sign ok $FLAVOR"
  $BT/aapt2 dump badging dist/guardcam-$V-$FLAVOR.apk | grep -E "^package:"
  md5sum dist/guardcam-$V-$FLAVOR.apk
  cp dist/guardcam-$V-$FLAVOR.apk apk/guardcam-$V-$FLAVOR.apk
done
git add -A
git -c user.email=moffr77@gmail.com -c user.name=Moffr77 commit -q -m "2.9.104 — أوضاع الحماية والتجاوز اليدوي" || true
git push "https://moffr77:$TOK@github.com/moffr77/guard-cam.git" HEAD:main 2>&1 | tail -1
curl -s -o /tmp/rel29104_out.json -w "release:%{http_code}\n" -X POST https://api.github.com/repos/moffr77/guard-cam/releases \
  -H "Authorization: token $TOK" -H "Accept: application/vnd.github+json" --data-binary @rel29104.json
RID="$(python3 -c "import json;print(json.load(open('/tmp/rel29104_out.json')).get('id',''))")"
echo "rid=$RID"
for FLAVOR in store full; do
  curl -s -o /tmp/ah$V-$FLAVOR.json -w "asset-$FLAVOR:%{http_code}\n" \
    -X POST "https://uploads.github.com/repos/moffr77/guard-cam/releases/$RID/assets?name=guardcam-$V-$FLAVOR.apk" \
    -H "Authorization: token $TOK" -H "Content-Type: application/vnd.android.package-archive" --data-binary @dist/guardcam-$V-$FLAVOR.apk
done
sleep 6
for FLAVOR in store full; do
  curl -sL -o /tmp/vh-$V-$FLAVOR.apk -w "rel-$FLAVOR:%{http_code} %{size_download}\n" https://github.com/moffr77/guard-cam/releases/download/v$V/guardcam-$V-$FLAVOR.apk
  curl -sL -o /tmp/raw-$V-$FLAVOR.apk -w "raw-$FLAVOR:%{http_code} %{size_download}\n" "https://raw.githubusercontent.com/moffr77/guard-cam/refs/heads/main/apk/guardcam-$V-$FLAVOR.apk"
done
md5sum /tmp/vh-$V-store.apk /tmp/raw-$V-store.apk /tmp/vh-$V-full.apk /tmp/raw-$V-full.apk dist/guardcam-$V-store.apk dist/guardcam-$V-full.apk
