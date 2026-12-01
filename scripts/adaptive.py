#!/usr/bin/env python3
"""
adaptive.py: Paper 2, Part III, second run. Adaptive sampling with a stopping rule.

Same 70 methods, same three control flows (A, B, C), same model (gpt-4-0613, T = 0.2), same prompts,
same acceptance loops and the same evaluation as ablation.py v7. ablation.py is imported, not modified.

What changes
  1. Sampling stops adaptively. For every method and control flow, samples are generated ONE AT A TIME
     and each is evaluated immediately (completeness gate, build, full native test suite against the
     baseline, dSQ). Sampling stops as soon as two consecutive samples have the same verdict
     (acceptable / not acceptable). The verdict of the last sample is the method's verdict.
     There is no design maximum; a technical safety limit (--safety-cap, default 20) only prevents an
     endless loop and is reported if it is ever reached.
  2. The three control flows run as parallel alternatives: for each method, A, B and C are processed
     in a random order (fixed seed, written to plan.json before the first model call), then the next
     method. This replaces the blocked order (all A, then all B, then all C) of the first run.

Test results are used only for the stopping decision. They are never shown to the model.

Everything is written under ablation_adaptive/ (the first run under ablation/ is never touched).
The OpenAI key is read from OPENAI_API_KEY only and is never written to disk.

Usage (from the same folder as ablation.py)
  python3 adaptive.py plan                      # freezes the plan (seed, order, rule) -> plan.json + sha256
  python3 adaptive.py run --set pilot           # tooling test on the 3 pilot methods (not analysed)
  python3 adaptive.py extend --add-per-system 20   # optional, before the main run: more methods, same rule
  python3 adaptive.py plan --extend             # adds them to the frozen plan (old order unchanged)
  python3 adaptive.py run                       # main run on the 70 methods (resumable: just run it again)
  python3 adaptive.py summary                   # samples used, verdicts, tokens; writes adaptive_long.csv
Do NOT run while any ablation.py / java8_sensitivity.py / coverage command is running
(they substitute code into the same project trees).
"""
import argparse, csv, hashlib, json, os, random, shutil, sys, time
from types import SimpleNamespace

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import ablation as A

OUT = "ablation_adaptive"
SEED = 20261020
RULE = "stop when two consecutive samples have the same verdict (acceptable / not acceptable)"


def verdict(fin):
    ev = fin.get("eval") or {}
    return bool(ev.get("acceptable"))


def base_args(a):
    return SimpleNamespace(thesis=a.thesis, jdk=a.jdk, ck_jar=os.path.expanduser(a.ck_jar),
                           pmd_ruleset=os.path.expanduser(a.pmd_ruleset), metric="as_run",
                           prompt_text="corrected", timeout=a.timeout, sleep=a.sleep,
                           force=False, fresh_baseline=False)


def setup(a):
    A.OUT = OUT
    A.METRIC = "as_run"
    A.PROMPT_TEXT = "corrected"
    os.makedirs(OUT, exist_ok=True)
    src = os.path.join("ablation", "cases.json")
    dst = os.path.join(OUT, "cases.json")
    if not os.path.exists(dst):
        if not os.path.exists(src):
            sys.exit("ablation/cases.json not found: run this from the folder that contains ablation/.")
        shutil.copyfile(src, dst)


def plan_path(): return os.path.join(OUT, "plan.json")


