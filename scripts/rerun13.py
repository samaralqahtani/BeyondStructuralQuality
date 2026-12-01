#!/usr/bin/env python3
"""
rerun13.py: matched, fully logged re-run of the original AI4RSE Tier-1 candidates
through the staged acceptance gate (Completeness -> Compilation -> dSQ -> Behavioral).

Subcommands
  generate  Call the model N times per candidate and persist EVERYTHING (request,
            raw response, model id, finish_reason, tokens) before any processing.
  gate      Apply the deterministic Completeness Gate to every saved response.
            Works on any folder of saved responses (also the 32 Round-3 pilot outputs).
  build     For outputs that passed Completeness: substitute into the project,
            compile, optionally compute dSQ, run tests, compare with baseline, restore.
  summary   Merge everything into results.csv + per-case summary.

Only the Python standard library is required; `javalang` (pip install javalang)
is used for the parse check when available.

Usage
  export OPENAI_API_KEY=...
  python3 rerun13.py generate --candidates candidates.csv --prompt prompt_A11.txt --runs 5
  python3 rerun13.py gate
  python3 rerun13.py build --candidates candidates.csv
  python3 rerun13.py summary
"""
import argparse, csv, datetime, hashlib, json, os, re, shutil, subprocess, sys, time
import urllib.request, urllib.error

OUT = "runs"                      # all artefacts go under ./runs/
MODEL_DEFAULT = "gpt-4-0613"      # pinned snapshot, never the floating alias
JAVA_KEYWORDS = {"if", "for", "while", "switch", "catch", "synchronized", "return",
                 "new", "throw", "super", "this", "try", "do", "else", "case", "assert"}

# ───────────────────────────── helpers ─────────────────────────────
def now():
    return datetime.datetime.now(datetime.timezone.utc).isoformat()

def sha(text):
    return hashlib.sha256(text.encode("utf-8")).hexdigest()[:16]

def read(path):
    with open(path, encoding="utf-8", errors="replace") as f:
        return f.read()

def write(path, text):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        f.write(text)

def load_candidates(path):
    with open(path, newline="", encoding="utf-8") as f:
        rows = [r for r in csv.DictReader(f) if r.get("case_id", "").strip()
                and not r["case_id"].startswith("#")]
    for r in rows:
        for k in ("extracted_method_path", "source_file_path", "project_dir"):
            if r.get(k):
                r[k] = os.path.expanduser(r[k].strip())
    return rows

def extract_code(response_text):
    """Return the Java code inside ```java fences, or the whole text if no fence."""
    blocks = re.findall(r"```(?:java)?\s*\n(.*?)```", response_text, re.S)
    if blocks:
        return max(blocks, key=len).strip("\n")
    # opening fence with no closing fence = output cut off mid-code (e.g. finish_reason=length)
    m = re.search(r"```(?:java)?\s*\n(.*)", response_text, re.S)
    if m:
        return m.group(1).strip("\n")
    return response_text.strip("\n")

def strip_strings_and_comments(code):
    """Remove string/char literals and comments so structural checks are not fooled."""
    code = re.sub(r'"(?:\\.|[^"\\])*"', '""', code)
    code = re.sub(r"'(?:\\.|[^'\\])'", "''", code)
    code = re.sub(r"/\*.*?\*/", "", code, flags=re.S)
    code = re.sub(r"//[^\n]*", "", code)
    return code

def method_names_declared(code):
    """Names of methods declared in a code fragment (regex; robust to fragments)."""
    pat = re.compile(r"(?:^|\n)\s*(?:@\w+(?:\([^)]*\))?\s*)*"
                     r"(?:(?:public|private|protected|static|final|synchronized|abstract|native)\s+)*"
                     r"(?:<[^>]+>\s*)?[\w<>\[\],.? ]+\s+(\w+)\s*\(([^)]*)\)\s*(?:throws [\w., ]+)?\s*\{")
    return {m.group(1) for m in pat.finditer(strip_strings_and_comments(code))
            if m.group(1) not in JAVA_KEYWORDS}

