#!/usr/bin/env bash
set -euo pipefail

export ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
APP_DIR="${ROOT_DIR}/android-pixel"
BUILD_DIR="${APP_DIR}/build"
KEYSTORE_DIR="${APP_DIR}/keystore"
KEYSTORE_PATH="${KEYSTORE_DIR}/sideline-pixel.jks"
KEYSTORE_PASS="${SIDELINE_KEYSTORE_PASS:-android}"

SDK_DIR="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/opt/android-sdk}}"
BUILD_TOOLS="${SDK_DIR}/build-tools/35.0.0"
PLATFORM_JAR="${SDK_DIR}/platforms/android-36/android.jar"

rm -rf "${BUILD_DIR}"
mkdir -p \
  "${BUILD_DIR}/gen" \
  "${BUILD_DIR}/compiled_res" \
  "${BUILD_DIR}/classes" \
  "${BUILD_DIR}/dex" \
  "${KEYSTORE_DIR}" \
  "${ROOT_DIR}/public/downloads" \
  "${ROOT_DIR}/public/.well-known" \
  "${ROOT_DIR}/public/icons" \
  "${APP_DIR}/src/main/res/mipmap-xxxhdpi"

# 1. Generate crisp anti-aliased PNG icons (192x192, 512x512, and legacy mipmap fallback)
python3 - <<'PYEOF'
import math, struct, zlib, pathlib

def write_png(path, width, height, rgba_bytes):
    def chunk(tag, data):
        return (
            struct.pack(">I", len(data))
            + tag
            + data
            + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)
        )
    raw = bytearray()
    stride = width * 4
    for y in range(height):
        raw.append(0)
        raw.extend(rgba_bytes[y * stride : (y + 1) * stride])
    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", zlib.compress(bytes(raw), 9)) + chunk(b"IEND", b"")
    pathlib.Path(path).write_bytes(png)

def render_football_icon(size):
    buf = bytearray(size * size * 4)
    cx = cy = size * 0.5
    cos_a = math.cos(math.radians(32.0))
    sin_a = math.sin(math.radians(32.0))
    rx = size * 0.30
    ry = size * 0.185
    turf_y = size * 0.72

    for y in range(size):
        for x in range(size):
            # 2x2 supersampling for crisp edges
            r_acc = g_acc = b_acc = 0
            for sy in (0.25, 0.75):
                for sx in (0.25, 0.75):
                    px = x + sx
                    py = y + sy

                    # Background: Stadium Navy + bottom Turf stripe + gold line
                    if abs(py - turf_y) < size * 0.011:
                        cr, cg, cb = (245, 179, 36)
                    elif py > turf_y:
                        band = int((px / size) * 8) % 2
                        cr, cg, cb = (38, 96, 56) if band == 0 else (31, 79, 46)
                    else:
                        cr, cg, cb = (22, 31, 44)

                    # Rotate into football local frame
                    dx = px - cx
                    dy = py - cy
                    lx = dx * cos_a - dy * sin_a
                    ly = dx * sin_a + dy * cos_a

                    # Pointed prolate football equation
                    nx = lx / rx
                    if abs(nx) <= 1.04:
                        half_h = ry * max(0.0, 1.0 - nx * nx) ** 0.72
                        dist_edge = half_h - abs(ly)
                        border_w = size * 0.018
                        if dist_edge >= -border_w * 0.5:
                            if dist_edge < border_w * 0.7:
                                cr, cg, cb = (251, 247, 239)
                            else:
                                cr, cg, cb = (196, 77, 33)
                                # White end stripes
                                if 0.54 <= abs(nx) <= 0.65:
                                    cr, cg, cb = (251, 247, 239)
                                # Center laces
                                lace_w = size * 0.013
                                if abs(lx) <= rx * 0.36 and abs(ly) <= lace_w:
                                    cr, cg, cb = (251, 247, 239)
                                for tick in (-0.24, -0.08, 0.08, 0.24):
                                    if abs(lx - rx * tick) <= lace_w * 0.85 and abs(ly) <= ry * 0.24:
                                        cr, cg, cb = (251, 247, 239)

                    r_acc += cr
                    g_acc += cg
                    b_acc += cb

            idx = (y * size + x) * 4
            buf[idx] = r_acc >> 2
            buf[idx + 1] = g_acc >> 2
            buf[idx + 2] = b_acc >> 2
            buf[idx + 3] = 255
    return bytes(buf)

import os
root = os.environ["ROOT_DIR"]
write_png(f"{root}/public/icons/icon-192.png", 192, 192, render_football_icon(192))
write_png(f"{root}/public/icons/icon-512.png", 512, 512, render_football_icon(512))
write_png(f"{root}/android-pixel/src/main/res/mipmap-xxxhdpi/ic_launcher.png", 192, 192, render_football_icon(192))
write_png(f"{root}/android-pixel/src/main/res/mipmap-xxxhdpi/ic_launcher_round.png", 192, 192, render_football_icon(192))
print("Generated 192x192 and 512x512 PWA & Android launcher PNG icons.")
PYEOF

