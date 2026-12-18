import json, sys, os, glob

BASE = os.path.dirname(os.path.abspath(__file__))
TV_SRC = r"D:\TV\mobile-tv-preview\app\src\main\java\com\sidra\tv"
MOB_SRC = os.path.join(BASE, "app", "src", "main")

def load_corpus(root, exts):
    buf = []
    for dp, _, fns in os.walk(root):
        for fn in fns:
            if any(fn.endswith(e) for e in exts):
                try:
                    buf.append(open(os.path.join(dp, fn), encoding="utf-8", errors="ignore").read())
                except Exception:
                    pass
    return "\n".join(buf)

tv_code = load_corpus(TV_SRC, (".java",))
mob_code = load_corpus(MOB_SRC, (".java", ".html", ".js"))

with open(os.path.join(BASE, "PARITY_MATRIX.json"), encoding="utf-8") as f:
    data = json.load(f)

features = data.get("features", [])
counts = {
    "IMPLEMENTED": 0,
    "PARTIAL": 0,
    "NOT_IMPLEMENTED": 0,
    "LOCAL_TEST_PASS": 0,
    "TV_E2E_PASS": 0,
    "FAILED": 0,
    "BLOCKED_EXTERNAL": 0,
    "NOT_APPLICABLE": 0,
}
evidence_failures = []

for feat in features:
    st = feat.get("status", "NOT_IMPLEMENTED")
    if st in ("IMPLEMENTED", "LOCAL_TEST_PASS", "TV_E2E_PASS"):
        tv_ev = feat.get("tv_evidence", "")
        mob_ev = feat.get("mobile_evidence", "")
        if not tv_ev or tv_ev not in tv_code or not mob_ev or mob_ev not in mob_code:
            st = "FAILED"
            evidence_failures.append((feat["id"], tv_ev in tv_code, mob_ev in mob_code))
    counts[st] = counts.get(st, 0) + 1

total = len(features)
actionable = total - counts["BLOCKED_EXTERNAL"] - counts["NOT_APPLICABLE"]
done = counts["IMPLEMENTED"] + counts["LOCAL_TEST_PASS"] + counts["TV_E2E_PASS"]
cov = round((done / actionable) * 100, 1) if actionable else 0.0

print(f"TOTAL_FEATURES: {total}")
print(f"ACTIONABLE_FEATURES: {actionable}")
for k in ("IMPLEMENTED", "PARTIAL", "NOT_IMPLEMENTED", "LOCAL_TEST_PASS", "TV_E2E_PASS", "FAILED", "BLOCKED_EXTERNAL"):
    print(f"{k}: {counts[k]}")
print(f"IMPLEMENTATION_COVERAGE_PERCENT: {cov}%")
if evidence_failures:
    print("EVIDENCE_FAILURES:", evidence_failures)

incomplete = counts["PARTIAL"] + counts["NOT_IMPLEMENTED"] + counts["FAILED"]
sys.exit(1 if incomplete > 0 else 0)