def unqualified_calls(code):
    """Methods called without a receiver, or via this. (the ones that must exist in the class)."""
    clean = strip_strings_and_comments(code)
    calls = set()
    for m in re.finditer(r"(?<![\w.])(?:this\.)?([a-z_]\w*)\s*\(", clean):
        name = m.group(1)
        if name not in JAVA_KEYWORDS:
            calls.add(name)
    return calls

def param_types(signature_params):
    """'int a, final List<String> b' -> ['int', 'List<String>'] (generics kept, names dropped)."""
    out = []
    depth, cur = 0, ""
    for ch in signature_params:
        depth += ch == "<"
        depth -= ch == ">"
        if ch == "," and depth == 0:
            out.append(cur); cur = ""
        else:
            cur += ch
    if cur.strip():
        out.append(cur)
    types = []
    for p in out:
        p = re.sub(r"@\w+(\([^)]*\))?", "", p).replace("final ", "").strip()
        types.append(re.sub(r"\s+\w+$", "", p).replace(" ", ""))
    return types

def find_signature(code, name):
    clean = strip_strings_and_comments(code)
    m = re.search(r"\b" + re.escape(name) + r"\s*\(([^)]*)\)\s*(?:throws [\w., ]+)?\s*\{", clean)
    return param_types(m.group(1)) if m else None

PLACEHOLDER_PATTERNS = [
    (r"^\s*\.\.\.\s*;?\s*$", "line containing only '...'"),
    (r"//\s*\.\.\.", "comment '// ...'"),
    (r"/\*\s*\.\.\.\s*\*/", "comment '/* ... */'"),
    (r"\bTODO\b|\bFIXME\b", "TODO/FIXME"),
    (r"(?i)\b(rest|remainder) of (the )?(code|method|implementation|logic)\b", "'rest of the code'"),
    (r"(?i)\b(remains?|stays?) (the )?(same|unchanged)\b", "'remains the same'"),
    (r"(?i)\bexisting (code|logic|implementation)\b", "'existing code'"),
    (r"(?i)\b(omitted|truncated) for brevity\b|\bfor brevity\b", "'omitted for brevity'"),
    (r"(?i)\b(implementation|logic) (goes )?here\b", "'implementation here'"),
    (r"(?i)\bsame as (before|original|above)\b", "'same as original'"),
    (r"(?i)//.*\b(other|remaining|additional|rest of the) (private )?(helper )?methods\b", "comment standing in for helper methods"),
    (r"(?i)//\s*implementation (of|for|details)\b", "'// Implementation of ...' stub"),
    (r"(?i)//.*\b(not shown|omitted|elided|left as is|unchanged)\b", "'not shown / omitted' comment"),
]

def stub_methods(code):
    """Methods whose body is empty or contains only comments (a declared-but-not-written helper)."""
    stubs = []
    for m in re.finditer(r"\b(\w+)\s*\([^)]*\)\s*(?:throws [\w., ]+)?\s*\{", code):
        name, i, depth = m.group(1), m.end(), 1
        if name in JAVA_KEYWORDS:
            continue
        j = i
        while j < len(code) and depth:
            depth += {"{": 1, "}": -1}.get(code[j], 0); j += 1
        body = code[i:j - 1]
        if not strip_strings_and_comments(body).strip() and "//" in body + "/*":
            stubs.append(name)
    return stubs

def java_parses(code):
    """Try to parse the fragment as class members. Returns (ok|None, message)."""
    try:
        import javalang
    except ImportError:
        return None, "javalang not installed (check skipped)"
    wrapped = code if re.search(r"\b(class|interface|enum)\s+\w+", code) \
        else "class __Gate__ {\n" + code + "\n}"
    try:
        javalang.parse.parse(wrapped)
        return True, "parsed"
    except Exception as e:  # javalang raises several exception types
        return False, f"{type(e).__name__}: {str(e)[:120]}"

