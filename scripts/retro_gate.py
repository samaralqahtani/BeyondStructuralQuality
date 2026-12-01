#!/usr/bin/env python3
"""
retro_gate.py: apply the Completeness Gate RETROSPECTIVELY to the outputs that the
original AI4RSE run already saved (ai4rse_80_refactored_FINAL.csv, column refactored_code).
No API calls. Also estimates how much of GPT-4's 8,192-token window each prompt used.

  pip install javalang tiktoken      (tiktoken optional: falls back to chars/3.2)
  python3 retro_gate.py \
     --refactored ~/Desktop/Thesis/AI4RSE_candidates/ai4rse_80_refactored_FINAL.csv \
     --behavioral ~/Desktop/Thesis/AI4RSE_candidates/behavioral_results_ALL_FINAL_N13.csv \
     --repo-root  ~/Desktop/Thesis/AI4RSE_candidates

Writes retro_gate_results.csv (all methods) and prints the Tier-1 (N=13) cross-tab.
"""
import argparse, csv, os, re, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import rerun13 as R

csv.field_size_limit(10**9)
WINDOW = 8192
PROMPT_OVERHEAD = 75   # system prompt + instruction line + metrics line + fences (approx.)

def tokenizer():
    try:
        import tiktoken
        enc = tiktoken.encoding_for_model("gpt-4")
        return (lambda t: len(enc.encode(t))), "exact (tiktoken)"
    except Exception:
        return (lambda t: int(len(t) / 3.2)), "approximate (chars/3.2)"

def index_java_files(root):
    idx = {}
    for d, dirs, files in os.walk(root):
        dirs[:] = [x for x in dirs if x not in (".git", "target", "build", "node_modules")]
        for f in files:
            if f.endswith(".java"):
                p = os.path.join(d, f)
                idx.setdefault(f[:-5], []).append(p)
    return idx

def class_file(cls, idx):
    outer = cls.split("$")[0]
    short, suffix = outer.split(".")[-1], outer.replace(".", os.sep) + ".java"
    for p in idx.get(short, []):
        if p.endswith(suffix) and os.sep + "test" + os.sep not in p:
            return p
    for p in idx.get(short, []):
        if p.endswith(suffix):
            return p
    return None

def ck_name_and_types(sig):
    """'initFile/1[java.lang.String]' -> ('initFile', ['String'])"""
    name = sig.split("/")[0]
    inner = sig[sig.find("[") + 1: sig.rfind("]")] if "[" in sig else ""
    types, depth, cur = [], 0, ""
    for ch in inner:
        depth += ch == "<"; depth -= ch == ">"
        if ch == "," and depth == 0:
            types.append(cur); cur = ""
        else:
            cur += ch
    if cur.strip():
        types.append(cur)
    simple = lambda t: re.sub(r"<.*>", "", t).split(".")[-1].split("$")[-1].replace(" ", "")
    return name, [simple(t) for t in types]

def extract_method(src, name, arity):
    """Best-effort: the first declaration of `name` with `arity` parameters, with its body."""
    def blank(m):  # same length, newlines kept, so indices in `clean` match `src`
        return "".join(ch if ch == "\n" else " " for ch in m.group(0))
    clean = re.sub(r'"(?:\\.|[^"\\\n])*"|\'(?:\\.|[^\'\\])\'|/\*.*?\*/|//[^\n]*', blank, src, flags=re.S)
    for m in re.finditer(r"\b" + re.escape(name) + r"\s*\(([^)]*)\)\s*(?:throws [\w., ]+)?\s*\{", clean):
        params = [p for p in R.param_types(m.group(1))] if m.group(1).strip() else []
        if len(params) != arity:
            continue
        i, depth = m.end(), 1
        while i < len(clean) and depth:
            depth += {"{": 1, "}": -1}.get(clean[i], 0); i += 1
        start = src.rfind("\n", 0, m.start()) + 1
        assert src[i - 1] == "}", "extraction did not end on a closing brace"
        return src[start:i]
    return None