def cmd_plan(a):
    setup(a)
    if os.path.exists(plan_path()):
        p = A.jload(plan_path())
        if not getattr(a, "extend", False):
            print(f"plan already frozen at {p['created_utc']}  sha256={p['sha256']}"); return
        d = A.jload(os.path.join(OUT, "cases.json"))
        missing = [c["id"] for c in d["cases"] if c["set"] in ("pilot", "main") and c["id"] not in p["condition_order"]]
        if not missing:
            print("no new methods to add to the plan"); return
        for cid in missing:   # order for added methods: seeded by the method id, existing orders unchanged
            conds = ["A", "B", "C"]; random.Random(f"{SEED}:{cid}").shuffle(conds); p["condition_order"][cid] = conds
        hist = p.pop("history", []) + [{"sha256": p["sha256"], "created_utc": p["created_utc"]}]
        p.pop("sha256"); p.pop("created_utc")
        blob = json.dumps(p, sort_keys=True, ensure_ascii=False)
        p["sha256"] = hashlib.sha256(blob.encode()).hexdigest(); p["created_utc"] = A.R.now(); p["history"] = hist
        A.jsave(plan_path(), p)
        print(f"plan extended with {len(missing)} methods\n  sha256 {p['sha256']}\n  created {p['created_utc']}"); return
    d = A.jload(os.path.join(OUT, "cases.json"))
    rng = random.Random(SEED)
    order = {}
    for st in ("pilot", "main"):
        for c in [x for x in d["cases"] if x["set"] == st]:
            conds = ["A", "B", "C"]; rng.shuffle(conds); order[c["id"]] = conds
    body = {"seed": SEED, "rule": RULE, "safety_cap": a.safety_cap, "model": A.MODEL,
            "temperature": A.TEMPERATURE, "max_attempts": A.MAX_ATTEMPTS, "dsq_min": A.DSQ_MIN,
            "tool": "adaptive.py + ablation.py v7 (imported unchanged)", "condition_order": order}
    blob = json.dumps(body, sort_keys=True, ensure_ascii=False)
    body["sha256"] = hashlib.sha256(blob.encode()).hexdigest()
    body["created_utc"] = A.R.now()
    A.jsave(plan_path(), body)
    print(f"plan frozen: {plan_path()}\n  sha256 {body['sha256']}\n  created {body['created_utc']}")
    print("Keep this sha256 (e.g. e-mail it to yourself or your supervisor) as a timestamp of the plan.")


def cmd_extend(a):
    """Adds further methods by the same rule as the first run (next-ranked Re-engineer methods by ascending SQ
    with a dedicated JUnit test class). Must be run BEFORE the main run starts. ablation/cases.json is never
    modified: the extended list is written to ablation_adaptive/cases.json after checking that the first 70
    methods are identical to the first run."""
    setup(a)
    if os.path.exists(os.path.join(OUT, "stops_main.csv")):
        sys.exit("The main run has already started; methods can no longer be added.")
    first = A.jload(os.path.join("ablation", "cases.json"))
    n_ext = {s: sum(1 for c in first["cases"] if c.get("origin") == "extended" and c["system"] == s) for s in ("Ant", "JFreeChart")}
    if len(set(n_ext.values())) != 1:
        sys.exit(f"unexpected extension counts in the first run: {n_ext}")
    per_sys = list(n_ext.values())[0] + a.add_per_system
    tmp = os.path.join(OUT, "prepare_ext")
    A.OUT = tmp; os.makedirs(tmp, exist_ok=True)
    A.cmd_prepare(SimpleNamespace(thesis=a.thesis, extra_per_system=per_sys, max_rank=a.max_rank,
                                  ck_jar=os.path.expanduser(a.ck_jar), pmd_ruleset=os.path.expanduser(a.pmd_ruleset)))
    A.OUT = OUT
    new = A.jload(os.path.join(tmp, "cases.json"))
    old = {c["id"]: c for c in first["cases"]}
    newd = {c["id"]: c for c in new["cases"]}
    bad = [i for i, c in old.items() if c["set"] in ("main", "pilot") and
           (i not in newd or newd[i]["original_raw"] != c["original_raw"] or newd[i]["set"] != c["set"])]
    if bad:
        sys.exit(f"the re-derived list does not reproduce the first run for {len(bad)} methods, e.g. {bad[:3]}; nothing changed.")
    added = [c for c in new["cases"] if c["id"] not in old and c["set"] == "main"]
    for c in added: c["origin"] = "extended_run2"
    merged = {"cases": first["cases"] + added, "norm_constants": first["norm_constants"],
              "model": first.get("model"), "temperature": first.get("temperature")}
    A.jsave(os.path.join(OUT, "cases.json"), merged)
    from collections import Counter
    print(f"\nfirst-run methods reproduced exactly; added {len(added)}: {dict(Counter(c['system'] for c in added))}")
    print(f"main set now: {sum(c['set']=='main' for c in merged['cases'])} methods. "
          f"Examined ranks and exclusion reasons: {tmp}/extension_log.csv")
    print("Next: python3 adaptive.py plan --extend   (adds the new methods to the frozen plan)")


