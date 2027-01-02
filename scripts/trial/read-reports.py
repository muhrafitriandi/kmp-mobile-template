# TRIAL ONLY (KMP-8401): prints what Crashlytics stored on the simulator, and looks the addresses up in the dSYM.
import json, pathlib, subprocess, sys
container, dsym = pathlib.Path(sys.argv[1]), sys.argv[2]
def text(v):
    try: return bytes.fromhex(v).decode()
    except ValueError: return v
for report in sorted(container.glob("Library/Caches/com.crashlytics.data/*/v5/reports/*/*")):
    names = sorted(f.name for f in report.iterdir())
    print("REPORT", report.parent.name, names)
    images = {}
    f = report / "binary_images.clsrecord"
    base = None
    if f.exists():
        for line in f.read_text().splitlines():
            try: load = json.loads(line).get("load")
            except ValueError: continue
            if load and text(load.get("path", "")).endswith(".app/KMPlate"): base = load["base"]; size = load["size"]
    print(" app image", hex(base) if base else None)
    for name in names:
        if name.startswith(("binary_images", "metadata", "internal", "rollouts")) or not name.endswith(".clsrecord"): continue
        for line in (report / name).read_text(errors="replace").splitlines():
            try: entry = json.loads(line)
            except ValueError: print(" ", name, "unreadable", line[:120]); continue
            kind, value = next(iter(entry.items()))
            if kind in ("threads", "thread_names", "dispatch_queue_names", "runtime", "process_stats", "storage", "libobjc"):
                print(" ", name, kind, "…"); continue
            if isinstance(value, dict):
                shown = {k: text(v) if isinstance(v, str) else v for k, v in value.items() if k != "frames"}
                print(" ", name, kind, json.dumps(shown)[:400])
                pcs = [x["pc"] if isinstance(x, dict) else x for x in value.get("frames", [])]
                if pcs and base:
                    app = [hex(p) for p in pcs if base <= p < base + size]
                    out = subprocess.run(["atos", "-i", "-o", dsym, "-l", hex(base), *app], capture_output=True, text=True).stdout if app else ""
                    print("    frames", len(pcs), "in the app", len(app))
                    for l in out.splitlines()[:30]: print("     ", l[:230])
            else: print(" ", name, str(entry)[:300])
