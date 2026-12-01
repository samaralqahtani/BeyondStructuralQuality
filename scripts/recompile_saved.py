#!/usr/bin/env python3
"""
recompile_saved.py: re-compile the SAVED GPT-4 outputs (ai4rse_80_refactored_FINAL.csv)
exactly as stored, substituted for the original method. No API calls, no unwrap step.
Answers one question: does the saved model output compile?

  python3 recompile_saved.py \
     --refactored ~/Desktop/Thesis/AI4RSE_candidates/ai4rse_80_refactored_FINAL.csv \
     --behavioral ~/Desktop/Thesis/AI4RSE_candidates/behavioral_results_ALL_FINAL_N13.csv \
     --repo-root  ~/Desktop/Thesis/AI4RSE_candidates \
     --jdk /Library/Java/JavaVirtualMachines/temurin-17.jdk/Contents/Home

Options
  --only EvaluationAndRuleBaseIterator,AlertDialog,Evaluator   (class short names)
  --build-cmd "mcapl=mvn -q compile"   (override auto-detected command; repeatable)
  --dry-run   show what would be compiled, change nothing
  --all       every candidate with a stored output (73), not only the Tier-1 cases; writes
              recompile_all_results.csv and recompile_all_logs/ so the Tier-1 results are not overwritten

For every case: (1) compile the UNMODIFIED project (baseline must succeed),
(2) substitute the saved code, compile, (3) ALWAYS restore the original file.
Logs and the substituted file are kept under recompile_logs/.
"""
import argparse, csv, os, re, shutil, subprocess, sys, time
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import rerun13 as R
from retro_gate import index_java_files, class_file, ck_name_and_types, extract_method

csv.field_size_limit(10**9)


def unwrap_class(code):
    """If the model returned a whole class (imports + 'class X {...}'), keep only the class BODY.
    Brace matching ignores strings/comments. Returns (code, was_wrapped)."""
    blank = lambda m: "".join(ch if ch == "\n" else " " for ch in m.group(0))
    clean = re.sub(r'"(?:\\.|[^"\\\n])*"|\'(?:\\.|[^\'\\])\'|/\*.*?\*/|//[^\n]*', blank, code, flags=re.S)
    m = re.search(r"^\s*(?:@\w+(?:\([^)]*\))?\s*)*(?:public\s+|final\s+|abstract\s+)*class\s+\w+[^{]*\{", clean, re.M)
    if not m:
        return code, False
    # only treat it as a wrapper if nothing but package/import/annotation lines precede it
    head = clean[:m.start()]
    if any(l.strip() and not re.match(r"\s*(package|import)\b", l) for l in head.splitlines()):
        return code, False
    i, depth = m.end(), 1
    while i < len(clean) and depth:
        depth += {"{": 1, "}": -1}.get(clean[i], 0); i += 1
    if depth:                                   # unbalanced: leave untouched, compilation will show it
        return code, False
    return code[m.end():i - 1].strip("\n"), True

def find_build(java_file, repo_root):
    """-> (tool, module_dir, root_dir). Maven: module = nearest pom, root = topmost pom below repo_root.
    Gradle: module = nearest build.gradle, root = nearest ancestor holding gradlew. Ant: nearest build.xml."""
    repo_root = os.path.abspath(repo_root)
    d, found = os.path.dirname(os.path.abspath(java_file)), {}
    while d.startswith(repo_root) and d != repo_root:
        for tool, files in (("maven", ["pom.xml"]), ("gradle", ["build.gradle", "build.gradle.kts"]), ("ant", ["build.xml"])):
            if any(os.path.exists(os.path.join(d, f)) for f in files):
                found.setdefault(tool, []).append(d)
        if os.path.exists(os.path.join(d, "gradlew")):
            found.setdefault("gradlew", []).append(d)
        d = os.path.dirname(d)
    if "maven" in found:
        return "maven", found["maven"][0], found["maven"][-1]
    if "gradle" in found:
        return "gradle", found["gradle"][0], (found.get("gradlew") or found["gradle"])[0]
    if "ant" in found:
        return "ant", found["ant"][0], found["ant"][0]
    return None, None, None

def build_command(tool, module_dir, root):
    if tool == "maven":
        rel = os.path.relpath(module_dir, root)
        return root, "mvn -q compile -DskipTests" + ("" if rel == "." else f" -pl {rel} -am")
    if tool == "gradle":
        gw = "./gradlew" if os.path.exists(os.path.join(root, "gradlew")) else "gradle"
        rel = os.path.relpath(module_dir, root)
        return root, f"{gw} -q compileJava" + ("" if rel == "." else f" -p {rel}")
    if tool == "ant":
        return root, "ant -q compile"
    return None, None

def run(cmd, cwd, env, log, timeout):
    t0 = time.time()
    try:
        r = subprocess.run(cmd, shell=True, cwd=cwd, env=env, capture_output=True, text=True, timeout=timeout)
        out, code = r.stdout + "\n" + r.stderr, r.returncode
    except subprocess.TimeoutExpired:
        out, code = "TIMEOUT", -1
    R.write(log, f"$ (cd {cwd}) {cmd}\nexit={code} ({time.time()-t0:.0f}s)\n\n{out}")
    return code, out

