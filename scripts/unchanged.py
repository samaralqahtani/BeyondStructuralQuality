"""Unchanged outputs: final outputs judged acceptable that are identical to the original method
(ignoring whitespace and comments). Recomputes the stopping-rule verdicts with such outputs counted
as unacceptable (no refactoring), and re-tests the affected comparisons.
An undecided method (the remaining samples no longer end in two agreeing verdicts) is reported as a bound,
unless it was completed by complete_stops.py (further samples under the same frozen plan, in <run>_completion/)."""
import json, os, re, sys, csv
from math import comb
ROOT = sys.argv[1] if len(sys.argv) > 1 else 'runs'
def norm(c):
    c = re.sub(r'/\*.*?\*/', '', c, flags=re.S); c = re.sub(r'//[^\n]*', '', c); return re.sub(r'\s+', '', c)
def stop(seq):
    for i in range(1, len(seq)):
        if seq[i] == seq[i - 1]: return seq[i]
    return None
def mcnemar(b, c):
    n = b + c; k = min(b, c)
    return min(1.0, 2 * sum(comb(n, i) for i in range(k + 1)) / 2 ** n) if n else 1.0
RUNS = {'ablation_adaptive': 'gpt-4-0613/Qualitas', 'ablation_adaptive_4o': 'gpt-4o/Qualitas', 'ablation_adaptive_5': 'gpt-5.6-sol/Qualitas',
        'ablation_adaptive_qwen': 'Qwen3-Coder/Qualitas', 'ai4rse_4o': 'gpt-4o/AI4RSE', 'ai4rse_5': 'gpt-5.6-sol/AI4RSE',
        'ai4rse_qwen': 'Qwen3-Coder/AI4RSE', 'ablation_cs3fix_qwen': 'Qwen3-Coder/Qualitas CS3-Fixed',
        'ai4rse_cs3fix_qwen': 'Qwen3-Coder/AI4RSE CS3-Fixed', 'ai4rse_cs3met_qwen': 'Qwen3-Coder/AI4RSE CS3-Metrics'}
V = {}; rows = []
for r, label in RUNS.items():
    cases = {c['id']: c for c in json.load(open(f'{ROOT}/{r}/cases.json'))['cases']}
    for s in 'ABC':
        base = f'{ROOT}/{r}/main/{s}'
        if not os.path.isdir(base): continue
        off = {}; new = {}; completed = 0; ident = 0; ident_loop = 0; meth = set(); pass_samples = 0
        for m in sorted(os.listdir(base)):
            orig = norm(cases[m]['original']); seq0 = []; seq1 = []
            for smp in sorted(os.listdir(f'{base}/{m}'), key=lambda x: int(x[1:])):
                f = json.load(open(f'{base}/{m}/{smp}/final.json'))
                if 'eval' not in f: continue
                ok = f['eval'].get('behavioral') == 'PASS'; same = False
                if ok and f['final_att'] is not None:
                    p = f'{base}/{m}/{smp}/att{f["final_att"]}/code.java'
                    same = os.path.exists(p) and norm(open(p).read()) == orig
                if ok: pass_samples += 1
                if same:
                    ident += 1; meth.add(m)
                    att = [x for x in f['attempts'] if x.get('att') == f['final_att']]
                    ident_loop += bool(att) and att[0].get('stage_failed') is None
                seq0.append(int(ok)); seq1.append(int(ok and not same))
            comp = f'{ROOT}/{r}_completion/main/{s}/{m}'   # pairs completed by complete_stops.py (if run)
            if stop(seq1) is None and os.path.isdir(comp):
                seq1 = []; completed += 1
                for smp in sorted(os.listdir(comp), key=lambda x: int(x[1:])):
                    f = json.load(open(f'{comp}/{smp}/final.json'))
                    if 'eval' not in f: continue
                    ok = f['eval'].get('behavioral') == 'PASS'; same = False
                    if ok and f['final_att'] is not None:
                        p = f'{comp}/{smp}/att{f["final_att"]}/code.java'
                        same = os.path.exists(p) and norm(open(p).read()) == orig
                    seq1.append(int(ok and not same))
            off[m] = stop(seq0); new[m] = stop(seq1)
        V[(r, s)] = (off, new)
        dec = sum(v == 1 for v in new.values()); und = sum(v is None for v in new.values())
        rows.append(dict(run=label, strategy='CS' + str('ABC'.index(s) + 1), methods=len(off), acceptable_samples=pass_samples,
                         unchanged_samples=ident, unchanged_loop_accepted=ident_loop, methods_with_unchanged=len(meth),
                         acceptable_reported=sum(off.values()), acceptable_excl_low=dec, acceptable_excl_high=dec + und, undecided=und, completed=completed))
