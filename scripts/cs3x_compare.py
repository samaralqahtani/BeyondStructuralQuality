#!/usr/bin/env python3
"""cs3x_compare.py: CS3 (original Qwen run) vs CS3-Fixed vs CS3-Metrics, per corpus. No API calls.

Run inside gate_tools:   QWEN_IN=0.35 QWEN_OUT=1.50 python3 cs3x_compare.py > cs3x_out.txt 2>&1
Uses the definitions of analyze_models.py (same verdicts, FSSR, false rejection, cost, exact McNemar, Holm).
Only methods present in all three runs of a corpus are compared (paired).
"""
import csv, os, sys
HERE = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, HERE)
import analyze_models as AM

PIN, POUT = AM.QWEN_PRICE
CORPORA = {"Qualitas": [("CS3", "ablation_adaptive_qwen"), ("CS3-Fixed", "ablation_cs3fix_qwen"), ("CS3-Metrics", "ablation_cs3met_qwen")],
           "AI4RSE": [("CS3", "ai4rse_qwen"), ("CS3-Fixed", "ai4rse_cs3fix_qwen"), ("CS3-Metrics", "ai4rse_cs3met_qwen")]}

def stats(R, ids):
    v = {cid: R["verdict"][(cid, "C")] for cid in ids}
    fs = [f for f in R["finals"] if f["cond"] == "C" and f["case"] in ids]
    ev = lambda f: (f.get("eval") or {}).get("behavioral")
    valid = [f for f in fs if ev(f) in ("PASS", "FAIL", "COMPILE_ERROR") and f["final_att"] is not None]
    loop_acc = lambda f: any(x.get("att") == f["final_att"] and x.get("stage_failed") is None for x in f["attempts"])
    acc = [f for f in valid if loop_acc(f)]
    passed = [f for f in valid if ev(f) == "PASS"]
    ap = sum(ev(f) == "PASS" for f in acc)
    fr = sum(not loop_acc(f) for f in passed)
    ti = sum(x.get("prompt_tokens") or 0 for f in fs for x in f["attempts"])
    to = sum(x.get("completion_tokens") or 0 for f in fs for x in f["attempts"])
    usd = ti * PIN + to * POUT; a = sum(v.values()); lo, hi = AM.wilson(a, len(ids))
    calls = sum(len(f["attempts"]) for f in fs)
    return {"v": v, "acc": a, "n": len(ids), "ci": (lo, hi), "samples": sum(R["samples"][(c, "C")] for c in ids) / len(ids),
            "fssr": (len(acc) - ap) / len(acc) if acc else float("nan"), "loop_acc": len(acc),
            "fr": fr / len(passed) if passed else float("nan"), "npass": len(passed),
            "usd": usd, "usd_acc": usd / a if a else float("nan"), "calls_per_method": calls / len(ids)}

def main():
    rows = []
    for corpus, runs in CORPORA.items():
        R = {}
        for name, folder in runs:
            r = AM.load(("", name, folder, corpus, "Qwen3-Coder", PIN, POUT))
            if r: R[name] = r
            else: print(f"{corpus}: {folder} not found (skipped)")
        if len(R) < 2: continue
        ids = set.intersection(*[{k[0] for k in r["verdict"] if k[1] == "C"} for r in R.values()])
        ids = sorted(ids)
        print(f"\n{corpus}: {len(ids)} methods in all runs found")
        print(f"{'variant':12s} {'acceptable':>11s} {'95% CI':>15s} {'samples/m':>9s} {'calls/m':>7s} {'loop-acc':>8s} {'FSSR':>7s} {'false rej':>9s} {'$ total':>8s} {'$/acc':>6s}")
        S = {}
        for name, r in R.items():
            s = S[name] = stats(r, ids)
            print(f"{name:12s} {s['acc']:4d}/{s['n']:<4d}  [{100*s['ci'][0]:5.1f},{100*s['ci'][1]:5.1f}] {s['samples']:9.2f} {s['calls_per_method']:7.2f} "
                  f"{s['loop_acc']:8d} {100*s['fssr']:6.1f}% {100*s['fr']:8.1f}% {s['usd']:8.2f} {s['usd_acc']:6.3f}")
            rows.append({"corpus": corpus, "variant": name, "acceptable": s["acc"], "methods": s["n"],
                         "samples_per_method": round(s["samples"], 2), "fssr": round(s["fssr"], 4),
                         "false_rejection": round(s["fr"], 4), "usd_total": round(s["usd"], 2), "usd_per_acceptable": round(s["usd_acc"], 4)})
        pairs = [(a, b) for a, b in (("CS3", "CS3-Fixed"), ("CS3-Fixed", "CS3-Metrics"), ("CS3", "CS3-Metrics")) if a in S and b in S]
        ps, info = [], []
        for a, b in pairs:
            only_a = sum(S[a]["v"][c] and not S[b]["v"][c] for c in ids); only_b = sum(S[b]["v"][c] and not S[a]["v"][c] for c in ids)
            p = AM.mcnemar(only_a, only_b); orr, lo, hi = AM.cond_or(only_a, only_b)
            ps.append(p); info.append((a, b, only_a, only_b, p, orr, lo, hi))
        for (a, b, oa, ob, p, orr, lo, hi), ph in zip(info, AM.holm(ps)):
            print(f"   {a} vs {b}: only {a} {oa:3d}, only {b} {ob:3d}  p={AM.fmt_p(p)} Holm={AM.fmt_p(ph)}  OR={orr:.2f} [{lo:.2f}, {hi:.2f}]")
    os.makedirs(AM.OUT, exist_ok=True)
    if rows:
        with open(os.path.join(AM.OUT, "10_cs3x.csv"), "w", newline="") as f:
            w = csv.DictWriter(f, fieldnames=list(rows[0])); w.writeheader(); w.writerows(rows)
        print(f"\nwrote {AM.OUT}/10_cs3x.csv")

if __name__ == "__main__":
    main()
