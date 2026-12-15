#!/usr/bin/env bash
# نشر 2.9.5 (نسخة المتجر) على GitHub.
set -e
cd "$(dirname "$0")"
TOK="$(cat .gh_token)"
export JAVA_HOME=$HOME/jdk17 ANDROID_HOME=$HOME/sdk
~/gradle-8.7/bin/gradle --no-daemon :app:assembleStoreRelease 2>&1 | grep -E "error:|FAILED|BUILD" | head -5
BT=$HOME/sdk/build-tools/34.0.0
mkdir -p dist apk
$BT/zipalign -f -p 4 app/build/outputs/apk/store/release/app-store-release.apk /tmp/al295.apk
$BT/apksigner sign --ks keystore/guardcam.jks --ks-pass file:keystore/ks.pass --ks-key-alias guardcam --out dist/guardcam-2.9.5-store.apk /tmp/al295.apk 2>/dev/null
$BT/apksigner verify dist/guardcam-2.9.5-store.apk && echo "sign ok"
$BT/aapt2 dump badging dist/guardcam-2.9.5-store.apk | grep -E "^package:"
md5sum dist/guardcam-2.9.5-store.apk
cp dist/guardcam-2.9.5-store.apk apk/guardcam-2.9.5-store.apk
git add -A
git -c user.email=moffr77@gmail.com -c user.name=Moffr77 commit -q -m "2.9.5 — نسخة المتجر: موافقة صريحة قبل التصوير، شيل قراءة الرسائل وقفل التطبيقات (flavors: store/full)" || true
git push "https://moffr77:$TOK@github.com/moffr77/guard-cam.git" HEAD:main 2>&1 | tail -1
curl -s -o /tmp/rel295_out.json -w "release:%{http_code}\n" -X POST https://api.github.com/repos/moffr77/guard-cam/releases \
  -H "Authorization: token $TOK" -H "Accept: application/vnd.github+json" --data-binary @rel295.json
RID="$(python3 -c "import json;print(json.load(open('/tmp/rel295_out.json')).get('id',''))")"
echo "rid=$RID"
curl -s -o /tmp/a295.json -w "asset:%{http_code}\n" \
  -X POST "https://uploads.github.com/repos/moffr77/guard-cam/releases/$RID/assets?name=guardcam-2.9.5-store.apk" \
  -H "Authorization: token $TOK" -H "Content-Type: application/vnd.android.package-archive" --data-binary @dist/guardcam-2.9.5-store.apk
sleep 5
curl -sL -o /tmp/v295.apk -w "rel-link:%{http_code} %{size_download}\n" https://github.com/moffr77/guard-cam/releases/download/v2.9.5/guardcam-2.9.5-store.apk
curl -sL -o /tmp/raw295.apk -w "raw-link:%{http_code} %{size_download}\n" https://raw.githubusercontent.com/moffr77/guard-cam/main/apk/guardcam-2.9.5-store.apk
md5sum /tmp/v295.apk /tmp/raw295.apk dist/guardcam-2.9.5-store.apk
