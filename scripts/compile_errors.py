#!/usr/bin/env python3
"""Compiler-error taxonomy of the final outputs that did not compile.

Run inside gate_tools:   python3 compile_errors.py > compile_errors_out.txt
Reads only local files (main/*/*/s*/final.json, eval_cache.json); no API calls.
Writes analysis_out/8_compile_errors.csv and analysis_out/8_compile_error_examples.txt
"""
import csv, glob, json, os, re, sys
from collections import Counter, defaultdict

RUNS = [
    ("gpt-4-0613 Qualitas", "ablation_adaptive"),
    ("GPT-4o Qualitas", "ablation_adaptive_4o"),
    ("GPT-5.6-sol Qualitas", "ablation_adaptive_5"),
    ("Qwen3-Coder Qualitas", "ablation_adaptive_qwen"),
    ("GPT-4o AI4RSE", "ai4rse_4o"),
    ("GPT-5.6-sol AI4RSE", "ai4rse_5"),
    ("Qwen3-Coder AI4RSE", "ai4rse_qwen"),
]
S = {"A": "CS1", "B": "CS2", "C": "CS3"}
OUT = "analysis_out"

# order matters: first match wins
CATS = [
    ("unresolved symbol",   r"cannot find symbol|cannot be resolved|package .* does not exist"),
    ("duplicate definition", r"already defined"),
    ("type mismatch",       r"incompatible types|cannot be converted|bad operand type|possible lossy conversion|inconvertible types"),
    ("wrong call signature", r"cannot be applied to|no suitable (method|constructor)|constructor .* in class .* cannot|actual and formal argument"),
    ("override/abstract",   r"does not override|is not abstract and does not override|method does not override|cannot override|attempting to assign weaker"),
    ("exception handling",  r"unreported exception|exception .* is never thrown|has already been caught"),
    ("access/static",       r"has private access|is not public|protected access|non-static .* cannot be referenced|cannot be referenced from a static"),
    ("flow/initialization", r"missing return statement|might not have been initialized|unreachable statement|might already have been assigned|final variable"),
    ("language level",      r"not supported in -source|Illegal static declaration in inner class|use -source|are not supported in|requires.*source|illegal start of type.*->|diamond operator"),
    ("syntax/truncation",   r"expected|illegal start|reached end of file|unclosed|not a statement|orphaned|else without if|class, interface, enum, or record"),
]

ERR_LINE = [
    re.compile(r"^[^\s:]*\.java:\d+: error: (.*)$"),                   # javac / ant / gradle
    re.compile(r"\[ERROR\]\s+\S*\.java:\[\d+,\d+\]\s+(.*)$"),           # maven with prefix
    re.compile(r"^\S*\.java:\[\d+,\d+\]\s+(.*)$"),                       # maven, prefix stripped
    re.compile(r"^\S*\.java:\d+:\d+: error: (.*)$"),
    re.compile(r"\berror: (.*)$"),
]

def messages(text):
    out, seen = [], set()
    for line in (text or "").splitlines():
        line = line.strip()
        for rx in ERR_LINE:
            m = rx.search(line)
            if m:
                if line not in seen:          # maven repeats each error in its summary
                    seen.add(line); out.append(m.group(1).strip())
                break
    return out

def category(msg):
    for name, rx in CATS:
        if re.search(rx, msg, re.I): return name
    return "other"

def clean(msg):  # no local paths in the output
    return re.sub(r"(/[^\s:]+/)+", "", msg)[:160]

