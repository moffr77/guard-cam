#!/usr/bin/env bash
set -e
cd "$(dirname "$0")"
TOK="$(cat .gh_token)"
git add -A
git -c user.email=moffr77@gmail.com -c user.name=Moffr77 commit -q -m "2.5.3 — مفاتيح ميزات حقيقية (Rules) + توكن لكل جهاز مع تحقق بالإيميل + فحص تلقائي عند الفتح + 44 اختبار آلي" || true
git add -f apk/guardcam-2.5.3.apk
git -c user.email=moffr77@gmail.com -c user.name=Moffr77 commit -q -m "أبك 2.5.3" || true
git push "https://moffr77:$TOK@github.com/moffr77/guard-cam.git" HEAD:main 2>&1 | tail -1

echo "== create release"
curl -s -o /tmp/rel253_out.json -w "release:%{http_code}\n" \
  -X POST https://api.github.com/repos/moffr77/guard-cam/releases \
  -H "Authorization: token $TOK" -H "Accept: application/vnd.github+json" \
  --data-binary @rel253.json
RID="$(python3 -c "import json;print(json.load(open('/tmp/rel253_out.json')).get('id',''))")"
echo "rid=$RID"

echo "== upload asset"
curl -s -o /tmp/a253.json -w "asset:%{http_code}\n" \
  -X POST "https://uploads.github.com/repos/moffr77/guard-cam/releases/$RID/assets?name=guardcam-2.5.3.apk" \
  -H "Authorization: token $TOK" -H "Content-Type: application/vnd.android.package-archive" \
  --data-binary @dist/guardcam-2.5.3.apk
python3 -c "import json;d=json.load(open('/tmp/a253.json'));print(d.get('name'),d.get('size'),d.get('state',''))"

echo "== verify release link"
curl -sL -o /tmp/v253.apk -w "%{http_code} %{size_download}\n" https://github.com/moffr77/guard-cam/releases/download/v2.5.3/guardcam-2.5.3.apk
md5sum /tmp/v253.apk dist/guardcam-2.5.3.apk

echo "== verify raw link"
curl -sL -o /tmp/raw253.apk -w "%{http_code} %{size_download}\n" https://raw.githubusercontent.com/moffr77/guard-cam/main/apk/guardcam-2.5.3.apk
md5sum /tmp/raw253.apk
