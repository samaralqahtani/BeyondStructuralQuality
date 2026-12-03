#!/usr/bin/env python3
"""
complete_stops.py: completes the stopping rule for method-strategy pairs whose verdict becomes undecided when
final outputs identical to the original method (unchanged outputs, Section IV-F) are counted as unacceptable.

Revised verdict of a sample: behavioral PASS and the final code differs from the original method
(comments and whitespace ignored; the same comparison as unchanged.py).
For every pair whose revised verdicts no longer end in two agreeing verdicts, further samples are generated
ONE AT A TIME with the frozen plan of its run (same model, provider, temperature, prompts, attempt limit,
acceptance loop and evaluation), until two consecutive revised verdicts agree or the safety cap of the plan
is reached. Nothing else changes.

The original run folders are only read. Each completed pair is copied to <run>_completion/ and continued there,
so the published samples, tokens and costs (Table III) are unchanged.

Usage (from gate_tools, the folder that contains the run folders and the runner scripts)
  python3 complete_stops.py plan       # lists the undecided pairs and freezes completion_plan.json (+ sha256)
  python3 complete_stops.py run        # runs the completion (resumable: just run it again)
  python3 complete_stops.py summary    # revised verdict of every completed pair
Run nothing else that builds the project trees at the same time.
OPENROUTER_API_KEY and OR_PROVIDER are read from the environment only and are never written to disk.
"""
import csv, hashlib, json, os, re, shutil, sys
from types import SimpleNamespace

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

RUNS = {   # run folder -> argv with which its runner was configured, and its runner module
    "ablation_adaptive_qwen": (["run"], "adaptive_qwen"),
    "ai4rse_qwen": (["--model", "qwen", "run"], "ai4rse_adaptive"),
    "ablation_cs3fix_qwen": (["--corpus", "qualitas", "--variant", "fix", "run"], "cs3x"),
    "ai4rse_cs3fix_qwen": (["--corpus", "ai4rse", "--variant", "fix", "run"], "cs3x"),
}
EXPECTED = 19
PLAN = "completion_plan.json"
RULE = ("revised verdict = behavioral PASS and final code not identical to the original method (comments and "
        "whitespace ignored); for each pair whose revised verdicts do not end in two agreeing verdicts, further "
        "samples are generated one at a time with the frozen plan of its run until two consecutive revised "
        "verdicts agree or the safety cap of that plan is reached")


def jload(p, d=None):
    return json.load(open(p)) if os.path.exists(p) else d


def norm(c):
    c = re.sub(r'/\*.*?\*/', '', c, flags=re.S); c = re.sub(r'//[^\n]*', '', c); return re.sub(r'\s+', '', c)


def revised(fin, sdir, orig):
    ok = (fin.get("eval") or {}).get("behavioral") == "PASS"
    if ok and fin.get("final_att") is not None:
        p = os.path.join(sdir, f"att{fin['final_att']}", "code.java")
        if os.path.exists(p) and norm(open(p).read()) == orig:
            return 0
    return int(ok)


def stop(seq):
    for i in range(1, len(seq)):
        if seq[i] == seq[i - 1]: return seq[i]
    return None


def undecided(run):
    cases = {c["id"]: c for c in jload(os.path.join(run, "cases.json"))["cases"]}
    out = []
    for cond in "ABC":
        base = os.path.join(run, "main", cond)
        if not os.path.isdir(base): continue
        for m in sorted(os.listdir(base)):
            orig = norm(cases[m]["original"]); seq = []
            for s in sorted(os.listdir(os.path.join(base, m)), key=lambda x: int(x[1:])):
                fin = jload(os.path.join(base, m, s, "final.json"))
                if not fin or "eval" not in fin: continue
                seq.append(revised(fin, os.path.join(base, m, s), orig))
            if stop(seq) is None:
                out.append({"run": run, "cond": cond, "case": m, "revised_verdicts": "".join(map(str, seq))})
    return out


def self_sha():
    return hashlib.sha256(open(os.path.abspath(__file__), "rb").read()).hexdigest()


