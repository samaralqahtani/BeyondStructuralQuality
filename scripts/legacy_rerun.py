#!/usr/bin/env python3
"""
legacy_rerun.py: rebuild Part I on the PUBLISHED run (v2_deliverables + pipeline_run_log_v2.csv).
No API calls. The structural-gate outcome and the tested code come from the same run.

Fixes three defects of the earlier legacy harness:
  1. a substitution that does not compile is reported as COMPILE_ERROR (it was silently counted as a pass),
  2. a run is valid only if a test report exists and the test count is close to the baseline,
  3. the baseline is measured in the same session, on the same checkout.

Usage
  python3 legacy_rerun.py list            # Tier-1 discovery + completeness gate for the 40 Ant/JFreeChart methods
  python3 legacy_rerun.py run             # behavioral runs for the Tier-1 methods (slow: one full suite per method)
  python3 legacy_rerun.py run --only executeMain,parse     # subset (method names)
  python3 legacy_rerun.py summary         # 2x2 structural x behavioral table + FSSR

Defaults point at the folders on Samar's machine; override with --thesis.
"""
import argparse, csv, json, os, re, shutil, subprocess, sys, time
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import rerun13 as R
from retro_gate import extract_method, ck_name_and_types
from recompile_saved import unwrap_class

csv.field_size_limit(10**9)
OUT = "legacy_results"

def paths(thesis):
    t = os.path.expanduser(thesis)
    return {
        "log": f"{t}/spoon-analysis/pipeline_run_log_v2.csv",
        "top80": f"{t}/spoon-analysis/top80_CORRECTED.csv",
        "deliv": f"{t}/spoon-analysis/v2_deliverables",
        "Ant": {"root": f"{t}/AntEx/raw/preprocessing/src/apache-ant-1.8.4", "tests": "src/tests/junit"},
        "JFreeChart": {"root": f"{t}/JFreeChartEx/raw/preprocessing/src", "tests": "tests"},
    }

# ───────────── load the published 80 ─────────────
def load_published(P, systems=("Ant", "JFreeChart")):
    top = {}
    for r in csv.DictReader(open(P["top80"], encoding="utf-8")):
        top[(r["system"], r["class"], r["method"])] = r
    rows = []
    for r in csv.DictReader(open(P["log"], encoding="utf-8")):
        system, cls, method = r["method_id"].split("::", 2)
        if system not in systems:
            continue
        t = top.get((system, cls, method))
        if not t:
            print(f"  ! not in top80: {r['method_id']}"); continue
        name, types = ck_name_and_types(method)
        prefix = f"{system}_{cls}_{name}_{len(types)}"
        dirs = os.listdir(P["deliv"])
        cands = [d for d in dirs if d.startswith(prefix)]
        if not cands:   # long signatures: folder names may be shortened; match class + method name
            short = cls.split(".")[-1]
            cands = [d for d in dirs if d.startswith(system + "_") and (f"{cls}_{name}" in d or f"{short}_{name}" in d)]
            if len(cands) > 1:
                cands = [d for d in cands if f"_{name}_{len(types)}" in d] or cands
        if len(cands) != 1:   # long ids: folder is <system>_<name>_<md5(method_id)[:10]>
            import hashlib
            hcand = f"{system}_{name}_{hashlib.md5(r['method_id'].encode()).hexdigest()[:10]}"
            if hcand in dirs: cands = [hcand]
        code_path = os.path.join(P["deliv"], cands[0], "refactored_code.java") if len(cands) == 1 else None
        rows.append({"system": system, "class": cls, "method": method, "name": name, "arity": len(types),
                     "file": t["file"], "delta_sq": float(r["delta_sq"]), "loops": r["loops"],
                     "structural": "PASS" if r["passed"] == "True" else "FAIL",
                     "code_path": code_path, "deliv_matches": len(cands)})
    return rows

# ───────────── Tier-1 discovery (same patterns as the original study) ─────────────
def test_links(cls, name, test_files):
    short = cls.split(".")[-1].split("$")[0]
    hits = []
    for tf in test_files:
        stem = os.path.basename(tf)[:-5]
        if stem in (f"{short}Test", f"{short}Tests", f"Test{short}"):
            hits.append(("Direct", stem)); continue
        txt = R.read(tf)
        if short in txt and re.search(r"\b" + re.escape(name) + r"\s*\(", txt):
            hits.append(("Indirect", stem))
    return hits

def all_test_files(root):
    out = []
    for d, _, fs in os.walk(root):
        out += [os.path.join(d, f) for f in fs if f.endswith(".java") and "Test" in f]
    return out

