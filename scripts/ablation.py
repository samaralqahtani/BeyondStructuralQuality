#!/usr/bin/env python3
"""
ablation.py: Paper 2, Part III. Prospective evaluation of staged acceptance on the 30 legacy candidates.

Three conditions, one factor at a time (model, temperature, candidates, harness held constant):
  A  original   published zero-shot prompt; up to 3 iterations on dSQ feedback (as in Paper 1)
  B  context    A + target Java level + class/superclass members + imports; same dSQ loop
  C  staged     B prompt; up to 3 iterations; feedback from the first failing stage:
                completeness gate -> compilation -> dSQ.  Test results are NEVER fed back.

Every final output is then evaluated identically: completeness gate, build + full native test suite
against a same-session baseline, and dSQ with the Paper 1 formula.

Subcommands (run in this order)
  check      environment: JDK, ant, CK jar, PMD, javalang, tiktoken, API key; compiles both projects unmodified
  prepare    builds cases.json (30 main + 3 pilot), class context for B, token estimates per condition
  sqcheck    recomputes dSQ for the 40 PUBLISHED outputs and compares with pipeline_run_log_v2.csv
             (validates that this script measures dSQ exactly as Paper 1 did). No API calls.
  run        --cond A|B|C --set pilot|main --samples N     model calls + acceptance loop (resumable)
  evaluate   --cond A|B|C --set pilot|main                 gate + build + native tests + dSQ of final outputs
  summary    --set pilot|main                              rates per condition, Wilson CIs, long CSV for stats

Requires legacy_results/published40_tier1.json from `python3 legacy_rerun.py list`.
The API key is read from OPENAI_API_KEY only; it is never written to disk.
"""
import argparse, csv, hashlib, json, os, re, shutil, subprocess, sys, tempfile, time
import urllib.error

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import rerun13 as R
import legacy_rerun as L
from retro_gate import extract_method
from recompile_saved import unwrap_class

csv.field_size_limit(10**9)
OUT = "ablation"
MODEL = "gpt-4-0613"
TEMPERATURE = 0.2
MAX_ATTEMPTS = 3
DSQ_MIN = 5.0
WINDOW = 8192
CONTEXT_TOKEN_CAP = 1800
JAVA_LEVEL = {"Ant": "1.4", "JFreeChart": "1.3"}      # configured source levels (Paper 2, Part I)
COMPILE_CMD = {
    "Ant": "ant compile-tests",
    "JFreeChart": "ant -f ant/build.xml compile -Dbuild.compiler=modern",
}

SYSTEM_PROMPT = ("You are an expert Java engineer specializing in legacy code modernization. Refactor the Java "
                 "method to reduce complexity and improve maintainability. Return ONLY the refactored Java code.")
USER_A = "Refactor this Java method.\nMetrics: CC={cc}, CBO={cbo}, MI={mi}\n\n```java\n{code}\n```"
USER_B = ("Refactor this Java method.\nMetrics: CC={cc}, CBO={cbo}, MI={mi}\n\n"
          "The project compiles with Java source level {java_level}. "
          "The method belongs to class {class_name}, whose members are listed below.\n\n"
          "{context}\n\n```java\n{code}\n```")


# ───────────────────────────── utilities ─────────────────────────────
def jload(p, default=None):
    return json.load(open(p, encoding="utf-8")) if os.path.exists(p) else default

def jsave(p, obj):
    os.makedirs(os.path.dirname(p) or ".", exist_ok=True)
    tmp = p + ".tmp"
    json.dump(obj, open(tmp, "w", encoding="utf-8"), indent=1, ensure_ascii=False)
    os.replace(tmp, p)

def sha(t):
    return hashlib.sha256(t.encode("utf-8")).hexdigest()[:16]

def tokenizer():
    try:
        import tiktoken
        enc = tiktoken.encoding_for_model("gpt-4")
        return lambda t: len(enc.encode(t))
    except Exception:
        return lambda t: int(len(t) / 3.2)
TOK = tokenizer()

def clean_javadoc(code):
    code = re.sub(r"/\*\*.*?\*/", "", code, flags=re.S)
    keep = [l for l in code.split("\n") if not (l.strip().startswith("*") and not l.strip().startswith("/*"))
            and l.strip() != "*/"]
    return "\n".join(keep).strip()

def wilson(k, n, z=1.96):
    return L.wilson(k, n, z)


# ───────────────────────────── dSQ, exactly as the Paper 1 pipeline computed it ─────────────────────────────
# Reproduced from spoon-analysis/v2_pipeline_final.py (compute_post_metrics, compute_sq, run_v2_pipeline):
#   * the code is taken from the first ```java block of the response (else the whole response) and only
#     orphan Javadoc lines are removed;
#   * it is wrapped in `public class RefactoredMethod {...}` unless it already contains "class ";
#   * CK: WMC, CBO and LOC of the FIRST row of method.csv; PMD (cc_full_ruleset.xml, csv report): the FIRST
#     "cyclomatic complexity of N" in the report; CC defaults to 1;
#   * SQ_post is normalised with min/max of SR and CC POOLED over the 80 selected methods (all systems),
#     whereas SQ_pre (top80 "SQ") was normalised per system over the full population.
# `as_run` reproduces this; `per_system` normalises SQ_post with the same per-system constants as SQ_pre
# (Paper 1, Section 3.3.3). Both are recorded for every output; METRIC selects the one used in the loops.
METRIC = "as_run"

def norm_constants(top80_rows):
    """Per-system constants recovered exactly from the published SQ_pre (SQ is linear in SR and CC; CCmin = 1),
    plus the pooled constants the published pipeline used for SQ_post."""
    import numpy as np
    consts = {}
    for s in sorted({r["system"] for r in top80_rows}):
        rows = [r for r in top80_rows if r["system"] == s]
        X = np.array([[1, -float(r["SR"]), -float(r["cc"])] for r in rows])
        y = np.array([float(r["SQ"]) for r in rows])
        (a, b, c), *_ = np.linalg.lstsq(X, y, rcond=None)
        err = float(abs(X @ np.array([a, b, c]) - y).max())
        sr_rng, cc_rng = 60 / b, 40 / c
        cc_min = 1.0; cc_max = cc_min + cc_rng
        sr_max = (a - 40 * cc_max / cc_rng) * sr_rng / 60; sr_min = sr_max - sr_rng
        consts[s] = {"SRmin": float(sr_min), "SRmax": float(sr_max), "CCmin": cc_min, "CCmax": float(cc_max),
                     "fit_max_error": err}
    sr = [float(r["SR"]) for r in top80_rows]; cc = [float(r["cc"]) for r in top80_rows]
    consts["pooled"] = {"SRmin": min(sr), "SRmax": max(sr), "CCmin": min(cc), "CCmax": max(cc), "fit_max_error": 0.0}
    return consts

def sq_from(sr, cc, k):
    """Inverted, clamped min-max (Eq. 2) and Eq. 6; identical to compute_sq in the Paper 1 pipeline."""
    def inv(v, mn, mx):
        if mx == mn: return 0.0
        return 100.0 - max(0.0, min(100.0, (v - mn) / (mx - mn) * 100.0))
    return 0.6 * inv(sr, k["SRmin"], k["SRmax"]) + 0.4 * inv(cc, k["CCmin"], k["CCmax"])

