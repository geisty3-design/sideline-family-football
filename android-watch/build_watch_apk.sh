#!/usr/bin/env bash
set -euo pipefail

export ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
WATCH_DIR="${ROOT_DIR}/android-watch"
PHONE_JAVA_DIR="${ROOT_DIR}/android-pixel/src/main/java/com/sidelinefamily/football"
BUILD_DIR="${WATCH_DIR}/build"
KEYSTORE_DIR="${ROOT_DIR}/android-pixel/keystore"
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
  "${WATCH_DIR}/src/main/res/mipmap-xxxhdpi"

# 1. Generate circular chronograph Wear OS launcher icon (192x192) for Google Pixel Watch 4
ROOT_DIR="${ROOT_DIR}" python3 - <<'PYEOF'
import math, os, pathlib, struct, zlib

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

def render_watch_icon(size):
    buf = bytearray(size * size * 4)
    cx = cy = size * 0.5
    max_r = size * 0.48
    ring_r = size * 0.435
    ring_w = size * 0.032
    cos_a = math.cos(math.radians(32.0))
    sin_a = math.sin(math.radians(32.0))
    rx = size * 0.255
    ry = size * 0.158

    for y in range(size):
        for x in range(size):
            r_acc = g_acc = b_acc = a_acc = 0
            for sy in (0.25, 0.75):
                for sx in (0.25, 0.75):
                    px = x + sx
                    py = y + sy
                    dx = px - cx
                    dy = py - cy
                    dist = math.hypot(dx, dy)
                    if dist > max_r:
                        continue
                    # True OLED black dial + emerald/gold dual chronograph bezel ring
                    cr, cg, cb = (8, 12, 16)
                    if abs(dist - ring_r) <= ring_w:
                        ang = (math.degrees(math.atan2(dy, dx)) + 90.0) % 360.0
                        if ang < 250.0:
                            cr, cg, cb = (92, 224, 133)
                        else:
                            cr, cg, cb = (245, 179, 36)

                    # Rotated football at center of watch dial
                    lx = dx * cos_a - dy * sin_a
                    ly = dx * sin_a + dy * cos_a
                    nx = lx / rx
                    if abs(nx) <= 1.04:
                        half_h = ry * max(0.0, 1.0 - nx * nx) ** 0.72
                        dist_edge = half_h - abs(ly)
                        border_w = size * 0.015
                        if dist_edge >= -border_w * 0.5:
                            if dist_edge < border_w * 0.7:
                                cr, cg, cb = (251, 247, 239)
                            else:
                                cr, cg, cb = (196, 77, 33)
                                if 0.54 <= abs(nx) <= 0.65:
                                    cr, cg, cb = (251, 247, 239)
                                lace_w = size * 0.012
                                if abs(lx) <= rx * 0.36 and abs(ly) <= lace_w:
                                    cr, cg, cb = (251, 247, 239)
                                for tick in (-0.24, -0.08, 0.08, 0.24):
                                    if abs(lx - rx * tick) <= lace_w * 0.85 and abs(ly) <= ry * 0.24:
                                        cr, cg, cb = (251, 247, 239)

                    r_acc += cr
                    g_acc += cg
                    b_acc += cb
                    a_acc += 255

            idx = (y * size + x) * 4
            buf[idx] = r_acc >> 2
            buf[idx + 1] = g_acc >> 2
            buf[idx + 2] = b_acc >> 2
            buf[idx + 3] = a_acc >> 2
    return bytes(buf)

root = os.environ["ROOT_DIR"]
icon_bytes = render_watch_icon(192)
write_png(f"{root}/android-watch/src/main/res/mipmap-xxxhdpi/ic_launcher.png", 192, 192, icon_bytes)
write_png(f"{root}/android-watch/src/main/res/mipmap-xxxhdpi/ic_launcher_round.png", 192, 192, icon_bytes)
print("Generated circular chronograph Pixel Watch 4 launcher PNG icons.")
PYEOF

# 2. Compile & Link Wear OS resources with aapt2
"${BUILD_TOOLS}/aapt2" compile \
  --dir "${WATCH_DIR}/src/main/res" \
  -o "${BUILD_DIR}/compiled_res/resources.zip"

"${BUILD_TOOLS}/aapt2" link \
  -I "${PLATFORM_JAR}" \
  --manifest "${WATCH_DIR}/src/main/AndroidManifest.xml" \
  --java "${BUILD_DIR}/gen" \
  --min-sdk-version 30 \
  --target-sdk-version 36 \
  -o "${BUILD_DIR}/unaligned.apk" \
  "${BUILD_DIR}/compiled_res/resources.zip"

# 3. Compile shared football engine + standalone Pixel Watch 4 Java sources
find "${WATCH_DIR}/src/main/java" "${BUILD_DIR}/gen" -name "*.java" > "${BUILD_DIR}/sources.txt"
cat >> "${BUILD_DIR}/sources.txt" <<EOF
${PHONE_JAVA_DIR}/FootballRulesEngine.java
${PHONE_JAVA_DIR}/BayflLeagueManager.java
${PHONE_JAVA_DIR}/GameState.java
${PHONE_JAVA_DIR}/UiTheme.java
${PHONE_JAVA_DIR}/ProStudioUi.java
${PHONE_JAVA_DIR}/EspnRosterClient.java
EOF

javac \
  --release 11 \
  -cp "${PLATFORM_JAR}" \
  -d "${BUILD_DIR}/classes" \
  @"${BUILD_DIR}/sources.txt"

# 4. Convert JVM classes to Android Dalvik DEX bytecode (Wear OS API 30+)
find "${BUILD_DIR}/classes" -name "*.class" > "${BUILD_DIR}/classes.txt"
"${BUILD_TOOLS}/d8" \
  --lib "${PLATFORM_JAR}" \
  --min-api 30 \
  --output "${BUILD_DIR}/dex" \
  $(cat "${BUILD_DIR}/classes.txt")

# 5. Package classes.dex uncompressed (ZIP_STORED) & zipalign on 4-byte boundary
ROOT_DIR="${ROOT_DIR}" python3 - <<'PYEOF'
import os, zipfile
root = os.environ["ROOT_DIR"]
with zipfile.ZipFile(f"{root}/android-watch/build/unaligned.apk", "a", compression=zipfile.ZIP_STORED) as zf:
    zf.write(f"{root}/android-watch/build/dex/classes.dex", arcname="classes.dex")
PYEOF

"${BUILD_TOOLS}/zipalign" -f -p 4 \
  "${BUILD_DIR}/unaligned.apk" \
  "${BUILD_DIR}/aligned.apk"

# 6. Sign with the same RSA-2048 keystore as SidelineFamily-Pixel.apk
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

WATCH_APK="${ROOT_DIR}/public/downloads/SidelineFamily-PixelWatch4.apk"
"${BUILD_TOOLS}/apksigner" sign \
  --ks "${KEYSTORE_PATH}" \
  --ks-key-alias "sidelinepixel" \
  --ks-pass "pass:${KEYSTORE_PASS}" \
  --key-pass "pass:${KEYSTORE_PASS}" \
  --v1-signing-enabled true \
  --v2-signing-enabled true \
  --v3-signing-enabled true \
  --out "${WATCH_APK}" \
  "${BUILD_DIR}/aligned.apk"
rm -f "${WATCH_APK}.idsig"

echo "Pixel Watch 4 Wear OS APK successfully compiled, aligned, and signed: ${WATCH_APK}"
ls -lh "${WATCH_APK}"