def sample_dirs(st, cond, cid):
    root = os.path.join(OUT, st, cond, cid)
    k = 0
    while os.path.exists(os.path.join(root, f"s{k+1:02d}", "final.json")):
        k += 1
    return root, k


def cmd_run(a):
    setup(a)
    if not os.path.exists(plan_path()):
        sys.exit("Freeze the plan first: python3 adaptive.py plan")
    if not os.environ.get("OPENAI_API_KEY"):
        sys.exit("Set OPENAI_API_KEY first (export OPENAI_API_KEY=...).")
    plan = A.jload(plan_path())
    cap = plan["safety_cap"]
    cases, _ = A.load_cases(a.set)
    only = {x.strip() for x in a.only.split(",") if x.strip()}
    cases = [c for c in cases if not only or c["id"] in only or c["name"] in only]
    b = base_args(a)
    log_path = os.path.join(OUT, f"stops_{a.set}.csv")
    stops = {(r["case"], r["cond"]): r for r in (csv.DictReader(open(log_path)) if os.path.exists(log_path) else [])}
    print(f"adaptive run  set={a.set}  methods={len(cases)}  rule: {RULE}  safety cap {cap}")
    if os.environ.get("JAVA_TOOL_OPTIONS"):
        sys.exit("JAVA_TOOL_OPTIONS is set (e.g. the JaCoCo agent). Run `unset JAVA_TOOL_OPTIONS` first.")
    # same-session baseline: archive any earlier baseline; the first evaluation of this session takes a new one
    bdir = os.path.join(OUT, "baselines")
    if os.path.isdir(bdir) and os.listdir(bdir):
        arch = os.path.join(OUT, "baselines_archive", A.R.now().replace(":", "-"))
        os.makedirs(os.path.dirname(arch), exist_ok=True); shutil.move(bdir, arch)
        print(f"  earlier baseline archived to {arch}; a fresh baseline is taken now")
    for i, c in enumerate(cases, 1):
        for cond in plan["condition_order"][c["id"]]:
            if (c["id"], cond) in stops:
                continue
            seq = []
            k = 0
            reason = None
            while True:
                k += 1
                root = os.path.join(OUT, a.set, cond, c["id"])
                fp = os.path.join(root, f"s{k:02d}", "final.json")
                if not os.path.exists(fp):                         # generate sample k (A.cmd_run skips existing ones)
                    A.cmd_run(SimpleNamespace(**vars(b), cond=cond, set=a.set, samples=k, only=c["id"]))
                fin = A.jload(fp)
                if "eval" not in fin:                             # evaluate it now (only unevaluated finals are touched)
                    A.cmd_evaluate(SimpleNamespace(**vars(b), cond=cond, set=a.set))
                    fin = A.jload(fp)
                seq.append(verdict(fin))
                if k >= 2 and seq[-1] == seq[-2]:
                    reason = "two consecutive identical verdicts"; break
                if k >= cap:
                    reason = "SAFETY CAP REACHED"; break
            row = {"case": c["id"], "cond": cond, "samples": k, "verdicts": "".join("1" if v else "0" for v in seq),
                   "final_verdict": int(seq[-1]), "reason": reason, "timestamp_utc": A.R.now()}
            stops[(c["id"], cond)] = row
            with open(log_path, "w", newline="") as f:
                w = csv.DictWriter(f, fieldnames=list(row)); w.writeheader(); w.writerows(stops.values())
            print(f"[{i}/{len(cases)}] {cond} {c['id'][:46]:46s} samples={k} verdicts={row['verdicts']} -> "
                  f"{'ACCEPTABLE' if seq[-1] else 'not acceptable'} ({reason})", flush=True)
    print(f"Done. Stopping log: {log_path}")


