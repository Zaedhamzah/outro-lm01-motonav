#!/usr/bin/env bash
set -euo pipefail

APP_DIR="$(cd "$(dirname "$0")" && pwd)"
SDK_ROOT="${ANDROID_HOME:-/opt/android-sdk}"
BUILD_TOOLS="${SDK_ROOT}/build-tools/35.0.0"
PLATFORM_JAR="${SDK_ROOT}/platforms/android-34/android.jar"

OUT_DIR="${APP_DIR}/build"
GEN_DIR="${OUT_DIR}/gen"
CLS_DIR="${OUT_DIR}/classes"
DEX_DIR="${OUT_DIR}/dex"
RES_ZIP="${OUT_DIR}/res.zip"
UNSIGNED_APK="${OUT_DIR}/motonav-unsigned.apk"
ALIGNED_APK="${OUT_DIR}/motonav-aligned.apk"
FINAL_APK="${APP_DIR}/motonav-outro-lm01.apk"
KEYSTORE="${OUT_DIR}/debug.keystore"

echo "==> Cleaning build dir..."
rm -rf "${OUT_DIR}"
mkdir -p "${GEN_DIR}" "${CLS_DIR}" "${DEX_DIR}"

echo "==> 1. Compiling resources with aapt2..."
"${BUILD_TOOLS}/aapt2" compile --dir "${APP_DIR}/src/main/res" -o "${RES_ZIP}"

echo "==> 2. Linking resources & generating R.java..."
"${BUILD_TOOLS}/aapt2" link \
  -o "${UNSIGNED_APK}" \
  -I "${PLATFORM_JAR}" \
  --manifest "${APP_DIR}/AndroidManifest.xml" \
  --java "${GEN_DIR}" \
  --min-sdk-version 26 \
  --target-sdk-version 34 \
  "${RES_ZIP}" \
  --auto-add-overlay

echo "==> 3. Compiling Java sources..."
find "${APP_DIR}/src/main/java" "${GEN_DIR}" -name '*.java' > "${OUT_DIR}/sources.txt"
javac --release 11 \
  -classpath "${PLATFORM_JAR}" \
  -d "${CLS_DIR}" \
  @"${OUT_DIR}/sources.txt"

echo "==> 4. Converting bytecode to DEX with d8..."
find "${CLS_DIR}" -name '*.class' > "${OUT_DIR}/classes.txt"
"${BUILD_TOOLS}/d8" \
  --lib "${PLATFORM_JAR}" \
  --min-api 26 \
  --output "${DEX_DIR}" \
  $(cat "${OUT_DIR}/classes.txt")

echo "==> 5. Packaging classes.dex into APK..."
(cd "${DEX_DIR}" && zip -q -u "${UNSIGNED_APK}" classes.dex)

echo "==> 6. Zipaligning APK..."
"${BUILD_TOOLS}/zipalign" -f 4 "${UNSIGNED_APK}" "${ALIGNED_APK}"

echo "==> 7. Generating debug keystore & signing APK..."
keytool -genkeypair \
  -keystore "${KEYSTORE}" \
  -storepass android \
  -keypass android \
  -alias androiddebugkey \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000 \
  -dname "CN=MotoNav LM-01,O=DIY,C=ID" >/dev/null 2>&1

"${BUILD_TOOLS}/apksigner" sign \
  --ks "${KEYSTORE}" \
  --ks-pass pass:android \
  --key-pass pass:android \
  --out "${FINAL_APK}" \
  "${ALIGNED_APK}"

echo "==> 8. Verifying signed APK..."
"${BUILD_TOOLS}/apksigner" verify --print-certs "${FINAL_APK}" | head -n 4
ls -lh "${FINAL_APK}"
echo "==> DONE: ${FINAL_APK}"