def paper1_code(response_text):
    """extract_pure_code + clean_javadoc_safely of the Paper 1 pipeline."""
    m = re.search(r"```java\s*\n(.*?)```", response_text, re.DOTALL)
    code = m.group(1).strip() if m else response_text.strip()
    keep = [l for l in code.split("\n") if not (l.strip().startswith("*") and not l.strip().startswith("/*"))
            and l.strip() != "*/"]
    return "\n".join(keep)

def paper1_metrics(clean_code, ck_jar, ruleset):
    tmp = tempfile.mkdtemp()
    try:
        wrapped = clean_code if "class " in clean_code else f"public class RefactoredMethod {{\n{clean_code}\n}}"
        open(os.path.join(tmp, "RefactoredMethod.java"), "w", encoding="utf-8").write(wrapped)
        wmc = cbo = loc = None
        try:
            subprocess.run(["java", "-jar", ck_jar, tmp, "false", "0", "false", tmp + "/"],
                           capture_output=True, text=True, timeout=60)
            mcsv = os.path.join(tmp, "method.csv")
            if os.path.exists(mcsv):
                rows = list(csv.DictReader(open(mcsv, encoding="utf-8", errors="ignore")))
                if rows:
                    wmc = float(rows[0].get("wmc", 0)); cbo = float(rows[0].get("cbo", 0))
                    loc = float(rows[0].get("loc", len(clean_code.splitlines())))
        except Exception:
            pass
        cc = None
        try:
            rep = os.path.join(tmp, "pmd_cc.csv")
            subprocess.run(["pmd", "check", "-d", tmp, "-R", ruleset, "-f", "csv", "-r", rep],
                           capture_output=True, text=True, timeout=60)
            if os.path.exists(rep):
                mm = re.search(r"cyclomatic complexity of (\d+)", open(rep, encoding="utf-8", errors="ignore").read())
                if mm: cc = int(mm.group(1))
        except Exception:
            pass
    finally:
        shutil.rmtree(tmp, ignore_errors=True)
    if wmc is None:
        return None
    cc = cc if cc is not None else 1
    loc = loc if loc is not None else len(clean_code.splitlines())
    return {"wmc": wmc, "cbo": cbo, "loc": loc, "cc": cc, "SR": wmc + 2 * cbo + loc / 50}

def delta_sq(clean_code, case, consts, a):
    """Returns (dSQ under METRIC, metrics dict with both variants) or (None, None) if CK failed."""
    m = paper1_metrics(clean_code, a.ck_jar, a.pmd_ruleset)
    if m is None:
        return None, None
    m["SQ_pre"] = case["sq_pre"]
    m["dsq_as_run"] = sq_from(m["SR"], m["cc"], consts["pooled"]) - case["sq_pre"]
    m["dsq_per_system"] = sq_from(m["SR"], m["cc"], consts[case["system"]]) - case["sq_pre"]
    return m["dsq_" + METRIC], m

def retry_context_dsq(m, clean_code):
    """The exact retry text of the Paper 1 pipeline (appended to the ORIGINAL user prompt, single turn)."""
    return (f"\n\nPrevious attempt did not meet the quality threshold "
            f"(CC={m['cc']}, CBO={m['cbo']}). "
            f"Please improve further.\nPrevious attempt:\n```java\n{clean_code}\n```")

def retry_context_stage(stage, details, clean_code):
    """Condition C, completeness and compilation stages: same shape as the Paper 1 retry text."""
    return (f"\n\nPrevious attempt was rejected by the {stage} check:\n{details}\n"
            f"Please fix these problems.\nPrevious attempt:\n```java\n{clean_code}\n```")


# ───────────────────────────── the method text given to the model (Paper 1 extraction) ─────────────────────────────
CK_METHOD_CSV = {"Ant": "~/Desktop/Thesis/AntEx_FINAL/raw/scg_outputs/ck_clean/method.csv",
                 "JFreeChart": "~/Desktop/Thesis/JFreeChartEx/raw/scg_outputs/ck_clean/method.csv"}
_CK_CACHE = {}

def _java_block(src, start):
    """extract_java_block of the Paper 1 pipeline (string/comment aware)."""
    b = src.find("{", start)
    if b == -1: raise ValueError("no opening brace")
    depth = 0; i = b; in_s = in_c = in_lc = in_bc = esc = False
    while i < len(src):
        ch = src[i]; nx = src[i + 1] if i + 1 < len(src) else ""
        if in_lc:
            if ch == "\n": in_lc = False
            i += 1; continue
        if in_bc:
            if ch == "*" and nx == "/": in_bc = False; i += 2
            else: i += 1
            continue
        if in_s or in_c:
            q = '"' if in_s else "'"
            if esc: esc = False
            elif ch == "\\": esc = True
            elif ch == q: in_s = in_c = False
            i += 1; continue
        if ch == "/" and nx == "/": in_lc = True; i += 2; continue
        if ch == "/" and nx == "*": in_bc = True; i += 2; continue
        if ch == '"': in_s = True; i += 1; continue
        if ch == "'": in_c = True; i += 1; continue
        if ch == "{": depth += 1
        elif ch == "}":
            depth -= 1
            if depth == 0: return b, i + 1
        i += 1
    raise ValueError("no matching brace")

def paper1_extract(system, cls, method):
    """extract_original_method of the Paper 1 pipeline: CK row -> file and line -> declaration from 3 lines
    above the reported line to the matching brace. Returns (text, note)."""
    path = os.path.expanduser(CK_METHOD_CSV.get(system, ""))
    if not os.path.exists(path): return None, f"CK method.csv not found: {path}"
    if path not in _CK_CACHE:
        idx = {}
        for r in csv.DictReader(open(path, encoding="utf-8", errors="ignore")):
            idx.setdefault((r.get("class", "").strip(), r.get("method", "").strip()), []).append(r)
        _CK_CACHE[path] = idx
    rows = _CK_CACHE[path].get((cls, method.strip()), [])
    if len(rows) != 1: return None, f"CK rows found: {len(rows)}"
    row = rows[0]
    fp = os.path.expanduser(row["file"])
    if not os.path.exists(fp): return None, f"source not found: {fp}"
    src = open(fp, encoding="utf-8", errors="ignore").read()
    try: start_line = max(int(float(row["line"])) - 1, 0)
    except Exception: start_line = 0
    lines = src.splitlines(keepends=True)
    sidx = sum(len(l) for l in lines[:max(start_line - 3, 0)])
    try: b, e = _java_block(src, sidx)
    except ValueError as ex: return None, str(ex)
    decl = "\n".join(src[sidx:b].splitlines()).strip()
    code = (decl + "\n" + src[b:e]).strip()
    return (code, "paper1 extraction") if len(code) >= 20 else (None, "too short")


# ───────────────────────────── class context for condition B ─────────────────────────────
def _mods(node):
    order = ["public", "protected", "private", "static", "final", "abstract", "synchronized"]
    return " ".join(m for m in order if m in (node.modifiers or set()))

