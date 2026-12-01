#!/usr/bin/env python3
"""
ai4rse_adaptive.py: AI4RSE extension, stage 3 of 3: CS1-CS3 with the stopping rule on the AI4RSE methods.

The same three control strategies (CS1 = A, CS2 = B, CS3 = C), prompts, acceptance loops (up to 3 attempts;
CS3 feeds back the first failing stage: completeness -> compilation -> dSQ), stopping rule (stop at two
consecutive identical verdicts, safety cap 20) and evaluation logic as the Ant/JFreeChart runs.
adaptive.py and ablation.py are imported unchanged; only what differs for these four systems is replaced:
  * cases: ai4rse_prep/cases.json (73 methods, MI computed, Java level per system);
  * build: each method's own module, build tool, JDK and environment from ai4rse_baseline/baseline.json
    (mcapl: JDK 11 and AJPF_HOME; data-manager-app: JDK 21; AIDDL: AIDDL_PATH; others JDK 17);
  * evaluation: compile the module, then run the module's full native test suite against a same-session
    baseline (a regression counts only if it repeats in a second run). Modules without a usable suite
    (AIDDL common: a test references a file missing from the repository; modules without tests) are judged
    by compilation only, and every output records which of the two applied;
  * dSQ: per-system normalisation, which reproduces the SQ values recorded by the AI4RSE pipeline;
  * extraction: block comments removed whole (the fix used for gpt-4o and gpt-5.6-sol).
Test results are never shown to the model.

Usage (from gate_tools, after ai4rse_prepare.py and ai4rse_baseline.py)
  python3 ai4rse_adaptive.py --model 4o check            # tiny API call
  python3 ai4rse_adaptive.py --model 4o plan             # copies the cases, freezes the strategy order
  python3 ai4rse_adaptive.py --model 4o pilot-ids        # suggests one short method per system
  python3 ai4rse_adaptive.py --model 4o run --only ID1,ID2,...   # pilot
  python3 ai4rse_adaptive.py --model 4o run              # full run (resumable: just run it again)
  python3 ai4rse_adaptive.py --model 4o summary          # overall, per system and per evaluation type
--model 5 does the same with gpt-5.6-sol (temperature 1, its only accepted value); --model qwen with
Qwen3-Coder-480B-A35B-Instruct through OpenRouter (OPENROUTER_API_KEY, OR_PROVIDER). Outputs: ai4rse_4o/, ai4rse_5/, ai4rse_qwen/.
Run nothing else that builds these projects at the same time. The key is read from OPENAI_API_KEY only.
"""
import csv, hashlib, json, os, random, re, shutil, sys, time
from collections import Counter, defaultdict

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

# ---- model choice (removed from argv before adaptive.py parses it) ----
_model = "4o"
if "--model" in sys.argv:
    i = sys.argv.index("--model"); _model = sys.argv[i + 1]; del sys.argv[i:i + 2]
MODELS = {
    "4o": {"id": os.environ.get("MODEL_4O", "gpt-4o-2024-11-20"), "T": 0.2, "window": 128000, "check_max": 5},
    "5":  {"id": os.environ.get("MODEL_5", "gpt-5.6-sol"), "T": 1.0, "window": 1050000, "check_max": 0},
    "qwen": {"id": os.environ.get("MODEL_QWEN", "qwen/qwen3-coder"), "T": 0.2, "window": 262144, "check_max": 5},
}
if _model not in MODELS:
    sys.exit("--model must be 4o, 5 or qwen")
M = MODELS[_model]
OUT = f"ai4rse_{_model}"
PREP = os.path.join("ai4rse_prep", "cases.json")
BASE = os.path.join("ai4rse_baseline", "baseline.json")
SEED = 20261105
for p in ("ablation", "ablation_adaptive", "ablation_adaptive_4o", "ablation_adaptive_5", "ablation_adaptive_qwen"):
    if os.path.abspath(OUT) == os.path.abspath(p):
        sys.exit("STOP: output folder would overwrite existing run data.")

import ablation as A
import adaptive as AD
import legacy_rerun as L
import ai4rse_baseline as B