def main():
    os.makedirs(OUT, exist_ok=True)
    rows, examples = [], defaultdict(list)
    names = [c[0] for c in CATS] + ["other", "no message"]
    print("8. COMPILER ERRORS OF FINAL OUTPUTS THAT DID NOT COMPILE")
    print("   primary = category of the first reported error; any = outputs with at least one error of the category")
    print("   elided = the completeness gate also flagged placeholders / missing code (C2/C3) for that output\n")
    pooled = {c: Counter() for c in "ABC"}; pooled_n = Counter(); pooled_any = {c: Counter() for c in "ABC"}
    for label, folder in RUNS:
        files = glob.glob(os.path.join(folder, "main", "*", "*", "s*", "final.json"))
        if not files:
            print(f"{label}: no finals found in {folder}/main, skipped\n"); continue
        cache = {}
        cp = os.path.join(folder, "eval_cache.json")
        if os.path.exists(cp):
            try: cache = json.load(open(cp))
            except Exception: cache = {}
        by = {c: [] for c in "ABC"}
        for f in files:
            d = json.load(open(f)); ev = d.get("eval") or {}
            if ev.get("behavioral") != "COMPILE_ERROR": continue
            text = ev.get("errors")
            if not text and ev.get("cache_key") in cache: text = cache[ev["cache_key"]].get("errors")
            by[d["cond"]].append((d.get("case", os.path.basename(os.path.dirname(os.path.dirname(f)))), text or "",
                                  ev.get("gate_reasons") or []))
        print(f"{label}")
        hdr = f"   {'':4s} {'n':>4s}  " + "  ".join(f"{n[:14]:>14s}" for n in names) + f"  {'elided':>7s}  {'errs/out':>8s}"
        print(hdr)
        for c in "ABC":
            items = by[c]; n = len(items)
            prim, anyc = Counter(), Counter(); elided = 0; nerr = 0
            for case, text, reasons in items:
                ms = messages(text); nerr += len(ms)
                if any(str(r).startswith(("C2", "C3")) for r in reasons): elided += 1
                if not ms: prim["no message"] += 1; continue
                cats = [category(m) for m in ms]
                prim[cats[0]] += 1
                for k in set(cats): anyc[k] += 1
                for m, k in zip(ms, cats):
                    if len(examples[k]) < 6: examples[k].append(f"{label} {S[c]} {case}: {clean(m)}")
            pct = lambda k: f"{100*prim[k]/n:5.1f}% ({prim[k]:3d})" if n else "      -       "
            print(f"   {S[c]:4s} {n:4d}  " + "  ".join(f"{pct(k):>14s}" for k in names) +
                  f"  {(100*elided/n if n else 0):6.1f}%  {(nerr/n if n else 0):8.2f}")
            r = {"run": label, "strategy": S[c], "n_compile_error": n, "elided": elided, "errors_per_output": round(nerr/n, 2) if n else 0}
            for k in names: r[f"primary_{k}"] = prim[k]
            for k in names[:-1]: r[f"any_{k}"] = anyc[k]
            rows.append(r)
            pooled[c].update(prim); pooled_n[c] += n; pooled_any[c].update(anyc)
        print()
    print("POOLED OVER ALL RUNS (share of non-compiling final outputs)")
    print(f"   {'category':22s} " + "  ".join(f"{S[c]+' primary':>12s} {S[c]+' any':>8s}" for c in "ABC"))
    for k in names:
        cells = []
        for c in "ABC":
            n = pooled_n[c] or 1
            cells.append(f"{100*pooled[c][k]/n:11.1f}% {100*pooled_any[c][k]/n:7.1f}%")
        print(f"   {k:22s} " + "  ".join(cells))
    print("   n: " + ", ".join(f"{S[c]}={pooled_n[c]}" for c in "ABC"))
    with open(os.path.join(OUT, "8_compile_errors.csv"), "w", newline="") as fh:
        w = csv.DictWriter(fh, fieldnames=list(rows[0].keys())); w.writeheader(); w.writerows(rows)
    with open(os.path.join(OUT, "8_compile_error_examples.txt"), "w") as fh:
        for k in names:
            fh.write(f"## {k}\n" + "".join(f"  {e}\n" for e in examples.get(k, [])) + "\n")
    print("\nEXAMPLES (first messages per category; full list in analysis_out/8_compile_error_examples.txt)")
    for k in names:
        for e in examples.get(k, [])[:2]: print(f"   [{k}] {e}")

if __name__ == "__main__":
    main()