def cmd_summary(a):
    setup(a)
    log_path = os.path.join(OUT, f"stops_{a.set}.csv")
    if not os.path.exists(log_path): sys.exit("nothing run yet")
    stops = list(csv.DictReader(open(log_path)))
    rows = []
    for cond in ("A", "B", "C"):
        root = os.path.join(OUT, a.set, cond)
        for d, _, fs in os.walk(root):
            if "final.json" not in fs: continue
            fin = A.jload(os.path.join(d, "final.json")); ev = fin.get("eval")
            if not ev: continue
            atts = fin["attempts"]
            rows.append({"cond": cond, "case": fin["case"], "sample": fin["sample"], "attempts": len(atts),
                         "prompt_tokens": sum(x.get("prompt_tokens") or 0 for x in atts),
                         "completion_tokens": sum(x.get("completion_tokens") or 0 for x in atts),
                         "models_returned": "|".join(sorted({str(x.get("model_returned")) for x in atts if "error" not in x})),
                         "gate": ev.get("gate"), "behavioral": ev["behavioral"],
                         "acceptable": int(bool(ev.get("acceptable"))),
                         "language_level": int(bool(ev.get("language_level"))),
                         "dsq_as_run": ev.get("dsq_as_run"), "dsq_per_system": ev.get("dsq_per_system")})
    out = os.path.join(OUT, f"adaptive_long_{a.set}.csv")
    if rows:
        with open(out, "w", newline="") as f:
            w = csv.DictWriter(f, fieldnames=list(rows[0])); w.writeheader(); w.writerows(rows)
    print(f"{'flow':4s} {'methods':>7s} {'samples':>7s} {'mean':>5s} {'acceptable methods':>19s} {'tokens':>10s} {'cap hit':>7s}")
    for cond in ("A", "B", "C"):
        S = [s for s in stops if s["cond"] == cond]
        if not S: continue
        n = sum(int(s["samples"]) for s in S)
        tok = sum(r["prompt_tokens"] + r["completion_tokens"] for r in rows if r["cond"] == cond)
        acc = sum(int(s["final_verdict"]) for s in S)
        cap = sum(s["reason"].startswith("SAFETY") for s in S)
        print(f"{cond:4s} {len(S):7d} {n:7d} {n/len(S):5.2f} {acc:12d} / {len(S):<4d} {tok:10d} {cap:7d}")
    models = {m for r in rows for m in r["models_returned"].split("|") if m}
    print(f"\nmodel identifiers returned: {sorted(models)}")
    print(f"per-sample table: {out}\nstopping log:     {log_path}")


def main():
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("--thesis", default="~/Desktop/Thesis")
    p.add_argument("--jdk", default="/Library/Java/JavaVirtualMachines/temurin-8.jdk/Contents/Home")
    p.add_argument("--ck-jar", default=next((x for x in ("~/Desktop/Thesis/spoon-analysis/ck.jar",
                                                         "~/Desktop/Thesis/ArgoUMLex/raw/ck.jar")
                                              if os.path.exists(os.path.expanduser(x))),
                                             "~/Desktop/Thesis/spoon-analysis/ck.jar"))
    p.add_argument("--pmd-ruleset", default="~/Desktop/Thesis/spoon-analysis/cc_full_ruleset.xml")
    p.add_argument("--timeout", type=int, default=3600)
    p.add_argument("--sleep", type=float, default=1.0)
    s = p.add_subparsers(dest="cmd", required=True)
    pl = s.add_parser("plan"); pl.add_argument("--safety-cap", type=int, default=20)
    pl.add_argument("--extend", action="store_true", help="add methods added by `extend` to the frozen plan")
    ex = s.add_parser("extend")
    ex.add_argument("--add-per-system", type=int, default=20)
    ex.add_argument("--max-rank", type=int, default=400)
    r = s.add_parser("run")
    r.add_argument("--set", default="main", choices=["pilot", "main"])
    r.add_argument("--only", default="")
    sm = s.add_parser("summary"); sm.add_argument("--set", default="main", choices=["pilot", "main"])
    a = p.parse_args()
    {"plan": cmd_plan, "extend": cmd_extend, "run": cmd_run, "summary": cmd_summary}[a.cmd](a)


if __name__ == "__main__":
    main()