A.MODEL, A.TEMPERATURE, A.WINDOW = M["id"], M["T"], M["window"]
try:
    import tiktoken
    _enc = tiktoken.get_encoding("o200k_base")
    A.TOK = lambda t: len(_enc.encode(t))
except Exception:
    pass
A.OUT = AD.OUT = OUT
if _model == "qwen":                              # open-weight model through OpenRouter (openrouter.py)
    import openrouter as OR
    if any(x in sys.argv for x in ("run", "check")):
        OR.install(A)

# ---- extraction fix (as in adaptive_4o.py / adaptive_5.py) ----
_BLOCK = re.compile(r'"(?:\\.|[^"\\\n])*"|\'(?:\\.|[^\'\\])\'|/\*.*?\*/', re.S)
_MARK = "\x00COMMENT\x00"
def paper1_code_fixed(response_text):
    m = re.search(r"```java\s*\n(.*?)```", response_text, re.DOTALL)
    code = m.group(1).strip() if m else response_text.strip()
    code = _BLOCK.sub(lambda x: x.group(0) if x.group(0)[0] in "\"'" else _MARK, code)
    return "\n".join(l.replace(_MARK, "") for l in code.split("\n") if l.strip() != _MARK)
A.paper1_code = paper1_code_fixed

NOTES = ("AI4RSE run. Model %s, temperature %g%s%s. Per-module build, JDK and environment from ai4rse_baseline; "
         "full module test suite where usable, else compilation only (recorded per output). dSQ normalised per "
         "system. Block comments removed whole by the extraction step. MI computed (ai4rse_prepare.py)."
         % (M["id"], M["T"], " (the only value the model accepts)" if _model == "5" else "",
            "; open weights through OpenRouter, pinned to provider %s without fallbacks" % os.environ.get("OR_PROVIDER", "?")
            if _model == "qwen" else ""))

# ───────────────────────────── modules ─────────────────────────────
_BASE = None
def modules():
    global _BASE
    if _BASE is None:
        d = A.jload(BASE)
        if not d: sys.exit(f"{BASE} not found: run ai4rse_baseline.py first.")
        _BASE = d["modules"]
    return _BASE

def module_of(c):
    k = f"{c['system']}|{c['build']['module_dir']}"
    if k not in modules(): sys.exit(f"no baseline for module {k}: run ai4rse_baseline.py for {c['system']}")
    return modules()[k]

def has_suite(m):
    return bool(m.get("tests_total"))

def module_env(m):
    env = os.environ.copy()
    if m.get("jdk"):
        env["JAVA_HOME"] = m["jdk"]; env["PATH"] = os.path.join(m["jdk"], "bin") + os.pathsep + env["PATH"]
    env.update(m.get("env_extra") or {})
    return env

def mtag(m):
    return re.sub(r"[^\w.-]", "_", m["system"] + "_" + os.path.basename(os.path.dirname(m["module_dir"])) + "_"
                  + os.path.basename(m["module_dir"]))

_COMPILE_ERR = re.compile(r"\[javac\].*error:|Compile failed|COMPILATION ERROR|Compilation failed|\.java:\d+: error:|"
                          r"\[ERROR\].*\.java:\[\d+|compileJava FAILED|compileTestJava FAILED|testCompile")

def compile_module(m, logpath, timeout=900):
    code, out = L.sh(m["compile_cmd"], m["build_root"], module_env(m), logpath, timeout)
    return code == 0 and "BUILD FAILED" not in out and not _COMPILE_ERR.search(out), out

def compile_only(case, P, jdk, logpath):          # replaces ablation.compile_only (CS3 loop)
    return compile_module(module_of(case), logpath)

def javac_errors(out, max_errors=15, max_chars=2000):   # Ant, Maven and Gradle formats; file names only
    lines, errs = out.splitlines(), []
    for i, l in enumerate(lines):
        if (re.search(r"error:", l) or re.search(r"\[ERROR\].*\.java", l)) and not re.search(
                r"\d+ errors?\s*$|Failed to execute|BUILD|-> \[Help|To see the full stack", l):
            msg = re.sub(r"^\s*(\[javac\]|\[ERROR\])\s*", "", l)
            msg = re.sub(r"^.*?[/\\]([\w$]+\.java)", r"\1", msg)
            extra = []
            for x in lines[i + 1:i + 4]:
                if re.search(r"error:|\[ERROR\]|\d+ errors?\s*$", x): break
                extra.append(re.sub(r"^\s*\[javac\]\s?", "", x))
            errs.append("\n".join([msg] + extra))
            if len(errs) >= max_errors: break
    text = "\n".join(errs)
    return text[:max_chars] if text else out[-max_chars:]

