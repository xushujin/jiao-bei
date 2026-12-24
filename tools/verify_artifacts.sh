#!/usr/bin/env bash
# Builds a release-asset directory and verifies the real APK / AAB binaries.
# Usage (after assembleRelease + bundleRelease):
#   tools/verify_artifacts.sh
# Requires: ANDROID_HOME (or ANDROID_SDK_ROOT) with build-tools 37.0.0, JAVA_HOME (jarsigner), unzip, sha256sum, python3.
set -euo pipefail

cd "$(dirname "$0")/.."

VERSION="$(grep -E '^APP_VERSION_NAME=' gradle.properties | head -1 | cut -d= -f2 | tr -d '[:space:]')"
CODE="$(grep -E '^APP_VERSION_CODE=' gradle.properties | head -1 | cut -d= -f2 | tr -d '[:space:]')"
if [[ -z "$VERSION" || -z "$CODE" ]]; then
  echo "Cannot read APP_VERSION_NAME / APP_VERSION_CODE from gradle.properties" >&2
  exit 1
fi

APK_IN="app/build/outputs/apk/release/app-release.apk"
AAB_IN="app/build/outputs/bundle/release/app-release.aab"
for f in "$APK_IN" "$AAB_IN"; do
  if [[ ! -f "$f" ]]; then
    echo "Missing release artifact: $f (run ./gradlew :app:assembleRelease :app:bundleRelease first)" >&2
    exit 1
  fi
done

SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [[ -z "$SDK" ]]; then
  echo "ANDROID_HOME or ANDROID_SDK_ROOT must point to the Android SDK" >&2
  exit 1
fi
BUILD_TOOLS="${ANDROID_BUILD_TOOLS:-$SDK/build-tools/37.0.0}"
APKSIGNER="$BUILD_TOOLS/apksigner"
AAPT2="$BUILD_TOOLS/aapt2"
JARSIGNER="${JAVA_HOME:+$JAVA_HOME/bin/}jarsigner"
for tool in "$APKSIGNER" "$AAPT2"; do
  [[ -x "$tool" ]] || { echo "Missing tool: $tool" >&2; exit 1; }
done
command -v "$JARSIGNER" >/dev/null 2>&1 || { echo "Missing jarsigner (set JAVA_HOME)" >&2; exit 1; }
command -v unzip >/dev/null 2>&1 || { echo "Missing unzip" >&2; exit 1; }
command -v sha256sum >/dev/null 2>&1 || { echo "Missing sha256sum" >&2; exit 1; }

OUT_DIR="build/release-assets"
REPORT_DIR="build/verify-reports"
rm -rf "$OUT_DIR"
mkdir -p "$OUT_DIR" "$REPORT_DIR"
APK="$OUT_DIR/JiaoBei-$VERSION.apk"
AAB="$OUT_DIR/JiaoBei-$VERSION.aab"
cp "$APK_IN" "$APK"
cp "$AAB_IN" "$AAB"

echo "[1/6] ZIP container integrity"
unzip -tqq "$APK"
unzip -tqq "$AAB"
unzip -Z1 "$APK" > "$REPORT_DIR/apk-entries.txt"
unzip -Z1 "$AAB" > "$REPORT_DIR/aab-entries.txt"
grep -q '^classes\.dex$' "$REPORT_DIR/apk-entries.txt"
grep -q '^base/manifest/AndroidManifest\.xml$' "$REPORT_DIR/aab-entries.txt"

echo "[2/6] APK signature (v2 + v3) and AAB signature"
"$APKSIGNER" verify --verbose --min-sdk-version 24 --print-certs "$APK" | tee "$REPORT_DIR/apksigner-verify.txt" >/dev/null
grep -q 'Verifies' "$REPORT_DIR/apksigner-verify.txt"
grep -q 'Verified using v2 scheme (APK Signature Scheme v2): true' "$REPORT_DIR/apksigner-verify.txt"
grep -q 'Verified using v3 scheme (APK Signature Scheme v3): true' "$REPORT_DIR/apksigner-verify.txt"
"$JARSIGNER" -verify "$AAB" > "$REPORT_DIR/aab-verify.txt" 2>&1
grep -q 'jar verified' "$REPORT_DIR/aab-verify.txt"