def completeness_gate(code, original_method, method_name, class_source=None):
    """
    Locked Completeness definition (one FAIL reason is enough):
      C1 target method returned, same name and parameter types
      C2 no placeholder / elision markers
      C3 every unqualified helper call resolves (declared in output, in the
         original class, or already called by the original method)
      C4 output parses as Java class members
    Diagnostics only (never a gate): brace balance, length ratio.
    """
    reasons, diag = [], {}

    # C1 target method present with preserved signature
    norm = lambda sig: None if sig is None else [re.sub(r"<.*>", "", t).split(".")[-1] for t in sig]
    orig_sig = norm(find_signature(original_method, method_name))
    new_sig = norm(find_signature(code, method_name))
    diag["c1_target_present"] = new_sig is not None
    diag["c1_signature_preserved"] = (new_sig == orig_sig) if (new_sig is not None and orig_sig is not None) else None
    if new_sig is None:
        reasons.append(f"C1 target method '{method_name}' not found in output")
    elif orig_sig is not None and new_sig != orig_sig:
        reasons.append(f"C1 signature changed {orig_sig} -> {new_sig}")

    # C2 placeholders
    hits = []
    for pat, label in PLACEHOLDER_PATTERNS:
        if re.search(pat, code, re.M):
            hits.append(label)
    # '...' as a statement, but not varargs (Type... x)
    if re.search(r"(?<![\w>\]])\.\.\.(?!\s*\w)", strip_strings_and_comments(code)):
        hits.append("bare '...' in code")
    stubs = stub_methods(code)
    if stubs:
        hits.append("comment-only method body: " + ",".join(stubs))
    diag["c2_placeholders"] = ";".join(sorted(set(hits)))
    if hits:
        reasons.append("C2 placeholders: " + ", ".join(sorted(set(hits))))

    # C3 helper resolution
    declared_out = method_names_declared(code)
    known = set(declared_out)
    known |= unqualified_calls(original_method)
    if class_source:
        known |= method_names_declared(class_source)
    missing = sorted(c for c in unqualified_calls(code) - known if c != method_name)
    diag["c3_new_helpers_declared"] = ";".join(sorted(declared_out - {method_name}))
    diag["c3_unresolved_calls"] = ";".join(missing)
    if missing:
        reasons.append("C3 unresolved calls: " + ", ".join(missing))

    # C4 parse
    ok, msg = java_parses(code)
    diag["c4_parse"] = msg
    if ok is False:
        reasons.append("C4 does not parse: " + msg)

    # diagnostics
    clean = strip_strings_and_comments(code)
    diag["diag_braces_open"] = clean.count("{")
    diag["diag_braces_close"] = clean.count("}")
    diag["diag_balanced"] = clean.count("{") == clean.count("}")
    diag["diag_len_ratio"] = round(len(code) / max(1, len(original_method)), 3)

    return ("PASS" if not reasons else "FAIL"), reasons, diag

# ───────────────────────────── generate ─────────────────────────────
def build_messages(prompt_tpl, cand, code):
    """Prompt file may contain '### SYSTEM' and '### USER' sections.
    {code} = the method; any {column} of candidates.csv (e.g. {cc} {cbo} {mi}) is filled in."""
    def fill(t):
        t = t.replace("{code}", code)
        for k, v in cand.items():
            if k and v is not None:
                t = t.replace("{" + k + "}", str(v).strip())
        return t.strip()
    m = re.search(r"###\s*SYSTEM\s*\n(.*?)###\s*USER\s*\n(.*)", prompt_tpl, re.S)
    if m:
        return [{"role": "system", "content": fill(m.group(1))},
                {"role": "user", "content": fill(m.group(2))}]
    return [{"role": "user", "content": fill(prompt_tpl)}]

def call_openai(messages, model, temperature, max_tokens, api_key, timeout=180):
    body = {"model": model, "messages": messages, "temperature": temperature}
    if max_tokens:                      # 0 = parameter omitted, exactly as in the original pipeline
        body["max_tokens"] = max_tokens
    req = urllib.request.Request(
        "https://api.openai.com/v1/chat/completions",
        data=json.dumps(body).encode(),
        headers={"Content-Type": "application/json", "Authorization": f"Bearer {api_key}"})
    t0 = time.time()
    with urllib.request.urlopen(req, timeout=timeout) as resp:
        data = json.loads(resp.read())
    return body, data, round(time.time() - t0, 2)

