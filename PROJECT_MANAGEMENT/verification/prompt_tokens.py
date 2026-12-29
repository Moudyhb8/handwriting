"""Offline token counts for the archived and current V3 instructions. No worksheet, API or network."""
from hashlib import sha256
from pathlib import Path
import io
import json
import os
import shutil
import subprocess
import sys
import tempfile
from zipfile import ZipFile

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
# The pip cache key names the exact Windows CPython 3.13 wheel used here.
CACHE_KEY = "00b222056a0480bdaca6a7ac96a2e719c2b3de3b0f068a0eb9ddda64"
WHEEL_SHA = "90a762670c7f968184723769a06ed51f5cf5ce5dcd1e30164f25c72d85c2d1f1"
VOCAB_SHA = "446a9538cb6c348e3516120d7c08b09f57c36495e2acfffe59a5bf8b0cfb1a2d"
VOCAB_NAME = "fb374d419588a4632f3f557e76b4b70aebbca790"
ARCHIVE = {"de": 574, "en": 474}

# Call the same function as the edge handler, without importing a network client.
GENERATE = """
import {homeworkPrompt} from "./supabase/functions/ai-solve/prompt.ts"
const cases = {
  base:"", math:"Mathematik", code:"SQL",
  all:"Mathematik SQL Geschichte Matrix Skizze Beweis"
}
const prompts = {}
for (const language of ["de","en"]) {
  for (const [label,text] of Object.entries(cases)) {
    prompts[language+"."+label] = homeworkPrompt(language,text)
  }
  for(const mode of ["result","detailed"]) {
    prompts[language+".math."+mode] = homeworkPrompt(language,cases.math,mode)
  }
}
console.log(JSON.stringify(prompts))
"""

# The wheel is loaded by a short-lived process so Windows releases the native module.
COUNT = """
import json, sys
from pathlib import Path
sys.path.insert(0,sys.argv[1])
import tiktoken
from tiktoken import load
from tiktoken_ext import openai_public
from hashlib import sha256

def local_only(path, expected_hash):
    raw = Path(sys.argv[2]).read_bytes()
    if expected_hash != sys.argv[3] or sha256(raw).hexdigest() != expected_hash:
        raise SystemExit("Incorrect o200k_base vocabulary")
    return raw

load.read_file_cached = local_only
encoding = tiktoken.Encoding(**openai_public.o200k_base())
texts = json.loads(sys.stdin.buffer.read())
print(json.dumps({key:len(encoding.encode_ordinary(text)) for key,text in texts.items()}))
"""


def measure():
    local = Path(os.environ["LOCALAPPDATA"])
    deno = shutil.which("deno") or local / "npm-cache/_npx/05b6ef7b13673c57/node_modules/@deno/win32-x64/deno.exe"
    pip = Path(os.environ.get("PIP_CACHE_DIR") or local/"pip/Cache")
    wheel = (pip / "http-v2").joinpath(*CACHE_KEY[:5],CACHE_KEY+".body")
    cache = Path(os.environ.get("TIKTOKEN_CACHE_DIR") or os.environ.get("DATA_GYM_CACHE_DIR")
                 or Path(tempfile.gettempdir())/"data-gym-cache")
    vocab = cache / VOCAB_NAME
    if sys.version_info[:2] != (3,13) or sys.platform != "win32" or sys.maxsize < 2**32:
        raise SystemExit("This cached wheel requires CPython 3.13, Windows x64")
    if not all(Path(f).is_file() for f in (deno,wheel,vocab)):
        raise SystemExit("Missing local Deno, tiktoken wheel or o200k_base vocabulary. No download attempted.")
    data = wheel.read_bytes()
    if sha256(data).hexdigest() != WHEEL_SHA:
        raise SystemExit("Unexpected tiktoken wheel checksum")
    prompts = json.loads(subprocess.check_output(
        [deno,"run","--cached-only","--no-lock","--no-config","-"],
        input=GENERATE.encode(),cwd=ROOT,env={**os.environ,"DENO_NO_UPDATE_CHECK":"1"}))
    for language in ARCHIVE:
        old = ROOT/"Ergebnis_V3"/("Systemprompt_"+language.upper()+".txt")
        prompts[language+".archive"] = old.read_text(encoding="utf-8-sig")
    with tempfile.TemporaryDirectory(dir=HERE) as folder:
        with ZipFile(io.BytesIO(data)) as package:
            for name in ("__init__.py","core.py","model.py","registry.py","load.py","_tiktoken.cp313-win_amd64.pyd"):
                package.extract("tiktoken/"+name,folder)
            package.extract("tiktoken_ext/openai_public.py",folder)
        counts = json.loads(subprocess.check_output(
            [sys.executable,"-I","-B","-S","-c",COUNT,folder,vocab,VOCAB_SHA],
            input=json.dumps(prompts).encode(),cwd=HERE))
    if any(counts[lang+".archive"] != expected for lang,expected in ARCHIVE.items()):
        raise SystemExit("Archive counts changed. Comparison not established.")
    return counts


if __name__ == "__main__":
    print(json.dumps(measure(),sort_keys=True,indent=2))