def cmd_plan():
    if os.path.exists(PLAN):
        d = jload(PLAN); print(f"plan already frozen at {d['created_utc']}  sha256={d['sha256']}"); return
    pairs, src = [], {}
    for run in RUNS:
        if not os.path.isdir(run): sys.exit(f"{run}/ not found: run this from gate_tools.")
        p = jload(os.path.join(run, "plan.json"))
        src[run] = {"sha256": p["sha256"], "safety_cap": p["safety_cap"], "provider": p.get("provider", "")}
        pairs += undecided(run)
    for x in pairs: print(f"  {x['run']:24s} {x['cond']}  {x['case'][:60]:60s} revised {x['revised_verdicts']}")
    if len(pairs) != EXPECTED:
        sys.exit(f"STOP: {len(pairs)} undecided pairs found, {EXPECTED} expected (unchanged.py). Nothing frozen.")
    from datetime import datetime, timezone
    body = {"rule": RULE, "pairs": pairs, "source_plans": src, "script_sha256": self_sha(),
            "tool": "complete_stops.py + the runner of each run (imported unchanged)"}
    body["sha256"] = hashlib.sha256(json.dumps(body, sort_keys=True, ensure_ascii=False).encode()).hexdigest()
    body["created_utc"] = datetime.now(timezone.utc).isoformat(timespec="seconds")
    json.dump(body, open(PLAN, "w"), indent=1, ensure_ascii=False)
    print(f"\nplan frozen: {PLAN}\n  {len(pairs)} pairs\n  sha256 {body['sha256']}\n  created {body['created_utc']}")
    print("Keep this sha256 (e.g. e-mail it to yourself) as a timestamp of the plan, before running.")


def configure(run):
    """Imports the runner of `run` exactly as it was configured, then redirects its output to <run>_completion/."""
    argv, modname = RUNS[run]
    sys.argv = [sys.argv[0]] + argv
    mod = __import__(modname)
    A, AD = mod.A, mod.AD
    new = run + "_completion"
    for m in (mod, sys.modules.get("adaptive_qwen"), sys.modules.get("ai4rse_adaptive"), AD, A):
        if m is not None and hasattr(m, "OUT"): m.OUT = new
    if A.R.call_openai.__module__ != "openrouter":
        sys.exit("STOP: model calls are not routed to OpenRouter.")
    return A, AD, new


def cmd_run(opts):
    plan = jload(PLAN)
    if not plan: sys.exit("Freeze the plan first: python3 complete_stops.py plan")
    if plan["script_sha256"] != self_sha(): sys.exit("STOP: complete_stops.py changed after the plan was frozen.")
    if not os.environ.get("OPENROUTER_API_KEY"): sys.exit("Set OPENROUTER_API_KEY first.")
    if os.environ.get("JAVA_TOOL_OPTIONS"): sys.exit("JAVA_TOOL_OPTIONS is set. Run `unset JAVA_TOOL_OPTIONS` first.")
    runs = [r for r in RUNS if any(x["run"] == r for x in plan["pairs"])]
    if opts.run:
        runs = [opts.run]
    if len(runs) > 1:   # each runner configures ablation.py globally: one run per process
        for r in runs:
            print(f"\n=== {r} ===", flush=True)
            rc = os.system(f'"{sys.executable}" "{os.path.abspath(__file__)}" run --run {r} ' + " ".join(opts.passthru))
            if rc: sys.exit(f"stopped in {r}")
        return
    run = runs[0]
    pairs = [x for x in plan["pairs"] if x["run"] == run]
    now = [x for x in undecided(run)]
    if sorted((x["cond"], x["case"]) for x in now) != sorted((x["cond"], x["case"]) for x in pairs):
        sys.exit(f"STOP: the undecided pairs of {run} differ from the frozen plan.")
    prov = plan["source_plans"][run]["provider"] or plan["source_plans"]["ablation_adaptive_qwen"]["provider"]
    if prov and os.environ.get("OR_PROVIDER", "").strip() != prov:
        sys.exit(f"STOP: OR_PROVIDER must be '{prov}' (the provider of the frozen plan of {run}).")
    cap = plan["source_plans"][run]["safety_cap"]
    A, AD, new = configure(run)
    os.makedirs(new, exist_ok=True)
    for f in ("cases.json", "eval_cache.json", "DEVIATIONS.txt"):
        if os.path.exists(os.path.join(run, f)) and not os.path.exists(os.path.join(new, f)):
            shutil.copyfile(os.path.join(run, f), os.path.join(new, f))
    if not os.path.exists(os.path.join(new, "source_plan.json")):
        shutil.copyfile(os.path.join(run, "plan.json"), os.path.join(new, "source_plan.json"))
    for x in pairs:   # the existing samples of the pair, copied once (the original folder is never written)
        d = os.path.join(new, "main", x["cond"], x["case"])
        if not os.path.exists(d):
            shutil.copytree(os.path.join(run, "main", x["cond"], x["case"]), d)
    AD.setup(None)
    for m in (A, AD): m.OUT = new
    b = AD.base_args(opts)
    cases = {c["id"]: c for c in jload(os.path.join(new, "cases.json"))["cases"]}
    log = os.path.join(new, "stops_completion.csv")
    done = {(r["case"], r["cond"]): r for r in (csv.DictReader(open(log)) if os.path.exists(log) else [])}
    print(f"completion  run={run}  pairs={len(pairs)}  out={new}  safety cap {cap}\n  rule: {RULE}", flush=True)
    for i, x in enumerate(pairs, 1):
        cid, cond = x["case"], x["cond"]
        if (cid, cond) in done: continue
        orig = norm(cases[cid]["original"]); root = os.path.join(new, "main", cond, cid)
        seq, k, reason = [], 0, None
        while True:
            k += 1
            sdir = os.path.join(root, f"s{k:02d}"); fp = os.path.join(sdir, "final.json")
            if not os.path.exists(fp):
                A.cmd_run(SimpleNamespace(**vars(b), cond=cond, set="main", samples=k, only=cid))
            fin = jload(fp)
            if "eval" not in fin:
                A.cmd_evaluate(SimpleNamespace(**vars(b), cond=cond, set="main")); fin = jload(fp)
            seq.append(revised(fin, sdir, orig))
            if k >= 2 and seq[-1] == seq[-2]: reason = "two consecutive identical revised verdicts"; break
            if k >= cap: reason = "SAFETY CAP REACHED"; break
        row = {"case": cid, "cond": cond, "samples_before": len(x["revised_verdicts"]), "samples": k,
               "revised_verdicts": "".join(map(str, seq)), "final_verdict": seq[-1], "reason": reason,
               "timestamp_utc": A.R.now()}
        done[(cid, cond)] = row
        with open(log, "w", newline="") as f:
            w = csv.DictWriter(f, fieldnames=list(row)); w.writeheader(); w.writerows(done.values())
        print(f"[{i}/{len(pairs)}] {cond} {cid[:46]:46s} {row['revised_verdicts']} -> "
              f"{'ACCEPTABLE' if seq[-1] else 'not acceptable'} ({reason})", flush=True)
    print(f"Done. Log: {log}")