def cmd_generate(a):
    key = os.environ.get("OPENAI_API_KEY")
    if not key:
        sys.exit("Set OPENAI_API_KEY first.")
    prompt_tpl = read(a.prompt)
    if "{code}" not in prompt_tpl:
        sys.exit("The prompt file must contain {code} where the method goes.")
    feedback_tpl = read(a.retry_feedback) if a.retry_feedback else None
    cands = load_candidates(a.candidates)
    print(f"{len(cands)} candidates x {a.runs} runs, model={a.model}, T={a.temperature}")
    for c in cands:
        original = read(c["extracted_method_path"])
        for run in range(1, a.runs + 1):
            run_dir = os.path.join(OUT, a.tag, c["case_id"], f"run{run:02d}")
            if os.path.exists(os.path.join(run_dir, "attempt01", "response.json")) and not a.force:
                print(f"  skip {c['case_id']} run{run} (exists)"); continue
            messages = build_messages(prompt_tpl, c, original)
            for attempt in range(1, a.max_attempts + 1):
                adir = os.path.join(run_dir, f"attempt{attempt:02d}")
                try:
                    body, data, secs = call_openai(messages, a.model, a.temperature, a.max_tokens, key)
                except urllib.error.HTTPError as e:
                    err = e.read().decode(errors="replace")
                    write(os.path.join(adir, "error.txt"), f"HTTP {e.code}\n{err}")
                    print(f"  {c['case_id']} run{run} att{attempt}: HTTP {e.code}"); break
                except Exception as e:
                    write(os.path.join(adir, "error.txt"), repr(e))
                    print(f"  {c['case_id']} run{run} att{attempt}: {e!r}"); break
                # persist BEFORE any processing
                write(os.path.join(adir, "request.json"), json.dumps(body, indent=2, ensure_ascii=False))
                write(os.path.join(adir, "response.json"), json.dumps(data, indent=2, ensure_ascii=False))
                content = data["choices"][0]["message"]["content"] or ""
                write(os.path.join(adir, "raw_response.txt"), content)
                write(os.path.join(adir, "code.java"), extract_code(content))
                meta = {"condition": a.tag, "case_id": c["case_id"], "system": c.get("system", ""), "run": run,
                        "attempt": attempt, "timestamp_utc": now(), "seconds": secs,
                        "model_requested": a.model, "model_returned": data.get("model"),
                        "system_fingerprint": data.get("system_fingerprint"),
                        "finish_reason": data["choices"][0].get("finish_reason"),
                        "prompt_tokens": data.get("usage", {}).get("prompt_tokens"),
                        "completion_tokens": data.get("usage", {}).get("completion_tokens"),
                        "temperature": a.temperature, "max_tokens": a.max_tokens or "omitted",
                        "retry_mode": a.retry_mode, "n_messages": len(messages),
                        "context_used_pct_8k": round(100 * ((data.get("usage", {}).get("prompt_tokens") or 0)
                                                         + (data.get("usage", {}).get("completion_tokens") or 0)) / 8192, 1),
                        "prompt_sha": sha(prompt_tpl), "input_sha": sha(original)}
                write(os.path.join(adir, "meta.json"), json.dumps(meta, indent=2))
                print(f"  {c['case_id']} run{run} att{attempt}: finish={meta['finish_reason']} "
                      f"tokens={meta['prompt_tokens']}/{meta['completion_tokens']}")
                # optional retry loop that mirrors the original pipeline (dSQ feedback)
                if attempt == a.max_attempts or not (a.sq_cmd and feedback_tpl):
                    break
                dsq, sq_out = run_sq(a.sq_cmd, c["extracted_method_path"], os.path.join(adir, "code.java"))
                meta["dsq"] = dsq
                write(os.path.join(adir, "meta.json"), json.dumps(meta, indent=2))
                if dsq is not None and dsq >= a.sq_threshold:
                    break
                fb = feedback_tpl.replace("{dsq}", str(dsq)).replace("{sq_output}", sq_out)
                if a.retry_mode == "accumulate":
                    # original pipeline: failed output + feedback appended, conversation keeps growing
                    messages += [{"role": "assistant", "content": content},
                                 {"role": "user", "content": fb}]
                else:
                    # control: same feedback, but a fresh conversation (no accumulated failed code)
                    messages = build_messages(prompt_tpl, c, original)
                    messages[-1]["content"] += "\n\n" + fb
                time.sleep(a.sleep)
            time.sleep(a.sleep)
    print(f"Done. Everything saved under ./{OUT}/")

