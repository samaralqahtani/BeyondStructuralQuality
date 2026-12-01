#!/usr/bin/env python3
"""
adaptive_qwen.py: thesis extension of Paper 2, Part III. Open-weight model run: Qwen3-Coder-480B-A35B-Instruct via OpenRouter.

The same 110 methods, the same three control strategies (CS1 = A, CS2 = B, CS3 = C), the same prompts,
the same acceptance loops, the same stopping rule, the same evaluation and the SAME per-method order of the
strategies as the gpt-4-0613 second run, temperature 0.2 as for gpt-4-0613 and GPT-4o. Deviations (documented in
DEVIATIONS.txt): calls go through OpenRouter pinned to one provider (OR_PROVIDER, no fallbacks); the extraction fix
of adaptive_4o.py (block comments removed whole) is applied.
adaptive.py and ablation.py are imported unchanged. Everything is written under ablation_adaptive_qwen/;
ablation/ and ablation_adaptive/ (the Paper 2 data) are only read, never written.
The OpenRouter key is read from OPENROUTER_API_KEY only and is never written to disk.

Usage (from gate_tools, the folder that contains ablation.py, adaptive.py and ablation_adaptive/)
  python3 adaptive_qwen.py check                   # one tiny call: is the model available to this key?
  python3 adaptive_qwen.py plan                    # copies the 110 cases and the frozen strategy order
  python3 adaptive_qwen.py pilot-ids               # suggests 5 pilot methods (3 long and deep, 2 short)
  python3 adaptive_qwen.py run --only ID1,ID2,...  # pilot on those methods only
  python3 adaptive_qwen.py run                     # full run (resumable: just run it again)
  python3 adaptive_qwen.py summary                 # samples, verdicts and tokens per strategy
Do NOT run while any other ablation.py / adaptive.py command is running (they use the same project trees).
Set OR_PROVIDER=<slug from check> before every command; MODEL_QWEN=... for another OpenRouter model id.
"""
import hashlib, json, os, shutil, sys, urllib.error

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import ablation as A
import adaptive as AD

import openrouter as OR
MODEL = OR.MODEL
OUT = "ablation_adaptive_qwen"
SRC = "ablation_adaptive"                      # Paper 2 second run: read only

if os.path.abspath(OUT) in (os.path.abspath(SRC), os.path.abspath("ablation"), os.path.abspath("ablation_adaptive_4o"), os.path.abspath("ablation_adaptive_5")):
    sys.exit("STOP: the output folder would overwrite the Paper 2 data.")

# the only changes: model, its context window and tokenizer, and the output folder
A.MODEL = MODEL
A.TEMPERATURE = 0.2                            # as for gpt-4-0613 and GPT-4o
A.WINDOW = 262144
try:
    import tiktoken
    _enc = tiktoken.encoding_for_model("gpt-4o")
    A.TOK = lambda t: len(_enc.encode(t))
except Exception:
    pass
AD.OUT = OUT
if len(sys.argv) > 1 and sys.argv[1] in ("run", "check"):
    OR.install(A)                              # every model call goes to OpenRouter

# Extraction fix (deviation from the gpt-4-0613 runs, see CLEANER_NOTE). The Paper 1 cleaner drops the ' * ...'
# and '*/' lines of a Javadoc block but keeps its '/**' opener, which leaves an unclosed comment that hides the
# rest of the code. gpt-4-0613 rarely wrote Javadoc (4 of 1,050 final outputs in run 1, 7 of 791 in run 2);
# gpt-4o writes it for most helper methods (10 of 33 final outputs in the first pilot). Here every block comment
# is removed whole; strings are left untouched; nothing else changes.
import re as _re
_BLOCK = _re.compile(r'"(?:\\.|[^"\\\n])*"|\'(?:\\.|[^\'\\])\'|/\*.*?\*/', _re.S)
_MARK = "\x00COMMENT\x00"
def paper1_code_fixed(response_text):
    m = _re.search(r"```java\s*\n(.*?)```", response_text, _re.DOTALL)
    code = m.group(1).strip() if m else response_text.strip()
    code = _BLOCK.sub(lambda x: x.group(0) if x.group(0)[0] in "\"'" else _MARK, code)
    keep = [l.replace(_MARK, "") for l in code.split("\n") if l.strip() != _MARK]
    return "\n".join(keep)
