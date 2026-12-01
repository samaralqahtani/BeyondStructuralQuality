#!/usr/bin/env python3
"""
analyze_models.py: all model x corpus x strategy analyses for the revised Paper 2. READ-ONLY, standard library only
(plus javalang, already used by the gate, for part 6).

Runs (folder under gate_tools):
  gpt-4-0613 · Qualitas      ablation_adaptive
  GPT-4o     · Qualitas      ablation_adaptive_4o
  GPT-5.6-sol· Qualitas      ablation_adaptive_5
  GPT-4o     · AI4RSE        ai4rse_4o
  GPT-5.6-sol· AI4RSE        ai4rse_5
  Qwen3-Coder· Qualitas      ablation_adaptive_qwen   (open weights, OpenRouter; price via QWEN_IN / QWEN_OUT, $ per M)
  Qwen3-Coder· AI4RSE        ai4rse_qwen
Unit of analysis = method (the stopping-rule verdict in stops_main.csv); samples are read from final.json.

  1  acceptance per run and strategy, Wilson 95% CI; samples; tokens and cost (total, per method, per accepted method)
  2  strategies within each run: Cochran's Q; pairwise exact McNemar, Holm; conditional odds ratio with exact 95% CI
  3  models within each corpus and strategy: same tests; Cohen's kappa between models; Cochran's Q across 3 models
  4  failure stages of the evaluated final samples (PASS / COMPILE_ERROR / FAIL / INVALID_RUN / NO_OUTPUT)
  5  protocol acceptance vs tests: share of final samples the loop accepted; FSSR = accepted by the loop but not PASS
  6  completeness gate re-check: C4 parse failures caused by the class-wrapper rule (a 'class X' in a string, a
     comment or a nested helper class) and whether a fixed rule parses them; per run, for CS3 attempts and finals
  7  acceptance rules (SQ-only, compile-only, gate+compile, staged) applied offline to the same pooled final outputs
  +  AI4RSE restricted to methods judged by module tests (compile-only modules excluded)
Writes analysis_out/*.csv and analysis_out/long_for_glmm.csv (+ glmm.R for the model x strategy interaction).
Usage:  python3 analyze_models.py            (from gate_tools)
"""
import csv, glob, json, math, os, re, sys
from collections import Counter, defaultdict

HERE = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, HERE)
OUT = "analysis_out"
RUNS = [  # key, label, folder, corpus, model, price in/out per token
    ("g4_Q", "gpt-4-0613 Qualitas", "ablation_adaptive", "Qualitas", "gpt-4-0613", 30e-6, 60e-6),
    ("4o_Q", "GPT-4o Qualitas", "ablation_adaptive_4o", "Qualitas", "GPT-4o", 2.5e-6, 10e-6),
    ("56_Q", "GPT-5.6-sol Qualitas", "ablation_adaptive_5", "Qualitas", "GPT-5.6-sol", 4e-6, 20e-6),
    ("4o_A", "GPT-4o AI4RSE", "ai4rse_4o", "AI4RSE", "GPT-4o", 2.5e-6, 10e-6),
    ("56_A", "GPT-5.6-sol AI4RSE", "ai4rse_5", "AI4RSE", "GPT-5.6-sol", 4e-6, 20e-6),
    ("qw_Q", "Qwen3-Coder Qualitas", "ablation_adaptive_qwen", "Qualitas", "Qwen3-Coder", 0.30e-6, 1.00e-6),
    ("qw_A", "Qwen3-Coder AI4RSE", "ai4rse_qwen", "AI4RSE", "Qwen3-Coder", 0.30e-6, 1.00e-6),
]
QWEN_PRICE = (float(os.environ.get("QWEN_IN", "0.30")) * 1e-6, float(os.environ.get("QWEN_OUT", "1.00")) * 1e-6)
S = {"A": "CS1", "B": "CS2", "C": "CS3"}

# ───────────── statistics (exact, stdlib) ─────────────
def wilson(k, n, z=1.959964):
    if n == 0: return (float("nan"),) * 2
    p = k / n; d = 1 + z * z / n; c = p + z * z / (2 * n); h = z * math.sqrt(p * (1 - p) / n + z * z / (4 * n * n))
    return (c - h) / d, (c + h) / d