def run_sq(sq_cmd, original_path, refactored_path):
    """sq_cmd is your own script; it must print the dSQ value as the LAST line.
    Any earlier lines (e.g. post-metrics) are passed to the retry feedback as {sq_output}."""
    try:
        r = subprocess.run(sq_cmd.format(original=original_path, refactored=refactored_path),
                           shell=True, capture_output=True, text=True, timeout=600)
        lines = r.stdout.strip().splitlines()
        return float(lines[-1]), "\n".join(lines[:-1])
    except Exception:
        return None, ""

# ───────────────────────────── gate ─────────────────────────────
def iter_attempts(root):
    for dirpath, _, files in os.walk(root):
        if "code.java" in files and "meta.json" in files:
            yield dirpath

def cmd_gate(a):
    cands = {c["case_id"]: c for c in load_candidates(a.candidates)}
    rows = []
    for adir in sorted(iter_attempts(OUT)):
        meta = json.loads(read(os.path.join(adir, "meta.json")))
        c = cands.get(meta["case_id"])
        if not c:
            continue
        original = read(c["extracted_method_path"])
        class_src = read(c["source_file_path"]) if c.get("source_file_path") and os.path.exists(c["source_file_path"]) else None
        code = read(os.path.join(adir, "code.java"))
        verdict, reasons, diag = completeness_gate(code, original, c["method_name"], class_src)
        result = {"completeness": verdict, "reasons": reasons, **diag}
        write(os.path.join(adir, "completeness.json"), json.dumps(result, indent=2))
        rows.append((adir, verdict, reasons))
    n_pass = sum(v == "PASS" for _, v, _ in rows)
    print(f"Completeness: {n_pass}/{len(rows)} PASS")
    for adir, v, r in rows:
        if v == "FAIL":
            print(f"  FAIL {adir}: {r[0]}")

# ───────────────────────────── build ─────────────────────────────
def run_shell(cmd, cwd, log_path, timeout):
    t0 = time.time()
    try:
        r = subprocess.run(cmd, shell=True, cwd=cwd, capture_output=True, text=True, timeout=timeout)
        out, code = r.stdout + "\n--- STDERR ---\n" + r.stderr, r.returncode
    except subprocess.TimeoutExpired:
        out, code = "TIMEOUT", -999
    write(log_path, f"$ {cmd}\n(exit {code}, {time.time()-t0:.0f}s)\n\n{out}")
    return code, out

def parse_test_counts(text):
    """Sum Maven/Gradle/Ant JUnit counters found in a build log."""
    tot = {"run": 0, "fail": 0, "err": 0}
    for m in re.finditer(r"Tests run:\s*(\d+),\s*Failures:\s*(\d+),\s*Errors:\s*(\d+)", text):
        tot["run"] += int(m.group(1)); tot["fail"] += int(m.group(2)); tot["err"] += int(m.group(3))
    if tot["run"] == 0:  # Gradle style
        m = re.search(r"(\d+) tests completed, (\d+) failed", text)
        if m:
            tot = {"run": int(m.group(1)), "fail": int(m.group(2)), "err": 0}
    return tot

def failing_tests(text):
    return sorted(set(re.findall(r"(?:FAIL(?:ED|URE)?[:!]?\s+|<<< FAILURE!\s*\n?\s*)([\w.$]+(?:\.\w+)?)", text)))