A.paper1_code = paper1_code_fixed
CLEANER_NOTE = ("Model qwen/qwen3-coder (Qwen3-Coder-480B-A35B-Instruct, open weights) through OpenRouter, pinned "
                "to one provider without fallbacks (provider recorded in every response.json); temperature 0.2. "
                "Extraction: block comments (including Javadoc) are removed whole instead of line by line, because the "
                "Paper 1 cleaner kept the '/**' opener and so commented out the rest of the code. Otherwise identical "
                "to the gpt-4-0613 second run.")


def ensure_cases():
    os.makedirs(OUT, exist_ok=True)
    dst = os.path.join(OUT, "cases.json")
    if not os.path.exists(dst):
        src = os.path.join(SRC, "cases.json")
        if not os.path.exists(src):
            sys.exit(f"{src} not found: run this from gate_tools (the folder that contains {SRC}/).")
        shutil.copyfile(src, dst)
        print(f"copied the cases of the second run: {src} -> {dst}")


def cmd_check():
    OR.check(A.TEMPERATURE)


def cmd_plan():
    ensure_cases()
    p = os.path.join(OUT, "plan.json")
    if os.path.exists(p):
        d = A.jload(p); print(f"plan already frozen at {d['created_utc']}  sha256={d['sha256']}"); return
    orig = A.jload(os.path.join(SRC, "plan.json"))
    if not orig:
        sys.exit(f"{SRC}/plan.json not found.")
    cases = A.jload(os.path.join(OUT, "cases.json"))["cases"]
    missing = [c["id"] for c in cases if c["set"] == "main" and c["id"] not in orig["condition_order"]]
    if missing:
        sys.exit(f"STOP: {len(missing)} main methods have no strategy order in the original plan.")
    body = {"seed": orig["seed"], "rule": orig["rule"], "safety_cap": orig["safety_cap"], "model": MODEL,
            "temperature": A.TEMPERATURE, "max_attempts": A.MAX_ATTEMPTS, "dsq_min": A.DSQ_MIN,
            "provider": OR.PROVIDER, "tool": "adaptive_qwen.py + adaptive.py + ablation.py v7 (imported unchanged)",
            "condition_order": orig["condition_order"], "source_plan_sha256": orig["sha256"],
            "deviation": CLEANER_NOTE}
    blob = json.dumps(body, sort_keys=True, ensure_ascii=False)
    body["sha256"] = hashlib.sha256(blob.encode()).hexdigest()
    body["created_utc"] = A.R.now()
    body_note = os.path.join(OUT, "DEVIATIONS.txt")
    A.R.write(body_note, CLEANER_NOTE + "\n")
    A.jsave(p, body)
    print(f"plan frozen: {p}\n  model {MODEL}, T={A.TEMPERATURE:g}, provider {OR.PROVIDER or '(not set)'}, same strategy order as the gpt-4-0613 run\n"
          f"  sha256 {body['sha256']}\n  created {body['created_utc']}")


def cmd_pilot_ids():
    ensure_cases()
    import recommend
    rows = []
    for c in A.jload(os.path.join(OUT, "cases.json"))["cases"]:
        if c["set"] != "main":
            continue
        f = recommend.features(c["original_raw"])
        rows.append((f["loc"], f["depth"], f["loc"] > recommend.RULE_LOC and f["depth"] > recommend.RULE_DEPTH, c["id"]))
    longd = sorted([r for r in rows if r[2]], reverse=True)[:3]
    short = sorted(r for r in rows if not r[2])[:2]
    for loc, dep, fl, cid in longd + short:
        print(f"  {'risk-flagged' if fl else 'short       '}  LOC {loc:4d}  depth {dep:2d}  {cid}")
    print("\npilot command:\n  python3 adaptive_qwen.py run --only " + ",".join(r[3] for r in longd + short))


def main():
    cmd = sys.argv[1] if len(sys.argv) > 1 else ""
    if cmd == "check":
        return cmd_check()
    if cmd == "plan":
        return cmd_plan()
    if cmd == "pilot-ids":
        return cmd_pilot_ids()
    if cmd not in ("run", "summary"):
        sys.exit(__doc__)
    ensure_cases()
    if cmd == "run" and not OR.PROVIDER:
        sys.exit("Set OR_PROVIDER first (python3 adaptive_qwen.py check lists the providers).")
    if cmd == "run" and not os.path.exists(os.path.join(OUT, "plan.json")):
        sys.exit("Freeze the plan first: python3 adaptive_qwen.py plan")
    AD.main()                                  # run / summary of adaptive.py, writing under ablation_adaptive_qwen/


if __name__ == "__main__":
    main()