os.makedirs('out', exist_ok=True)
with open('out/unchanged_by_run.csv', 'w', newline='') as fh:
    w = csv.DictWriter(fh, fieldnames=list(rows[0])); w.writeheader(); w.writerows(rows)
for x in rows: print(x)

def compare(a, b, label):
    """McNemar of run-strategy a vs b over shared methods, unchanged excluded; worst and best case for a."""
    oa, na = V[a]; ob, nb = V[b]; ms = sorted(set(na) & set(nb))
    out = {}
    for case, fill_a, fill_b in (('reported', None, None), ('worst_for_first', 0, 1), ('best_for_first', 1, 0)):
        if case == 'reported':
            xa = [oa[m] for m in ms]; xb = [ob[m] for m in ms]
        else:
            xa = [fill_a if na[m] is None else na[m] for m in ms]; xb = [fill_b if nb[m] is None else nb[m] for m in ms]
        bb = sum(x == 1 and y == 0 for x, y in zip(xa, xb)); cc = sum(x == 0 and y == 1 for x, y in zip(xa, xb))
        out[case] = (sum(xa), sum(xb), bb, cc, mcnemar(bb, cc))
    print(f'\n{label}  (n={len(ms)})')
    for k, (sa, sb, bb, cc, p) in out.items(): print(f'  {k:16s} first {sa:3d}  second {sb:3d}  only first {bb:2d}  only second {cc:2d}  p={p:.4g}')
    return out
Q, Q5, Q4, Q40 = 'ablation_adaptive_qwen', 'ablation_adaptive_5', 'ablation_adaptive_4o', 'ablation_adaptive'
A, A5, A4 = 'ai4rse_qwen', 'ai4rse_5', 'ai4rse_4o'
res = {}
for s in 'ABC':
    res[f'Qwen vs gpt-5.6 Qualitas CS{"ABC".index(s)+1}'] = compare((Q, s), (Q5, s), f'Qwen vs gpt-5.6-sol, Qualitas, CS{"ABC".index(s)+1}')
    res[f'Qwen vs gpt-5.6 AI4RSE CS{"ABC".index(s)+1}'] = compare((A, s), (A5, s), f'Qwen vs gpt-5.6-sol, AI4RSE, CS{"ABC".index(s)+1}')
    res[f'Qwen vs gpt-4o Qualitas CS{"ABC".index(s)+1}'] = compare((Q, s), (Q4, s), f'Qwen vs gpt-4o, Qualitas, CS{"ABC".index(s)+1}')
    res[f'Qwen vs gpt-4o AI4RSE CS{"ABC".index(s)+1}'] = compare((A, s), (A4, s), f'Qwen vs gpt-4o, AI4RSE, CS{"ABC".index(s)+1}')
    res[f'Qwen vs gpt-4-0613 Qualitas CS{"ABC".index(s)+1}'] = compare((Q, s), (Q40, s), f'Qwen vs gpt-4-0613, Qualitas, CS{"ABC".index(s)+1}')
for r, nm in ((Q, 'Qualitas'), (A, 'AI4RSE')):
    res[f'Qwen CS3 vs CS1 {nm}'] = compare((r, 'C'), (r, 'A'), f'Qwen CS3 vs CS1, {nm}')
    res[f'Qwen CS3 vs CS2 {nm}'] = compare((r, 'C'), (r, 'B'), f'Qwen CS3 vs CS2, {nm}')
    res[f'Qwen CS2 vs CS1 {nm}'] = compare((r, 'B'), (r, 'A'), f'Qwen CS2 vs CS1, {nm}')
