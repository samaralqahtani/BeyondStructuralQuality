# BeyondStructuralQuality

Replication package of the article *Beyond Structural Quality: Reliability and Cost of Acceptance Decisions in
LLM-Assisted Legacy Java Modernization* by S. Alqahtani and A. Ghoneim (submitted to IEEE Access).

## Contents
- `scripts/`: the generation loop (ablation.py, adaptive.py), model-specific runners, the evaluation, and all analysis scripts.
- `runs/<run>/`: per run, `plan.json` (frozen and hashed before the run), `stops_main.csv` (stopping-rule log),
  `adaptive_long_main.csv` (one row per sample), `cases.json`, and `main/<strategy>/<method>/sNN/` with every attempt
  (request, response, extracted code, metrics, gate result) and `final.json` (final output and its evaluation).
  Strategy folders: A = CS1, B = CS2, C = CS3.
- `analysis/`: outputs of analyze_models.py, compile_errors.py, extra_checks.py, and cs3x_compare.py.
- `retrospective_reverification/`: the re-check of the stored outputs of the published framework (Section I of the paper):
  `legacy_results/` (Ant and JFreeChart, legacy_rerun.py), `recompile_results.csv`, `recompile_all_results*.csv`, and
  `recompile_logs/` (AI4RSE, recompile_saved.py), and `retro_gate_results.csv` (retro_gate.py). Substituted project files are not included.

## Runs
- `ablation_adaptive`: gpt-4-0613, Qualitas (legacy corpus), CS1-CS3
- `ablation_adaptive_4o`: gpt-4o-2024-11-20, Qualitas, CS1-CS3
- `ablation_adaptive_5`: gpt-5.6-sol, Qualitas, CS1-CS3
- `ablation_adaptive_qwen`: Qwen3-Coder-480B-A35B-Instruct (OpenRouter, venice/fp8), Qualitas, CS1-CS3
- `ai4rse_4o`: gpt-4o-2024-11-20, AI4RSE (contemporary corpus), CS1-CS3
- `ai4rse_5`: gpt-5.6-sol, AI4RSE, CS1-CS3
- `ai4rse_qwen`: Qwen3-Coder, AI4RSE, CS1-CS3
- `ablation_cs3fix_qwen`: targeted ablation: CS3-Fixed (C4 corrected), Qwen3-Coder, Qualitas
- `ai4rse_cs3fix_qwen`: targeted ablation: CS3-Fixed, Qwen3-Coder, AI4RSE
- `ai4rse_cs3met_qwen`: targeted ablation: CS3-Metrics (metrics-only feedback), Qwen3-Coder, AI4RSE
- `ablation_adaptive_4o_pilot_v1`: pilot of the stopping rule (gpt-4o, 15 method-strategy pairs)

## Not included
- Source trees of Apache Ant, JFreeChart, and the four AI4RSE systems (obtain them from their public repositories at the versions in the paper).
- Baseline build logs of those projects, files over 20 MB, and API keys.

## Reproducing the tables
Inside a folder containing the runs: `QWEN_IN=0.35 QWEN_OUT=1.50 python3 analyze_models.py`,
`python3 compile_errors.py`, `python3 extra_checks.py`, `QWEN_IN=0.35 QWEN_OUT=1.50 python3 cs3x_compare.py`.
Re-running the generation needs the project trees, JDKs as in the paper, and an OpenAI or OpenRouter key in the environment.

## License
Code: MIT. Data: CC BY 4.0.

## Unchanged outputs (Section IV-F, Supplementary Section S3)

    python3 scripts/unchanged.py runs

Pairs left undecided when unchanged outputs count as unacceptable were completed with scripts/complete_stops.py under the plan runs/completion_plan.json (sha256 9950e63049bb68b490750f1f51f6fb011f0829ce38caa54be5340119697142a7), frozen before the further samples were drawn. The further samples are in runs/*_completion/; the original run folders were not modified.
