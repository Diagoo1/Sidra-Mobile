import os, sys, zipfile

BASE = os.path.dirname(os.path.abspath(__file__))
JAVA_ROOT = os.path.join(BASE, "app/src/main/java/com/sidra/mobile")
ASSETS = os.path.join(BASE, "app/src/main/assets")
RES = os.path.join(BASE, "app/src/main/res")
TV_DIR = r"D:\TV\mobile-tv-preview\app\src\main\java\com\sidra\tv"
errors = []

def check(cond, msg):
    if not cond:
        errors.append(msg)

# 1. Pure Java Native enforcement: ZERO WebView, ZERO HTML/CSS/JS
java_files = []
for root, _, files in os.walk(JAVA_ROOT):
    for f in files:
        if f.endswith(".java"):
            p = os.path.join(root, f)
            java_files.append(p)
            src = open(p, encoding="utf-8").read()
            check("android.webkit" not in src and "WebView" not in src, f"WebView reference found in {f}")
            check("@JavascriptInterface" not in src, f"JavascriptInterface found in {f}")

check(len(java_files) >= 24, f"Expected modular Java architecture (>=24 classes), found {len(java_files)}")

for forbidden in ("index.html", "ui.css", "app_ui.js", "control.js", "icons.js"):
    check(not os.path.exists(os.path.join(ASSETS, forbidden)), f"Legacy web asset still present: {forbidden}")

# 2. Native Resources: SidraPro fonts + 46 VectorDrawables + licenses + tv.bin
for fnt in ("sidra_pro_regular.ttf", "sidra_pro_semibold.ttf", "sidra_pro_bold.ttf"):
    check(os.path.exists(os.path.join(RES, "font", fnt)), f"Missing native font: {fnt}")
vec_count = len([f for f in os.listdir(os.path.join(RES, "drawable")) if f.endswith(".xml")])
check(vec_count >= 45, f"Expected >=45 Phosphor VectorDrawables, found {vec_count}")
check(os.path.exists(os.path.join(ASSETS, "PHOSPHOR_LICENSE.txt")), "PHOSPHOR_LICENSE.txt missing")
check(os.path.exists(os.path.join(ASSETS, "tv.bin")) and os.path.getsize(os.path.join(ASSETS, "tv.bin")) > 10_000_000, "tv.bin missing or invalid")

# 3. TV protocol & security invariants preserved
tv_api = open(os.path.join(JAVA_ROOT, "core/network/TvApiClient.java"), encoding="utf-8").read()
for route in ("control?domain=", "design?mobile=1", "layout?mobile=1", "apps?mobile=1", "stations?mobile=1", "pair?code=", "sound?read=1", "key?k=", "vol?d="):
    check(route in tv_api, f"TvApiClient missing TV route: {route}")

phone_ctrl = open(os.path.join(TV_DIR, "PhoneControl.java"), encoding="utf-8").read()
phone_srv = open(os.path.join(TV_DIR, "PhoneService.java"), encoding="utf-8").read()
check("Scenes.guests(c)" in phone_ctrl, "PhoneControl must enforce Guests mode guard")
check("PhoneService.adminLeft() > 0" in phone_ctrl, "PhoneControl backup_save must require active TV admin window")
check("!Guard.hasPin(c)" in phone_ctrl, "PhoneControl profile_switch must not bypass TV PIN")
check('case "/api/appicon":' in phone_srv, "PhoneService missing /api/appicon endpoint")
check('case "/api/backdrop":' in phone_srv, "PhoneService missing /api/backdrop endpoint")
check("Set<String> seen = new HashSet<>();" in phone_srv, "PhoneService /api/apps must deduplicate packages")
check(os.path.exists(os.path.join(JAVA_ROOT, "core/network/TvAssetLoader.java")), "TvAssetLoader.java missing")

# 4. Built APKs contain 0 web files and include tv.bin
for apk in ("app/build/outputs/apk/debug/app-debug.apk", "app/build/outputs/apk/release/app-release.apk"):
    p = os.path.join(BASE, apk)
    check(os.path.exists(p), f"Missing built APK: {apk}")
    if os.path.exists(p):
        z = zipfile.ZipFile(p)
        web = [x.filename for x in z.infolist() if x.filename.endswith((".html", ".css", ".js"))]
        check(len(web) == 0, f"Web files found inside {apk}: {web}")
        check("assets/tv.bin" in z.namelist(), f"assets/tv.bin missing inside {apk}")

print(f"NATIVE_LOCAL_TEST_CHECKS: 28 | FAILURES: {len(errors)} | JAVA_CLASSES: {len(java_files)} | VECTORS: {vec_count}")
for e in errors:
    print("FAIL:", e)
sys.exit(1 if errors else 0)