def _type(t):
    if t is None: return "void"
    name = t.name
    if getattr(t, "sub_type", None):
        name += "." + _type(t.sub_type)
    if getattr(t, "arguments", None):
        name += "<" + ", ".join(_type(a.type) if getattr(a, "type", None) else "?" for a in t.arguments) + ">"
    return name + "[]" * len(t.dimensions or [])

def _members(cu, simple_name):
    import javalang
    for _, node in cu.filter(javalang.tree.ClassDeclaration):
        if node.name == simple_name:
            return node
    return None

def class_summary(path, simple_name, label):
    import javalang
    src = R.read(path)
    cu = javalang.parse.parse(src)
    cls = _members(cu, simple_name)
    if cls is None:
        return None, None, cu
    lines = [f"// {label}: {cls.name}" + (f" extends {cls.extends.name}" if cls.extends else "")]
    for f in cls.fields:
        for d in f.declarators:
            lines.append("  " + " ".join(x for x in (_mods(f), _type(f.type), d.name + ";") if x))
    for c in cls.constructors:
        ps = ", ".join(_type(p.type) + ("..." if p.varargs else "") for p in c.parameters)
        lines.append("  " + " ".join(x for x in (_mods(c), f"{c.name}({ps});") if x))
    for m in cls.methods:
        ps = ", ".join(_type(p.type) + ("..." if p.varargs else "") for p in m.parameters)
        thr = (" throws " + ", ".join(m.throws)) if m.throws else ""
        lines.append("  " + " ".join(x for x in (_mods(m), _type(m.return_type), f"{m.name}({ps}){thr};") if x))
    return "\n".join(lines), (cls.extends.name if cls.extends else None), cu

def resolve_class_file(simple, cu, this_file, src_root):
    pkg = cu.package.name if cu.package else ""
    for imp in cu.imports:
        if imp.path.endswith("." + simple) and not imp.wildcard:
            p = os.path.join(src_root, imp.path.replace(".", os.sep) + ".java")
            if os.path.exists(p): return p
    p = os.path.join(os.path.dirname(this_file), simple + ".java")
    if os.path.exists(p): return p
    for imp in cu.imports:
        if imp.wildcard:
            p = os.path.join(src_root, imp.path.replace(".", os.sep), simple + ".java")
            if os.path.exists(p): return p
    return None

def build_context(case):
    """Imports, fields with visibility, constructor and method signatures of the class and up to two
    superclasses inside the project. Capped at CONTEXT_TOKEN_CAP tokens (truncation recorded)."""
    path = case["file"]
    outer = case["class"].split("$")[0]
    simple = case["class"].split(".")[-1].split("$")[-1]
    src_root = path[: len(path) - len(outer.replace(".", os.sep) + ".java")].rstrip(os.sep)
    parts, notes = [], []
    try:
        import javalang
        cu0 = javalang.parse.parse(R.read(path))
        imports = [("import static " if i.static else "import ") + i.path + (".*" if i.wildcard else "") + ";"
                   for i in cu0.imports]
        if imports: parts.append("// imports\n" + "\n".join(imports))
        summ, sup, cu = class_summary(path, simple, "class")
        if summ is None:
            notes.append("class declaration not found"); return "", notes
        parts.append(summ)
        cur_file = path
        for level in (1, 2):
            if not sup: break
            f = resolve_class_file(sup, cu, cur_file, src_root)
            if not f:
                parts.append(f"// superclass {sup} is outside the project (library or JDK)"); break
            s2, sup2, cu2 = class_summary(f, sup, "superclass" if level == 1 else "superclass of superclass")
            if s2 is None: break
            parts.append(s2); sup, cu, cur_file = sup2, cu2, f
    except Exception as e:
        notes.append(f"context extraction failed: {type(e).__name__}: {str(e)[:120]}")
    text = "\n\n".join(parts)
    if TOK(text) > CONTEXT_TOKEN_CAP:
        lines, kept = text.split("\n"), []
        for l in lines:
            if TOK("\n".join(kept + [l])) > CONTEXT_TOKEN_CAP: break
            kept.append(l)
        text = "\n".join(kept) + "\n// (member list truncated)"
        notes.append("truncated to token cap")
    return text, notes


# ───────────────────────────── cases ─────────────────────────────
def cases_path(): return os.path.join(OUT, "cases.json")

def cmd_prepare(a):
    P = L.paths(a.thesis)
    tier = jload(os.path.join("legacy_results", "published40_tier1.json"))
    if not tier:
        sys.exit("Run `python3 legacy_rerun.py list` first (creates legacy_results/published40_tier1.json).")
    top = {(r["system"], r["class"], r["method"]): r for r in csv.DictReader(open(P["top80"], encoding="utf-8"))}
    consts = norm_constants(list(top.values()))
    cases = []
    for r in tier:
        t = top[(r["system"], r["class"], r["method"])]
        src = R.read(r["file"]); orig = extract_method(src, r["name"], r["arity"])
        if not orig:
            print("  ! original not located:", r["class"], r["name"]); continue
        ctx, notes = build_context(r)
        cases.append({
            "id": re.sub(r"[^\w.-]", "_", f"{r['system']}_{r['class'].split('.')[-1]}_{r['name']}_{r['arity']}"),
            "system": r["system"], "class": r["class"], "method": r["method"], "name": r["name"],
            "arity": r["arity"], "file": r["file"], "set": "main" if r.get("direct") else "spare",
            "published_structural": r["structural"], "published_dsq": r["delta_sq"],
            "published_code_path": r.get("code_path"),
            "cc": t["cc"], "cbo": t["cbo"], "mi": t["mi"], "sq_pre": float(t["SQ"]),
            "original": clean_javadoc(orig), "original_raw": orig,
            "java_level": JAVA_LEVEL[r["system"]], "context": ctx, "context_notes": notes})
    for c in cases: c["origin"] = "published"
    if a.extra_per_system:
        cases += extend_cases(a, P, top, cases)
    for c in cases:   # the method text exactly as the Paper 1 pipeline gave it to the model
        c["prompt_code"], c["prompt_code_note"] = paper1_extract(c["system"], c["class"], c["method"])
        norm = lambda t: re.sub(r"\s+", " ", clean_javadoc(t)).strip()
        if not c["prompt_code"]:
            c["p1_check"] = "FAILED"
            print(f"  ! {c['id']}: Paper 1 extraction failed ({c['prompt_code_note']}); using the source extraction")
        elif norm(c["prompt_code"]) == norm(c["original_raw"]):
            c["p1_check"] = "same"
        elif norm(c["original_raw"]) in norm(c["prompt_code"]):
            c["p1_check"] = "contains+%d" % (len(norm(c["prompt_code"])) - len(norm(c["original_raw"])))
        else:
            c["p1_check"] = "MISMATCH"
    spare = [c for c in cases if c["set"] == "spare"]
    for c in spare[:3]:
        c["set"] = "pilot"
    jsave(cases_path(), {"cases": cases, "norm_constants": consts, "model": MODEL, "temperature": TEMPERATURE})
    print(f"main: {sum(c['set']=='main' for c in cases)} (published {sum(c['set']=='main' and c['origin']=='published' for c in cases)}, extended {sum(c.get('origin')=='extended' for c in cases)})   pilot: {sum(c['set']=='pilot' for c in cases)}   "
          f"spare (unused): {sum(c['set']=='spare' for c in cases)}")
    for s, k in consts.items():
        print(f"  norm {s:11s} SR[{k['SRmin']:.2f},{k['SRmax']:.2f}] CC[{k['CCmin']:.0f},{k['CCmax']:.0f}] "
              f"fit error {k['fit_max_error']:.1e}")
    print(f"\n{'case':52s} {'set':5s} {'tokA':>6s} {'tokB':>6s} {'ctx':>5s} {'paper1-text':>12s}  notes")
    for c in cases:
        ta = TOK(SYSTEM_PROMPT + user_prompt("A", c))
        tb = TOK(SYSTEM_PROMPT + user_prompt("B", c))
        c["tok_A"], c["tok_B"] = ta, tb
        print(f"{c['id'][:52]:52s} {c['set']:5s} {ta:6d} {tb:6d} {TOK(c['context']):5d} {c.get('p1_check',''):>12s}  {'; '.join(c['context_notes'])}")
    jsave(cases_path(), {"cases": cases, "norm_constants": consts, "model": MODEL, "temperature": TEMPERATURE})
    from collections import Counter
    print("\nPaper 1 method text vs. source method:", dict(Counter(c.get("p1_check", "").split("+")[0] for c in cases)))
    print(f"\nSaved {cases_path()}. Inspect the context of one case with:  python3 ablation.py show <case_id>")

