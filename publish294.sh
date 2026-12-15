#!/usr/bin/env bash
# نشر 2.9.4 بعد الموافقة على الفيديو والمشغّل.
set -e
cd "$(dirname "$0")"
TOK="$(cat .gh_token)"
sed -i "s/versionCode 23/versionCode 23/; s/versionName '2.9.4'/versionName '2.9.4'/" app/build.gradle
export JAVA_HOME=$HOME/jdk17 ANDROID_HOME=$HOME/sdk
~/gradle-8.7/bin/gradle --no-daemon :app:assembleRelease :app:testReleaseUnitTest 2>&1 | grep -E "error:|FAILED|BUILD" | head -5
BT=$HOME/sdk/build-tools/34.0.0
mkdir -p dist apk
$BT/zipalign -f -p 4 app/build/outputs/apk/release/app-release.apk /tmp/al294.apk
$BT/apksigner sign --ks keystore/guardcam.jks --ks-pass file:keystore/ks.pass --ks-key-alias guardcam --out dist/guardcam-2.9.4.apk /tmp/al294.apk 2>/dev/null
$BT/apksigner verify dist/guardcam-2.9.4.apk && echo "sign ok"
$BT/aapt2 dump badging dist/guardcam-2.9.4.apk | grep -E "^package:"
md5sum dist/guardcam-2.9.4.apk
cp dist/guardcam-2.9.4.apk apk/guardcam-2.9.4.apk
git add -A
git -c user.email=moffr77@gmail.com -c user.name=Moffr77 commit -q -m "2.9.4 — طابور إرسال بتباعد تلقائي، كارت الإذن المقفول بحماية أندرويد، مشغّل فيديو ملء الشاشة، وفيديو جديد بزوم ونص كبير" || true
git push "https://moffr77:$TOK@github.com/moffr77/guard-cam.git" HEAD:main 2>&1 | tail -1
curl -s -o /tmp/rel294_out.json -w "release:%{http_code}\n" -X POST https://api.github.com/repos/moffr77/guard-cam/releases \
  -H "Authorization: token $TOK" -H "Accept: application/vnd.github+json" --data-binary @rel294.json
RID="$(python3 -c "import json;print(json.load(open('/tmp/rel294_out.json')).get('id',''))")"
echo "rid=$RID"
curl -s -o /tmp/a293.json -w "asset:%{http_code}\n" \
  -X POST "https://uploads.github.com/repos/moffr77/guard-cam/releases/$RID/assets?name=guardcam-2.9.4.apk" \
  -H "Authorization: token $TOK" -H "Content-Type: application/vnd.android.package-archive" --data-binary @dist/guardcam-2.9.4.apk
sleep 5
curl -sL -o /tmp/v293.apk -w "rel-link:%{http_code} %{size_download}\n" https://github.com/moffr77/guard-cam/releases/download/v2.9.4/guardcam-2.9.4.apk
curl -sL -o /tmp/raw293.apk -w "raw-link:%{http_code} %{size_download}\n" https://raw.githubusercontent.com/moffr77/guard-cam/main/apk/guardcam-2.9.4.apk
md5sum /tmp/v293.apk /tmp/raw293.apk dist/guardcam-2.9.4.apk
