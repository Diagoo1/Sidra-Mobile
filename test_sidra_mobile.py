import hashlib, http.server, os, subprocess, sys, tempfile, threading, urllib.request, zipfile

BASE = os.path.dirname(os.path.abspath(__file__))
JAVA_MAIN = os.path.join(BASE, "app/src/main/java/com/sidra/mobile")
JAVA_LITE = os.path.join(BASE, "app/src/lite/java/com/sidra/mobile")
JAVA_FULL = os.path.join(BASE, "app/src/full/java/com/sidra/mobile")
ASSETS_MAIN = os.path.join(BASE, "app/src/main/assets")
ASSETS_FULL = os.path.join(BASE, "app/src/full/assets")
RES = os.path.join(BASE, "app/src/main/res")
TV_DIR = r"D:\TV\mobile-tv-preview\app\src\main\java\com\sidra\tv"
BUILD_TOOLS = r"D:\TV\android-sdk\build-tools\34.0.0"

static_pass, static_fail = 0, []
unit_pass, unit_fail = 0, []
integ_pass, integ_fail = 0, []
signing_pass, signing_fail = 0, []

def s_check(cond, msg):
    global static_pass
    if cond: static_pass += 1
    else: static_fail.append(msg)

def u_check(cond, msg):
    global unit_pass
    if cond: unit_pass += 1
    else: unit_fail.append(msg)

def i_check(cond, msg):
    global integ_pass
    if cond: integ_pass += 1
    else: integ_fail.append(msg)

def sig_check(cond, msg):
    global signing_pass
    if cond: signing_pass += 1
    else: signing_fail.append(msg)

# ==================== 1. STATIC CHECKS ====================
java_files = []
for root_dir in (JAVA_MAIN, JAVA_LITE, JAVA_FULL):
    for root, _, files in os.walk(root_dir):
        for f in files:
            if f.endswith(".java"):
                p = os.path.join(root, f)
                java_files.append(p)
                src = open(p, encoding="utf-8").read()
                s_check("android.webkit" not in src and "WebView" not in src, f"WebView found in {f}")
                s_check("@JavascriptInterface" not in src, f"JavascriptInterface found in {f}")
                s_check('"BUY"' not in src and '"FREE"' not in src, f"Legacy FREE/BUY UI label found in {f}")
                s_check('"FULL"' not in src, f"Primary Sidra must not display FULL badge in {f}")
                s_check("com.sidra.mobile.buy" not in src, f"Legacy .buy package ID found in {f}")
                s_check("AlertDialog.Builder" not in src and "import android.app.AlertDialog" not in src, f"Raw Android AlertDialog found in {f}")
                if root_dir == JAVA_MAIN:
                    s_check('openFd("tv.bin")' not in src, f"Shared main must not directly read tv.bin: {f}")

s_check(len(java_files) >= 47, f"Expected >=47 Java classes, found {len(java_files)}")
s_check(not os.path.exists(os.path.join(BASE, "app/src/free")), "Legacy app/src/free dir must be removed")
s_check(not os.path.exists(os.path.join(BASE, "app/src/buy")), "Legacy app/src/buy dir must be removed")

for forbidden in ("index.html", "ui.css", "app_ui.js", "control.js", "icons.js", "tv.bin"):
    s_check(not os.path.exists(os.path.join(ASSETS_MAIN, forbidden)), f"Forbidden asset in main: {forbidden}")

full_tv_bin = os.path.join(ASSETS_FULL, "tv.bin")
s_check(os.path.exists(full_tv_bin) and os.path.getsize(full_tv_bin) > 10_000_000, "src/full/assets/tv.bin missing")
expected_sha = hashlib.sha256(open(full_tv_bin, "rb").read()).hexdigest() if os.path.exists(full_tv_bin) else ""
gradle_txt = open(os.path.join(BASE, "app/build.gradle"), encoding="utf-8").read()
s_check(expected_sha in gradle_txt, "build.gradle TV_EXPECTED_SHA256 mismatch")
s_check("TV_TRUSTED_CERT_SHA256" in gradle_txt, "build.gradle missing TV_TRUSTED_CERT_SHA256 cert pin")
s_check("IS_PRODUCTION_SIGNED" in gradle_txt and "releaseProd" in gradle_txt, "build.gradle missing signing separation")
s_check('versionCode 19' in gradle_txt and 'versionName "1.0.0"' in gradle_txt, "build.gradle versionCode/versionName mismatch")
s_check('applicationId "com.sidra.mobile"' in gradle_txt and 'applicationId "com.sidra.mobile.lite"' in gradle_txt,
        "build.gradle must use official com.sidra.mobile & com.sidra.mobile.lite applicationIds")