A.compile_only, A.javac_errors = compile_only, javac_errors

def run_tests(m, logdir, timeout):
    """Full module suite, as in the baseline. -> (total, failing{class: (failures, errors)}, output)."""
    cmd = B.with_test_flags(m["tool"], m["test_cmd"])
    if m["tool"] == "gradle" and "--rerun" not in cmd:
        cmd += " --rerun"                         # never 'up-to-date': the suite always runs
    if m["tool"] == "ant":
        nh = B.ant_nohalt(m["build_root"])
        if nh: cmd = cmd.replace("ant ", f"ant -f {nh} ", 1)
    t0 = time.time()
    code, out, secs = B.run(cmd, m["build_root"], module_env(m), os.path.join(logdir, "test.log"), timeout)
    rep = B.junit_reports(m["module_dir"], t0) or (B.junit_reports(m["build_root"], t0)
                                                   if m["build_root"] != m["module_dir"] else {}) or B.plain_results(out)
    total = sum(v[0] for v in rep.values())
    failing = {k: (v[1], v[2]) for k, v in rep.items() if v[1] + v[2] > 0}
    return total, failing, out

# ───────────────────────────── evaluation (replaces ablation.cmd_evaluate) ─────────────────────────────
def module_baseline(m, timeout):
    """Same-session baseline per module (adaptive.py archives the baselines folder at the start of a session)."""
    bp = os.path.join(OUT, "baselines", mtag(m) + ".json")
    b = A.jload(bp)
    if b: return b
    logdir = os.path.join(OUT, "baselines", "logs_" + mtag(m))
    print(f"== baseline {mtag(m)} (unmodified) ...", flush=True)
    ok, out = compile_module(m, os.path.join(logdir, "compile.log"))
    if not ok: sys.exit(f"baseline does not compile for {mtag(m)}: see {logdir}/compile.log")
    b = {"suite": has_suite(m), "total": 0, "failing": {}}
    if has_suite(m):
        total, failing, _ = run_tests(m, logdir, timeout)
        if total == 0: sys.exit(f"baseline test run produced no results for {mtag(m)}: see {logdir}/test.log")
        b.update(total=total, failing=failing)
    A.jsave(bp, b)
    return b