def cmd_list(a):
    P = paths(a.thesis)
    rows = load_published(P)
    tests = {s: all_test_files(os.path.join(P[s]["root"], P[s]["tests"])) for s in ("Ant", "JFreeChart")}
    os.makedirs(OUT, exist_ok=True)
    for r in rows:
        r["links"] = test_links(r["class"], r["name"], tests[r["system"]])
        r["tier1"] = bool(r["links"])
        r["direct"] = any(t == "Direct" for t, _ in r["links"])
        if r["code_path"] and os.path.exists(r["file"]):
            src = R.read(r["file"]); orig = extract_method(src, r["name"], r["arity"])
            body, _ = unwrap_class(R.read(r["code_path"]))
            v, reasons, d = R.completeness_gate(body, orig or "", r["name"], src)
            r["gate"], r["gate_reasons"], r["balanced"] = v, " | ".join(reasons), d["diag_balanced"]
        else:
            r["gate"], r["gate_reasons"], r["balanced"] = "N/A", "code or source missing", ""
    with open(f"{OUT}/published40_tier1.json", "w") as f:
        json.dump(rows, f, indent=1)
    print(f"{'system':10s} {'method':38s} {'struct':6s} {'dSQ':>6s} {'gate':5s} tier1  links")
    for r in rows:
        print(f"{r['system']:10s} {(r['class'].split('.')[-1]+'.'+r['name'])[:38]:38s} {r['structural']:6s} "
              f"{r['delta_sq']:6.1f} {r['gate']:5s} {'yes' if r['tier1'] else '-':5s}  "
              f"{', '.join(s for _, s in r['links'][:3])}{' ...' if len(r['links'])>3 else ''}")
    t1 = [r for r in rows if r["tier1"]]
    print(f"\nTier-1 (any test link): {len(t1)} of {len(rows)}  "
          f"(direct test class: {sum(r['direct'] for r in t1)})   "
          f"missing deliverables: {sum(1 for r in rows if not r['code_path'])}")
    print(f"Completeness gate FAIL among all 40: {sum(r['gate']=='FAIL' for r in rows)}")
    print(f"Saved: {OUT}/published40_tier1.json")

# ───────────── build + test ─────────────
def env_for(jdk, ant_root):
    e = os.environ.copy()
    e["JAVA_HOME"] = jdk
    e["PATH"] = f"{jdk}/bin:{ant_root}/bootstrap/bin:" + e["PATH"]
    return e

def sh(cmd, cwd, env, log, timeout):
    t0 = time.time()
    try:
        r = subprocess.run(cmd, shell=True, cwd=cwd, env=env, capture_output=True, text=True, timeout=timeout)
        out, code = r.stdout + "\n" + r.stderr, r.returncode
    except subprocess.TimeoutExpired:
        out, code = "TIMEOUT", -1
    R.write(log, f"$ {cmd}\nexit={code} ({time.time()-t0:.0f}s)\n\n{out}")
    return code, out

SRC_PROPS = ""   # set by --relaxed-source

def relaxed_copy(build_xml):
    """Copy of a build file with every hard-coded javac source/target raised to 1.8 (sensitivity run only)."""
    x = R.read(build_xml)
    x = re.sub(r'\b(source|target)="1\.[1-7]"', r'\1="1.8"', x)
    x = re.sub(r'(name="(?:javac\.)?(?:source|target)(?:\.version)?"\s+value=")1\.[1-7]"', r'\g<1>1.8"', x)
    dst = os.path.join(os.path.dirname(build_xml), "build_relaxed_source.xml")
    R.write(dst, x)
    import atexit; atexit.register(lambda: os.path.exists(dst) and os.remove(dst))
    return dst

def ant_file(root, rel):
    b = os.path.join(root, rel)
    if SRC_PROPS and os.path.exists(b):
        return f'-f "{relaxed_copy(b)}"'
    return f'-f "{b}"' if rel != "build.xml" else ""

