#!/usr/bin/env python3
"""
cs3x.py: targeted ablation of CS3 with Qwen3-Coder (Paper 2, response to reviewer concerns).

Two new variants of control strategy 3 (cond "C"), each run alone on the same methods, with the same model,
provider, temperature, prompts, attempt limit, stopping rule and evaluation as the original Qwen runs:

  fix   CS3-Fixed   : completeness gate with the C4 parse rule corrected (as in extra_checks.py, 9a);
                      feedback = first failing stage and its reason (as in CS3).
  met   CS3-Metrics : the same corrected gate and the same staged acceptance (completeness -> compilation -> dSQ),
                      but every rejection is fed back with the metrics-only text of CS1/CS2
                      ("did not meet the quality threshold (CC=.., CBO=..)" + previous attempt).

Corrected C4 rule: an attempt that the original gate rejects ONLY for C4 passes the gate if javalang parses it,
either wrapped in a class or as it is (string literals and comments are handled by the parser).
Nothing else changes. ablation.py, adaptive.py, adaptive_qwen.py and ai4rse_adaptive.py are imported unchanged.
The acceptability verdict (build + native tests) does not depend on the gate, exactly as before.

Outputs (new folders only; the script stops if one of them would be an existing run folder):
  ablation_cs3fix_qwen/  ablation_cs3met_qwen/  ai4rse_cs3fix_qwen/  ai4rse_cs3met_qwen/

Usage (from gate_tools; OPENROUTER_API_KEY and OR_PROVIDER set exactly as for the earlier Qwen runs):
  python3 cs3x.py --corpus qualitas --variant fix plan
  python3 cs3x.py --corpus qualitas --variant fix run --only <ID>      # one-method smoke test
  python3 cs3x.py --corpus qualitas --variant fix run                  # full run (resumable: run it again)
  python3 cs3x.py --corpus qualitas --variant fix summary
  ... then --variant met, then --corpus ai4rse with fix and met.
Run ONE command at a time: all variants build the same project trees.
The key is read from the environment only and is never written to disk.
"""
import hashlib, json, os, shutil, sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

def _take(flag, allowed):
    if flag not in sys.argv:
        sys.exit(f"{flag} is required ({' | '.join(allowed)})\n\n" + __doc__)
    i = sys.argv.index(flag); v = sys.argv[i + 1]; del sys.argv[i:i + 2]
    if v not in allowed:
        sys.exit(f"{flag} must be one of {allowed}")
    return v

CORPUS = _take("--corpus", ("qualitas", "ai4rse"))
VARIANT = _take("--variant", ("fix", "met"))
CMD = next((x for x in sys.argv[1:] if x in ("plan", "run", "summary")), "")
if not CMD:
    sys.exit(__doc__)
REST = [x for x in sys.argv[1:] if x != CMD]

OUT = {"qualitas": f"ablation_cs3{VARIANT}_qwen", "ai4rse": f"ai4rse_cs3{VARIANT}_qwen"}[CORPUS]
SRC = {"qualitas": "ablation_adaptive_qwen", "ai4rse": "ai4rse_qwen"}[CORPUS]     # original Qwen run: read only
PROTECTED = ("ablation", "ablation_adaptive", "ablation_adaptive_4o", "ablation_adaptive_5", "ablation_adaptive_qwen",
             "ablation_adaptive_4o_pilot_v1", "ai4rse_4o", "ai4rse_5", "ai4rse_qwen", "ai4rse_prep", "ai4rse_baseline")
if any(os.path.abspath(OUT) == os.path.abspath(p) for p in PROTECTED) or "cs3" not in OUT:
    sys.exit("STOP: the output folder would overwrite existing run data.")

# ---- import the original Qwen configuration of the corpus (model, provider, temperature, extraction, build) ----
if CORPUS == "qualitas":
    sys.argv = [sys.argv[0], CMD] + REST
    import adaptive_qwen as Q
    A, AD = Q.A, Q.AD
    Q.OUT = OUT
    AD.OUT = A.OUT = OUT
else:
    sys.argv = [sys.argv[0], "--model", "qwen", CMD] + REST
    import ai4rse_adaptive as Q
    A, AD = Q.A, Q.AD
    Q.OUT = OUT
    AD.OUT = A.OUT = OUT
    AD.setup = Q.setup                     # its setup reads Q.OUT at call time

# ---- 1. corrected C4 parse rule (both variants) ----
import javalang

def _parses(src):
    try:
        javalang.parse.parse(src); return True
    except Exception:
        return False

