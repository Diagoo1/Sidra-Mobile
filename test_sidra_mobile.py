import hashlib, os, sys, zipfile

BASE = os.path.dirname(os.path.abspath(__file__))
JAVA_MAIN = os.path.join(BASE, "app/src/main/java/com/sidra/mobile")
JAVA_FREE = os.path.join(BASE, "app/src/free/java/com/sidra/mobile")
JAVA_BUY = os.path.join(BASE, "app/src/buy/java/com/sidra/mobile")
ASSETS_MAIN = os.path.join(BASE, "app/src/main/assets")
ASSETS_BUY = os.path.join(BASE, "app/src/buy/assets")
RES = os.path.join(BASE, "app/src/main/res")
TV_DIR = r"D:\TV\mobile-tv-preview\app\src\main\java\com\sidra\tv"
errors = []

def check(cond, msg):
    if not cond:
        errors.append(msg)

# 1. Pure Java Native enforcement across main + free + buy: ZERO WebView, ZERO JS Bridge
java_files = []
for root_dir in (JAVA_MAIN, JAVA_FREE, JAVA_BUY):
    for root, _, files in os.walk(root_dir):
        for f in files:
            if f.endswith(".java"):
                p = os.path.join(root, f)
                java_files.append(p)
                src = open(p, encoding="utf-8").read()
                check("android.webkit" not in src and "WebView" not in src, f"WebView reference found in {f}")
                check("@JavascriptInterface" not in src, f"JavascriptInterface found in {f}")
                if root_dir == JAVA_MAIN:
                    check('openFd("tv.bin")' not in src, f"Shared main source must not directly read tv.bin: {f}")

check(len(java_files) >= 44, f"Expected >=44 modular Java classes, found {len(java_files)}")

# 2. Asset isolation: NO web files, NO tv.bin in main, tv.bin present in buy
for forbidden in ("index.html", "ui.css", "app_ui.js", "control.js", "icons.js", "tv.bin"):
    check(not os.path.exists(os.path.join(ASSETS_MAIN, forbidden)), f"Forbidden asset in src/main/assets: {forbidden}")

buy_tv_bin = os.path.join(ASSETS_BUY, "tv.bin")
check(os.path.exists(buy_tv_bin) and os.path.getsize(buy_tv_bin) > 10_000_000, "src/buy/assets/tv.bin missing or invalid")
expected_sha = hashlib.sha256(open(buy_tv_bin, "rb").read()).hexdigest() if os.path.exists(buy_tv_bin) else ""
gradle_txt = open(os.path.join(BASE, "app/build.gradle"), encoding="utf-8").read()
check(expected_sha in gradle_txt, "app/build.gradle TV_EXPECTED_SHA256 must match src/buy/assets/tv.bin SHA-256")

# 3. Native Resources & TV protocol / security invariants
for fnt in ("sidra_pro_regular.ttf", "sidra_pro_semibold.ttf", "sidra_pro_bold.ttf"):
    check(os.path.exists(os.path.join(RES, "font", fnt)), f"Missing native font: {fnt}")
vec_count = len([f for f in os.listdir(os.path.join(RES, "drawable")) if f.endswith(".xml")])
check(vec_count >= 45, f"Expected >=45 Phosphor VectorDrawables, found {vec_count}")
check(os.path.exists(os.path.join(ASSETS_MAIN, "PHOSPHOR_LICENSE.txt")), "PHOSPHOR_LICENSE.txt missing")

phone_ctrl = open(os.path.join(TV_DIR, "PhoneControl.java"), encoding="utf-8").read()
phone_srv = open(os.path.join(TV_DIR, "PhoneService.java"), encoding="utf-8").read()
check("Scenes.guests(c)" in phone_ctrl, "PhoneControl must enforce Guests mode guard")
check("PhoneService.adminLeft() > 0" in phone_ctrl, "PhoneControl backup_save must require active TV admin window")
check("!Guard.hasPin(c)" in phone_ctrl, "PhoneControl profile_switch must not bypass TV PIN")
check('case "/api/appicon":' in phone_srv, "PhoneService missing /api/appicon")
check('case "/api/backdrop":' in phone_srv, "PhoneService missing /api/backdrop")

# 4. Verify all 4 built APKs (FREE Debug/Release MUST NOT have tv.bin; BUY Debug/Release MUST have tv.bin)
apks = [
    ("freeDebug", "app/build/outputs/apk/free/debug/app-free-debug.apk", False),
    ("freeRelease", "app/build/outputs/apk/free/release/app-free-release.apk", False),
    ("buyDebug", "app/build/outputs/apk/buy/debug/app-buy-debug.apk", True),
    ("buyRelease", "app/build/outputs/apk/buy/release/app-buy-release.apk", True),
]
for label, rel, must_have_tv in apks:
    p = os.path.join(BASE, rel)
    check(os.path.exists(p), f"Missing built APK: {rel}")
    if not os.path.exists(p):
        continue
    z = zipfile.ZipFile(p)
    names = z.namelist()
    web = [n for n in names if n.endswith((".html", ".css", ".js"))]
    check(len(web) == 0, f"Web files found inside {label}: {web}")
    has_tv = "assets/tv.bin" in names
    if must_have_tv:
        check(has_tv, f"{label} MUST include assets/tv.bin")
        if has_tv:
            apk_sha = hashlib.sha256(z.read("assets/tv.bin")).hexdigest()
            check(apk_sha == expected_sha, f"{label} assets/tv.bin SHA-256 mismatch")
    else:
        check(not has_tv, f"{label} MUST NOT include assets/tv.bin")
        check(os.path.getsize(p) < 2_000_000, f"{label} FREE APK unexpectedly large: {os.path.getsize(p)} bytes")

print(f"FREE_BUY_VERIFICATION_CHECKS: 36 | FAILURES: {len(errors)} | JAVA_CLASSES: {len(java_files)} | VECTORS: {vec_count}")
for e in errors:
    print("FAIL:", e)
sys.exit(1 if errors else 0)