echo "[3/6] Manifest / badging checks"
"$AAPT2" dump badging "$APK" > "$REPORT_DIR/badging.txt"
grep -q "package: name='com.jiaobei.app' versionCode='$CODE' versionName='$VERSION'" "$REPORT_DIR/badging.txt"
grep -q "minSdkVersion:'28'" "$REPORT_DIR/badging.txt"
grep -q "targetSdkVersion:'37'" "$REPORT_DIR/badging.txt"
grep -q "application-label:'筊杯'" "$REPORT_DIR/badging.txt"
grep -q "uses-permission: name='android.permission.INTERNET'" "$REPORT_DIR/badging.txt"
grep -q "uses-permission: name='android.permission.REQUEST_INSTALL_PACKAGES'" "$REPORT_DIR/badging.txt"
grep -q "uses-permission: name='android.permission.WRITE_EXTERNAL_STORAGE' maxSdkVersion='28'" "$REPORT_DIR/badging.txt"
grep -q "uses-permission: name='android.permission.READ_EXTERNAL_STORAGE' maxSdkVersion='28'" "$REPORT_DIR/badging.txt"
grep -q "uses-feature-not-required: name='android.hardware.sensor.accelerometer'" "$REPORT_DIR/badging.txt"
grep -q "uses-feature-not-required: name='android.hardware.sensor.gyroscope'" "$REPORT_DIR/badging.txt"
grep -q "launchable-activity: name='com.jiaobei.app.MainActivity'" "$REPORT_DIR/badging.txt"
"$AAPT2" dump xmltree "$APK" --file AndroidManifest.xml > "$REPORT_DIR/manifest-tree.txt"
grep -q 'com.jiaobei.app.JiaoBeiApp' "$REPORT_DIR/manifest-tree.txt"
grep -q 'androidx.core.content.FileProvider' "$REPORT_DIR/manifest-tree.txt"
grep -q 'com.jiaobei.app.fileprovider' "$REPORT_DIR/manifest-tree.txt"
grep -q 'android.support.FILE_PROVIDER_PATHS' "$REPORT_DIR/manifest-tree.txt"
python3 - "$REPORT_DIR/manifest-tree.txt" <<'PYPERM'
import re, sys
from pathlib import Path
text = Path(sys.argv[1]).read_text()
blocks = text.split("E: uses-permission")[1:]
perms = {}
for block in blocks:
    segment = block.split("E: uses-")[0]
    name = re.search(r"android\.permission\.[A-Z0-9_]+", segment)
    if not name:
        continue
    max_sdk = re.search(r"maxSdkVersion\(0x01010271\)=(\d+)", segment)
    perms[name.group(0)] = int(max_sdk.group(1)) if max_sdk else None
expected = {
    "android.permission.INTERNET": None,
    "android.permission.REQUEST_INSTALL_PACKAGES": None,
    "android.permission.WRITE_EXTERNAL_STORAGE": 28,
}
assert perms == expected, f"unexpected manifest permissions: {perms}"
print(f"manifest permissions OK: {sorted(perms)}")
PYPERM

echo "[4/6] Bundled image / sound / icon binary checks"
"$AAPT2" dump resources "$APK" > "$REPORT_DIR/resources.txt"
map_res_path() {
  awk -v res="$1" '$0 ~ ("resource .* " res "$") { getline; match($0, /res\/[^ ]+/); print substr($0, RSTART, RLENGTH); exit }' "$REPORT_DIR/resources.txt"
}
APK_YANG="$(map_res_path 'drawable/cup_yang')"
APK_YIN="$(map_res_path 'drawable/cup_yin')"
APK_CLACK="$(map_res_path 'raw/cup_clack')"
APK_BRAND="$(map_res_path 'drawable/brand_logo')"
APK_LAUNCHER_ICON="$(map_res_path 'drawable/ic_launcher_foreground')"
APK_LAUNCHER_XML="$(map_res_path 'mipmap/ic_launcher')"
for pair in "cup_yang:$APK_YANG" "cup_yin:$APK_YIN" "cup_clack:$APK_CLACK" "brand_logo:$APK_BRAND" "ic_launcher_foreground:$APK_LAUNCHER_ICON"; do
  name="${pair%%:*}"
  path="${pair#*:}"
  [[ -n "$path" ]] || { echo "Missing resource mapping for $name in APK" >&2; exit 1; }
  unzip -p "$APK" "$path" > "$REPORT_DIR/apk-$name.bin"
