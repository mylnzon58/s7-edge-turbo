#!/usr/bin/env bash
set -euo pipefail

# Compila S7 Edge Turbo v3.0 sin Gradle usando JDK + Android SDK build-tools
ROOT="$(cd "$(dirname "$0")" && pwd)"
BUILD="$ROOT/build"
SDK="${ANDROID_HOME:-$HOME/Android/Sdk}"
BT="${ANDROID_BUILD_TOOLS:-$(ls -d "$SDK"/build-tools/* | sort -V | tail -n 1)}"
PLATFORM="${ANDROID_PLATFORM_JAR:-$(ls "$SDK"/platforms/android-*/android.jar | sort -V | tail -n 1)}"
KEYSTORE="${S7TURBO_KEYSTORE:-$HOME/.s7edge-turbo-release.keystore}"
KEY_PASS="${S7TURBO_KEY_PASS:-s7edgeturbo}"

rm -rf "$BUILD"
mkdir -p "$BUILD/gen" "$BUILD/obj" "$BUILD/res_compiled" "$BUILD/dex"

"$BT/aapt2" compile --dir "$ROOT/res" -o "$BUILD/res_compiled/resources.zip"
"$BT/aapt2" link \
  -I "$PLATFORM" \
  --manifest "$ROOT/AndroidManifest.xml" \
  --java "$BUILD/gen" \
  --min-sdk-version 26 \
  --target-sdk-version 26 \
  -o "$BUILD/app-unaligned.apk" \
  "$BUILD/res_compiled/resources.zip"

javac -source 1.8 -target 1.8 \
  -classpath "$PLATFORM" \
  -d "$BUILD/obj" \
  "$BUILD/gen/com/s7edge/turbo/R.java" \
  "$ROOT/src/com/s7edge/turbo/TurboEngine.java" \
  "$ROOT/src/com/s7edge/turbo/TurboTileService.java" \
  "$ROOT/src/com/s7edge/turbo/MainActivity.java"

(cd "$BUILD/obj" && "$BT/d8" --min-api 26 --lib "$PLATFORM" --output "$BUILD/dex" com/s7edge/turbo/*.class)
(cd "$BUILD/dex" && zip -u "$BUILD/app-unaligned.apk" classes.dex >/dev/null)
"$BT/zipalign" -f 4 "$BUILD/app-unaligned.apk" "$BUILD/app-aligned.apk"

if [ ! -f "$KEYSTORE" ]; then
  keytool -genkeypair -v -keystore "$KEYSTORE" -alias s7turbo -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass "$KEY_PASS" -keypass "$KEY_PASS" -dname "CN=S7EdgeTurbo, OU=OSS, O=Community, C=AR" >/dev/null 2>&1
fi

mkdir -p "$ROOT/../docs/downloads"
OUT_APK="$ROOT/../docs/downloads/S7EdgeTurbo-v3.0.apk"
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-key-alias s7turbo \
  --ks-pass "pass:$KEY_PASS" --key-pass "pass:$KEY_PASS" \
  --out "$OUT_APK" "$BUILD/app-aligned.apk"
rm -f "$OUT_APK.idsig"

"$BT/apksigner" verify "$OUT_APK"
ls -lh "$OUT_APK"
