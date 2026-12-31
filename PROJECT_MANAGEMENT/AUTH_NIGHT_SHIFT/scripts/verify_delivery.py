"""Read-only check of the handover snapshot. Run from the main project using python -B."""
from hashlib import sha256
from pathlib import Path
import json
import re
from urllib.parse import unquote, urlsplit

HERE = Path(__file__).resolve().parents[1]
ROOT = HERE.parents[1]
RELEASE = ROOT / "release" / "auth-preview"
REPORT = HERE / "test-results" / "delivery.txt"
MANIFEST = HERE / "reports" / "integration.json"
NOTES = """
START_HERE.md AGENT_SCOPE.md AUTH_ROADMAP.md AUTH_TASK_BOARD.md AUTH_STATUS.md
AUTH_STATE.json NEXT_ACTION.md SESSION_HANDOVER.md CHANGELOG.md SECURITY_REVIEW.md
SMTP_SETUP.md GOOGLE_LOGIN_SETUP.md DATABASE_SETUP.md TEST_ACCOUNTS.md TEST_RESULTS.md
PRODUCTION_DEPLOYMENT.md INTEGRATION_HANDOVER.md MOUDY_TODO.md CONTINUE_PROMPT.txt MORNING_REPORT.md
screenshots/index.html email-templates/index.html reports/deletion/site/index.html reports/deletion/site/en.html
""".split()
ARTIFACTS = {"HANDWRITING-Auth-Preview.apk", "INSTALLATION.md", "AUTH_TEST_RESULTS.md",
             "CONFIGURATION.md", "KNOWN_LIMITATIONS.md"}


def require(condition, message):
    if not condition:
        raise SystemExit("FAIL " + message)


def digest(path):
    require(path.is_file(), f"missing {path.relative_to(ROOT)}")
    with path.open("rb") as f:
        h = sha256()
        for block in iter(lambda: f.read(1024 * 1024), b""):
            h.update(block)
    return h.hexdigest()


def inventory(source):
    paths = {p.relative_to(ROOT).as_posix() for parent in (HERE, RELEASE)
             for p in parent.rglob("*") if p.is_file() and "__pycache__" not in p.parts}
    # The check's summary is saved by the caller after a successful run.
    paths.add(REPORT.relative_to(ROOT).as_posix())
    return sorted(paths.union(source))


def verify():
    sources = json.loads(MANIFEST.read_text("utf-8-sig"))
    require(len(sources) == 38, "unexpected file count")
    for filename, record in sources.items():
        path = (ROOT / filename).resolve()
        require(path.is_relative_to(ROOT / "android/app") or
                path.is_relative_to(ROOT / "supabase"), "out-of-scope source")
        require(digest(path) == record["after"], "source changed " + filename)
        require(record["status"] == ("new" if record["before"] is None else "edit"),
                "manifest status " + filename)
    print("PASS 38 integrated project files match their SHA-256 digests")
    sums = {}
    for entry in (RELEASE / "SHA256SUMS.txt").read_text("ascii").splitlines():
        checksum, name = entry.split("  ", 1)
        require(name in ARTIFACTS and name not in sums, "unexpected checksum entry")
        sums[name] = checksum
    require(sums.keys() == ARTIFACTS, "incomplete release")
    for name in sorted(ARTIFACTS):
        require(digest(RELEASE / name) == sums[name], "release changed " + name)
    print("PASS Auth Preview APK and four companion documents match SHA256SUMS.txt")
    for name in NOTES:
        require((HERE / name).is_file() and (HERE / name).stat().st_size, "missing " + name)
    require(len(list((HERE / "screenshots").glob("*.png"))) == 48, "capture count")
    require(len(re.findall(r"^\*\*\d+\. ", (HERE / "MORNING_REPORT.md").read_text("utf-8"), re.M)) == 22,
            "morning report questions")
    links = 0
    flags = []
    sensitive = re.compile(rb"-----BEGIN (?:RSA |EC |OPENSSH )?PRIVATE KEY-----|"
                           rb"sb_secret_[\w-]{12,}|sk-(?:proj-)?[A-Za-z0-9_-]{24,}|"
                           rb"eyJ[\w-]{20,}\.eyJ[\w-]{20,}\.[\w-]{12,}|"
                           rb"[?&](?:access_token|refresh_token|token_hash|code|token)=[\w-]{24,}")
    paths = inventory(sources)
    for filename in paths:
        path = ROOT / filename
        if path.suffix.lower() in {".pem", ".key", ".p12", ".jks", ".env", ".keystore"}:
            flags.append(filename)
        if path == REPORT or path.suffix in {".png", ".apk", ".ttf"}:
            continue
        data = path.read_bytes()
        if sensitive.search(data):
            flags.append(filename)
        if path.suffix != ".md":
            continue
        for href in re.findall(r"\[[^\]\n]*\]\(([^)\n]+)\)", data.decode("utf-8-sig")):
            url = urlsplit(href.strip("<>"))
            if url.scheme or not url.path:
                continue
            target = (path.parent / unquote(url.path)).resolve()
            require(target.is_relative_to(ROOT) and target.exists(), "broken link in " + filename + " to " + url.path)
            links += 1
    require(not flags, "review sensitive patterns in " + ", ".join(flags))
    print(f"PASS required documents, 22 questions, 48 captures and {links} local Markdown links")
    print("PASS no private key file, secret/JWT pattern or raw action token pattern in text files")
    state = json.loads((HERE / "AUTH_STATE.json").read_text("utf-8"))
    fields = ("current_phase current_task status completed_tasks verified_tasks modified_files test_results "
              "pending_actions external_requirements last_command last_error next_action next_command "
              "integration_status last_updated").split()
    require(set(fields).issubset(state), "incomplete state")
    require(state["modified_files"] == paths, "handover inventory differs")
    print(f"PASS state and file inventory ({len(paths)} files)")


if __name__ == "__main__":
    verify()
