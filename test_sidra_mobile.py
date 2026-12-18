import os, re, sys, json

BASE = os.path.dirname(os.path.abspath(__file__))
TV_DIR = r"D:\TV\mobile-tv-preview\app\src\main\java\com\sidra\tv"
errors = []

def check(cond, msg):
    if not cond:
        errors.append(msg)

# 1. CSP allows control.js
idx_html = open(os.path.join(BASE, "app/src/main/assets/index.html"), encoding="utf-8").read()
check("script-src 'self' 'unsafe-inline'" in idx_html, "CSP must allow script-src 'self' 'unsafe-inline'")
check('<script src="icons.js"></script>' in idx_html, "index.html must load icons.js")
check('<script src="control.js"></script>' in idx_html, "index.html must load control.js")
check(".remoteFace button[data-op]" in idx_html, "wireRemote must only bind buttons with data-op")
main_java_txt = open(os.path.join(BASE, "app/src/main/java/com/sidra/mobile/MainActivity.java"), encoding="utf-8").read()
check('name.equals("control.js")' in main_java_txt, "MainActivity must serve control.js in shouldInterceptRequest")
check('name.equals("icons.js")' in main_java_txt, "MainActivity must serve icons.js in shouldInterceptRequest")

# 2. control.js real JS syntax check (node -c) & domains match PhoneControl.java
import subprocess
ctrl_path = os.path.join(BASE, "app/src/main/assets/control.js")
ctrl_js = open(ctrl_path, encoding="utf-8").read()
phone_ctrl = open(os.path.join(TV_DIR, "PhoneControl.java"), encoding="utf-8").read()
check(subprocess.run(["node", "-c", ctrl_path], capture_output=True).returncode == 0, "control.js JS syntax check failed")
check(subprocess.run(["node", "-c", os.path.join(BASE, "app/src/main/assets/icons.js")], capture_output=True).returncode == 0, "icons.js JS syntax check failed")
check(subprocess.run(["node", "-c", os.path.join(BASE, "app/src/main/assets/app_ui.js")], capture_output=True).returncode == 0, "app_ui.js JS syntax check failed")
check(os.path.exists(os.path.join(BASE, "app/src/main/assets/ui.css")), "ui.css missing")
check(os.path.exists(os.path.join(BASE, "app/src/main/assets/PHOSPHOR_LICENSE.txt")), "PHOSPHOR_LICENSE.txt missing")
for dom in ("home", "scenes", "quran", "prayer", "device"):
    check(f"id:'{dom}'" in ctrl_js, f"control.js missing domain {dom}")
    check(f'case "{dom}":' in phone_ctrl, f"PhoneControl.java missing domain {dom}")

# 3. MainActivity bridge ops match PhoneService routes
main_java = open(os.path.join(BASE, "app/src/main/java/com/sidra/mobile/MainActivity.java"), encoding="utf-8").read()
phone_srv = open(os.path.join(TV_DIR, "PhoneService.java"), encoding="utf-8").read()
for op, route in [("control:", "/api/control"), ("restore", "/api/restore"), ("photo", "/api/photo"), ("apps", "/api/apps"), ("stations", "/api/stations"), ("stop", "/api/stop")]:
    check(op in main_java, f"MainActivity missing op {op}")
    check(route in phone_srv, f"PhoneService missing route {route}")

# 4. Security invariants in PhoneControl.java
check("Scenes.guests(c)" in phone_ctrl, "PhoneControl must enforce Guests mode guard")
check("PhoneService.adminLeft() > 0" in phone_ctrl, "PhoneControl backup_save must require active TV admin window")
check("!Guard.hasPin(c)" in phone_ctrl, "PhoneControl profile_switch must not bypass TV PIN")
check("IbtihalPlayer.stop(this)" in phone_srv, "PhoneService /api/stop must stop IbtihalPlayer as well as QuranPlayer")

# 5. Assets tv.bin exists and is non-trivial
tv_bin = os.path.join(BASE, "app/src/main/assets/tv.bin")
check(os.path.exists(tv_bin) and os.path.getsize(tv_bin) > 10_000_000, "assets/tv.bin missing or too small")

print(f"LOCAL_TEST_CHECKS: 22 | LOCAL_TEST_FAILURES: {len(errors)}")
for e in errors:
    print("FAIL:", e)
sys.exit(1 if errors else 0)
