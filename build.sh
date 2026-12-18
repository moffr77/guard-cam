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
# The manifest is written for gradle, which injects the package from the build
# file; aapt2 called directly needs it in the manifest itself.
APPID="$(sed -n "s/.*applicationId *['\"]\([^'\"]*\)['\"].*/\1/p" app/build.gradle | head -1)"
APPID="${APPID:-com.moffr77.guardcam}"
mkdir -p "$OUT/manifest"
sed "0,/<manifest/s//<manifest package=\"$APPID\"/" app/src/main/AndroidManifest.xml > "$OUT/manifest/AndroidManifest.xml"
grep -q "package=\"$APPID\"" "$OUT/manifest/AndroidManifest.xml" || { echo "could not put the package into the manifest" >&2; exit 1; }
"$BT/aapt2" link -o "$OUT/base.apk" \
  -I "$PLATFORM" \
  --manifest "$OUT/manifest/AndroidManifest.xml" \
  -R "$OUT/res/resources.zip" \
  --java "$OUT/gen" \
  --min-sdk-version $MIN_SDK --target-sdk-version $TARGET_SDK \
  --version-code "$VERSION_CODE" --version-name "$VERSION_NAME" \
  --auto-add-overlay

# gradle generates BuildConfig from the build file; aapt2 does not, so write the
# fields the app reads from it.
echo "== BuildConfig"
mkdir -p "$OUT/gen/com/moffr77/guardcam"
EP_VALUE="$( [ -f endpoint.txt ] && cat endpoint.txt || echo '' )"
cat > "$OUT/gen/com/moffr77/guardcam/BuildConfig.java" <<JAVA
package com.moffr77.guardcam;

public final class BuildConfig {
    public static final String APPLICATION_ID = "$APPID";
    public static final int VERSION_CODE = $VERSION_CODE;
    public static final String VERSION_NAME = "$VERSION_NAME";
    public static final String ENDPOINT = "$EP_VALUE";
    public static final boolean STORE_EDITION = ${STORE_EDITION:-false};
}
JAVA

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
# The key comes from the environment, never from the repo: SIGNING_B64 (a JSON
# bundle, or a base64 of one) as CI holds it, or KEYSTORE + KS_PASS + KEY_ALIAS.
# With no key the same APK is written unsigned — a clean clone must still build.
APK="dist/guardcam-$VERSION_NAME.apk"
KS=""; KSPASS=""; KPASS=""; ALIAS=""
if [ -n "${SIGNING_B64:-}" ]; then
  mkdir -p "$OUT/sign"
  case "$SIGNING_B64" in
    \{*) printf '%s' "$SIGNING_B64" > "$OUT/sign/bundle.json" ;;
    *) printf '%s' "$SIGNING_B64" | base64 -d > "$OUT/sign/bundle.json" ;;
  esac
  if python3 tools/read-signing.py "$OUT/sign/bundle.json"; then
    KS="$OUT/sign/ks.jks"; KSPASS="file:$OUT/sign/kspass"; KPASS="file:$OUT/sign/keypass"; ALIAS="$(cat "$OUT/sign/alias")"
  elif [ -n "${KS_PASS:-}" ] && [ -n "${KEY_ALIAS:-}" ]; then
    KS="$OUT/sign/bundle.json"; KSPASS="pass:$KS_PASS"; KPASS="pass:${KEY_PASS:-$KS_PASS}"; ALIAS="$KEY_ALIAS"
  fi
elif [ -n "${KEYSTORE:-}" ]; then
  KS="$KEYSTORE"; KSPASS="pass:${KS_PASS:?set KS_PASS}"; KPASS="pass:${KEY_PASS:-$KS_PASS}"; ALIAS="${KEY_ALIAS:?set KEY_ALIAS}"
fi

if [ -n "$KS" ]; then
  "$BT/apksigner" sign --ks "$KS" --ks-pass "$KSPASS" --key-pass "$KPASS" --ks-key-alias "$ALIAS" \
    --min-sdk-version $MIN_SDK \
    --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true \
    --out "$APK" "$OUT/aligned.apk"
  "$BT/apksigner" verify --print-certs "$APK" | head -5
else
  echo "no keystore in the environment: the same APK, unsigned"
  cp "$OUT/aligned.apk" "$APK"
fi
ls -la "$APK"
sha256sum "$APK" | tee dist/SHA256SUMS
