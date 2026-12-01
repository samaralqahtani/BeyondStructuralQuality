#!/usr/bin/env python3
"""Reviewer checks on existing outputs (no API calls).

Run inside gate_tools:   python3 extra_checks.py > extra_checks_out.txt 2>&1
Needs analyze_models.py (and ablation.py, javalang for 9a) in the same folder.

9a. Acceptance rules with the completeness gate's C4 parse rule corrected, on the same final outputs.
9b. Structural rule with consistent (per-system) normalization of SQ before and after refactoring.
9c. Distribution of samples per method and strategy under the stopping rule.
"""
import csv, os, sys
from collections import Counter
HERE = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, HERE)
import analyze_models as AM

def pct(v): return "     N/A" if v != v else f"{100*v:7.1f}%"

def evaluate(pool, rules, label, rows, tag):
    npass = sum(o["pass"] for o in pool)
    for name, rule in rules.items():
        acc = [o for o in pool if rule(o)]; ap = sum(o["pass"] for o in acc)
        prec = ap / len(acc) if acc else float("nan"); rec = ap / npass if npass else float("nan")
        rows.append({"check": tag, "run": label, "rule": name, "n": len(pool), "PASS": npass, "accepted": len(acc), "acc_PASS": ap,
                     "precision": round(prec, 4) if prec == prec else "N/A", "false_rejection": round(1 - rec, 4) if rec == rec else "N/A"})
        print(f"{label:22s} {name:26s} {len(pool):5d} {npass:5d} {len(acc):8d} {ap:8d} {pct(prec):>9s} {pct(1-prec):>8s} {pct(1-rec):>9s}")

def main():
    runs = [r for r in (AM.load(x) for x in AM.RUNS) if r]
    try:
        import javalang, ablation as A
        def parses(src):
            try: javalang.parse.parse(src); return True
            except Exception: return False
        def fixed_ok(path):
            if not os.path.exists(path): return False
            code = A.unwrap_class(open(path, encoding="utf-8", errors="replace").read())[0]
            return parses("class __Gate__ {\n" + code + "\n}") or parses(code)
    except Exception as e:
        print("9a needs javalang and ablation.py:", e); fixed_ok = None
    rows = []
    hdr = f"{'run':22s} {'rule':26s} {'n':>5s} {'PASS':>5s} {'accepted':>8s} {'acc&PASS':>8s} {'precision':>9s} {'FSSR':>8s} {'false_rej':>9s}"

    pools = {}
    for R in runs:
        pool = []
        for f in R["finals"]:
            ev = f.get("eval") or {}; b = ev.get("behavioral")
            if b not in ("PASS", "FAIL", "COMPILE_ERROR") or f["final_att"] is None: continue
            fa = next((x for x in f["attempts"] if x.get("att") == f["final_att"]), {})
            dsq = fa.get("dsq"); dps = ev.get("dsq_per_system")
            reasons = ev.get("gate_reasons") or []
            gate = ev.get("gate") == "PASS"
            gate_fixed = gate
            if not gate and fixed_ok and reasons and all(str(r).startswith("C4") for r in reasons):
                gate_fixed = fixed_ok(os.path.join(os.path.dirname(f["_path"]), f"att{f['final_att']}", "code.java"))
            pool.append({"pass": b == "PASS", "compiles": b != "COMPILE_ERROR", "gate": gate, "gate_fixed": gate_fixed,
                         "sq": dsq is not None and dsq >= 5.0, "sq_ps": dps is not None and dps >= 5.0, "has_ps": dps is not None})
        pools[R["label"]] = pool

    if fixed_ok:
        print("9a. COMPLETENESS GATE WITH THE C4 PARSE RULE CORRECTED (same final outputs, pooled over CS1-CS3)")
        print("    offline re-evaluation only: the loop itself was not re-run, so feedback and retries are those of the original gate")
        print(hdr)
        for R in runs:
            evaluate(pools[R["label"]], {
                "gate+compile (as run)": lambda o: o["gate"] and o["compiles"],
                "gate+compile (C4 fixed)": lambda o: o["gate_fixed"] and o["compiles"],
                "staged (as run)": lambda o: o["gate"] and o["compiles"] and o["sq"],
                "staged (C4 fixed)": lambda o: o["gate_fixed"] and o["compiles"] and o["sq"],
                "compile-only": lambda o: o["compiles"]}, R["label"], rows, "9a")
            print()

    print("\n9b. STRUCTURAL RULE WITH CONSISTENT NORMALIZATION (dSQ per system, same constants before and after)")
    print(hdr)
    for R in runs:
        pool = pools[R["label"]]; ps = [o for o in pool if o["has_ps"]]
        flip = sum(o["sq"] != o["sq_ps"] for o in ps)
        evaluate(pool, {"SQ-only (as run)": lambda o: o["sq"], "SQ-only (per system)": lambda o: o["sq_ps"],
                        "staged (per-system dSQ)": lambda o: o["gate"] and o["compiles"] and o["sq_ps"]}, R["label"], rows, "9b")
        print(f"{'':22s} decisions that differ between the two normalizations: {flip}/{len(ps)} ({100*flip/max(len(ps),1):.1f}%)\n")

    print("\n9c. SAMPLES PER METHOD AND STRATEGY UNDER THE STOPPING RULE")
    allc = Counter()
    for R in runs:
        c = Counter(min(v, 6) for v in R["samples"].values()); allc.update(c); n = sum(c.values())
        print(f"{R['label']:22s} n={n:4d}  " + "  ".join(f"{('>=6' if k == 6 else k)}: {100*c[k]/n:5.1f}%" for k in sorted(c)) +
              f"  max={max(R['samples'].values())}")
    n = sum(allc.values())
    print(f"{'ALL RUNS':22s} n={n:4d}  " + "  ".join(f"{('>=6' if k == 6 else k)}: {100*allc[k]/n:5.1f}%" for k in sorted(allc)))

    os.makedirs(AM.OUT, exist_ok=True)
    with open(os.path.join(AM.OUT, "9_extra_checks.csv"), "w", newline="") as fh:
        w = csv.DictWriter(fh, fieldnames=list(rows[0].keys())); w.writeheader(); w.writerows(rows)
    print(f"\nwrote {AM.OUT}/9_extra_checks.csv")

if __name__ == "__main__":
    main()
