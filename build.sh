#!/usr/bin/env bash
# Manual (no-Gradle) debug build for sleek-magisk. Requires JDK 17 and Android SDK
# build-tools 34.0.0 + platform android-34. Set JAVA_HOME and ANDROID_HOME
# (or ANDROID_SDK_ROOT) in your environment or .env; see README "Setup".
set -euo pipefail
cd "$(dirname "$0")"
[ -f .env ] && set -a && . ./.env && set +a
: "${ANDROID_HOME:=${ANDROID_SDK_ROOT:-}}"
[ -n "$ANDROID_HOME" ] || { echo "Set ANDROID_HOME to your Android SDK path (see .env.example / README)." >&2; exit 1; }
[ -n "${JAVA_HOME:-}" ] && export PATH="$JAVA_HOME/bin:$PATH"
BT="$ANDROID_HOME/build-tools/34.0.0"; JAR="$ANDROID_HOME/platforms/android-34/android.jar"
OUT=build; rm -rf "$OUT"; mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex" dist
"$BT/aapt2" compile --dir res -o "$OUT/res.zip"
"$BT/aapt2" link -o "$OUT/unsigned.apk" -I "$JAR" --manifest AndroidManifest.xml --java "$OUT/gen" "$OUT/res.zip" --min-sdk-version 26 --target-sdk-version 34
find src "$OUT/gen" -name '*.java' > "$OUT/sources.txt"
javac -encoding UTF-8 -source 17 -target 17 -cp "$JAR" -d "$OUT/classes" @"$OUT/sources.txt"
"$BT/d8" --lib "$JAR" --min-api 26 --output "$OUT/dex" $(find "$OUT/classes" -name '*.class')
cp "$OUT/unsigned.apk" "$OUT/with-dex.apk"; (cd "$OUT/dex" && zip -q ../with-dex.apk classes.dex)
"$BT/zipalign" -f 4 "$OUT/with-dex.apk" "$OUT/aligned.apk"
# Debug signing only. Use your own release keystore for distribution; never commit it.
KEYSTORE="${DEBUG_KEYSTORE:-debug.keystore}"
KEYSTORE_PASSWORD="${DEBUG_KEYSTORE_PASSWORD:-change-me-debug-only}"
if [ ! -f "$KEYSTORE" ]; then keytool -genkeypair -keystore "$KEYSTORE" -storepass "$KEYSTORE_PASSWORD" -keypass "$KEYSTORE_PASSWORD" -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Sleek,C=US"; fi
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-pass "pass:$KEYSTORE_PASSWORD" --key-pass "pass:$KEYSTORE_PASSWORD" --out "dist/sleek-magisk.apk" "$OUT/aligned.apk"
"$BT/apksigner" verify "dist/sleek-magisk.apk"
ls -l "dist/sleek-magisk.apk"
