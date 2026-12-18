import argparse, json, sys, urllib.request, urllib.parse

def req(base, path, post=None):
    data = None
    headers = {}
    if post is not None:
        data = json.dumps(post).encode("utf-8")
        headers["Content-Type"] = "application/json"
    r = urllib.request.Request(base + path, data=data, headers=headers)
    with urllib.request.urlopen(r, timeout=5) as resp:
        return resp.status, json.loads(resp.read().decode("utf-8"))

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--ip", default="192.168.80.150")
    ap.add_argument("--pin", default="")
    ap.add_argument("--token", default="")
    args = ap.parse_args()
    base = f"http://{args.ip}:8765"

    passed, failed, skipped = [], [], []

    def check(name, cond, detail=""):
        if cond:
            passed.append(name)
            print(f"[PASS] {name}")
        else:
            failed.append((name, detail))
            print(f"[FAIL] {name}: {detail}")

    # Security: Unauthenticated rejection & wrong PIN
    _, r_bad = req(base, "/api/pair?code=0000")
    check("sec.wrong_pin_rejected", r_bad.get("ok") is False, str(r_bad))
    for ep in ["/api/control?domain=home", "/api/apps", "/api/stations", "/api/vol?d=up", "/api/backup"]:
        _, r_un = req(base, ep)
        check(f"sec.unauth_{ep}", r_un.get("auth") is True, str(r_un))

    tok = args.token
    if not tok and args.pin:
        _, r_pair = req(base, f"/api/pair?code={args.pin}")
        check("conn.pair_live", r_pair.get("ok") is True and bool(r_pair.get("token")), str(r_pair))
        tok = r_pair.get("token", "")

    if not tok:
        print("NO_TOKEN: Stopping after unauthenticated security tests. Provide --pin XXXX to run full authenticated E2E.")
        sys.exit(0 if not failed else 1)

    t = urllib.parse.quote(tok)

    # Read-only endpoints
    _, r_apps = req(base, f"/api/apps?t={t}")
    check("remote.apps_read", isinstance(r_apps.get("items"), list), str(r_apps)[:120])
    _, r_st = req(base, f"/api/stations?t={t}")
    check("remote.stations_read", isinstance(r_st.get("items"), list), str(r_st)[:120])
    _, r_snd = req(base, f"/api/sound?read=1&t={t}")
    check("remote.sound_read", r_snd.get("ok") is True, str(r_snd))

    # Control domains: read, non-destructive write + verify + restore
    for dom, key, test_val in [
        ("home", "pure_after", 3),
        ("scenes", "saver_after", "10"),
        ("quran", "mushaf_tafsir", "1"),
        ("prayer", "adj_0", 2),
        ("device", "clock24", True),
    ]:
        _, orig = req(base, f"/api/control?domain={dom}&t={t}")
        check(f"ctrl.{dom}_read", orig.get("ok") is True, str(orig)[:120])
        if orig.get("ok") and orig.get("writable", True):
            old_val = orig.get(key)
            alt_val = (not old_val) if isinstance(old_val, bool) else (test_val if old_val != test_val else (1 if isinstance(test_val, int) else "0"))
            _, wr = req(base, f"/api/control?domain={dom}&t={t}", {key: alt_val})
            check(f"ctrl.{dom}_write_{key}", wr.get("ok") is True and wr.get(key) == alt_val, str(wr)[:120])
            _, rd2 = req(base, f"/api/control?domain={dom}&t={t}")
            check(f"ctrl.{dom}_persist_{key}", rd2.get(key) == alt_val, f"got {rd2.get(key)} expected {alt_val}")
            # Restore original value
            _, rst = req(base, f"/api/control?domain={dom}&t={t}", {key: old_val})
            check(f"ctrl.{dom}_restore_{key}", rst.get("ok") is True and rst.get(key) == old_val, str(rst)[:120])
        else:
            skipped.append(f"ctrl.{dom}_write (locked/guests)")

    # Invalid domain check
    _, r_inv = req(base, f"/api/control?domain=nonexistent&t={t}")
    check("sec.invalid_domain", r_inv.get("ok") is False, str(r_inv))

    print(f"\nSUMMARY: PASS={len(passed)} FAIL={len(failed)} SKIP={len(skipped)}")
    sys.exit(1 if failed else 0)

if __name__ == "__main__":
    main()