# 2. Generate AIDL Java interfaces (one aidl invocation per interface file)
"${BUILD_TOOLS}/aidl" \
  -I"${APP_DIR}/src/main/aidl" \
  -p"${SDK_DIR}/platforms/android-36/framework.aidl" \
  -o"${BUILD_DIR}/gen" \
  "${APP_DIR}/src/main/aidl/android/support/customtabs/ICustomTabsCallback.aidl"

"${BUILD_TOOLS}/aidl" \
  -I"${APP_DIR}/src/main/aidl" \
  -p"${SDK_DIR}/platforms/android-36/framework.aidl" \
  -o"${BUILD_DIR}/gen" \
  "${APP_DIR}/src/main/aidl/android/support/customtabs/ICustomTabsService.aidl"

# 3. Compile & Link Android resources with aapt2
"${BUILD_TOOLS}/aapt2" compile \
  --dir "${APP_DIR}/src/main/res" \
  -o "${BUILD_DIR}/compiled_res/resources.zip"

"${BUILD_TOOLS}/aapt2" link \
  -I "${PLATFORM_JAR}" \
  --manifest "${APP_DIR}/src/main/AndroidManifest.xml" \
  --java "${BUILD_DIR}/gen" \
  --min-sdk-version 26 \
  --target-sdk-version 36 \
  -o "${BUILD_DIR}/unaligned.apk" \
  "${BUILD_DIR}/compiled_res/resources.zip"

# 4. Compile Java sources (targeting Java 11 bytecode for d8)
find "${APP_DIR}/src/main/java" "${BUILD_DIR}/gen" -name "*.java" > "${BUILD_DIR}/sources.txt"
javac \
  --release 11 \
  -cp "${PLATFORM_JAR}" \
  -d "${BUILD_DIR}/classes" \
  @"${BUILD_DIR}/sources.txt"

# 5. Convert JVM classes to Android Dalvik DEX bytecode with d8
find "${BUILD_DIR}/classes" -name "*.class" > "${BUILD_DIR}/classes.txt"
"${BUILD_TOOLS}/d8" \
  --lib "${PLATFORM_JAR}" \
  --min-api 26 \
  --output "${BUILD_DIR}/dex" \
  $(cat "${BUILD_DIR}/classes.txt")

# 6. Package classes.dex uncompressed (ZIP_STORED) for Android ART direct mmap & zipalign on 4-byte boundary
ROOT_DIR="${ROOT_DIR}" python3 - <<'PYEOF'
import os, zipfile
root = os.environ["ROOT_DIR"]
with zipfile.ZipFile(f"{root}/android-pixel/build/unaligned.apk", "a", compression=zipfile.ZIP_STORED) as zf:
    zf.write(f"{root}/android-pixel/build/dex/classes.dex", arcname="classes.dex")
PYEOF

"${BUILD_TOOLS}/zipalign" -f -p 4 \
  "${BUILD_DIR}/unaligned.apk" \
  "${BUILD_DIR}/aligned.apk"

# 7. Create persistent RSA-2048 signing keystore (if not present) and sign APK (v1 + v2 + v3)
if [ ! -f "${KEYSTORE_PATH}" ]; then
  keytool -genkeypair \
    -v \
    -keystore "${KEYSTORE_PATH}" \
    -storepass "${KEYSTORE_PASS}" \
    -keypass "${KEYSTORE_PASS}" \
    -alias "sidelinepixel" \
    -keyalg RSA \
    -keysize 2048 \
    -validity 10000 \
    -dname "CN=Sideline Family Football, OU=Family Gridiron, O=Sideline Family, L=US, ST=US, C=US"
fi

FINAL_APK="${ROOT_DIR}/public/downloads/SidelineFamily-Pixel.apk"
"${BUILD_TOOLS}/apksigner" sign \
  --ks "${KEYSTORE_PATH}" \
  --ks-key-alias "sidelinepixel" \
  --ks-pass "pass:${KEYSTORE_PASS}" \
  --key-pass "pass:${KEYSTORE_PASS}" \
  --v1-signing-enabled true \
  --v2-signing-enabled true \
  --v3-signing-enabled true \
  --out "${FINAL_APK}" \
  "${BUILD_DIR}/aligned.apk"

# 8. Extract exact SHA-256 certificate fingerprint and write Digital Asset Links
CERT_INFO=$("${BUILD_TOOLS}/apksigner" verify --verbose --print-certs "${FINAL_APK}")
SHA256_RAW=$(printf '%s\n' "${CERT_INFO}" | awk '/Signer #1 certificate SHA-256 digest:/ {print $NF; exit}')
SHA256_COLON=$(printf '%s' "${SHA256_RAW}" | sed 's/../&:/g; s/:$//' | tr '[:lower:]' '[:upper:]')

cat > "${ROOT_DIR}/public/.well-known/assetlinks.json" <<EOF
[
  {
    "relation": [
      "delegate_permission/common.handle_all_urls"
    ],
    "target": {
      "namespace": "android_app",
      "package_name": "com.sidelinefamily.football",
      "sha256_cert_fingerprints": [
        "${SHA256_COLON}"
      ]
    }
  }
]
EOF

echo "APK successfully compiled, aligned, and signed: ${FINAL_APK}"
ls -lh "${FINAL_APK}"
echo "Digital Asset Links SHA-256: ${SHA256_COLON}"