res['CS3-Fixed vs CS3 Qualitas'] = compare(('ablation_cs3fix_qwen', 'C'), (Q, 'C'), 'Ablation: CS3-Fixed vs CS3, Qualitas')
res['CS3-Fixed vs CS3 AI4RSE'] = compare(('ai4rse_cs3fix_qwen', 'C'), (A, 'C'), 'Ablation: CS3-Fixed vs CS3, AI4RSE')
res['CS3-Fixed vs CS3-Metrics AI4RSE'] = compare(('ai4rse_cs3fix_qwen', 'C'), ('ai4rse_cs3met_qwen', 'C'), 'Ablation: CS3-Fixed vs CS3-Metrics, AI4RSE')
json.dump({k: {kk: list(vv) for kk, vv in v.items()} for k, v in res.items()}, open('out/unchanged_tests.json', 'w'), indent=1)

# ---------- Holm-adjusted families as in the paper ----------
def holm(ps):
    o = sorted(range(len(ps)), key=lambda i: ps[i]); adj = [0] * len(ps); run = 0
    for rank, i in enumerate(o):
        run = max(run, min(1, (len(ps) - rank) * ps[i])); adj[i] = run
    return adj
def verdicts(key, case, fill):
    off, new = V[key]
    if case == 'reported': return off
    return {m: (fill if v is None else v) for m, v in new.items()}
def pair_p(a, b, case, fa, fb):
    xa = verdicts(a, case, fa); xb = verdicts(b, case, fb); ms = sorted(set(xa) & set(xb))
    bb = sum(xa[m] == 1 and xb[m] == 0 for m in ms); cc = sum(xa[m] == 0 and xb[m] == 1 for m in ms)
    return mcnemar(bb, cc)
QWEN = {Q, A, 'ablation_cs3fix_qwen', 'ai4rse_cs3fix_qwen', 'ai4rse_cs3met_qwen'}
print('\n=== Holm-adjusted (paper families) ===')
fams = []
for s in 'ABC':
    for corpus, runs in (('Qualitas', [Q40, Q4, Q5, Q]), ('AI4RSE', [A4, A5, A])):
        pairs = [(runs[i], runs[j]) for i in range(len(runs)) for j in range(i + 1, len(runs))]
        fams.append((f'models {corpus} CS{"ABC".index(s)+1}', [((x, s), (y, s)) for x, y in pairs]))
for r in (Q, A):
    fams.append((f'strategies {r}', [((r, 'A'), (r, 'B')), ((r, 'A'), (r, 'C')), ((r, 'B'), (r, 'C'))]))
for name, pairs in fams:
    for case in ('reported', 'worst_qwen', 'best_qwen'):
        ps = []
        for a, b in pairs:
            if case == 'reported': ps.append(pair_p(a, b, 'reported', None, None)); continue
            # worst for Qwen: Qwen undecided -> 0 ; other undecided -> 1 (other models have none except gpt-5.6 AI4RSE)
            qa = a[0] in QWEN; qb = b[0] in QWEN
            if a[0] == b[0]:  # within-Qwen strategies: worst for CS3 superiority = CS3 undecided 0, others 1
                fa = 0 if (case == 'worst_qwen') == (a[1] == 'C') else 1
                fb = 0 if (case == 'worst_qwen') == (b[1] == 'C') else 1
                if 'C' not in (a[1], b[1]): fa = fb = 0
            else:
                fa = (0 if case == 'worst_qwen' else 1) if qa else (1 if case == 'worst_qwen' else 0)
                fb = (0 if case == 'worst_qwen' else 1) if qb else (1 if case == 'worst_qwen' else 0)
            ps.append(pair_p(a, b, 'x', fa, fb))
        adj = holm(ps)
        sel = [(RUNS[a[0]].split('/')[0] + ' ' + 'CS' + str('ABC'.index(a[1]) + 1), RUNS[b[0]].split('/')[0] + ' ' + 'CS' + str('ABC'.index(b[1]) + 1), round(p, 4))
               for (a, b), p in zip(pairs, adj) if Q in (a[0], b[0]) or A in (a[0], b[0])]
        print(name, case, sel)
