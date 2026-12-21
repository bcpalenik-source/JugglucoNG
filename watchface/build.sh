#!/usr/bin/env bash
# Builds the JugglucoNG Watch Face Format test APK with aapt2 only
# (resource-only package, no code, no Gradle needed).
set -euo pipefail

cd "$(dirname "$0")"

SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [ -z "$SDK" ]; then
  echo "ANDROID_HOME is not set" >&2
  exit 1
fi

BUILD_TOOLS="$(ls -d "$SDK"/build-tools/*/ | sort -V | tail -n 1)"
PLATFORM="$(ls -d "$SDK"/platforms/android-*/ | sort -V | tail -n 1)"
echo "build-tools: $BUILD_TOOLS"
echo "platform:    $PLATFORM"

mkdir -p build
rm -f build/compiled.zip build/unsigned.apk build/aligned.apk \
      build/JugglucoNG-cifernik-test.apk build/debug.keystore

"$BUILD_TOOLS/aapt2" compile --dir res -o build/compiled.zip

"$BUILD_TOOLS/aapt2" link \
  -o build/unsigned.apk \
  -I "$PLATFORM/android.jar" \
  --manifest AndroidManifest.xml \
  --min-sdk-version 34 \
  --target-sdk-version 35 \
  --version-code 1 \
  --version-name 0.1-test \
  build/compiled.zip

"$BUILD_TOOLS/zipalign" -f -p 4 build/unsigned.apk build/aligned.apk

keytool -genkeypair -v \
  -keystore build/debug.keystore \
  -storepass android -keypass android \
  -alias androiddebugkey \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -dname "CN=JugglucoNG Watch Face Test,O=JugglucoNG,C=SK" >/dev/null

"$BUILD_TOOLS/apksigner" sign \
  --ks build/debug.keystore \
  --ks-pass pass:android \
  --key-pass pass:android \
  --out build/JugglucoNG-cifernik-test.apk \
  build/aligned.apk

"$BUILD_TOOLS/apksigner" verify --verbose build/JugglucoNG-cifernik-test.apk
ls -lh build/JugglucoNG-cifernik-test.apk