def first_errors(out, n=4):
    errs = [l.strip() for l in out.splitlines() if re.search(r"error:|\[ERROR\].*\.java|cannot find symbol|expected", l)]
    return " || ".join(errs[:n])[:400]

def main():
    p = argparse.ArgumentParser()
    p.add_argument("--refactored", required=True)
    p.add_argument("--behavioral", required=True)
    p.add_argument("--repo-root", required=True)
    p.add_argument("--jdk", default=os.environ.get("JAVA_HOME", ""))
    p.add_argument("--only", default="")
    p.add_argument("--build-cmd", action="append", default=[])
    p.add_argument("--timeout", type=int, default=1200)
    p.add_argument("--dry-run", action="store_true")
    p.add_argument("--all", action="store_true")
    p.add_argument("--dedupe", action="store_true",
                   help="sensitivity: drop top-level lines of the output that repeat, verbatim, a line already in the class")
    p.add_argument("--systems", default="", help="comma-separated systems to include (default: all)")
    a = p.parse_args()

    overrides = dict(x.split("=", 1) for x in a.build_cmd)
    only = {x.strip() for x in a.only.split(",") if x.strip()}
    env = os.environ.copy()
    if a.jdk:
        env["JAVA_HOME"] = a.jdk
        env["PATH"] = os.path.join(a.jdk, "bin") + os.pathsep + env["PATH"]
    idx = index_java_files(os.path.expanduser(a.repo_root))
    tier1 = {(r["system"], r["class"], r["method"]): r
             for r in csv.DictReader(open(os.path.expanduser(a.behavioral), encoding="utf-8"))}
    sfx = (("_" + a.systems.replace(",", "_")) if a.systems else "") + ("_dedupe" if a.dedupe else "")
    LOG = ("recompile_all_logs" if a.all else "recompile_logs") + sfx
    OUTCSV = ("recompile_all_results" if a.all else "recompile_results") + sfx + ".csv"
    os.makedirs(LOG, exist_ok=True)
    results, baseline_ok = [], {}

    for r in csv.DictReader(open(os.path.expanduser(a.refactored), encoding="utf-8")):
        key = (r["system"], r["class"], r["method"])
        if not (r.get("refactored_code") or "").strip():
            continue
        if a.systems and r["system"].lower() not in {x.strip().lower() for x in a.systems.split(",")}:
            continue
        if key not in tier1 and not a.all:
            continue
        short = r["class"].split(".")[-1]
        if only and short.split("$")[0] not in only and short not in only:
            continue
        label = f"{short}#{r['method'].split('/')[0]}/{r['method'].split('/')[1].split('[')[0]}"
        tag = re.sub(r"[^\w#.-]", "_", label)
        res = {"case": label, "system": r["system"], "tier1": int(key in tier1),
               "recorded": tier1[key].get("note", "")[:90] if key in tier1 else ""}
        jf = class_file(r["class"], idx)
        name, types = ck_name_and_types(r["method"])
        src = R.read(jf) if jf else None
        original = extract_method(src, name, len(types)) if src else None
        if not original:
            res["result"] = "SKIP: original method not located"; results.append(res); print(res); continue
        tool, module_dir, root = find_build(jf, os.path.expanduser(a.repo_root))
        cwd, cmd = build_command(tool, module_dir, root)
        cmd = overrides.get(r["system"], cmd)
        res["build"] = f"{cmd}  (in {cwd})"
        # extend the replaced span upward over annotation lines (@Override, @SuppressWarnings...)
        start = src.find(original)
        while True:
            prev_end = src.rfind("\n", 0, start)
            if prev_end <= 0:
                break
            prev_start = src.rfind("\n", 0, prev_end) + 1
            if src[prev_start:prev_end].strip().startswith("@"):
                start = prev_start
            else:
                break
        original = src[start:src.find(original) + len(original)]
        line = src[:start].count("\n") + 1
        print(f"\n=== {label}  [{r['system']}]  {os.path.relpath(jf, os.path.expanduser(a.repo_root))}:{line}")
        print(f"    build: {cmd}  (cwd={cwd})")
        if a.dry_run or not cmd:
            res["result"] = "DRY-RUN" if cmd else "SKIP: no build file found"; results.append(res); continue

        bkey = (cwd, cmd)
        if bkey not in baseline_ok:
            code, out = run(cmd, cwd, env, f"{LOG}/BASELINE_{r['system']}.log", a.timeout)
            baseline_ok[bkey] = (code == 0)
            print(f"    baseline (unmodified): {'OK' if code == 0 else 'FAILED'}")
            if code != 0:
                print("      " + "\n      ".join([l for l in out.splitlines() if l.strip()][-12:]))
        if not baseline_ok[bkey]:
            res["result"] = "SKIP: baseline does not compile (environment problem)"; results.append(res); continue

        backup = jf + ".recompile_backup"
        shutil.copy2(jf, backup)
        try:
            body, wrapped = unwrap_class(r["refactored_code"])
            res["class_wrapped"] = wrapped
            if a.dedupe:
                rest = src.replace(original, "", 1)
                have = {re.sub(r"\s+", " ", l).strip() for l in rest.splitlines() if l.strip()}
                kept, dropped, depth = [], 0, 0
                for l in body.splitlines():
                    norm = re.sub(r"\s+", " ", l).strip()
                    if depth == 0 and norm.endswith(";") and norm in have:
                        dropped += 1; continue
                    kept.append(l)
                    depth += l.count("{") - l.count("}")
                body = "\n".join(kept); res["dropped_duplicate_lines"] = dropped
                # second pass: drop whole top-level methods whose name and parameter types already exist in the class
                def sig(header):
                    m = re.search(r"(\w+)\s*\(([^()]*)\)\s*(throws [\w.,\s<>]+)?\{?\s*$", header)
                    if not m or m.group(1) in ("if", "for", "while", "switch", "catch", "return", "new"):
                        return None
                    ps = [re.sub(r"@\w+(\([^)]*\))?|\bfinal\b", "", x).strip() for x in m.group(2).split(",") if x.strip()]
                    return m.group(1), tuple(re.sub(r"\s+", "", " ".join(x.split()[:-1])) for x in ps)
                have_sigs = {s for s in (sig(re.sub(r"\s+", " ", h)) for h in
                             re.findall(r"[\w<>\[\],.?\s]+\([^()]*\)\s*(?:throws [\w.,\s<>]+)?\{", rest)) if s}
                lines, kept, i, dropped_m = body.splitlines(), [], 0, 0
                depth = 0
                while i < len(lines):
                    l = lines[i]
                    if depth == 0 and "(" in l and not l.strip().startswith(("@", "//", "*", "/*")):
                        j, hdr = i, l
                        while "{" not in hdr and ";" not in hdr and j + 1 < len(lines) and j - i < 5:
                            j += 1; hdr += " " + lines[j]
                        s = sig(re.sub(r"\s+", " ", hdr.split("{")[0] + "{")) if "{" in hdr else None
                        if s and s in have_sigs and not (s[0] == name and len(s[1]) == len(types)):
                            d, k = 0, i                     # skip the whole block, plus annotations just kept above it
                            while k < len(lines):
                                d += lines[k].count("{") - lines[k].count("}")
                                k += 1
                                if d == 0 and "{" in "".join(lines[i:k]):
                                    break
                            while kept and kept[-1].strip().startswith("@"):
                                kept.pop()
                            dropped_m += 1; i = k; continue
                    kept.append(l); depth += l.count("{") - l.count("}"); i += 1
                body = "\n".join(kept); res["dropped_duplicate_methods"] = dropped_m
            new_src = src.replace(original, body.strip("\n"), 1)
            R.write(jf, new_src)
            shutil.copy2(jf, f"{LOG}/{tag}_SUBSTITUTED.java")
            code, out = run(cmd, cwd, env, f"{LOG}/{tag}.log", a.timeout)
            res["result"] = "COMPILES" if code == 0 else "COMPILE_ERROR"
            res["errors"] = "" if code == 0 else first_errors(out)
        finally:
            shutil.copy2(backup, jf); os.remove(backup)       # ALWAYS restore
        print(f"    saved output: {res['result']}{'  (class wrapper removed)' if res.get('class_wrapped') else ''}"
              f"{'  (dedupe: %d lines, %d methods dropped)' % (res.get('dropped_duplicate_lines',0), res.get('dropped_duplicate_methods',0)) if a.dedupe else ''}"
              f"  {res.get('errors','')[:200]}")
        results.append(res)

    for (cwd, cmd), ok in baseline_ok.items():          # leave every project compiled from original sources
        run(cmd, cwd, env, f"{LOG}/RESTORE.log", a.timeout)
    keys = ["case", "system", "tier1", "result", "class_wrapped", "dropped_duplicate_lines", "dropped_duplicate_methods", "errors", "recorded", "build"]
    with open(OUTCSV, "w", newline="", encoding="utf-8") as f:
        w = csv.DictWriter(f, fieldnames=keys, extrasaction="ignore"); w.writeheader(); w.writerows(results)
    print("\n================ SUMMARY ================")
    for x in results:
        print(f"{x['case'][:40]:40s} {x.get('result',''):14s} | recorded: {x['recorded'][:55]}")
    from collections import Counter
    print("\nPer system (all compiled cases):")
    for sysname in sorted({x["system"] for x in results}):
        c = Counter(x.get("result", "") for x in results if x["system"] == sysname)
        print(f"  {sysname:18s} {dict(c)}")
    c = Counter(x.get("result", "") for x in results); print(f"  {'ALL':18s} {dict(c)}")
    print(f"Written: {OUTCSV} and {LOG}/")

if __name__ == "__main__":
    main()