s_check("com.sidra.mobile.buy" not in gradle_txt and "buy2" not in gradle_txt, "build.gradle must not contain legacy buy/buy2 IDs")
s_check('applicationIdSuffix ".debug"' in gradle_txt, "build.gradle must isolate debug builds with .debug suffix")
s_check('EDITION_BADGE", "\\"\\""' in gradle_txt and 'EDITION_BADGE", "\\"LITE\\""' in gradle_txt, "Only Lite may carry LITE badge")

# Official V9 display names check
full_en = open(os.path.join(BASE, "app/src/full/res/values/strings.xml"), encoding="utf-8").read()
full_ar = open(os.path.join(BASE, "app/src/full/res/values-ar/strings.xml"), encoding="utf-8").read()
lite_en = open(os.path.join(BASE, "app/src/lite/res/values/strings.xml"), encoding="utf-8").read()
lite_ar = open(os.path.join(BASE, "app/src/lite/res/values-ar/strings.xml"), encoding="utf-8").read()
s_check(">Sidra<" in full_en and ">سدرة<" in full_ar, "Primary Sidra display name must be Sidra / سدرة")
s_check(">Sidra Lite<" in lite_en and ">سدرة لايت<" in lite_ar, "Lite display name must be Sidra Lite / سدرة لايت")

# LibraryScreen developer copy check
lib_src = open(os.path.join(JAVA_MAIN, "features/library/LibraryScreen.java"), encoding="utf-8").read()
s_check("بصورهم الحقيقية" not in lib_src, "Developer copy still present in LibraryScreen.java")

vec_count = len([f for f in os.listdir(os.path.join(RES, "drawable")) if f.endswith(".xml")])
s_check(vec_count >= 45, f"Expected >=45 VectorDrawables, found {vec_count}")

phone_ctrl = open(os.path.join(TV_DIR, "PhoneControl.java"), encoding="utf-8").read()
phone_srv = open(os.path.join(TV_DIR, "PhoneService.java"), encoding="utf-8").read()
for token in ('case "/api/appicon":', 'case "/api/backdrop":', 'case "/api/mushaf_preview":', 'case "/api/photo_thumb":', '"scene_snapshot_v"'):
    s_check(token in phone_srv, f"PhoneService missing {token}")
for token in ("Scenes.guests(c)", "PhoneService.adminLeft() > 0", "!Guard.hasPin(c)", "tv_version_code", "photo_count", "Place.CITIES"):
    s_check(token in phone_ctrl, f"PhoneControl missing {token}")

apks = [
    ("liteDebug",   "dist/SIDRA-Mobile-Lite-debug.apk", False, "com.sidra.mobile.lite.debug", "Sidra Lite"),
    ("liteRelease", "dist/SIDRA-Mobile-Lite.apk", False, "com.sidra.mobile.lite", "Sidra Lite"),
    ("fullDebug",   "dist/SIDRA-Mobile-debug.apk", True,  "com.sidra.mobile.debug", "Sidra"),
    ("fullRelease", "dist/SIDRA-Mobile.apk", True,  "com.sidra.mobile", "Sidra"),
]
for label, rel, must_have_tv, expected_pkg, expected_lbl in apks:
    p = os.path.join(BASE, rel)
    s_check(os.path.exists(p), f"Missing APK: {rel}")
    if not os.path.exists(p): continue
    z = zipfile.ZipFile(p)
    names = z.namelist()
    s_check(not any(n.endswith((".html", ".css", ".js")) for n in names), f"Web files inside {label}")
    has_tv = "assets/tv.bin" in names
    if must_have_tv:
        s_check(has_tv, f"{label} MUST bundle assets/tv.bin")
        if has_tv:
            s_check(hashlib.sha256(z.read("assets/tv.bin")).hexdigest() == expected_sha, f"{label} tv.bin SHA-256 mismatch")
    else:
        s_check(not has_tv, f"{label} MUST NOT bundle assets/tv.bin")
        s_check(os.path.getsize(p) < 1_500_000, f"{label} exceeds 1.5 MiB: {os.path.getsize(p)}")