def code_loc(code):
    """Non-blank, non-comment lines, comparable to CK's method LOC."""
    clean = re.sub(r"/\*.*?\*/", "", code, flags=re.S)
    return sum(1 for l in clean.splitlines() if l.strip() and not l.strip().startswith("//"))

def typed_extract(src, name, types, expected_loc=None):
    """Like retro_gate.extract_method, but chooses among all declarations of `name` with the right arity:
    first by parameter types (simple names, generics dropped), then by closeness to the expected LOC.
    Returns (method_text, note)."""
    simple = lambda t: re.sub(r"<.*>", "", t).split(".")[-1].split("$")[-1].replace(" ", "").replace("...", "[]")
    want = [simple(t) for t in types]
    def blank(m): return "".join(ch if ch == "\n" else " " for ch in m.group(0))
    clean = re.sub(r'"(?:\\.|[^"\\\n])*"|\'(?:\\.|[^\'\\])\'|/\*.*?\*/|//[^\n]*', blank, src, flags=re.S)
    cands = []
    for m in re.finditer(r"\b" + re.escape(name) + r"\s*\(([^)]*)\)\s*(?:throws [\w., ]+)?\s*\{", clean):
        ps = R.param_types(m.group(1)) if m.group(1).strip() else []
        if len(ps) != len(types): continue
        i, depth = m.end(), 1
        while i < len(clean) and depth:
            depth += {"{": 1, "}": -1}.get(clean[i], 0); i += 1
        start = src.rfind("\n", 0, m.start()) + 1
        text = src[start:i]
        cands.append(([simple(p) for p in ps] == want, text))
    if not cands: return None, "not found"
    typed = [t for ok, t in cands if ok]
    pool, note = (typed, "types matched") if typed else ([t for _, t in cands], "types NOT matched, arity only")
    if expected_loc and len(pool) > 1:
        pool = sorted(pool, key=lambda t: abs(code_loc(t) - expected_loc))
        note += f", {len(pool)} candidates, closest LOC chosen"
    return pool[0], note

def check_selection_rule(full, top):
    """Verify the Paper 1 selection rule (Section 5.3): within each system, Re-engineer methods ranked by SQ
    ascending, top 20."""
    ok = True
    for system in sorted({r["system"] for r in top.values()}):
        pub = {(r["class"], r["method"]) for r in top.values() if r["system"] == system}
        reng = sorted([r for r in full if r["system"] == system and r["decision"] == "Re-engineer"],
                      key=lambda r: (float(r["SQ"]), -float(r["BV"])))
        topk = {(r["class"], r["method"]) for r in reng[:len(pub)]}
        agree = len(pub & topk)
        print(f"  selection rule {system:11s}: {agree}/{len(pub)} published methods are the {len(pub)} lowest-SQ Re-engineer methods")
        ok &= agree == len(pub)
    return ok

def extend_cases(a, P, top, existing):
    """Next-ranked Re-engineer methods by ascending SQ (same rule as Paper 1) in Ant and JFreeChart that have a dedicated
    JUnit test class, until `extra_per_system` per system or `max_rank` ranks have been examined."""
    from retro_gate import ck_name_and_types
    full_path = os.path.join(os.path.expanduser(a.thesis), "spoon-analysis", "full_assessment_CORRECTED_ALL_SYSTEMS.csv")
    full = list(csv.DictReader(open(full_path, encoding="utf-8")))
    print(f"\nExtension from {full_path} ({len(full)} methods)")
    if not check_selection_rule(full, top):
        print("  ! the published 80 do not follow 'lowest SQ within Re-engineer'; extension stopped, send me this output.")
        return []
    os.makedirs(OUT, exist_ok=True)
    for system in ("Ant", "JFreeChart"):   # the recovered normalization constants against the full file
        rows = [r for r in full if r["system"] == system]
        sr = [float(r["SR"]) for r in rows]; cc = [float(r["cc"]) for r in rows]
        print(f"  full-file range {system:11s}: SR [{min(sr):.2f}, {max(sr):.2f}]  CC [{min(cc):.0f}, {max(cc):.0f}]")
    have = {(c["system"], c["class"], c["method"]) for c in existing}
    ids = {c["id"] for c in existing}
    tests = {s: L.all_test_files(os.path.join(P[s]["root"], P[s]["tests"])) for s in ("Ant", "JFreeChart")}
    new, log = [], []
    for system in ("Ant", "JFreeChart"):
        reng = sorted([r for r in full if r["system"] == system and r["decision"] == "Re-engineer"],
                      key=lambda r: (float(r["SQ"]), -float(r["BV"])))
        taken = 0
        for rank, r in enumerate(reng[:a.max_rank], 1):
            if taken >= a.extra_per_system: break
            key = (system, r["class"], r["method"])
            if key in have: continue
            name, types = ck_name_and_types(r["method"])
            why, orig = None, None
            links = L.test_links(r["class"], name, tests[system])
            if not any(t == "Direct" for t, _ in links): why = "no dedicated test class"
            elif not os.path.exists(r["file"]): why = "source file missing"
            else:
                exp = float(r["loc"]) if r.get("loc") else None
                orig, xnote = typed_extract(R.read(r["file"]), name, types, exp)
                if not orig: why = "method not located in source"
                elif not xnote.startswith("types matched"): why = "parameter types could not be matched"
                elif exp and not (0.5 <= code_loc(orig) / max(1, exp) <= 2.0):
                    why = f"extracted LOC {code_loc(orig)} differs from CK LOC {exp:.0f}"
            log.append({"system": system, "rank": rank, "class": r["class"], "method": r["method"],
                        "BV": r["BV"], "SQ": r["SQ"], "ck_loc": r.get("loc", ""),
                        "extracted_loc": code_loc(orig) if (not why or why.startswith("extracted LOC")) and orig else "",
                        "included": why is None, "reason": why or ""})
            if why: continue
            c = {"system": system, "class": r["class"], "method": r["method"], "name": name, "arity": len(types),
                 "file": r["file"], "direct": True}
            ctx, notes = build_context(c)
            cid = re.sub(r"[^\w.-]", "_", f"{system}_{r['class'].split('.')[-1]}_{name}_{len(types)}")
            while cid in ids: cid += "_b"
            ids.add(cid)
            new.append({
                "id": cid,
                "system": system, "class": r["class"], "method": r["method"], "name": name, "arity": len(types),
                "file": r["file"], "set": "main", "origin": "extended", "bv_rank": rank,
                "published_structural": None, "published_dsq": None, "published_code_path": None,
                "cc": r["cc"], "cbo": r["cbo"], "mi": r["mi"], "sq_pre": float(r["SQ"]),
                "original": clean_javadoc(orig), "original_raw": orig,
                "java_level": JAVA_LEVEL[system], "context": ctx, "context_notes": notes})
            taken += 1
        print(f"  {system:11s}: {taken} added (ranks examined up to {min(a.max_rank, len(reng))})")
    with open(os.path.join(OUT, "extension_log.csv"), "w", newline="") as f:
        w = csv.DictWriter(f, fieldnames=list(log[0])); w.writeheader(); w.writerows(log)
    print(f"  every examined method and the reason for exclusion: {OUT}/extension_log.csv")
    return new

