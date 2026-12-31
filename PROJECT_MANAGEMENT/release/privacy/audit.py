"""Read-only, offline checks. Never print matched data, tokens, file names or snippets."""
import argparse
import re
import subprocess
import sys
from pathlib import Path
from zipfile import ZipFile

HERE = Path(__file__).resolve().parent
PM = HERE.parents[1]
ROOT = PM.parent
sys.path.insert(0, str(HERE.parent / "preflight"))
from preflight import BLOCKED, archive, digest, require

# Only technical text. Never inspect key stores, personal references, environments or local settings.
TYPES = {".kt", ".kts", ".xml", ".java", ".py", ".ts", ".js", ".sql", ".ps1", ".toml",
         ".md", ".html", ".sh", ".gradle", ".yaml", ".yml", ".css"}
PRIVATE = re.compile(r"(^|/)(?:\.env(?:\..*)?|local\.properties|google-services\.json|"
                     r"[^/]*\.(?:jks|keystore|p12|pfx|pem|key))$", re.I)
MARKER = re.compile(rb"\b(?:sbp_[a-f0-9]{32,}|sk-(?:svcacct-)?[A-Za-z0-9_-]{40,}|"
                    rb"eyJ[A-Za-z0-9_-]{12,}\.[A-Za-z0-9_-]{32,}\.[A-Za-z0-9_-]{24,})\b|"
                    rb"(?:Authorization:\s*Bearer\s+|[?&](?:access_token|refresh_token|code)=)"
                    rb"[a-z0-9_-]{32,}", re.I)


def clean(data, *, source=False):
    if data.startswith((b"\xff\xfe", b"\xfe\xff")):
        data = data.decode("utf-16").encode()
    if source:
        # A parser's PEM header pattern and a concatenated negative control are code.
        # Require actual material for PEM matches in code. Keep full rules for packages/logs.
        data = re.sub(rb'-----BEGIN ' + rb'PRIVATE KEY-----(?=\\[rns])(?!(?:\\[rn])+[A-Za-z0-9+/]{20})',b'',data)
        data = data.replace(b'b"storePassword="+',b'b"prefix"+')
    lower = data.lower()
    if any(key in lower for key in (b"sk-proj-",b"sb_secret_",b"-----begin ",b"openai_api_key",
               b"supabase_service_role_key",b"storepassword",b"keypassword")) and BLOCKED.search(data):
        return False
    return not (any(key in lower for key in (b"sbp_",b"sk-",b"eyj",b"authorization:",
                b"access_token=",b"refresh_token=",b"code=")) and MARKER.search(data))


def text_check():
    names = subprocess.check_output(
        ["git","ls-files","-z","--cached","--others","--exclude-standard"], cwd=ROOT
    ).decode().strip("\0").split("\0")
    count = errors = private = logs = 0
    for name in set(names):
        path = ROOT / name
        if PRIVATE.search(name):
            if path.name not in (".env.example",".env.sample",".env.template"):
                private += 1
            continue
        result = name.startswith("PROJECT_MANAGEMENT/test-results/") and path.suffix in {".txt",".log",".md",".csv"}
        if not result and path.suffix.lower() not in TYPES:
            continue
        if not path.is_file() or path.is_symlink() or not path.resolve().is_relative_to(ROOT):
            continue
        if path.stat().st_size > 32*1024**2:
            continue
        count += 1
        logs += int(result)
        errors += int(not clean(path.read_bytes(),source=not result and path.suffix in (".py",".ts")))
    print(f"Current git-visible technical files {count}, including {logs} test reports. "
          f"Private filename flags {private}, content flags {errors}.")
    require(count and logs and not errors and not private, "review source or logs locally")


def packages(preview):
    if preview:
        base = ROOT / "release/cloud-preview"
        apk, bundle = (base / ("HANDWRITING-Preview."+ext) for ext in ("apk","aab"))
    else:
        base = ROOT / "android/app/build/cloud-update"
        apk, bundle = base/"universal-test.apk", base/"outputs/bundle/release/app-release.aab"
    print("Pair", "cloud-preview" if preview else "cloud-update (archived)")
    for file in (apk, bundle):
        require(not file.is_symlink() and file.resolve().is_relative_to(ROOT), "unexpected path")
        sha = digest(file)
        if not preview:
            require(sha in (PM/"reports/RC01_UPDATE.md").read_text("utf8"), "unexpected archive digest")
        # preflight checks structure, sensitive files, private markers and native libraries.
        archive(file, file == bundle)
        with ZipFile(file) as package:
            for entry in package.infolist():
                require(clean(package.read(entry)), "private marker in package")
            for locale in ("de","en"):
                name = f"assets/luna-{locale}.txt"
                asset = package.read(("base/" if file == bundle else "") + name)
                require(len(asset)>1500, "missing or truncated notice")
                if preview:
                    require(asset == (ROOT/"android/app/src/main"/name).read_bytes(), "stale notice")
            print(f"{file.suffix} entries {len(package.infolist())}, no markers. SHA256 {sha}")
    mapping = base/"outputs/mapping/release/mapping.txt"
    if not preview and mapping.is_file():
        require(digest(mapping) in (PM/"reports/RC01_UPDATE.md").read_text("utf8"), "unexpected mapping")
        with mapping.open("rb") as stream:
            est = sum(line.startswith(b"org.bouncycastle.est.jcajce.") and b" -> " in line for line in stream)
        print(f"Archived mapping class records for org.bouncycastle.est.jcajce: {est}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--pair",choices=("cloud-update","cloud-preview"))
    args = parser.parse_args()
    try:
        # Positive and negative controls are constructed, never live credentials.
        require(not clean(("sk-" + "proj-" + "a"*30).encode()), "missing provider control")
        require(not clean(("Authorization: Bearer " + "b"*36).encode("utf-16")), "missing log control")
        require(not clean(("-----BEGIN "+"PRIVATE KEY-----\\n"+"q"*40).encode(),source=True), "missing PEM control")
        require(not clean(("store"+"Password="+"z"*20).encode(),source=True), "missing signing control")
        require(clean(b"sb_publishable_client_configuration"), "public config false positive")
        text_check()
        if args.pair:
            packages(args.pair == "cloud-preview")
        print("PASS. Limited pattern check only. No history, ignored files, runtime or provider log inspection.")
    except Exception as error:
        sys.exit("STOP. Review file availability, archive contents or pattern flags. "+type(error).__name__)