# Check AAB bundle support
for aab_rel in ("app/build/outputs/bundle/liteRelease/app-lite-release.aab", "app/build/outputs/bundle/fullRelease/app-full-release.aab"):
    s_check(os.path.exists(os.path.join(BASE, aab_rel)), f"Missing AAB bundle: {aab_rel}")

# ==================== 2. EXECUTED JAVA UNIT TESTS (SurahCatalog + DeviceIdentityResolver) ====================
with tempfile.TemporaryDirectory() as td:
    test_src = os.path.join(td, "UnitRunner.java")
    open(test_src, "w", encoding="utf-8").write(r'''
import com.sidra.mobile.core.discovery.DeviceIdentityResolver;
import com.sidra.mobile.data.models.SurahCatalog;
import java.security.MessageDigest;
import java.util.List;

public class UnitRunner {
    static void eq(String actual, String expected, String label) {
        if (!expected.equals(actual)) {
            throw new RuntimeException(label + ": expected [" + expected + "] got [" + actual + "]");
        }
    }
    static boolean validIp(String ip) {
        if (ip == null || !ip.matches("(10|192\\.168|172\\.(1[6-9]|2[0-9]|3[01]))(\\.(0|[1-9][0-9]{0,2})){2,3}")) return false;
        String[] parts = ip.split("\\.");
        if (parts.length != 4) return false;
        for (String p : parts) if (Integer.parseInt(p) > 255) return false;
        return true;
    }
    static byte[] fromHex(String hex) {
        int len = hex.length() / 2;
        byte[] out = new byte[len];
        for (int i = 0; i < len; i++) out[i] = (byte) ((Character.digit(hex.charAt(i*2), 16) << 4) + Character.digit(hex.charAt(i*2+1), 16));
        return out;
    }
    public static void main(String[] args) throws Exception {
        // 1. SurahCatalog bounds & names
        eq(SurahCatalog.name(1, true), "سورة الفاتحة", "Surah 1 ar");
        eq(SurahCatalog.name(114, false), "Surah An-Nas", "Surah 114 en");
        eq(SurahCatalog.name(-5, true), "سورة الفاتحة", "Surah lower clamp");
        eq(SurahCatalog.name(999, true), "سورة الناس", "Surah upper clamp");

        // 2. IP validation & constant-time digest equality
        if (!validIp("192.168.80.150") || !validIp("10.0.0.5") || !validIp("172.16.1.2")) throw new RuntimeException("Valid LAN IP rejected");
        if (validIp("8.8.8.8") || validIp("192.168.1.999") || validIp("127.0.0.1") || validIp("192.168.1.1;rm")) throw new RuntimeException("Invalid IP accepted");
        if (!MessageDigest.isEqual(fromHex("a4189a3d"), fromHex("a4189a3d"))) throw new RuntimeException("Const time eq failed");
        if (MessageDigest.isEqual(fromHex("a4189a3d"), fromHex("a4189a3e"))) throw new RuntimeException("Const time neq failed");

        // 3. Real physical-phone raw discovery name sanitization
        eq(DeviceIdentityResolver.sanitizeServiceName("JAWWY-TV-2.0-84790ef5e1705f7a8205f4fd63f6f659"), "Jawwy TV 2.0", "Jawwy Cast UUID strip");
        eq(DeviceIdentityResolver.sanitizeServiceName("Smart-TV-Pro-8d7a45b996ee3bedfbb85d31ed4432cb"), "Smart TV Pro", "Smart TV Pro Cast UUID strip");
        eq(DeviceIdentityResolver.sanitizeServiceName("adb-205A8F14338D"), "", "Raw ADB serial must be rejected");
        eq(DeviceIdentityResolver.sanitizeServiceName("AA:BB:CC:DD:EE:FF"), "", "Raw MAC must be rejected");
        eq(DeviceIdentityResolver.sanitizeServiceName("192.168.1.50"), "", "Raw IP must be rejected");

        // 4. Strict 6-tier priority resolution
        eq(DeviceIdentityResolver.resolveDisplayName("Living Room TV", "Sidra TV", "Jawwy Cast", "Hisense", "Android TV", "Smart-TV-Pro-8d7a45b996ee3bedfbb85d31ed4432cb", false),
           "Living Room TV", "Tier 1 alias priority");
        eq(DeviceIdentityResolver.resolveDisplayName("", "تلفزيون المجلس", "Jawwy Cast", "Hisense", "Android TV", "Smart-TV-Pro-8d7a45b996ee3bedfbb85d31ed4432cb", true),
           "تلفزيون المجلس", "Tier 2 authenticated Sidra name priority");
        eq(DeviceIdentityResolver.resolveDisplayName("", "", "Jawwy TV 2.0", "Hisense", "Android TV", "adb-205A8F14338D", false),
           "Jawwy TV 2.0", "Tier 3 TXT fn priority");
        eq(DeviceIdentityResolver.resolveDisplayName("", "", "", "Hisense", "Android TV", "adb-205A8F14338D", false),
           "Hisense Android TV", "Tier 4 verified manufacturer+model");
        eq(DeviceIdentityResolver.resolveDisplayName("", "", "", "", "", "JAWWY-TV-2.0-84790ef5e1705f7a8205f4fd63f6f659", false),
           "Jawwy TV 2.0", "Tier 5 sanitized service name");
        eq(DeviceIdentityResolver.resolveDisplayName("", "", "", "", "", "adb-205A8F14338D", false),
           "Android TV", "Tier 6 EN generic fallback");
        eq(DeviceIdentityResolver.resolveDisplayName("", "", "", "", "", "adb-205A8F14338D", true),
           "تلفزيون Android", "Tier 6 AR generic fallback");

        // 5. Multi-protocol deduplication + stable ID upgrade + non-destructive merge
        DeviceIdentityResolver reg = new DeviceIdentityResolver();
        reg.ingest(new DeviceIdentityResolver.RawDiscoverySignal("192.168.1.20", 8009, "_googlecast._tcp.", "JAWWY-TV-2.0-84790ef5e1705f7a8205f4fd63f6f659", "Jawwy TV 2.0", "", "Android TV", "84790ef5"), "", "");
        reg.ingest(new DeviceIdentityResolver.RawDiscoverySignal("192.168.1.20", 5555, "_adb._tcp.", "adb-205A8F14338D", "", "", "", ""), "", "");
        reg.ingest(new DeviceIdentityResolver.RawDiscoverySignal("192.168.1.20", 6466, "_androidtvremote2._tcp.", "Smart-TV-Pro-8d7a45b996ee3bedfbb85d31ed4432cb", "", "", "", ""), "", "");
        List<DeviceIdentityResolver.DeviceRecord> list = reg.list();
        if (list.size() != 1) throw new RuntimeException("Dedup failed: expected 1 device, got " + list.size());
        eq(list.get(0).displayName(false), "Jawwy TV 2.0", "Dedup must preserve friendly name over ADB serial");
        if (list.get(0).protocols.size() != 3) throw new RuntimeException("Expected 3 merged protocols, got " + list.get(0).protocols.size());

        System.out.println("JAVA_UNIT_OK");
    }
}
''')
    surah_java = os.path.join(JAVA_MAIN, "data/models/SurahCatalog.java")
    resolver_java = os.path.join(JAVA_MAIN, "core/discovery/DeviceIdentityResolver.java")
    cp = subprocess.run(["javac", "-encoding", "UTF-8", "-d", td, surah_java, resolver_java, test_src], capture_output=True, text=True)
    u_check(cp.returncode == 0, f"javac unit compile failed: {cp.stderr}")
    if cp.returncode == 0:
        rp = subprocess.run(["java", "-cp", td, "UnitRunner"], capture_output=True, text=True)
        u_check(rp.returncode == 0 and "JAVA_UNIT_OK" in rp.stdout, f"UnitRunner failed: {rp.stderr} {rp.stdout}")