done
[[ -n "$APK_LAUNCHER_XML" ]] || { echo "Missing adaptive mipmap/ic_launcher in APK" >&2; exit 1; }
"$AAPT2" dump xmltree "$APK" --file "$APK_LAUNCHER_XML" > "$REPORT_DIR/adaptive-icon-tree.txt"
for node in 'E: adaptive-icon' 'E: background' 'E: foreground' 'E: monochrome'; do
  grep -q "$node" "$REPORT_DIR/adaptive-icon-tree.txt"
done
unzip -p "$AAB" base/res/drawable-nodpi-v4/cup_yang.png > "$REPORT_DIR/aab-cup_yang.bin"
unzip -p "$AAB" base/res/drawable-nodpi-v4/cup_yin.png > "$REPORT_DIR/aab-cup_yin.bin"
unzip -p "$AAB" base/res/drawable-nodpi-v4/brand_logo.png > "$REPORT_DIR/aab-brand_logo.bin"
unzip -p "$AAB" base/res/drawable-nodpi-v4/ic_launcher_foreground.png > "$REPORT_DIR/aab-ic_launcher_foreground.bin"
unzip -p "$AAB" base/res/raw/cup_clack.wav > "$REPORT_DIR/aab-cup_clack.bin"
python3 - "$REPORT_DIR" <<'PYCHECK'
import hashlib, math, struct, sys, wave, zlib
from pathlib import Path
d = Path(sys.argv[1])
def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()
def decode_png(path):
    data = path.read_bytes()
    assert data[:8] == b"\x89PNG\r\n\x1a\n", "bad PNG signature"
    pos, idat, header = 8, b"", None
    while pos < len(data):
        length, kind = struct.unpack(">I4s", data[pos:pos + 8])
        body = data[pos + 8:pos + 8 + length]
        crc = struct.unpack(">I", data[pos + 8 + length:pos + 12 + length])[0]
        assert zlib.crc32(kind + body) & 0xffffffff == crc, "PNG chunk CRC mismatch"
        if kind == b"IHDR":
            w, h, depth, color, comp, filt, interlace = struct.unpack(">IIBBBBB", body)
            assert depth == 8 and comp == 0 and filt == 0 and interlace == 0
            assert color in (2, 6), f"unexpected PNG color type {color}"
            header = (w, h, depth, color)
        elif kind == b"IDAT":
            idat += body
        pos += 12 + length
    assert header is not None, "missing IHDR"
    w, h, depth, color = header
    channels = 3 if color == 2 else 4
    stride = w * channels
    raw = zlib.decompress(idat)
    assert len(raw) == h * (stride + 1), "IDAT size mismatch"
    prev, transparent, opaque, samples = bytearray(stride), 0, 0, set()
    for y in range(h):
        off = y * (stride + 1)
        ft = raw[off]
        assert ft in (0, 1, 2, 3, 4), "bad PNG filter type"
        line = bytearray(raw[off + 1:off + 1 + stride])
        bpp = channels
        for x in range(stride):
            a = line[x - bpp] if x >= bpp else 0
            b = prev[x]
            c = prev[x - bpp] if x >= bpp else 0
            if ft == 1:
                line[x] = (line[x] + a) & 255
            elif ft == 2:
                line[x] = (line[x] + b) & 255
            elif ft == 3:
                line[x] = (line[x] + ((a + b) // 2)) & 255
            elif ft == 4:
                p = a + b - c
                pa, pb, pc = abs(p - a), abs(p - b), abs(p - c)
                pr = a if pa <= pb and pa <= pc else (b if pb <= pc else c)
                line[x] = (line[x] + pr) & 255
        if channels == 4:
            for x in range(3, stride, 4):
                if line[x] == 0:
                    transparent += 1
                elif line[x] >= 240:
                    opaque += 1
        step = max(1, stride // 64)
        samples.update(line[::step])
        samples.update(line[1::step])
        samples.update(line[2::step])
        prev = line
    return w, h, color, transparent, opaque, len(samples)
def check_cup(path):
    w, h, color, transparent, opaque, tones = decode_png(path)
    assert (w, h, color) == (512, 512, 6), "cup PNG must be 512x512 RGBA"
    pixels = 512 * 512
    assert transparent > pixels * 0.25 and opaque > pixels * 0.05, "cup PNG lacks transparent cutout / opaque subject"
    assert tones >= 24, "cup PNG looks blank"
    return w, h, transparent, opaque
def check_logo(path, size):
    w, h, color, transparent, opaque, tones = decode_png(path)
    assert (w, h) == (size, size), f"logo PNG must be {size}x{size}"
    pixels = size * size
    if color == 6:
        assert opaque > pixels * 0.5, "logo PNG is mostly transparent"
    assert tones >= 24, "logo PNG looks blank / flat"
    return w, h, color, tones
def check_wav(path):
    with wave.open(str(path), "rb") as w:
        assert (w.getnchannels(), w.getsampwidth(), w.getframerate()) == (1, 2, 22050)
        frames = w.getnframes()
        samples = struct.unpack("<%dh" % frames, w.readframes(frames))
    assert 0.5 <= frames / 22050 <= 1.5
    rms = math.sqrt(sum(s * s for s in samples) / len(samples))
    peak = max(abs(s) for s in samples)
    assert peak > 5000 and rms > 200, "WAV is silent"
    return frames / 22050, peak, rms
for name in ("cup_yang", "cup_yin"):
    apk, aab = d / f"apk-{name}.bin", d / f"aab-{name}.bin"
    a = check_cup(apk); b = check_cup(aab)
    assert a == b and sha(apk) == sha(aab)
    print(f"{name}: PNG {a[0]}x{a[1]} RGBA, transparent={a[2]}, opaque={a[3]}, apk_sha256={sha(apk)}")
for name, size in (("brand_logo", 512), ("ic_launcher_foreground", 1024)):
    apk, aab = d / f"apk-{name}.bin", d / f"aab-{name}.bin"
    a = check_logo(apk, size); b = check_logo(aab, size)
    assert a == b and sha(apk) == sha(aab)
    print(f"{name}: PNG {a[0]}x{a[1]} color_type={a[2]}, tones={a[3]}, apk_sha256={sha(apk)}")
a = check_wav(d / "apk-cup_clack.bin"); b = check_wav(d / "aab-cup_clack.bin")
assert a == b and sha(d / "apk-cup_clack.bin") == sha(d / "aab-cup_clack.bin")
print(f"cup_clack: WAV {a[0]:.3f}s peak={a[1]} rms={a[2]:.1f}, apk_sha256={sha(d / 'apk-cup_clack.bin')}")
PYCHECK

echo "[5/6] SHA256SUMS.txt"
(
  cd "$OUT_DIR"
  sha256sum "JiaoBei-$VERSION.apk" "JiaoBei-$VERSION.aab" > SHA256SUMS.txt
  sha256sum -c SHA256SUMS.txt
)

echo "[6/6] Summary"
echo "version=$VERSION ($CODE)"
echo "apk=$APK ($(stat -c%s "$APK") bytes)"
echo "aab=$AAB ($(stat -c%s "$AAB") bytes)"
grep -m 6 -E 'Verifies|v2 scheme|v3 scheme|SHA-256 digest' "$REPORT_DIR/apksigner-verify.txt"
cat "$OUT_DIR/SHA256SUMS.txt"
echo "Real release artifacts verified."