def run_suite(system, P, env, logdir, timeout):
    """Returns (compiled, tests_total, failing_suites{name:(f,e)}, log_tail)."""
    root = P[system]["root"]
    if system == "Ant":
        F = ant_file(root, "build.xml")
        sh(f"ant {F} clean".replace("  ", " "), root, env, f"{logdir}/clean.log", 300)
        c, out = sh(f"ant {F} compile-tests {SRC_PROPS}", root, env, f"{logdir}/compile.log", 900)
        if c != 0 or "BUILD FAILED" in out:
            return False, 0, {}, out[-1500:]
        sh(f"ant {F} test {SRC_PROPS}", root, env, f"{logdir}/test.log", timeout)
        rep = os.path.join(root, "build/testcases/reports/TESTS-TestSuites.xml")
        if not os.path.exists(rep):
            return True, 0, {}, "no test report produced"
        xml = R.read(rep)
        suites = re.findall(r'<testsuite[^>]*errors="(\d+)"[^>]*failures="(\d+)"[^>]*name="([^"]+)"[^>]*tests="(\d+)"', xml)
        if not suites:  # attribute order differs between Ant versions
            suites = [(re.search(r'errors="(\d+)"', s).group(1), re.search(r'failures="(\d+)"', s).group(1),
                       re.search(r'name="([^"]+)"', s).group(1), re.search(r'tests="(\d+)"', s).group(1))
                      for s in re.findall(r"<testsuite [^>]*>", xml)]
        total = sum(int(t) for *_, t in suites)
        failing = {n: (int(f), int(e)) for e, f, n, _ in suites if int(e) + int(f) > 0}
        return True, total, failing, ""
    else:  # JFreeChart: ant/build.xml, plain-text JUnit output
        F = ant_file(root, "ant/build.xml")
        c, out = sh(f'ant {F} test -Dbuild.compiler=modern {SRC_PROPS}', root, env, f"{logdir}/test.log", timeout)
        if re.search(r"\[javac\].*error:|Compile failed", out):
            return False, 0, {}, out[-1500:]
        total, failing, suite = 0, {}, None
        for line in out.splitlines():
            m = re.search(r"Running (org\.jfree\S+)", line)
            if m: suite = m.group(1)
            m = re.search(r"Tests run: (\d+), Failures: (\d+), Errors: (\d+)", line)
            if m and suite:
                total += int(m.group(1))
                if int(m.group(2)) + int(m.group(3)) > 0:
                    failing[suite] = (int(m.group(2)), int(m.group(3)))
                suite = None
        return True, total, failing, ""

def cmd_run(a):
    global SRC_PROPS, OUT
    P = paths(a.thesis)
    if a.relaxed_source:
        SRC_PROPS = "-Djavac.source=1.8 -Djavac.target=1.8 -Dsrc.version=1.8 -Dtarget.version=1.8 -Dant.build.javac.source=1.8 -Dant.build.javac.target=1.8"
        tier = f"{OUT}/published40_tier1.json"
        OUT = OUT + "_relaxed_source"; os.makedirs(OUT, exist_ok=True)
        shutil.copy(tier, f"{OUT}/published40_tier1.json")
        print("Sensitivity run: project source level raised to Java 8; results in", OUT)
    sel = json.load(open(f"{OUT}/published40_tier1.json"))
    only = {x.strip() for x in a.only.split(",") if x.strip()}
    todo = [r for r in sel if (r["tier1"] or a.all) and r["code_path"] and (not only or r["name"] in only)]
    print(f"{len(todo)} methods to run")
    res_path = f"{OUT}/behavioral_published.json"
    results = json.load(open(res_path)) if os.path.exists(res_path) else {}
    baselines = {}
    for system in sorted({r["system"] for r in todo}):
        env = env_for(a.jdk, P["Ant"]["root"])
        bpath = f"{OUT}/baseline_{system}.json"
        if os.path.exists(bpath) and not a.fresh_baseline:
            baselines[system] = json.load(open(bpath))
        else:
            print(f"== baseline {system} (unmodified) ...", flush=True)
            ok, total, failing, tail = run_suite(system, P, env, f"{OUT}/logs/BASELINE_{system}", a.timeout)
            if not ok or total == 0:
                print(f"   baseline invalid (compiled={ok}, tests={total}). See {OUT}/logs/BASELINE_{system}/\n{tail}")
                sys.exit(1)
            baselines[system] = {"total": total, "failing": failing}
            json.dump(baselines[system], open(bpath, "w"), indent=1)
        print(f"   baseline {system}: {baselines[system]['total']} tests, failing suites: {list(baselines[system]['failing'])}")

    for r in todo:
        key = f"{r['system']}::{r['class']}::{r['method']}"
        if key in results and not a.force:
            print(f"skip (done) {r['name']}"); continue
        src_path = r["file"]; src = R.read(src_path)
        orig = extract_method(src, r["name"], r["arity"])
        if not orig:
            results[key] = {"behavioral": "SKIP", "note": "original method not located"}; continue
        start = src.find(orig)
        while True:  # include annotation lines above the method
            pe = src.rfind("\n", 0, start); ps = src.rfind("\n", 0, pe) + 1
            if pe > 0 and src[ps:pe].strip().startswith("@"): start = ps
            else: break
        orig_span = src[start:src.find(orig) + len(orig)]
        body, wrapped = unwrap_class(R.read(r["code_path"]))
        tag = re.sub(r"[^\w.-]", "_", f"{r['system']}_{r['class'].split('.')[-1]}_{r['name']}_{r['arity']}")
        logdir = f"{OUT}/logs/{tag}"
        backup = src_path + ".legacy_backup"
        shutil.copy2(src_path, backup)
        print(f"== {r['system']} {r['class'].split('.')[-1]}.{r['name']}  (structural {r['structural']}, dSQ {r['delta_sq']:.1f})", flush=True)
        try:
            R.write(src_path, src.replace(orig_span, body.strip("\n"), 1))
            shutil.copy2(src_path, f"{OUT}/logs/{tag}_SUBSTITUTED.java")
            ok, total, failing, tail = run_suite(r["system"], P, env_for(a.jdk, P["Ant"]["root"]), logdir, a.timeout)
        finally:
            shutil.copy2(backup, src_path); os.remove(backup)
        base = baselines[r["system"]]
        if not ok:
            out = {"behavioral": "COMPILE_ERROR", "note": re.findall(r"error: .*", tail)[:3]}
        elif total < 0.9 * base["total"]:
            out = {"behavioral": "INVALID_RUN", "note": f"only {total} tests ran (baseline {base['total']})"}
        else:
            worse = {s: v for s, v in failing.items()
                     if s not in base["failing"] or v[0] > base["failing"][s][0] or v[1] > base["failing"][s][1]}
            out = {"behavioral": "FAIL" if worse else "PASS", "new_or_worse": worse, "tests": total}
        out.update({"structural": r["structural"], "delta_sq": r["delta_sq"], "class_wrapped": wrapped,
                    "direct_test": r["direct"]})
        results[key] = out
        json.dump(results, open(res_path, "w"), indent=1)
        print(f"   -> {out['behavioral']}  {out.get('new_or_worse') or out.get('note') or ''}", flush=True)
    print(f"Saved: {res_path}")