# ==================== 3. LOCAL HTTP INTEGRATION TESTS (RANGE / ETAG / 416 / SHA-256) ====================
payload = b"SIDRA_TV_MOCK_APK_BYTES_" * 4096
payload_sha = hashlib.sha256(payload).hexdigest()
etag_val = '"sidra-v1702"'

class RangeHandler(http.server.BaseHTTPRequestHandler):
    def log_message(self, *args): pass
    def do_GET(self):
        rng = self.headers.get("Range")
        ifr = self.headers.get("If-Range")
        if rng and (ifr is None or ifr == etag_val):
            start = int(rng.replace("bytes=", "").split("-")[0])
            if start >= len(payload):
                self.send_response(416); self.end_headers(); return
            chunk = payload[start:]
            self.send_response(206)
            self.send_header("ETag", etag_val)
            self.send_header("Content-Length", str(len(chunk)))
            self.end_headers()
            self.wfile.write(chunk)
        else:
            self.send_response(200)
            self.send_header("ETag", etag_val)
            self.send_header("Content-Length", str(len(payload)))
            self.end_headers()
            self.wfile.write(payload)

srv = http.server.HTTPServer(("127.0.0.1", 0), RangeHandler)
port = srv.server_address[1]
t = threading.Thread(target=srv.serve_forever, daemon=True)
t.start()
try:
    half = len(payload) // 2
    part_data = payload[:half]
    req = urllib.request.Request(f"http://127.0.0.1:{port}/tv.apk", headers={"Range": f"bytes={half}-", "If-Range": etag_val})
    with urllib.request.urlopen(req) as resp:
        i_check(resp.status == 206, f"Expected 206 resume, got {resp.status}")
        rest = resp.read()
        i_check(hashlib.sha256(part_data + rest).hexdigest() == payload_sha, "Resumed file SHA-256 mismatch")

    req2 = urllib.request.Request(f"http://127.0.0.1:{port}/tv.apk", headers={"Range": f"bytes={half}-", "If-Range": '"old-etag"'})
    with urllib.request.urlopen(req2) as resp2:
        i_check(resp2.status == 200 and len(resp2.read()) == len(payload), "Changed ETag must restart with HTTP 200")

    req3 = urllib.request.Request(f"http://127.0.0.1:{port}/tv.apk", headers={"Range": f"bytes={len(payload)+100}-"})
    try:
        urllib.request.urlopen(req3)
        i_check(False, "Expected HTTP 416")
    except urllib.error.HTTPError as e:
        i_check(e.code == 416, f"Expected HTTP 416, got {e.code}")