def load_cases(which):
    d = jload(cases_path())
    if not d: sys.exit("Run `python3 ablation.py prepare` first.")
    for c in d["cases"]:   # a crash between substitute and restore leaves a backup: restore it first
        b = c["file"] + ".ablation_backup"
        if os.path.exists(b):
            print(f"  ! restoring {c['file']} from an interrupted run"); restore(c, b)
    return [c for c in d["cases"] if c["set"] == which], d["norm_constants"]

PROMPT_TEXT = "corrected"

def prompt_text(c):
    """paper1: the method text exactly as the Paper 1 pipeline extracted it (truncated declarations included).
    corrected: the same text where it is correct, the method from the source where Paper 1's extraction
    was defective (p1_check MISMATCH or FAILED)."""
    if PROMPT_TEXT == "paper1" and c.get("prompt_code"):
        return c["prompt_code"]
    if c.get("p1_check", "").split("+")[0] in ("same", "contains") and c.get("prompt_code"):
        return c["prompt_code"]
    return c["original_raw"].strip("\n")

def user_prompt(cond, c):
    code = prompt_text(c)
    if cond == "A":
        return USER_A.format(cc=c["cc"], cbo=c["cbo"], mi=c["mi"], code=code)
    return USER_B.format(cc=c["cc"], cbo=c["cbo"], mi=c["mi"], code=code, java_level=c["java_level"],
                         class_name=c["class"].split(".")[-1], context=c["context"])

def cmd_show(a):
    d = jload(cases_path())
    c = next((x for x in d["cases"] if x["id"] == a.case_id), None)
    if not c: sys.exit("unknown case id")
    for cond in ("A", "B"):
        print(f"===== condition {cond} (C uses the B prompt) =====\n[SYSTEM]\n{SYSTEM_PROMPT}\n[USER]\n{user_prompt(cond, c)}\n")


# ───────────────────────────── compilation inside the project ─────────────────────────────
def substitute(case, code):
    """Replace the original method (with its annotations) in the source file. Returns (backup_path, ok)."""
    src = R.read(case["file"]); orig = case["original_raw"]
    start = src.find(orig)
    if start < 0: return None, False
    while True:
        pe = src.rfind("\n", 0, start); ps = src.rfind("\n", 0, pe) + 1
        if pe > 0 and src[ps:pe].strip().startswith("@"): start = ps
        else: break
    span = src[start:src.find(orig) + len(orig)]
    body, _ = unwrap_class(code)
    backup = case["file"] + ".ablation_backup"
    shutil.copy2(case["file"], backup)
    R.write(case["file"], src.replace(span, body.strip("\n"), 1))
    return backup, True

def restore(case, backup):
    """Restore the original content with a NEW timestamp, so an incremental build recompiles it and no
    class file of a substituted version survives into the next build."""
    if backup and os.path.exists(backup):
        shutil.copyfile(backup, case["file"]); os.utime(case["file"], None); os.remove(backup)

def compile_only(case, P, jdk, logpath):
    root = P[case["system"]]["root"]
    env = L.env_for(jdk, P["Ant"]["root"])
    code, out = L.sh(COMPILE_CMD[case["system"]], root, env, logpath, 900)
    ok = code == 0 and "BUILD FAILED" not in out and not re.search(r"\[javac\].*error:|Compile failed", out)
    return ok, out

def javac_errors(out, max_errors=15, max_chars=2000):
    lines = out.splitlines(); errs = []
    for i, l in enumerate(lines):
        if re.search(r"error:", l) and "[javac]" in l:
            msg = re.sub(r"^\s*\[javac\]\s*", "", l)
            msg = re.sub(r"^.*/([\w$]+\.java):", r"\1:", msg)
            extra = [re.sub(r"^\s*\[javac\]\s?", "", x) for x in lines[i + 1:i + 4]
                     if "[javac]" in x and "error:" not in x and not re.search(r"\d+ errors?$", x)]
            errs.append("\n".join([msg] + extra))
            if len(errs) >= max_errors: break
    text = "\n".join(errs)
    return text[:max_chars] if text else out[-max_chars:]

def language_level(out):
    return bool(re.search(r"not supported in -source|use -source \d+ or higher", out))


# ───────────────────────────── run: model calls + acceptance loop ─────────────────────────────
def call(messages, key, tries=5):
    """Transient errors (rate limit without quota problem, 5xx, network) are retried with backoff
    and logged; the retry does not count as an attempt of the acceptance loop."""
    for k in range(tries):
        try:
            return R.call_openai(messages, MODEL, TEMPERATURE, 0, key)
        except urllib.error.HTTPError as e:
            err = e.read().decode(errors="replace")
            transient = (e.code == 429 and "quota" not in err and "credits" not in err) or e.code >= 500
            if not transient or k == tries - 1:
                raise urllib.error.HTTPError(e.url, e.code, err, e.headers, None)
            print(f"    transient HTTP {e.code}, retry {k+1} in {20*(k+1)}s", flush=True)
            R.write(os.path.join(OUT, "transient_errors.log"),
                    (R.read(os.path.join(OUT, "transient_errors.log")) if os.path.exists(os.path.join(OUT, "transient_errors.log")) else "")
                    + f"{R.now()} HTTP {e.code} {err[:200]}\n")
            time.sleep(20 * (k + 1))
        except (urllib.error.URLError, TimeoutError) as e:
            if k == tries - 1: raise
            print(f"    network error {e!r}, retry {k+1}", flush=True); time.sleep(20 * (k + 1))