def cmd_build(a):
    cands = load_candidates(a.candidates)
    for c in cands:
        src, proj = c["source_file_path"], c["project_dir"]
        if not (os.path.exists(src) and os.path.isdir(proj)):
            print(f"  skip {c['case_id']}: source_file_path or project_dir missing"); continue
        original_method = read(c["extracted_method_path"])
        pristine = read(src)
        if original_method.strip() not in pristine:
            print(f"  skip {c['case_id']}: extracted method text not found verbatim in source file"); continue
        case_dir = os.path.join(OUT, "_baseline", c["case_id"])

        # baseline once per case (unmodified code)
        base_path = os.path.join(case_dir, "baseline.json")
        if not os.path.exists(base_path):
            bc, _ = run_shell(c["build_cmd"], proj, os.path.join(case_dir, "baseline_build.log"), a.timeout)
            tc, tout = run_shell(c["test_cmd"], proj, os.path.join(case_dir, "baseline_test.log"), a.timeout) if c.get("test_cmd") else (None, "")
            write(base_path, json.dumps({"build_exit": bc, "test_exit": tc,
                                         "tests": parse_test_counts(tout),
                                         "failing": failing_tests(tout)}, indent=2))
        baseline = json.loads(read(base_path))

        case_attempts = [d for d in iter_attempts(OUT)
                         if os.sep + c["case_id"] + os.sep in d + os.sep]
        for adir in sorted(case_attempts):
            comp_path = os.path.join(adir, "completeness.json")
            if not os.path.exists(comp_path):
                print(f"  run 'gate' first ({adir})"); continue
            comp = json.loads(read(comp_path))
            res = {"completeness": comp["completeness"]}
            if comp["completeness"] != "PASS" and not a.build_all:
                res["compilation"] = "NOT_REACHED"
                write(os.path.join(adir, "build.json"), json.dumps(res, indent=2)); continue
            code = read(os.path.join(adir, "code.java"))
            try:
                write(src, pristine.replace(original_method.strip(), code.strip(), 1))
                bc, _ = run_shell(c["build_cmd"], proj, os.path.join(adir, "build.log"), a.timeout)
                res["compilation"] = "PASS" if bc == 0 else "FAIL"
                if bc == 0 and c.get("test_cmd"):
                    tc, tout = run_shell(c["test_cmd"], proj, os.path.join(adir, "test.log"), a.timeout)
                    counts, fails = parse_test_counts(tout), failing_tests(tout)
                    new_fails = sorted(set(fails) - set(baseline["failing"]))
                    worse = (counts["fail"] + counts["err"]) > (baseline["tests"]["fail"] + baseline["tests"]["err"])
                    res.update({"tests": counts, "new_failing_tests": new_fails,
                                "behavioral": "FAIL" if (worse or new_fails) else "PASS"})
                elif bc == 0:
                    res["behavioral"] = "NO_ORACLE"
                else:
                    res["behavioral"] = "NOT_REACHED"
                if bc == 0 and a.sq_cmd:
                    res["dsq"], _ = run_sq(a.sq_cmd, c["extracted_method_path"], os.path.join(adir, "code.java"))
                    res["structural"] = None if res["dsq"] is None else ("PASS" if res["dsq"] >= a.sq_threshold else "FAIL")
            finally:
                write(src, pristine)  # ALWAYS restore the original file
            write(os.path.join(adir, "build.json"), json.dumps(res, indent=2))
            print(f"  {adir}: compile={res['compilation']} behavioral={res.get('behavioral')} dSQ={res.get('dsq')}")
        # make sure the project is back to baseline state
        run_shell(c["build_cmd"], proj, os.path.join(case_dir, "restore_build.log"), a.timeout)

# ───────────────────────────── summary ─────────────────────────────
def staged_outcome(r):
    if r.get("error"):
        return "API_ERROR"
    if r.get("completeness") == "FAIL":
        return "REJECTED_COMPLETENESS"
    if r.get("compilation") == "FAIL":
        return "REJECTED_COMPILATION"
    if r.get("compilation") in (None, "NOT_REACHED"):
        return "NOT_BUILT"
    if r.get("structural") == "FAIL":
        return "REJECTED_STRUCTURAL"
    if r.get("behavioral") == "FAIL":
        return "BEHAVIORAL_REGRESSION"
    if r.get("behavioral") == "PASS":
        return "ACCEPTED"
    return "COMPILED_" + str(r.get("behavioral"))