def cmd_summary():
    plan = jload(PLAN)
    if not plan: sys.exit("nothing planned")
    n = 0
    for run in RUNS:
        log = os.path.join(run + "_completion", "stops_completion.csv")
        rows = list(csv.DictReader(open(log))) if os.path.exists(log) else []
        want = sum(x["run"] == run for x in plan["pairs"])
        if not want: continue
        print(f"{run:24s} completed {len(rows)}/{want}  acceptable {sum(int(r['final_verdict']) for r in rows)}  "
              f"extra samples {sum(int(r['samples']) - int(r['samples_before']) for r in rows)}  "
              f"cap hit {sum(r['reason'].startswith('SAFETY') for r in rows)}")
        n += len(rows)
    print(f"total completed {n}/{len(plan['pairs'])}   plan sha256 {plan['sha256']}")


def main():
    args = sys.argv[1:]
    cmd = args[0] if args else ""
    if cmd == "plan": return cmd_plan()
    if cmd == "summary": return cmd_summary()
    if cmd != "run": sys.exit(__doc__)
    import argparse
    p = argparse.ArgumentParser()
    p.add_argument("--run", choices=list(RUNS))
    p.add_argument("--thesis", default="~/Desktop/Thesis")
    p.add_argument("--jdk", default="/Library/Java/JavaVirtualMachines/temurin-8.jdk/Contents/Home")
    p.add_argument("--ck-jar", default=next((x for x in ("~/Desktop/Thesis/spoon-analysis/ck.jar",
                                                         "~/Desktop/Thesis/ArgoUMLex/raw/ck.jar")
                                              if os.path.exists(os.path.expanduser(x))),
                                             "~/Desktop/Thesis/spoon-analysis/ck.jar"))
    p.add_argument("--pmd-ruleset", default="~/Desktop/Thesis/spoon-analysis/cc_full_ruleset.xml")
    p.add_argument("--timeout", type=int, default=3600)
    p.add_argument("--sleep", type=float, default=1.0)
    o = p.parse_args(args[1:])
    o.passthru = [a for a in args[1:] if a not in ("--run",) and a not in RUNS]
    cmd_run(o)


if __name__ == "__main__":
    main()