def cmd_run(a):
    key = os.environ.get("OPENAI_API_KEY")
    if not key: sys.exit("Set OPENAI_API_KEY first (export OPENAI_API_KEY=...).")
    P = L.paths(a.thesis)
    cases, consts = load_cases(a.set)
    only = {x.strip() for x in a.only.split(",") if x.strip()}
    cases = [c for c in cases if not only or c["id"] in only or c["name"] in only]
    print(f"condition {a.cond}  set={a.set}  cases={len(cases)}  samples={a.samples}  model={MODEL}  T={TEMPERATURE}")
    calls = 0
    for c in cases:
        for s in range(1, a.samples + 1):
            sdir = os.path.join(OUT, a.set, a.cond, c["id"], f"s{s:02d}")
            if os.path.exists(os.path.join(sdir, "final.json")) and not a.force:
                continue
            base_user = user_prompt(a.cond, c)
            context = ""                      # Paper 1: retry text appended to the original prompt, single turn
            attempts = []
            for att in range(1, MAX_ATTEMPTS + 1):
                adir = os.path.join(sdir, f"att{att}")
                messages = [{"role": "system", "content": SYSTEM_PROMPT},
                            {"role": "user", "content": base_user + context}]
                try:
                    body, data, secs = call(messages, key); calls += 1
                except urllib.error.HTTPError as e:
                    err = str(e.msg)
                    R.write(os.path.join(adir, "error.txt"), f"HTTP {e.code}\n{err}")
                    if e.code in (401, 403, 429) or "credits" in err or "quota" in err:
                        sys.exit(f"API stopped: HTTP {e.code}: {err[:300]}")
                    attempts.append({"att": att, "error": f"HTTP {e.code}",
                                     "context_exceeded": "context_length" in err})
                    break
                except Exception as e:
                    R.write(os.path.join(adir, "error.txt"), repr(e))
                    attempts.append({"att": att, "error": repr(e)[:200]}); break
                R.write(os.path.join(adir, "request.json"), json.dumps(body, indent=1, ensure_ascii=False))
                R.write(os.path.join(adir, "response.json"), json.dumps(data, indent=1, ensure_ascii=False))
                content = data["choices"][0]["message"]["content"] or ""
                code = paper1_code(content)
                R.write(os.path.join(adir, "code.java"), code)
                u = data.get("usage", {})
                rec = {"att": att, "model_returned": data.get("model"), "finish_reason": data["choices"][0].get("finish_reason"),
                       "prompt_tokens": u.get("prompt_tokens"), "completion_tokens": u.get("completion_tokens"),
                       "seconds": secs, "timestamp_utc": R.now(), "request_sha": sha(json.dumps(body)),
                       "metric": METRIC, "prompt_text": PROMPT_TEXT}
                dsq, m = delta_sq(code, c, consts, a)
                rec["dsq"] = dsq; rec["metrics"] = m
                new_context = context
                if m is None:                  # Paper 1: CK failed -> retry without feedback
                    rec["stage_failed"] = "metrics"
                elif a.cond in ("A", "B"):
                    rec["stage_failed"] = None if dsq >= DSQ_MIN else "dSQ"
                    if rec["stage_failed"]: new_context = retry_context_dsq(m, code)
                else:
                    v, reasons, _ = R.completeness_gate(unwrap_class(code)[0], c["original_raw"], c["name"], R.read(c["file"]))
                    rec["gate"] = v; rec["gate_reasons"] = reasons
                    if v == "FAIL":
                        rec["stage_failed"] = "completeness"
                        new_context = retry_context_stage("completeness", "\n".join("- " + x for x in reasons), code)
                    else:
                        backup, ok = substitute(c, code)
                        try:
                            comp, out = compile_only(c, P, a.jdk, os.path.join(adir, "compile.log")) if ok else (False, "")
                        finally:
                            restore(c, backup)
                        rec["compiles"] = comp
                        if not comp:
                            rec["stage_failed"] = "compilation"
                            new_context = retry_context_stage("compilation", javac_errors(out), code)
                        elif dsq < DSQ_MIN:
                            rec["stage_failed"] = "dSQ"
                            new_context = retry_context_dsq(m, code)
                        else:
                            rec["stage_failed"] = None
                rec["retry_context"] = new_context if rec["stage_failed"] else None
                R.write(os.path.join(adir, "meta.json"), json.dumps(rec, indent=1, ensure_ascii=False))
                attempts.append(rec)
                print(f"  {a.cond} {c['id'][:44]:44s} s{s} att{att}: finish={rec['finish_reason']} "
                      f"tok={rec['prompt_tokens']}/{rec['completion_tokens']} dSQ={dsq if dsq is None else round(dsq,1)} "
                      f"-> {rec['stage_failed'] or 'ACCEPTED by loop'}", flush=True)
                if rec["stage_failed"] is None or att == MAX_ATTEMPTS:
                    break
                context = new_context
                time.sleep(a.sleep)
            jsave(os.path.join(sdir, "final.json"), {"case": c["id"], "cond": a.cond, "sample": s,
                                                       "final_att": pick_final(a.cond, attempts), "attempts": attempts})
            time.sleep(a.sleep)
    print(f"Done. {calls} model calls in this session.")

def pick_final(cond, attempts):
    """Paper 1 keeps the LAST attempt whose metrics were computed (final_result is overwritten each loop),
    or the attempt that passed. The same rule is used in every condition."""
    ok = [x for x in attempts if "error" not in x]
    if not ok: return None
    acc = [x for x in ok if x.get("stage_failed") is None]
    if acc: return acc[0]["att"]
    with_m = [x for x in ok if x.get("metrics")]
    return (with_m or ok)[-1]["att"]