def evaluate(a):
    cases, consts = A.load_cases(a.set)
    byid = {c["id"]: c for c in cases}
    cache = A.jload(os.path.join(OUT, "eval_cache.json"), {})
    root = os.path.join(OUT, a.set, a.cond)
    finals = sorted(os.path.join(d, "final.json") for d, _, fs in os.walk(root) if "final.json" in fs)
    for fp in finals:
        fin = A.jload(fp)
        if "eval" in fin and not a.force: continue
        c = byid[fin["case"]]; m = module_of(c)
        if fin["final_att"] is None:
            fin["eval"] = {"behavioral": "NO_OUTPUT", "acceptable": False}; A.jsave(fp, fin); continue
        code = A.R.read(os.path.join(os.path.dirname(fp), f"att{fin['final_att']}", "code.java"))
        key = c["id"] + ":" + A.sha(code)
        if key in cache and not a.force:
            fin["eval"] = dict(cache[key], cached=True); A.jsave(fp, fin); continue
        base = module_baseline(m, a.timeout)
        v, reasons, diag = A.R.completeness_gate(A.unwrap_class(code)[0], c["original_raw"], c["name"], A.R.read(c["file"]))
        dsq, met = A.delta_sq(code, c, consts, a)
        logdir = os.path.join(os.path.dirname(fp), "eval_logs")
        backup, ok = A.substitute(c, code)
        try:
            built, out = compile_module(m, os.path.join(logdir, "compile.log")) if ok else (False, "original method not located")
            total, failing, tout = run_tests(m, logdir, a.timeout) if (built and base["suite"]) else (0, {}, "")
        finally:
            A.restore(c, backup)
        if not built:
            ev = {"behavioral": "COMPILE_ERROR", "language_level": A.language_level(out), "errors": javac_errors(out, 5, 800)}
        elif not base["suite"]:
            ev = {"behavioral": "PASS", "tests": 0}
        elif total == 0 and _COMPILE_ERR.search(tout):
            ev = {"behavioral": "COMPILE_ERROR", "language_level": A.language_level(tout),
                  "errors": javac_errors(tout, 5, 800), "note": "test sources no longer compile"}
        elif total < 0.9 * base["total"]:
            ev = {"behavioral": "INVALID_RUN", "tests": total}
        else:
            bf = base["failing"]
            newly = lambda fl: {k: x for k, x in fl.items() if k not in bf or x[0] > bf[k][0] or x[1] > bf[k][1]}
            worse, flaky = newly(failing), {}
            if worse:   # a regression counts only if the same test classes fail again in a second run
                backup, _ = A.substitute(c, code)
                try:
                    compile_module(m, os.path.join(logdir + "_rerun", "compile.log"))
                    _, failing2, _ = run_tests(m, logdir + "_rerun", a.timeout)
                finally:
                    A.restore(c, backup)
                worse2 = newly(failing2)
                flaky = {k: x for k, x in worse.items() if k not in worse2}
                worse = {k: x for k, x in worse.items() if k in worse2}
            ev = {"behavioral": "FAIL" if worse else "PASS", "new_or_worse": worse, "flaky": flaky, "tests": total}
        dq = lambda k: (met or {}).get(k)
        ev.update({"evaluation": "module-tests" if base["suite"] else "compile-only",
                   "probe": c["tests"]["evaluation"], "gate": v, "gate_reasons": reasons,
                   "balanced": diag["diag_balanced"], "dsq_as_run": dq("dsq_as_run"), "dsq_per_system": dq("dsq_per_system"),
                   "structural_as_run": "PASS" if (dq("dsq_as_run") or -1) >= A.DSQ_MIN else "FAIL",
                   "structural_per_system": "PASS" if (dq("dsq_per_system") or -1) >= A.DSQ_MIN else "FAIL",
                   "acceptable": ev["behavioral"] == "PASS"})
        cache[key] = ev; A.jsave(os.path.join(OUT, "eval_cache.json"), cache)
        fin["eval"] = ev; A.jsave(fp, fin)
        print(f"  {a.cond} {c['id'][:44]:44s} s{fin['sample']}: {ev['behavioral']:13s} [{ev['evaluation']}] gate={v} "
              f"dSQ={dsq if dsq is None else round(dsq, 1)}", flush=True)

A.cmd_evaluate = evaluate

# ───────────────────────────── setup / plan ─────────────────────────────
def setup(a=None):
    A.OUT = AD.OUT = OUT
    A.METRIC = "per_system"
    A.PROMPT_TEXT = "corrected"
    os.makedirs(OUT, exist_ok=True)
    dst = os.path.join(OUT, "cases.json")
    if not os.path.exists(dst):
        d = A.jload(PREP)
        if not d: sys.exit(f"{PREP} not found: run ai4rse_prepare.py first.")
        for c in d["cases"]: c["set"] = "main"
        d.update(model=M["id"], temperature=M["T"], source_sha256=d.get("sha256"))
        A.jsave(dst, d)
        print(f"copied {len(d['cases'])} cases: {PREP} -> {dst}")
AD.setup = setup

