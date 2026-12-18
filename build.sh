#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
export JAVA_HOME="${JAVA_HOME:-$HOME/jdk17}"
export PATH="$JAVA_HOME/bin:$PATH"
SDK="${ANDROID_HOME:-$HOME/sdk}"
BT="$SDK/build-tools/34.0.0"
PLATFORM="$SDK/platforms/android-34/android.jar"
MIN_SDK=23
TARGET_SDK=34
OUT=build
# رقم الإصدار من ملف VERSION في الريبو، وأي وسيط بيتغلب عليه (للتجارب بس)
VF="$(dirname "$0")/VERSION"
DEF_NAME="$( [ -f "$VF" ] && sed -n '1p' "$VF" | tr -d '[:space:]' || echo 1.0 )"
DEF_CODE="$( [ -f "$VF" ] && sed -n '2p' "$VF" | tr -d '[:space:]' || echo 1 )"
VERSION_NAME="${1:-${DEF_NAME:-1.0}}"
VERSION_CODE="${2:-${DEF_CODE:-1}}"

rm -rf "$OUT"
mkdir -p "$OUT/res" "$OUT/gen" "$OUT/classes" "$OUT/dex" dist

echo "== sources"
rm -rf "$OUT/src"
mkdir -p "$OUT/src"
cp -r app/src/main/java/. "$OUT/src/"
if [ -f endpoint.txt ]; then
  EP="$(cat endpoint.txt)"
  sed -i "s|__ENDPOINT__|$EP|" "$OUT/src/com/moffr77/guardcam/Config.java"
fi

echo "== resources"
"$BT/aapt2" compile --dir app/src/main/res -o "$OUT/res/resources.zip"
"$BT/aapt2" link -o "$OUT/base.apk" \
  -I "$PLATFORM" \
  --manifest app/src/main/AndroidManifest.xml \
  -R "$OUT/res/resources.zip" \
  --java "$OUT/gen" \
  --min-sdk-version $MIN_SDK --target-sdk-version $TARGET_SDK \
  --version-code "$VERSION_CODE" --version-name "$VERSION_NAME" \
  --auto-add-overlay

echo "== javac"
find "$OUT/src" "$OUT/gen" -name '*.java' > "$OUT/sources.txt"
javac -encoding UTF-8 -source 8 -target 8 -nowarn -bootclasspath "$PLATFORM" -classpath "$PLATFORM" \
  -d "$OUT/classes" @"$OUT/sources.txt"

echo "== dex"
find "$OUT/classes" -name '*.class' > "$OUT/classes.txt"
"$BT/d8" --lib "$PLATFORM" --min-api $MIN_SDK --output "$OUT/dex" @"$OUT/classes.txt"

echo "== package"
cp "$OUT/base.apk" "$OUT/unsigned.apk"
( cd "$OUT/dex" && zip -q -X ../unsigned.apk classes.dex )
"$BT/zipalign" -f -p 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"

echo "== sign"
KS_PASS="$(cat keystore/ks.pass)"
"$BT/apksigner" sign --ks keystore/guardcam.jks --ks-pass "pass:$KS_PASS" --key-pass "pass:$KS_PASS" \
  --min-sdk-version $MIN_SDK \
  --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true \
  --out "dist/guardcam-$VERSION_NAME.apk" "$OUT/aligned.apk"
"$BT/apksigner" verify --verbose --print-certs "dist/guardcam-$VERSION_NAME.apk" | head -10
ls -la "dist/guardcam-$VERSION_NAME.apk"