# ───────────────────────────── evaluate final outputs ─────────────────────────────
def cmd_evaluate(a):
    P = L.paths(a.thesis)
    cases, consts = load_cases(a.set)
    byid = {c["id"]: c for c in cases}
    base_dir = os.path.join(OUT, "baselines")
    baselines = {}
    for system in sorted({c["system"] for c in cases}):
        bp = os.path.join(base_dir, f"{system}.json")
        if os.path.exists(bp) and not a.fresh_baseline:
            baselines[system] = jload(bp); continue
        print(f"== baseline {system} (unmodified) ...", flush=True)
        ok, total, failing, tail = L.run_suite(system, P, L.env_for(a.jdk, P["Ant"]["root"]),
                                               os.path.join(base_dir, f"logs_{system}"), a.timeout)
        if not ok or total == 0: sys.exit(f"baseline invalid for {system}: {tail[-500:]}")
        baselines[system] = {"total": total, "failing": failing}; jsave(bp, baselines[system])
    cache = jload(os.path.join(OUT, "eval_cache.json"), {})
    root = os.path.join(OUT, a.set, a.cond)
    finals = sorted(os.path.join(d, "final.json") for d, _, fs in os.walk(root) if "final.json" in fs)
    print(f"{len(finals)} final outputs under {root}")
    for fp in finals:
        fin = jload(fp)
        if "eval" in fin and not a.force: continue
        c = byid[fin["case"]]
        if fin["final_att"] is None:
            fin["eval"] = {"behavioral": "NO_OUTPUT"}; jsave(fp, fin); continue
        code = R.read(os.path.join(os.path.dirname(fp), f"att{fin['final_att']}", "code.java"))
        key = c["id"] + ":" + sha(code)
        if key in cache and not a.force:
            fin["eval"] = dict(cache[key], cached=True); jsave(fp, fin); continue
        v, reasons, diag = R.completeness_gate(unwrap_class(code)[0], c["original_raw"], c["name"], R.read(c["file"]))
        dsq, m = delta_sq(code, c, consts, a)
        backup, ok = substitute(c, code)
        logdir = os.path.join(os.path.dirname(fp), "eval_logs")
        try:
            built, total, failing, tail = (L.run_suite(c["system"], P, L.env_for(a.jdk, P["Ant"]["root"]), logdir, a.timeout)
                                           if ok else (False, 0, {}, "original method not located"))
        finally:
            restore(c, backup)
        base = baselines[c["system"]]
        if not built:
            comp_log = ""
            for f in ("compile.log", "test.log"):
                p = os.path.join(logdir, f)
                if os.path.exists(p): comp_log += R.read(p)
            ev = {"behavioral": "COMPILE_ERROR", "language_level": language_level(comp_log or tail),
                  "errors": javac_errors(comp_log or tail, 5, 800)}
        elif total < 0.9 * base["total"]:
            ev = {"behavioral": "INVALID_RUN", "tests": total}
        else:
            newly = lambda fl: {k: v2 for k, v2 in fl.items() if k not in base["failing"]
                                or v2[0] > base["failing"][k][0] or v2[1] > base["failing"][k][1]}
            worse = newly(failing); flaky = {}
            if worse:   # a regression counts only if the same test classes fail again in a second run
                backup, ok2 = substitute(c, code)
                try:
                    _, _, failing2, _ = L.run_suite(c["system"], P, L.env_for(a.jdk, P["Ant"]["root"]),
                                                    logdir + "_rerun", a.timeout)
                finally:
                    restore(c, backup)
                worse2 = newly(failing2)
                flaky = {k: v2 for k, v2 in worse.items() if k not in worse2}
                worse = {k: v2 for k, v2 in worse.items() if k in worse2}
            ev = {"behavioral": "FAIL" if worse else "PASS", "new_or_worse": worse, "flaky": flaky, "tests": total}
        dq = lambda k: (m or {}).get(k)
        ev.update({"gate": v, "gate_reasons": reasons, "balanced": diag["diag_balanced"],
                   "dsq_as_run": dq("dsq_as_run"), "dsq_per_system": dq("dsq_per_system"),
                   "structural_as_run": "PASS" if (dq("dsq_as_run") or -1) >= DSQ_MIN else "FAIL",
                   "structural_per_system": "PASS" if (dq("dsq_per_system") or -1) >= DSQ_MIN else "FAIL",
                   "acceptable": ev["behavioral"] == "PASS"})
        cache[key] = ev; jsave(os.path.join(OUT, "eval_cache.json"), cache)
        fin["eval"] = ev; jsave(fp, fin)
        print(f"  {a.cond} {c['id'][:44]:44s} s{fin['sample']}: {ev['behavioral']:13s} gate={v} dSQ({METRIC})={dsq if dsq is None else round(dsq,1)}", flush=True)
    print("Done.")