def cmd_plan():
    setup()
    p = os.path.join(OUT, "plan.json")
    if os.path.exists(p):
        d = A.jload(p); print(f"plan already frozen at {d['created_utc']}  sha256={d['sha256']}"); return
    cases = A.jload(os.path.join(OUT, "cases.json"))["cases"]
    rng = random.Random(SEED); order = {}
    for c in cases:                      # identical for both models: same seed, same case order
        conds = ["A", "B", "C"]; rng.shuffle(conds); order[c["id"]] = conds
    body = {"seed": SEED, "rule": AD.RULE, "safety_cap": 20, "model": M["id"], "temperature": M["T"],
            "max_attempts": A.MAX_ATTEMPTS, "dsq_min": A.DSQ_MIN, "metric": "per_system",
            "tool": "ai4rse_adaptive.py + adaptive.py + ablation.py v7 (imported)", "condition_order": order,
            "notes": NOTES, "baseline_sha256": hashlib.sha256(open(BASE, "rb").read()).hexdigest()}
    blob = json.dumps(body, sort_keys=True, ensure_ascii=False)
    body["sha256"] = hashlib.sha256(blob.encode()).hexdigest(); body["created_utc"] = A.R.now()
    A.R.write(os.path.join(OUT, "DEVIATIONS.txt"), NOTES + "\n")
    A.jsave(p, body)
    print(f"plan frozen: {p}\n  {len(order)} methods, model {M['id']}, T={M['T']:g}\n  sha256 {body['sha256']}")

def cmd_check():
    if _model == "qwen":
        return OR.check(M["T"])
    import urllib.error
    key = os.environ.get("OPENAI_API_KEY")
    if not key: sys.exit("Set OPENAI_API_KEY first.")
    try:
        _, data, _ = A.R.call_openai([{"role": "user", "content": "Reply with the single word OK."}],
                                     M["id"], M["T"], M["check_max"], key)
    except urllib.error.HTTPError as e:
        sys.exit(f"model {M['id']} NOT usable: HTTP {e.code}: {e.read().decode(errors='replace')[:300]}")
    print(f"model requested {M['id']}, returned {data.get('model')}: {data['choices'][0]['message']['content']!r}")

def cmd_pilot_ids():
    setup()
    cases = A.jload(os.path.join(OUT, "cases.json"))["cases"]
    pick = []
    for s in sorted({c["system"] for c in cases}):
        g = sorted((c for c in cases if c["system"] == s), key=lambda c: (c["tests"]["evaluation"] == "compile-only", float(c["loc_ck"])))
        pick.append(g[0])
        print(f"  {s:17s} LOC {float(g[0]['loc_ck']):5.0f}  {g[0]['tests']['evaluation']:13s} {g[0]['id']}")
    print("\npilot command:\n  python3 ai4rse_adaptive.py --model %s run --only %s" % (_model, ",".join(c["id"] for c in pick)))

def cmd_summary():
    setup()
    sys.argv = [sys.argv[0], "summary"]
    AD.main()
    stops = list(csv.DictReader(open(os.path.join(OUT, "stops_main.csv")))) if os.path.exists(os.path.join(OUT, "stops_main.csv")) else []
    if not stops: return
    cases = {c["id"]: c for c in A.jload(os.path.join(OUT, "cases.json"))["cases"]}
    def table(label, key):
        groups = sorted({key(cases[s["case"]]) for s in stops})
        print(f"\n{label:18s} " + "  ".join(f"{n:>13s}" for n in ("CS1", "CS2", "CS3")))
        for g in groups:
            row = []
            for f in "ABC":
                S = [s for s in stops if s["cond"] == f and key(cases[s["case"]]) == g]
                row.append(f"{sum(int(s['final_verdict']) for s in S):3d}/{len(S):<3d}" if S else "-")
            print(f"{g:18s} " + "  ".join(f"{x:>13s}" for x in row))
    table("system", lambda c: c["system"])
    table("judged by", lambda c: "module-tests" if has_suite(module_of(c)) else "compile-only")

def main():
    cmd = next((x for x in sys.argv[1:] if x in ("check", "plan", "pilot-ids", "summary", "run")), "")
    if cmd == "check": return cmd_check()
    if cmd == "plan": return cmd_plan()
    if cmd == "pilot-ids": return cmd_pilot_ids()
    if cmd == "summary": return cmd_summary()
    if cmd != "run": sys.exit(__doc__)
    setup()
    if _model == "qwen" and not OR.PROVIDER:
        sys.exit("Set OR_PROVIDER first (python3 ai4rse_adaptive.py --model qwen check lists the providers).")
    if not os.path.exists(os.path.join(OUT, "plan.json")):
        sys.exit(f"Freeze the plan first: python3 ai4rse_adaptive.py --model {_model} plan")
    AD.main()

if __name__ == "__main__":
    main()