_orig_gate = A.R.completeness_gate
def gate_fixed(code, original, name, filetext):
    v, reasons, diag = _orig_gate(code, original, name, filetext)
    if v == "FAIL" and reasons and all(str(r).startswith("C4") for r in reasons):
        if _parses("class __Gate__ {\n" + code + "\n}") or _parses(code):
            diag = dict(diag); diag["c4_corrected_pass"] = True; diag["c4_original_reasons"] = reasons
            return "PASS", [], diag
    return v, reasons, diag
A.R.completeness_gate = gate_fixed

# ---- 2. metrics-only feedback (variant met) ----
if VARIANT == "met":
    _last = {}
    _orig_dsq = A.delta_sq
    def dsq_capture(code, case, consts, a):
        d, m = _orig_dsq(code, case, consts, a)
        _last["m"] = m
        return d, m
    A.delta_sq = dsq_capture
    def stage_as_metrics(stage, details, clean_code):
        m = _last.get("m")
        if not m:                          # cannot happen in the CS3 loop (metrics are computed first); be safe
            return f"\n\nPrevious attempt was not accepted.\nPlease improve further.\nPrevious attempt:\n```java\n{clean_code}\n```"
        return A.retry_context_dsq(m, clean_code)
    A.retry_context_stage = stage_as_metrics

NOTE = {"fix": "CS3-Fixed: CS3 with the C4 parse rule of the completeness gate corrected (javalang parse, class-wrapped "
               "or as is); feedback = first failing stage and its reason, as in CS3.",
        "met": "CS3-Metrics: staged acceptance with the corrected C4 rule, but every rejection is fed back with the "
               "metrics-only text of CS1/CS2 (CC, CBO and the previous attempt); no stage or reason is reported."}[VARIANT]

def ensure_cases():
    os.makedirs(OUT, exist_ok=True)
    dst = os.path.join(OUT, "cases.json")
    if not os.path.exists(dst):
        src = os.path.join(SRC, "cases.json")
        if not os.path.exists(src):
            sys.exit(f"{src} not found: run this from gate_tools.")
        shutil.copyfile(src, dst)
        print(f"copied the cases of the original Qwen run: {src} -> {dst}")

def cmd_plan():
    ensure_cases()
    p = os.path.join(OUT, "plan.json")
    if os.path.exists(p):
        d = A.jload(p); print(f"plan already frozen at {d['created_utc']}  sha256={d['sha256']}"); return
    orig = A.jload(os.path.join(SRC, "plan.json"))
    if not orig:
        sys.exit(f"{SRC}/plan.json not found.")
    order = {cid: ["C"] for cid in orig["condition_order"]}
    body = {"seed": orig["seed"], "rule": orig["rule"], "safety_cap": orig["safety_cap"], "model": A.MODEL,
            "temperature": A.TEMPERATURE, "max_attempts": A.MAX_ATTEMPTS, "dsq_min": A.DSQ_MIN,
            "provider": os.environ.get("OR_PROVIDER", ""), "corpus": CORPUS, "variant": VARIANT,
            "tool": "cs3x.py + " + ("adaptive_qwen.py" if CORPUS == "qualitas" else "ai4rse_adaptive.py --model qwen")
                    + " + adaptive.py + ablation.py v7 (imported unchanged)",
            "condition_order": order, "source_plan_sha256": orig["sha256"], "note": NOTE}
    blob = json.dumps(body, sort_keys=True, ensure_ascii=False)
    body["sha256"] = hashlib.sha256(blob.encode()).hexdigest()
    body["created_utc"] = A.R.now()
    A.R.write(os.path.join(OUT, "DEVIATIONS.txt"), NOTE + "\n")
    A.jsave(p, body)
    print(f"plan frozen: {p}\n  {len(order)} methods, CS3 only, variant {VARIANT}, model {A.MODEL}, T={A.TEMPERATURE:g}, "
          f"provider {body['provider'] or '(not set)'}\n  sha256 {body['sha256']}")

def main():
    if CMD == "plan":
        return cmd_plan()
    ensure_cases()
    if CMD == "run":
        if not os.environ.get("OR_PROVIDER"):
            sys.exit("Set OR_PROVIDER first (the same provider as the earlier Qwen runs).")
        if not os.path.exists(os.path.join(OUT, "plan.json")):
            sys.exit(f"Freeze the plan first: python3 cs3x.py --corpus {CORPUS} --variant {VARIANT} plan")
        if A.R.call_openai.__module__ != "openrouter":
            sys.exit("STOP: model calls are not routed to OpenRouter.")
        print(f"cs3x: corpus={CORPUS} variant={VARIANT} out={OUT}\n  {NOTE}", flush=True)
    sys.argv = [sys.argv[0], CMD] + REST
    if CORPUS == "ai4rse" and CMD == "summary":
        return Q.cmd_summary()
    AD.main()

if __name__ == "__main__":
    main()
