#!/usr/bin/env python3
"""
ai4rse_baseline.py: AI4RSE extension, stage 2 of 3: baseline of the UNMODIFIED projects. No model calls.

For every build module that holds at least one prepared case (ai4rse_prep/cases.json):
  1. compile it unmodified (the same command the harness will use after substituting a method);
  2. if any of its cases has native tests (evaluation method-tests or class-tests), run the test suite TWICE
     and record per test class: tests, failures, errors. A class whose result differs between the two runs
     is marked flaky and is ignored later when deciding whether a refactoring broke a test.
Source files are never changed. Builds write only their usual output folders (target/, build/, bin/).
Results: ai4rse_baseline/baseline.json, ai4rse_baseline/summary.csv, logs in ai4rse_baseline/logs/.

Usage (from gate_tools, after ai4rse_prepare.py)
  /usr/libexec/java_home -V                                 # list the installed JDKs first
  python3 ai4rse_baseline.py --dry-run                      # show what would run, run nothing
  python3 ai4rse_baseline.py --jdk default=/Library/Java/JavaVirtualMachines/temurin-17.jdk/Contents/Home \
                             --jdk data-manager-app=/Library/Java/JavaVirtualMachines/temurin-21.jdk/Contents/Home
  python3 ai4rse_baseline.py --systems mcapl ...            # only some systems (resumable: done modules are kept)
Run it ALONE: not while adaptive_4o.py / adaptive_5.py is running (heavy builds can cause their timeouts).
"""
import argparse, glob, json, os, re, subprocess, sys, time
import xml.etree.ElementTree as ET

HERE = os.path.dirname(os.path.abspath(__file__))
PREP = "ai4rse_prep"
OUT = "ai4rse_baseline"

def jload(p, d=None):
    return json.load(open(p, encoding="utf-8")) if os.path.exists(p) else d

def jsave(p, obj):
    os.makedirs(os.path.dirname(p) or ".", exist_ok=True)
    json.dump(obj, open(p + ".tmp", "w", encoding="utf-8"), indent=1, ensure_ascii=False)
    os.replace(p + ".tmp", p)

def run(cmd, cwd, env, log, timeout):
    t0 = time.time()
    try:
        r = subprocess.run(cmd, shell=True, cwd=cwd, env=env, capture_output=True, text=True, timeout=timeout)
        out, code = r.stdout + "\n" + r.stderr, r.returncode
    except subprocess.TimeoutExpired:
        out, code = "TIMEOUT", -1
    secs = time.time() - t0
    os.makedirs(os.path.dirname(log), exist_ok=True)
    open(log, "w", encoding="utf-8").write(f"$ (cd {cwd}) {cmd}\nexit={code} ({secs:.0f}s)\n\n{out}")
    return code, out, secs

def with_test_flags(tool, cmd):
    """Keep going after failing tests so every report is written; failures are read from the reports."""
    if tool == "maven":
        return cmd + " -Dmaven.test.failure.ignore=true"
    if tool == "gradle":
        return cmd + " --continue"
    if tool == "ant":
        return cmd + " -keep-going"
    return cmd

NOHALT = "build_ai4rse_nohalt.xml"

def ant_nohalt(build_root):
    """Ant <junit haltonfailure="yes"> stops at the first failing test class, so later classes never run.
    Writes a copy of build.xml next to it with haltonfailure/haltonerror="no" (the project's own build.xml and
    sources are unchanged) and returns its name, or None if the build file needs no change. Removed after use."""
    src = os.path.join(build_root, "build.xml")
    x = open(src, encoding="utf-8", errors="replace").read()
    y = re.sub(r'\b(haltonfailure|haltonerror)\s*=\s*"(yes|true|on)"', r'\1="no"', x)
    if y == x:
        return None
    dst = os.path.join(build_root, NOHALT)
    open(dst, "w", encoding="utf-8").write(y)
    import atexit; atexit.register(lambda: os.path.exists(dst) and os.remove(dst))
    return NOHALT

def plain_results(out):
    """Fallback when no XML reports are written (Ant <formatter type="plain">): parse
    '[junit] Running X' / 'Tests run: n, Failures: f, Errors: e' from the console output."""
    res, cur = {}, None
    for line in out.splitlines():
        m = re.search(r"Running ([\w.$]+)", line)
        if m: cur = m.group(1); continue
        m = re.search(r"Tests run: (\d+), Failures: (\d+), Errors: (\d+)(?:, Skipped: (\d+))?", line)
        if m and cur:
            res[cur] = [int(m.group(1)), int(m.group(2)), int(m.group(3)), int(m.group(4) or 0)]; cur = None
    return res