def binom_cdf(k, n, p):
    return sum(math.comb(n, i) * p ** i * (1 - p) ** (n - i) for i in range(0, k + 1))

def mcnemar(b, c):
    n = b + c
    return 1.0 if n == 0 else min(1.0, 2 * binom_cdf(min(b, c), n, 0.5))

def cp_interval(k, n, a=0.05):            # Clopper-Pearson by bisection
    def solve(f, lo=0.0, hi=1.0):
        for _ in range(80):
            m = (lo + hi) / 2
            if f(m): hi = m
            else: lo = m
        return (lo + hi) / 2
    lo = 0.0 if k == 0 else solve(lambda p: 1 - binom_cdf(k - 1, n, p) >= a / 2)
    hi = 1.0 if k == n else solve(lambda p: binom_cdf(k, n, p) <= a / 2)
    return lo, hi

def cond_or(b, c):
    """conditional OR for 'second better than first' = c/b, exact CI from c ~ Bin(b+c, p)."""
    n = b + c
    if n == 0: return float("nan"), float("nan"), float("nan")
    lo, hi = cp_interval(c, n)
    f = lambda p: p / (1 - p) if p < 1 else float("inf")
    return (c / b if b else float("inf")), f(lo), f(hi)

def chi2_sf(x, df):
    """upper tail of the chi-square distribution, integer df."""
    if x <= 0: return 1.0
    if df % 2 == 0:
        t = term = math.exp(-x / 2)
        for i in range(1, df // 2):
            term *= (x / 2) / i; t += term
        return min(1.0, t)
    t = math.erfc(math.sqrt(x / 2)); term = math.sqrt(2 * x / math.pi) * math.exp(-x / 2)
    for i in range(1, (df + 1) // 2):
        t += term; term *= x / (2 * i + 1)
    return min(1.0, t)

def cochran_q(rows):                       # rows: list of tuples of 0/1, one tuple per method
    k = len(rows[0]); N = sum(sum(r) for r in rows); C = [sum(r[j] for r in rows) for j in range(k)]
    den = k * N - sum(sum(r) ** 2 for r in rows)
    if den == 0: return 0.0, 1.0
    q = (k - 1) * (k * sum(x * x for x in C) - N * N) / den
    p = chi2_sf(q, k - 1)
    return q, p

def kappa(x, y):
    n = len(x); po = sum(a == b for a, b in zip(x, y)) / n
    p1, p2 = sum(x) / n, sum(y) / n; pe = p1 * p2 + (1 - p1) * (1 - p2)
    return float("nan") if pe == 1 else (po - pe) / (1 - pe)

def holm(ps):
    order = sorted(range(len(ps)), key=lambda i: ps[i]); adj = [0] * len(ps); run = 0
    for r, i in enumerate(order):
        run = max(run, min(1, (len(ps) - r) * ps[i])); adj[i] = run
    return adj

fmt_p = lambda p: "<0.001" if p < 0.001 else f"{p:.3f}"

# ───────────── load ─────────────
def load(run):
    key, label, folder, corpus, model, pin, pout = run
    sp = os.path.join(folder, "stops_main.csv")
    if not os.path.exists(sp): return None
    verdict = {(r["case"], r["cond"]): int(r["final_verdict"]) for r in csv.DictReader(open(sp))}
    samples = {(r["case"], r["cond"]): int(r["samples"]) for r in csv.DictReader(open(sp))}
    finals = []
    for f in glob.glob(os.path.join(folder, "main", "*", "*", "s*", "final.json")):
        d = json.load(open(f)); d["_path"] = f; finals.append(d)
    cases = {c["id"]: c for c in json.load(open(os.path.join(folder, "cases.json")))["cases"]}
    return {"key": key, "label": label, "folder": folder, "corpus": corpus, "model": model, "pin": pin, "pout": pout,
            "verdict": verdict, "samples": samples, "finals": finals, "cases": cases}

def write(name, rows):
    if not rows: return
    os.makedirs(OUT, exist_ok=True)
    with open(os.path.join(OUT, name), "w", newline="") as f:
        w = csv.DictWriter(f, fieldnames=list(rows[0])); w.writeheader(); w.writerows(rows)

def main():
    runs = [r for r in (load(x) for x in RUNS) if r]
    missing = [x[1] for x in RUNS if x[1] not in {r["label"] for r in runs}]
    if missing: print("  ! not found (skipped):", ", ".join(missing))
    for R in runs:
        if R["model"] == "Qwen3-Coder": R["pin"], R["pout"] = QWEN_PRICE

    # 1 ───────── acceptance, samples, tokens, cost
    print("\n1. ACCEPTANCE, SAMPLES AND COST  (method = stopping-rule verdict; 95% Wilson CI)")
    print(f"{'run':22s} {'':4s} {'accepted':>9s} {'%':>6s} {'95% CI':>15s} {'samples/m':>9s} {'tok/m':>7s} {'tok/acc':>8s} {'$ total':>8s} {'$/acc':>6s}")
    rows1 = []
    for R in runs:
        for c in "ABC":
            ks = [k for k in R["verdict"] if k[1] == c]; n = len(ks); a = sum(R["verdict"][k] for k in ks)
            fs = [f for f in R["finals"] if f["cond"] == c]
            ti = sum(x.get("prompt_tokens") or 0 for f in fs for x in f["attempts"])
            to = sum(x.get("completion_tokens") or 0 for f in fs for x in f["attempts"])
            usd = ti * R["pin"] + to * R["pout"]; lo, hi = wilson(a, n)
            r = {"run": R["label"], "strategy": S[c], "methods": n, "accepted": a, "pct": round(100 * a / n, 1),
                 "ci_lo": round(100 * lo, 1), "ci_hi": round(100 * hi, 1),
                 "samples_per_method": round(sum(R["samples"][k] for k in ks) / n, 2),
                 "tokens_per_method": round((ti + to) / n), "tokens_per_accepted": round((ti + to) / a) if a else "",
                 "usd_total": round(usd, 2), "usd_per_accepted": round(usd / a, 3) if a else ""}
            rows1.append(r)
            print(f"{R['label']:22s} {S[c]:4s} {a:4d}/{n:<4d} {r['pct']:6.1f} [{r['ci_lo']:5.1f},{r['ci_hi']:5.1f}] "
                  f"{r['samples_per_method']:9.2f} {r['tokens_per_method']/1000:6.1f}k {(r['tokens_per_accepted'] or 0)/1000:7.1f}k "
                  f"{usd:8.2f} {r['usd_per_accepted'] or 0:6.3f}")
    write("1_acceptance_cost.csv", rows1)

    # 2 ───────── strategies within a run
    print("\n2. STRATEGIES WITHIN EACH RUN  (Cochran's Q; exact McNemar, Holm over 3 pairs; OR = conditional odds, 2nd vs 1st)")
    rows2 = []
    for R in runs:
        ms = sorted({k[0] for k in R["verdict"]})
        ms = [m for m in ms if all((m, c) in R["verdict"] for c in "ABC")]
        q, pq = cochran_q([tuple(R["verdict"][(m, c)] for c in "ABC") for m in ms])
        pairs = [("A", "B"), ("A", "C"), ("B", "C")]; res = []
        for x, y in pairs:
            b = sum(R["verdict"][(m, x)] and not R["verdict"][(m, y)] for m in ms)
            cc = sum(R["verdict"][(m, y)] and not R["verdict"][(m, x)] for m in ms)
            res.append((x, y, b, cc, mcnemar(b, cc), cond_or(b, cc)))
        adj = holm([r[4] for r in res])
        print(f"{R['label']:22s} n={len(ms)}  Cochran's Q={q:.2f}, p={fmt_p(pq)}")
        for (x, y, b, cc, p, (o, lo, hi)), pa in zip(res, adj):
            print(f"   {S[x]} vs {S[y]}: only {S[x]} {b:3d}, only {S[y]} {cc:3d}  p={fmt_p(p)} Holm={fmt_p(pa)}  OR={o:.2f} [{lo:.2f}, {hi:.2f}]")
            rows2.append({"run": R["label"], "pair": f"{S[x]} vs {S[y]}", "n": len(ms), "only_first": b, "only_second": cc,
                          "p": p, "p_holm": pa, "OR": o, "OR_lo": lo, "OR_hi": hi, "cochran_q": q, "cochran_p": pq})
    write("2_strategies_within_run.csv", rows2)

    # 3 ───────── models within a corpus
    print("\n3. MODELS WITHIN EACH CORPUS AND STRATEGY  (exact McNemar, Holm per strategy; OR = 2nd model vs 1st; kappa)")
    rows3 = []
    for corpus in ("Qualitas", "AI4RSE"):
        Rs = [R for R in runs if R["corpus"] == corpus]
        if len(Rs) < 2: continue
        for c in "ABC":
            ms = sorted(set.intersection(*[{k[0] for k in R["verdict"] if k[1] == c} for R in Rs]))
            line = f"{corpus:9s} {S[c]}: n={len(ms)}"
            if len(Rs) >= 3:
                q, pq = cochran_q([tuple(R["verdict"][(m, c)] for R in Rs) for m in ms]); line += f"  Cochran's Q={q:.2f} p={fmt_p(pq)}"
            print(line)
            res = []
            for i in range(len(Rs)):
                for j in range(i + 1, len(Rs)):
                    X, Y = Rs[i], Rs[j]
                    vx = [X["verdict"][(m, c)] for m in ms]; vy = [Y["verdict"][(m, c)] for m in ms]
                    b = sum(a and not z for a, z in zip(vx, vy)); cc = sum(z and not a for a, z in zip(vx, vy))
                    res.append((X["model"], Y["model"], b, cc, mcnemar(b, cc), cond_or(b, cc), kappa(vx, vy)))
            for (x, y, b, cc, p, (o, lo, hi), k), pa in zip(res, holm([r[4] for r in res])):
                print(f"   {x} vs {y}: only {x} {b:3d}, only {y} {cc:3d}  p={fmt_p(p)} Holm={fmt_p(pa)}  OR={o:.2f} [{lo:.2f}, {hi:.2f}]  kappa={k:.2f}")
                rows3.append({"corpus": corpus, "strategy": S[c], "pair": f"{x} vs {y}", "n": len(ms), "only_first": b,
                              "only_second": cc, "p": p, "p_holm": pa, "OR": o, "OR_lo": lo, "OR_hi": hi, "kappa": k})
    write("3_models_within_corpus.csv", rows3)

    # 4 + 5 ───────── failure stages; protocol acceptance and FSSR
    print("\n4-5. FINAL SAMPLES: OUTCOME, PROTOCOL ACCEPTANCE AND FSSR  (accepted by loop = the loop's own gates passed)")
    print(f"{'run':22s} {'':4s} {'samples':>7s} {'PASS':>5s} {'COMPILE':>7s} {'FAIL':>5s} {'INVALID':>7s} {'NO_OUT':>6s} {'loop-acc':>8s} {'acc&PASS':>8s} {'FSSR':>6s}")
    rows4 = []
    for R in runs:
        for c in "ABC":
            fs = [f for f in R["finals"] if f["cond"] == c and "eval" in f]
            cnt = Counter(f["eval"].get("behavioral") for f in fs)
            acc = [f for f in fs if f["final_att"] is not None and any(x.get("att") == f["final_att"] and x.get("stage_failed") is None
                                                                       for x in f["attempts"])]
            ap = sum(f["eval"].get("behavioral") == "PASS" for f in acc); fssr = (len(acc) - ap) / len(acc) if acc else float("nan")
            r = {"run": R["label"], "strategy": S[c], "samples": len(fs), "PASS": cnt["PASS"], "COMPILE_ERROR": cnt["COMPILE_ERROR"],
                 "FAIL": cnt["FAIL"], "INVALID_RUN": cnt["INVALID_RUN"], "NO_OUTPUT": cnt["NO_OUTPUT"],
                 "loop_accepted": len(acc), "loop_accepted_and_PASS": ap, "FSSR": round(fssr, 3)}
            rows4.append(r)
            print(f"{R['label']:22s} {S[c]:4s} {len(fs):7d} {cnt['PASS']:5d} {cnt['COMPILE_ERROR']:7d} {cnt['FAIL']:5d} "
                  f"{cnt['INVALID_RUN']:7d} {cnt['NO_OUTPUT']:6d} {len(acc):8d} {ap:8d} {100*fssr:5.1f}%")
    write("4_5_outcomes_fssr.csv", rows4)

    # 6 ───────── completeness gate C4 re-check
    print("\n6. COMPLETENESS GATE, C4 PARSE CHECK  (old rule vs fixed rule: strings/comments ignored, both wrappings tried)")
    try:
        import javalang, ablation as A, rerun13 as R13
    except Exception as e:
        print("   skipped:", e); javalang = None
    rows6 = []
    if javalang:
        strip = getattr(R13, "strip_strings_and_comments", lambda s: s)
        def parses(src):
            try: javalang.parse.parse(src); return True
            except Exception: return False
        def fixed_ok(code):
            return parses("class __Gate__ {\n" + code + "\n}") or parses(code)
        for R in runs:
            for scope in ("CS3 attempts", "all finals"):
                c4 = only_c4 = fixed = 0
                items = []
                for f in R["finals"]:
                    sdir = os.path.dirname(f["_path"])
                    if scope == "CS3 attempts" and f["cond"] == "C":
                        items += [(sdir, x["att"], x.get("gate_reasons") or []) for x in f["attempts"] if x.get("gate") == "FAIL"]
                    if scope == "all finals" and f.get("eval", {}).get("gate") == "FAIL" and f["final_att"] is not None:
                        items.append((sdir, f["final_att"], f["eval"].get("gate_reasons") or []))
                for sdir, att, reasons in items:
                    if not any(str(r).startswith("C4") for r in reasons): continue
                    c4 += 1
                    if all(str(r).startswith("C4") for r in reasons):
                        only_c4 += 1
                        p = os.path.join(sdir, f"att{att}", "code.java")
                        if os.path.exists(p) and fixed_ok(A.unwrap_class(open(p, encoding="utf-8", errors="replace").read())[0]):
                            fixed += 1
                rows6.append({"run": R["label"], "scope": scope, "gate_fail_with_C4": c4, "C4_only": only_c4, "parses_with_fixed_rule": fixed})
                print(f"{R['label']:22s} {scope:13s}: C4 failures {c4:4d}, C4 the only reason {only_c4:4d}, parse with fixed rule {fixed:4d}")
        write("6_gate_c4.csv", rows6)

    # 7 ───────── acceptance rules applied offline to the same final outputs
    print("\n7. ACCEPTANCE RULES ON THE SAME FINAL OUTPUTS  (pooled over CS1-CS3; truth = native-test verdict PASS)")
    print("   rules: SQ-only = dSQ>=5 (published gate); compile-only; gate+compile = completeness gate and compiles; staged = gate, compiles and dSQ>=5 (CS3 rule)")
    print(f"{'run':22s} {'rule':14s} {'n':>5s} {'PASS':>5s} {'accepted':>8s} {'acc&PASS':>8s} {'precision':>9s} {'FSSR':>6s} {'recall':>7s} {'false_rej':>9s}")
    rows7 = []
    for R in runs:
        pool = []; excluded = 0
        for f in R["finals"]:
            ev = f.get("eval") or {}
            b = ev.get("behavioral")
            if b not in ("PASS", "FAIL", "COMPILE_ERROR") or f["final_att"] is None:   # INVALID_RUN / NO_OUTPUT excluded
                excluded += 1; continue
            fa = next((x for x in f["attempts"] if x.get("att") == f["final_att"]), {})
            dsq = fa.get("dsq")
            pool.append({"pass": b == "PASS", "compiles": b != "COMPILE_ERROR", "gate": ev.get("gate") == "PASS",
                         "sq": dsq is not None and dsq >= 5.0, "cond": f["cond"]})
        rules = {"SQ-only": lambda o: o["sq"], "compile-only": lambda o: o["compiles"],
                 "gate+compile": lambda o: o["gate"] and o["compiles"], "staged (CS3)": lambda o: o["gate"] and o["compiles"] and o["sq"]}
        npass = sum(o["pass"] for o in pool)
        for name, rule in rules.items():
            acc = [o for o in pool if rule(o)]; ap = sum(o["pass"] for o in acc)
            prec = ap / len(acc) if acc else float("nan"); rec = ap / npass if npass else float("nan")
            lo, hi = wilson(ap, len(acc)) if acc else (float("nan"), float("nan"))
            r = {"run": R["label"], "rule": name, "n_outputs": len(pool), "n_excluded": excluded, "n_PASS": npass, "accepted": len(acc), "accepted_PASS": ap,
                 "precision": "N/A" if prec != prec else round(prec, 3), "precision_lo": round(lo, 3), "precision_hi": round(hi, 3),
                 "FSSR": "N/A" if prec != prec else round(1 - prec, 3), "recall": "N/A" if rec != rec else round(rec, 3), "false_rejection": "N/A" if rec != rec else round(1 - rec, 3)}
            rows7.append(r)
            pct = lambda v: "     N/A" if v != v else f"{100*v:7.1f}%"
            print(f"{R['label']:22s} {name:14s} {len(pool):5d} {npass:5d} {len(acc):8d} {ap:8d} {pct(prec):>9s} {pct(1-prec):>6s} {pct(rec):>7s} {pct(1-rec):>9s}")
        print(f"{'':22s} excluded (INVALID_RUN / NO_OUTPUT): {excluded}")
    write("7_rules_same_outputs.csv", rows7)

    # + ───────── AI4RSE, module-tests methods only
    print("\n+. AI4RSE, METHODS JUDGED BY MODULE TESTS ONLY")
    for R in runs:
        if R["corpus"] != "AI4RSE": continue
        base = json.load(open(os.path.join("ai4rse_baseline", "baseline.json")))["modules"] if os.path.exists("ai4rse_baseline/baseline.json") else {}
        def tested(cid):
            c = R["cases"][cid]; m = base.get(f"{c['system']}|{c['build']['module_dir']}", {})
            return bool(m.get("tests_total"))
        parts = []
        for c in "ABC":
            ks = [k for k in R["verdict"] if k[1] == c and tested(k[0])]
            parts.append(f"{S[c]} {sum(R['verdict'][k] for k in ks)}/{len(ks)}")
        print(f"   {R['label']:22s} " + "   ".join(parts))

    # long file for the GLMM
    long = []
    for R in runs:
        for (m, c), v in R["verdict"].items():
            sysname = R["cases"].get(m, {}).get("system", "")
            long.append({"method": m, "system": sysname, "corpus": R["corpus"], "model": R["model"], "strategy": S[c], "accepted": v})
    write("long_for_glmm.csv", long)
    os.makedirs(OUT, exist_ok=True)
    open(os.path.join(OUT, "glmm.R"), "w").write(
        "# Rscript analysis_out/glmm.R   (needs lme4)\nlibrary(lme4)\n"
        "d <- read.csv('analysis_out/long_for_glmm.csv'); d$strategy <- relevel(factor(d$strategy), 'CS1')\n"
        "d$model <- relevel(factor(d$model), 'GPT-4o')\n"
        "for (cp in unique(d$corpus)) { x <- d[d$corpus == cp, ]; cat('\\n====', cp, '====\\n')\n"
        "  m1 <- glmer(accepted ~ strategy * model + (1 | method), data = x, family = binomial, control = glmerControl(optimizer = 'bobyqa'))\n"
        "  m0 <- glmer(accepted ~ strategy + model + (1 | method), data = x, family = binomial, control = glmerControl(optimizer = 'bobyqa'))\n"
        "  print(summary(m1)$coefficients); print(anova(m0, m1)) }\n")
    print(f"\nwrote {OUT}/*.csv, {OUT}/long_for_glmm.csv and {OUT}/glmm.R (model x strategy interaction; needs R + lme4).")
    print("Note: GLMM fits can fail to converge where a strategy reaches 100% (GPT-5.6-sol on Qualitas); report the exact tests then.")

if __name__ == "__main__":
    main()
