"""
openrouter.py: routes the model calls of ablation.py to an open-weight model served through OpenRouter
(OpenAI-compatible chat-completions API). Imported by adaptive_qwen.py and ai4rse_adaptive.py --model qwen.

* The key is read from OPENROUTER_API_KEY only and is never written to disk (request.json holds no key).
* The model is an open-weight checkpoint, so its weights are fixed; to keep the serving fixed too, every call is
  pinned to ONE provider (OR_PROVIDER, e.g. 'deepinfra'), without fallbacks, and the provider that answered is
  recorded in response.json. Run `... check` first: it lists the providers with their quantization and price.
"""
import json, os, sys, time, urllib.request, urllib.error

URL = "https://openrouter.ai/api/v1/chat/completions"
MODEL = os.environ.get("MODEL_QWEN", "qwen/qwen3-coder")        # Qwen3-Coder-480B-A35B-Instruct (2025-07)
PROVIDER = os.environ.get("OR_PROVIDER", "").strip()

def _key():
    k = os.environ.get("OPENROUTER_API_KEY")
    if not k: sys.exit("Set OPENROUTER_API_KEY first (read -s OPENROUTER_API_KEY; export OPENROUTER_API_KEY).")
    return k

def call(messages, model, temperature, max_tokens, api_key=None, timeout=300):
    body = {"model": model, "messages": messages, "temperature": temperature}
    if max_tokens: body["max_tokens"] = max_tokens
    if PROVIDER:
        body["provider"] = {"order": [PROVIDER], "allow_fallbacks": False}
    req = urllib.request.Request(URL, data=json.dumps(body).encode(),
                                 headers={"Content-Type": "application/json", "Authorization": f"Bearer {_key()}",
                                          "X-Title": "paper2-replication"})
    t0 = time.time()
    with urllib.request.urlopen(req, timeout=timeout) as resp:
        data = json.loads(resp.read())
    if "choices" not in data:
        raise RuntimeError(f"OpenRouter error: {str(data)[:300]}")
    return body, data, round(time.time() - t0, 2)

def install(A):
    """Patch ablation (A) so every model call goes to OpenRouter. ablation.py checks that OPENAI_API_KEY is set;
    it is set in this process only, to a placeholder, never to a real key."""
    _key()
    os.environ.setdefault("OPENAI_API_KEY", "unused-openrouter-run")
    A.R.call_openai = call

def endpoints():
    """Providers that serve MODEL, with quantization, context and price (for choosing OR_PROVIDER)."""
    req = urllib.request.Request(f"https://openrouter.ai/api/v1/models/{MODEL}/endpoints",
                                 headers={"Authorization": f"Bearer {_key()}"})
    with urllib.request.urlopen(req, timeout=60) as resp:
        d = json.loads(resp.read())
    rows = []
    for e in (d.get("data") or {}).get("endpoints", []):
        p = e.get("pricing") or {}
        rows.append((e.get("provider_name") or e.get("name"), e.get("tag") or "", e.get("quantization"),
                     e.get("context_length"), float(p.get("prompt") or 0) * 1e6, float(p.get("completion") or 0) * 1e6,
                     "temperature" in (e.get("supported_parameters") or [])))
    return rows

def check(temperature):
    rows = endpoints()
    print(f"providers serving {MODEL}:")
    print(f"  {'provider':22s} {'slug for OR_PROVIDER':28s} {'quant':8s} {'context':>8s} {'$in/M':>6s} {'$out/M':>6s} temp")
    for name, tag, q, ctx, pi, po, tmp in rows:
        print(f"  {str(name)[:22]:22s} {str(tag)[:28]:28s} {str(q):8s} {str(ctx):>8s} {pi:6.2f} {po:6.2f} {'yes' if tmp else 'no'}")
    print(f"\npinned provider: {PROVIDER or '(none: set OR_PROVIDER to one slug above, then run check again)'}")
    if not PROVIDER:
        return
    try:
        _, data, secs = call([{"role": "user", "content": "Reply with the single word OK."}], MODEL, temperature, 5)
    except urllib.error.HTTPError as e:
        sys.exit(f"call failed: HTTP {e.code}: {e.read().decode(errors='replace')[:300]}")
    u = data.get("usage", {})
    print(f"model returned: {data.get('model')}   provider: {data.get('provider')}   "
          f"reply: {data['choices'][0]['message']['content']!r}   tokens {u.get('prompt_tokens')}/{u.get('completion_tokens')}  ({secs}s)")
    print(f"OK: {MODEL} answers at temperature {temperature:g} through {data.get('provider')}.")