# ───────────────────────────── summary ─────────────────────────────
def cmd_summary(a):
    rows = []
    for cond in ("A", "B", "C"):
        root = os.path.join(OUT, a.set, cond)
        for d, _, fs in os.walk(root):
            if "final.json" not in fs: continue
            fin = jload(os.path.join(d, "final.json")); ev = fin.get("eval")
            if not ev: continue
            atts = fin["attempts"]
            rows.append({"cond": cond, "case": fin["case"], "sample": fin["sample"],
                         "attempts": len(atts), "final_att": fin["final_att"],
                         "prompt_tokens": sum(x.get("prompt_tokens") or 0 for x in atts),
                         "completion_tokens": sum(x.get("completion_tokens") or 0 for x in atts),
                         "finish_length": any(x.get("finish_reason") == "length" for x in atts),
                         "gate": ev.get("gate"), "behavioral": ev["behavioral"],
                         "compiles": ev["behavioral"] in ("PASS", "FAIL"),
                         "acceptable": int(bool(ev.get("acceptable"))),
                         "language_level": int(bool(ev.get("language_level"))),
                         "dsq_as_run": ev.get("dsq_as_run"), "dsq_per_system": ev.get("dsq_per_system"),
                         "structural_as_run": ev.get("structural_as_run"),
                         "structural_per_system": ev.get("structural_per_system")})
    if not rows: sys.exit("nothing evaluated yet")
    out = os.path.join(OUT, f"long_{a.set}.csv")
    with open(out, "w", newline="") as f:
        w = csv.DictWriter(f, fieldnames=list(rows[0])); w.writeheader(); w.writerows(rows)
    print(f"{'cond':4s} {'n':>4s} {'compile':>16s} {'acceptable':>20s} {'FSSR as_run':>16s} {'FSSR per_sys':>16s} {'med dSQ acc':>11s} {'lang-lvl':>8s} {'tokens':>9s}")
    for cond in ("A", "B", "C"):
        R_ = [r for r in rows if r["cond"] == cond]
        if not R_: continue
        n = len(R_); k_c = sum(r["compiles"] for r in R_); k_a = sum(r["acceptable"] for r in R_)
        sp = [r for r in R_ if r["structural_as_run"] == "PASS"]; bad = [r for r in sp if not r["acceptable"]]
        sp2 = [r for r in R_ if r["structural_per_system"] == "PASS"]; bad2 = [r for r in sp2 if not r["acceptable"]]
        dq = sorted(r["dsq_" + METRIC] for r in R_ if r["acceptable"] and r["dsq_" + METRIC] is not None)
        med = dq[len(dq)//2] if dq else float("nan")
        ci = lambda k, m: "%5.1f%% [%4.1f-%4.1f]" % ((100*k/m,) + tuple(100*x for x in wilson(k, m))) if m else "-"
        print(f"{cond:4s} {n:4d} {ci(k_c,n):>16s} {ci(k_a,n):>20s} {ci(len(bad),len(sp)):>16s} {ci(len(bad2),len(sp2)):>16s} {med:11.1f} "
              f"{sum(r['language_level'] for r in R_):8d} {sum(r['prompt_tokens']+r['completion_tokens'] for r in R_):9d}")
    print(f"\nLong format (one row per final output) for the mixed-effects analysis: {out}")


# ───────────────────────────── sqcheck + check ─────────────────────────────
def cmd_sqcheck(a):
    """Recomputes dSQ for the PUBLISHED outputs with the reproduced Paper 1 pipeline. `as_run` must match
    pipeline_run_log_v2.csv; `per_system` shows the same outputs under per-system normalisation."""
    d = jload(cases_path())
    if not d: sys.exit("Run prepare first.")
    consts = d["norm_constants"]
    print(f"{'case':52s} {'published':>9s} {'as_run':>8s} {'per_sys':>8s}  CC  WMC CBO LOC")
    match = n = pass_pub = pass_run = pass_sys = 0
    vals = []   # (set, published, as_run, per_system) for the means printed at the end
    for c in d["cases"]:
        if not c.get("published_code_path") or not os.path.exists(c["published_code_path"]): continue
        _, m = delta_sq(R.read(c["published_code_path"]), c, consts, a)
        if m is None:
            print(f"{c['id'][:52]:52s} {c['published_dsq']:9.2f}   CK failed"); continue
        n += 1; match += abs(m["dsq_as_run"] - c["published_dsq"]) < 0.01
        pass_pub += c["published_dsq"] >= DSQ_MIN; pass_run += m["dsq_as_run"] >= DSQ_MIN; pass_sys += m["dsq_per_system"] >= DSQ_MIN
        vals.append((c["set"], c["published_dsq"], m["dsq_as_run"], m["dsq_per_system"]))
        print(f"{c['id'][:52]:52s} {c['published_dsq']:9.2f} {m['dsq_as_run']:8.2f} {m['dsq_per_system']:8.2f} "
              f"{m['cc']:3d} {m['wmc']:4.0f} {m['cbo']:3.0f} {m['loc']:3.0f}")
    print(f"\nas_run reproduces the published dSQ (within 0.01): {match}/{n}")
    print(f"dSQ >= 5:  published {pass_pub}/{n}   as_run {pass_run}/{n}   per_system {pass_sys}/{n}")
    for label, sel in (("all outputs with CK metrics", vals), ("Part I sample (set main, 30)", [v for v in vals if v[0] == "main"]),
                       ("outputs with published dSQ >= 5", [v for v in vals if v[1] >= DSQ_MIN])):
        if sel:
            k_ = len(sel)
            print(f"mean dSQ, {label} (n={k_}): published {sum(v[1] for v in sel)/k_:.1f}   as_run {sum(v[2] for v in sel)/k_:.1f}"
                  f"   per_system {sum(v[3] for v in sel)/k_:.1f}   per_system >= 5: {sum(v[3] >= DSQ_MIN for v in sel)}/{k_}")
    k = consts["pooled"]
    print(f"pooled constants used for SQ_post by the published pipeline: SR [{k['SRmin']:.2f}, {k['SRmax']:.2f}]  "
          f"CC [{k['CCmin']:.0f}, {k['CCmax']:.0f}]")

def cmd_check(a):
    P = L.paths(a.thesis); ok = True
    def rep(label, good, extra=""):
        nonlocal ok; ok &= bool(good); print(f"  [{'ok' if good else 'XX'}] {label} {extra}")
    rep("OPENAI_API_KEY set", os.environ.get("OPENAI_API_KEY"))
    rep("JDK", os.path.exists(os.path.join(a.jdk, "bin", "javac")), a.jdk)
    rep("CK jar", os.path.exists(os.path.expanduser(a.ck_jar)), a.ck_jar)
    rep("pmd on PATH", shutil.which("pmd"))
    rep("PMD ruleset of Paper 1", os.path.exists(a.pmd_ruleset), a.pmd_ruleset)
    for sysn, pth in CK_METHOD_CSV.items():
        rep(f"CK method.csv {sysn} (Paper 1 extraction)", os.path.exists(os.path.expanduser(pth)), pth)
    rep("ant on PATH or in Ant bootstrap", shutil.which("ant") or os.path.exists(os.path.join(P["Ant"]["root"], "bootstrap/bin/ant")))
    for mod in ("javalang", "tiktoken", "numpy"):
        try: __import__(mod); rep(mod, True)
        except Exception: rep(mod, False, "-> pip3 install " + mod)
    rep("legacy_results/published40_tier1.json", os.path.exists("legacy_results/published40_tier1.json"))
    if a.compile:
        for system in ("Ant", "JFreeChart"):
            dummy = {"system": system}
            good, out = compile_only(dummy, P, a.jdk, os.path.join(OUT, "check", f"compile_{system}.log"))
            rep(f"{system} compiles unmodified with `{COMPILE_CMD[system]}`", good,
                "" if good else "-> see " + os.path.join(OUT, "check", f"compile_{system}.log"))
    print("\nAll checks passed." if ok else "\nFix the items marked XX before continuing.")


def main():
    global OUT
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("--thesis", default="~/Desktop/Thesis")
    p.add_argument("--ck-jar", default=next((x for x in ("~/Desktop/Thesis/spoon-analysis/ck.jar",
                                                         "~/Desktop/Thesis/ArgoUMLex/raw/ck.jar")
                                              if os.path.exists(os.path.expanduser(x))),
                                             "~/Desktop/Thesis/spoon-analysis/ck.jar"))
    p.add_argument("--pmd-ruleset", default="~/Desktop/Thesis/spoon-analysis/cc_full_ruleset.xml")
    p.add_argument("--metric", default="as_run", choices=["as_run", "per_system"],
                   help="dSQ used inside the acceptance loops (both are always recorded)")
    p.add_argument("--prompt-text", default="corrected", choices=["corrected", "paper1"],
                   help="method text in the prompt: Paper 1's extraction as is, or corrected where it was defective")
    p.add_argument("--jdk", default="/Library/Java/JavaVirtualMachines/temurin-8.jdk/Contents/Home")
    s = p.add_subparsers(dest="cmd", required=True)
    c = s.add_parser("check"); c.add_argument("--compile", action="store_true")
    pr = s.add_parser("prepare")
    pr.add_argument("--extra-per-system", type=int, default=0,
                    help="add up to N next-ranked Re-engineer methods with a dedicated test class per system")
    pr.add_argument("--max-rank", type=int, default=200, help="examine at most this many ranks per system")
    sh = s.add_parser("show"); sh.add_argument("case_id")
    s.add_parser("sqcheck")
    r = s.add_parser("run")
    r.add_argument("--cond", required=True, choices=["A", "B", "C"])
    r.add_argument("--set", default="pilot", choices=["pilot", "main"])
    r.add_argument("--samples", type=int, default=1)
    r.add_argument("--only", default="")
    r.add_argument("--sleep", type=float, default=1.0)
    r.add_argument("--force", action="store_true")
    e = s.add_parser("evaluate")
    e.add_argument("--cond", required=True, choices=["A", "B", "C"])
    e.add_argument("--set", default="pilot", choices=["pilot", "main"])
    e.add_argument("--timeout", type=int, default=3600)
    e.add_argument("--force", action="store_true")
    e.add_argument("--fresh-baseline", action="store_true")
    sm = s.add_parser("summary"); sm.add_argument("--set", default="pilot", choices=["pilot", "main"])
    a = p.parse_args()
    global METRIC
    a.ck_jar = os.path.expanduser(a.ck_jar); a.pmd_ruleset = os.path.expanduser(a.pmd_ruleset)
    METRIC = a.metric
    global PROMPT_TEXT; PROMPT_TEXT = a.prompt_text
    {"check": cmd_check, "prepare": cmd_prepare, "show": cmd_show, "sqcheck": cmd_sqcheck, "run": cmd_run,
     "evaluate": cmd_evaluate, "summary": cmd_summary}[a.cmd](a)

if __name__ == "__main__":
    main()