def cmd_summary(a):
    rows = []
    for adir in sorted(iter_attempts(OUT)):
        r = json.loads(read(os.path.join(adir, "meta.json")))
        r["path"] = adir
        for name in ("completeness.json", "build.json"):
            p = os.path.join(adir, name)
            if os.path.exists(p):
                d = json.loads(read(p))
                d["completeness_reasons"] = " | ".join(d.pop("reasons", [])) if "reasons" in d else d.get("completeness_reasons", "")
                for k, v in d.items():
                    r[k] = json.dumps(v) if isinstance(v, (dict, list)) else v
        r["staged_outcome"] = staged_outcome(r)
        rows.append(r)
    if not rows:
        sys.exit("Nothing to summarise.")
    keys = []
    for r in rows:
        keys += [k for k in r if k not in keys]
    with open("results.csv", "w", newline="", encoding="utf-8") as f:
        w = csv.DictWriter(f, fieldnames=keys); w.writeheader(); w.writerows(rows)

    # final attempt of each run = the run's outcome
    final = {}
    for r in rows:
        k = (r.get("condition", ""), r["case_id"], r["run"])
        if k not in final or r["attempt"] > final[k]["attempt"]:
            final[k] = r
    print(f"results.csv written ({len(rows)} attempts, {len(final)} runs)\n")
    from collections import Counter, defaultdict
    for cond in sorted({k[0] for k in final}):
        sub = {k: v for k, v in final.items() if k[0] == cond}
        print(f"=== condition: {cond} ===")
        print("Run-level staged outcome:")
        for k, v in Counter(r["staged_outcome"] for r in sub.values()).most_common():
            print(f"  {k:28s} {v}")
        print("finish_reason:", dict(Counter(r.get("finish_reason") for r in sub.values())))
        print("Per case (outcome of each run):")
        per = defaultdict(list)
        for (_, cid, run), r in sorted(sub.items()):
            per[cid].append(r["staged_outcome"])
        for cid, outs in per.items():
            print(f"  {cid:40s} " + ", ".join(outs))
        print()
    models = Counter(r.get("model_returned") for r in rows)
    fr = Counter(r.get("finish_reason") for r in rows)
    print(f"\nmodel_returned: {dict(models)}\nfinish_reason:  {dict(fr)}")
    bal_fail = [r for r in rows if str(r.get("diag_balanced")) == "True" and r.get("completeness") == "FAIL"]
    print(f"Balanced braces but Completeness FAIL: {len(bal_fail)} "
          "(evidence that brace balance is not a sufficient proxy)")

# ───────────────────────────── CLI ─────────────────────────────
def main():
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    s = p.add_subparsers(dest="cmd", required=True)
    g = s.add_parser("generate")
    g.add_argument("--candidates", default="candidates.csv")
    g.add_argument("--prompt", required=True, help="Appendix A.1.1 prompt with {code}")
    g.add_argument("--runs", type=int, default=5)
    g.add_argument("--model", default=MODEL_DEFAULT)
    g.add_argument("--temperature", type=float, default=0.2)
    g.add_argument("--max-tokens", type=int, default=0,
                   help="0 (default) = omit the parameter, as in the original pipeline")
    g.add_argument("--retry-mode", choices=["accumulate", "fresh"], default="accumulate",
                   help="accumulate = original (failed code appended); fresh = control condition")
    g.add_argument("--tag", required=True, help="condition label, e.g. orig_mt1000 or mt4096")
    g.add_argument("--max-attempts", type=int, default=1, help=">1 enables the dSQ retry loop")
    g.add_argument("--retry-feedback", help="feedback message file used on retry, may contain {dsq}")
    g.add_argument("--sq-cmd", help="your dSQ command, e.g. 'python3 sq.py {original} {refactored}'")
    g.add_argument("--sq-threshold", type=float, default=5.0)
    g.add_argument("--sleep", type=float, default=1.0)
    g.add_argument("--force", action="store_true")
    q = s.add_parser("gate"); q.add_argument("--candidates", default="candidates.csv")
    b = s.add_parser("build")
    b.add_argument("--candidates", default="candidates.csv")
    b.add_argument("--sq-cmd"); b.add_argument("--sq-threshold", type=float, default=5.0)
    b.add_argument("--timeout", type=int, default=1800)
    b.add_argument("--build-all", action="store_true",
                   help="also compile Completeness-FAIL outputs (to measure the gate's false rejections)")
    s.add_parser("summary")
    a = p.parse_args()
    {"generate": cmd_generate, "gate": cmd_gate, "build": cmd_build, "summary": cmd_summary}[a.cmd](a)

if __name__ == "__main__":
    main()