def junit_reports(search_dir, since):
    """All JUnit XML reports (TEST-*.xml) under search_dir written after `since`.
    -> {test_class: [tests, failures, errors, skipped]}"""
    res = {}
    for p in glob.glob(os.path.join(search_dir, "**", "TEST-*.xml"), recursive=True):
        if os.path.getmtime(p) < since - 1:
            continue
        try:
            root = ET.parse(p).getroot()
        except ET.ParseError:
            continue
        for s in ([root] if root.tag == "testsuite" else root.findall("testsuite")):
            name = s.get("name") or os.path.basename(p)[5:-4]
            v = [int(float(s.get(k, 0) or 0)) for k in ("tests", "failures", "errors", "skipped")]
            old = res.get(name, [0, 0, 0, 0])
            res[name] = [a + b for a, b in zip(old, v)]
    return res

def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--jdk", action="append", default=[], help="SYSTEM=path or default=path (JAVA_HOME)")
    ap.add_argument("--systems", default="", help="comma-separated subset")
    ap.add_argument("--compile-timeout", type=int, default=1800)
    ap.add_argument("--test-timeout", type=int, default=3600)
    ap.add_argument("--test-runs", type=int, default=2)
    ap.add_argument("--redo", action="store_true", help="redo modules already in baseline.json")
    ap.add_argument("--dry-run", action="store_true")
    ap.add_argument("--env", action="append", default=[], help="SYSTEM=NAME=VALUE extra environment variable (repeatable)")
    a = ap.parse_args()

    prep = jload(os.path.join(PREP, "cases.json"))
    if not prep:
        sys.exit("Run ai4rse_prepare.py first.")
    jdk = dict(x.split("=", 1) for x in a.jdk)
    extra_env = {}
    for x in a.env:
        sysname, kv = x.split("=", 1); name, val = kv.split("=", 1)
        extra_env.setdefault(sysname, {})[name] = os.path.expanduser(val)
    only = {s.strip().lower() for s in a.systems.split(",") if s.strip()}

    modules = {}
    for c in prep["cases"]:
        if only and c["system"].lower() not in only:
            continue
        b = c["build"]
        k = f"{c['system']}|{b['module_dir']}"
        m = modules.setdefault(k, {"system": c["system"], "tool": b["tool"], "module_dir": b["module_dir"],
                                   "build_root": b["build_root"], "compile_cmd": b["compile_cmd"],
                                   "test_cmd": b["test_cmd"], "cases": 0, "cases_with_tests": 0})
        m["cases"] += 1
        m["cases_with_tests"] += c["tests"]["evaluation"] in ("method-tests", "class-tests")

    base_p = os.path.join(OUT, "baseline.json")
    base = jload(base_p, {"modules": {}})
    ids = {k: re.sub(r"[^\w.-]", "_", k.split("|")[0] + "_" + os.path.basename(os.path.dirname(v["module_dir"]))
                     + "_" + os.path.basename(v["module_dir"])) for k, v in modules.items()}
    for k, m in modules.items():
        j = jdk.get(m["system"]) or jdk.get("default") or os.environ.get("JAVA_HOME", "")
        tag, label = ids[k], f"{m['system']} {os.path.basename(m['module_dir'])}"
        print(f"\n=== {label}  [{m['tool']}]  cases {m['cases']}, with tests {m['cases_with_tests']}")
        print(f"    JDK: {j or '(PATH default)'}")
        print(f"    compile: {m['compile_cmd']}")
        if m["cases_with_tests"]:
            print(f"    test x{a.test_runs}: {with_test_flags(m['tool'], m['test_cmd'])}")
        if a.dry_run:
            continue
        if k in base["modules"] and not a.redo:
            print("    already done (use --redo to repeat)"); continue
        if not m["compile_cmd"]:
            base["modules"][k] = {**m, "compiled": False, "note": "no build command"}; jsave(base_p, base); continue
        env = os.environ.copy()
        if j:
            env["JAVA_HOME"] = j
            env["PATH"] = os.path.join(j, "bin") + os.pathsep + env["PATH"]
        env.update(extra_env.get(m["system"], {}))
        if extra_env.get(m["system"]): print(f"    env: {extra_env[m['system']]}")
        gw = os.path.join(m["build_root"], "gradlew")
        if m["tool"] == "gradle" and os.path.exists(gw) and not os.access(gw, os.X_OK):
            print("    ! gradlew is not executable: run  chmod +x " + os.path.relpath(gw));
        code, out, secs = run(m["compile_cmd"], m["build_root"], env, f"{OUT}/logs/{tag}_compile.log", a.compile_timeout)
        rec = {**m, "jdk": j, "env_extra": extra_env.get(m["system"], {}), "compiled": code == 0, "compile_secs": round(secs)}
        print(f"    compile: {'OK' if code == 0 else 'FAILED'} ({secs:.0f}s)")
        if code != 0:
            rec["compile_tail"] = "\n".join(l for l in out.splitlines() if l.strip())[-1500:]
            print("      " + "\n      ".join([l for l in out.splitlines() if l.strip()][-10:]))
        elif m["cases_with_tests"]:
            runs = []
            tcmd = with_test_flags(m["tool"], m["test_cmd"])
            nohalt = ant_nohalt(m["build_root"]) if m["tool"] == "ant" else None
            if nohalt:
                tcmd = tcmd.replace("ant ", f"ant -f {nohalt} ", 1)
                print(f"    (Ant junit set to haltonfailure=\"no\" in a temporary copy, {nohalt}, so every test class runs)")
            rec["test_cmd_effective"], rec["ant_nohalt"] = tcmd, bool(nohalt)
            for i in range(1, a.test_runs + 1):
                t0 = time.time()
                try:
                    code, out, secs = run(tcmd, m["build_root"], env, f"{OUT}/logs/{tag}_test{i}.log", a.test_timeout)
                finally:
                    if nohalt and i == a.test_runs and os.path.exists(os.path.join(m["build_root"], nohalt)):
                        os.remove(os.path.join(m["build_root"], nohalt))
                rep = junit_reports(m["module_dir"], t0)
                if not rep and m["build_root"] != m["module_dir"]:
                    rep = junit_reports(m["build_root"], t0)
                    if rep: print("      (reports found outside the module folder; read from the build root)")
                if not rep:
                    rep = plain_results(out)
                    if rep: print("      (no XML reports: results read from the console output)")
                tot = sum(v[0] for v in rep.values())
                bad = {n: v for n, v in rep.items() if v[1] + v[2] > 0}
                runs.append({"exit": code, "secs": round(secs), "classes": len(rep), "tests": tot, "results": rep})
                print(f"    test run {i}: exit {code}, {secs:.0f}s, {len(rep)} test classes, {tot} tests, "
                      f"{len(bad)} classes failing" + (" (TIMEOUT)" if out == "TIMEOUT" else ""))
                if not rep:
                    print("      ! no JUnit XML reports found under the module; see the log: "
                          f"{OUT}/logs/{tag}_test{i}.log")
            names = set().union(*[r["results"] for r in runs])
            flaky = sorted(n for n in names if len({json.dumps(r["results"].get(n)) for r in runs}) > 1)
            failing = sorted(n for n in names if n not in flaky and runs[0]["results"][n][1] + runs[0]["results"][n][2] > 0)
            rec.update({"test_runs": runs, "flaky": flaky, "failing_at_baseline": failing,
                        "tests_total": runs[0]["tests"], "test_secs": runs[0]["secs"]})
            print(f"    baseline: {runs[0]['tests']} tests, {len(failing)} classes already failing, {len(flaky)} flaky")
        base["modules"][k] = rec
        jsave(base_p, base)

    if a.dry_run:
        print("\n(dry run: nothing was executed)"); return
    rows = list(base["modules"].values())
    with open(os.path.join(OUT, "summary.csv"), "w", encoding="utf-8") as f:
        f.write("system,module,tool,cases,cases_with_tests,compiled,compile_secs,tests_total,test_secs,failing_classes,flaky_classes\n")
        for r in rows:
            f.write(",".join(str(x) for x in (r["system"], os.path.basename(r["module_dir"]), r["tool"], r["cases"],
                    r["cases_with_tests"], r.get("compiled"), r.get("compile_secs", ""), r.get("tests_total", ""),
                    r.get("test_secs", ""), len(r.get("failing_at_baseline", [])), len(r.get("flaky", [])))) + "\n")
    print(f"\n{'system':17s} {'module':34s} {'cases':>5s} {'compiled':>8s} {'c-secs':>6s} {'tests':>6s} {'t-secs':>6s} {'fail':>4s} {'flaky':>5s}")
    for r in rows:
        print(f"{r['system']:17s} {os.path.basename(os.path.dirname(r['module_dir']))[:14] + '/' + os.path.basename(r['module_dir'])[:19]:34s} "
              f"{r['cases']:5d} {str(r.get('compiled')):>8s} {r.get('compile_secs', ''):>6} {r.get('tests_total', '-'):>6} "
              f"{r.get('test_secs', '-'):>6} {len(r.get('failing_at_baseline', [])):4d} {len(r.get('flaky', [])):5d}")
    print(f"\nwrote {base_p} and {OUT}/summary.csv. Send back this table (and any FAILED lines).")

if __name__ == "__main__":
    main()