def main():
    p = argparse.ArgumentParser()
    p.add_argument("--refactored", required=True)
    p.add_argument("--behavioral", help="behavioral_results_ALL_FINAL_N13.csv (marks the Tier-1 subset)")
    p.add_argument("--repo-root", help="folder holding the four AI4RSE systems (for C3 and context size)")
    p.add_argument("--out", default="retro_gate_results.csv")
    a = p.parse_args()
    tok, tok_mode = tokenizer()
    idx = index_java_files(os.path.expanduser(a.repo_root)) if a.repo_root else {}

    tier1 = {}
    if a.behavioral:
        for r in csv.DictReader(open(os.path.expanduser(a.behavioral), encoding="utf-8")):
            tier1[(r["system"], r["class"], r["method"])] = r

    rows_out = []
    for r in csv.DictReader(open(os.path.expanduser(a.refactored), encoding="utf-8")):
        code = r.get("refactored_code") or ""
        name, types = ck_name_and_types(r["method"])
        cf = class_file(r["class"], idx) if idx else None
        class_src = R.read(cf) if cf else None
        original = extract_method(class_src, name, len(types)) if class_src else None
        # C1 from the CK signature when the original method cannot be located
        orig_for_gate = original or f"void {name}({', '.join(t + ' p' + str(i) for i, t in enumerate(types))}) {{ }}"
        verdict, reasons, diag = R.completeness_gate(code, orig_for_gate, name, class_src)
        if original is None and not class_src:
            reasons = [x for x in reasons if not x.startswith("C3")]   # C3 unreliable without the class
            verdict = "PASS" if not reasons else "FAIL"
        prompt_tok = tok(original) + PROMPT_OVERHEAD if original else None
        out_tok = tok(code)
        key = (r["system"], r["class"], r["method"])
        t1 = tier1.get(key)
        rows_out.append({
            "system": r["system"], "class": r["class"], "method": r["method"],
            "tier1": "yes" if t1 else "",
            "tier1_behavioral_pass": t1.get("behavioral_pass", "") if t1 else "",
            "tier1_note": (t1.get("note", "") or "")[:200] if t1 else "",
            "completeness": verdict, "reasons": " | ".join(reasons),
            "balanced": diag["diag_balanced"],
            "braces": f'{diag["diag_braces_open"]}/{diag["diag_braces_close"]}',
            "original_found": bool(original),
            "original_lines": original.count("\n") + 1 if original else r.get("loc_pre", ""),
            "est_prompt_tokens": prompt_tok if prompt_tok is not None else "",
            "est_output_tokens": out_tok,
            "room_for_output": WINDOW - prompt_tok if prompt_tok is not None else "",
            "est_total_pct_of_8k": round(100 * (prompt_tok + out_tok) / WINDOW, 1) if prompt_tok else "",
        })

    with open(a.out, "w", newline="", encoding="utf-8") as f:
        w = csv.DictWriter(f, fieldnames=list(rows_out[0])); w.writeheader(); w.writerows(rows_out)

    n = len(rows_out); n_fail = sum(x["completeness"] == "FAIL" for x in rows_out)
    print(f"Token counts: {tok_mode}")
    print(f"All refactored methods: {n}   Completeness FAIL: {n_fail}   "
          f"balanced-but-FAIL: {sum(x['completeness']=='FAIL' and x['balanced'] for x in rows_out)}")
    t = [x for x in rows_out if x["tier1"]]
    if t:
        print(f"\nTier-1 subset (N={len(t)}):")
        print(f"{'class#method':58s} {'gate':5s} {'bal':5s} {'prompt':>6s} {'room':>6s}  behavioral / note")
        for x in t:
            cm = (x["class"].split(".")[-1] + "#" + x["method"].split("/")[0])[:58]
            print(f"{cm:58s} {x['completeness']:5s} {str(x['balanced']):5s} "
                  f"{str(x['est_prompt_tokens']):>6s} {str(x['room_for_output']):>6s}  "
                  f"{x['tier1_behavioral_pass']} {x['tier1_note'][:60]}")
        print("\nCross-tab (gate verdict x recorded behavioral outcome):")
        from collections import Counter
        for (g, b), c in sorted(Counter((x["completeness"], x["tier1_behavioral_pass"]) for x in t).items()):
            print(f"  gate={g:4s} behavioral_pass={b:6s} : {c}")
    print(f"\nWritten: {a.out}")

if __name__ == "__main__":
    main()