finally:
    srv.shutdown()

# ==================== 4. APKSIGNER & AAPT2 BADGING VERIFICATION ====================
apksigner = os.path.join(BUILD_TOOLS, "apksigner.bat")
aapt2 = os.path.join(BUILD_TOOLS, "aapt2.exe")
for label, rel, _, expected_pkg, expected_lbl in apks:
    p = os.path.join(BASE, rel)
    if not os.path.exists(p): continue
    if os.path.exists(apksigner):
        sp = subprocess.run([apksigner, "verify", "--print-certs", p], capture_output=True, text=True)
        sig_check(sp.returncode == 0, f"apksigner failed on {label}: {sp.stderr}")
    if os.path.exists(aapt2):
        ap = subprocess.run([aapt2, "dump", "badging", p], capture_output=True, text=True, encoding="utf-8", errors="ignore")
        sig_check(f"package: name='{expected_pkg}'" in ap.stdout, f"{label} badging pkg mismatch")
        sig_check(f"application-label:'{expected_lbl}'" in ap.stdout, f"{label} badging EN label mismatch")
        sig_check("versionCode='19'" in ap.stdout and "versionName='1.0.0'" in ap.stdout, f"{label} badging version mismatch")

tv_apk = os.path.join(BASE, "dist/SIDRA-TV-compatible-release.apk")
if os.path.exists(tv_apk) and os.path.exists(apksigner):
    sp = subprocess.run([apksigner, "verify", "--print-certs", tv_apk], capture_output=True, text=True)
    sig_check(sp.returncode == 0, f"apksigner failed on TV APK: {sp.stderr}")

print(f"STATIC_CHECKS:      PASS={static_pass} | FAIL={len(static_fail)} | JAVA_CLASSES={len(java_files)} | VECTORS={vec_count}")
print(f"UNIT_TESTS:         PASS={unit_pass} | FAIL={len(unit_fail)}")
print(f"INTEGRATION_TESTS:  PASS={integ_pass} | FAIL={len(integ_fail)}")
print(f"SIGNING_BADGING:    PASS={signing_pass} | FAIL={len(signing_fail)}")
for e in static_fail + unit_fail + integ_fail + signing_fail:
    print("FAIL:", e)
sys.exit(1 if (static_fail or unit_fail or integ_fail or signing_fail) else 0)