def wilson(k, n, z=1.96):
    if n == 0: return (0, 0)
    p = k / n; d = 1 + z*z/n; c = (p + z*z/(2*n)) / d
    m = z * ((p*(1-p)/n + z*z/(4*n*n)) ** 0.5) / d
    return max(0, c - m), min(1, c + m)

def cmd_summary(a):
    global OUT
    if a.relaxed_source: OUT = OUT + "_relaxed_source"
    res = json.load(open(f"{OUT}/behavioral_published.json"))
    from collections import Counter
    rows = [v for v in res.values() if v["behavioral"] in ("PASS", "FAIL", "COMPILE_ERROR")]
    c = Counter((v["structural"], v["behavioral"]) for v in rows)
    print("structural x behavioral (published run):")
    for k, n in sorted(c.items()): print(f"  {k[0]:5s} {k[1]:14s} {n}")
    acc = [v for v in rows if v["structural"] == "PASS"]
    bad = [v for v in acc if v["behavioral"] in ("FAIL", "COMPILE_ERROR")]
    lo, hi = wilson(len(bad), len(acc))
    print(f"\nFSSR = {len(bad)}/{len(acc)} = {100*len(bad)/max(1,len(acc)):.1f}%  (Wilson 95%: {100*lo:.1f}%–{100*hi:.1f}%)")
    print("  of which COMPILE_ERROR:", sum(v['behavioral'] == 'COMPILE_ERROR' for v in bad))
    other = Counter(v["behavioral"] for v in res.values() if v not in rows)
    if other: print("not classifiable:", dict(other))

def main():
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("--thesis", default="~/Desktop/Thesis")
    s = p.add_subparsers(dest="cmd", required=True)
    s.add_parser("list")
    r = s.add_parser("run")
    r.add_argument("--jdk", default="/Library/Java/JavaVirtualMachines/temurin-8.jdk/Contents/Home")
    r.add_argument("--only", default="")
    r.add_argument("--all", action="store_true", help="also run methods without a test link")
    r.add_argument("--timeout", type=int, default=3600)
    r.add_argument("--force", action="store_true")
    r.add_argument("--fresh-baseline", action="store_true")
    r.add_argument("--relaxed-source", action="store_true",
                   help="sensitivity analysis: compile with Java 8 source level instead of the project's declared level")
    sm = s.add_parser("summary"); sm.add_argument("--relaxed-source", action="store_true")
    a = p.parse_args()
    {"list": cmd_list, "run": cmd_run, "summary": cmd_summary}[a.cmd](a)

if __name__ == "__main__":
    main()
