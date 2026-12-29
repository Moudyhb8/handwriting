"""Read the existing Android release lint XML and its local source evidence. No Gradle or network."""
import argparse
from collections import Counter
import hashlib
import io
import json
from pathlib import Path
import re
import sys
import xml.etree.ElementTree as ET
from zipfile import ZipFile, BadZipFile

ROOT = Path(__file__).resolve().parents[2]
APP = ROOT / "android/app"
SRC = APP / "src"
BUILD = APP / "build"
REPORT = BUILD / "reports/lint-results-release.xml"
DOCUMENT = ROOT / "PROJECT_MANAGEMENT/reports/V10_LINT.md"
START, END = "<!-- lint-start -->", "<!-- lint-end -->"
PRIORITY = {
    "TrustAllX509TrustManager": "P1",
    "UsableSpace": "P2",
    "MutableCollectionMutableState": "P2",
    "GradleDependency": "P3",
    "UseKtx": "P3",
    "UnusedResources": "P3",
    "UnusedAttribute": "P3",
    "ObsoleteSdkInt": "P3",
}


def digest(path):
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, "sha256").hexdigest()


def read(path):
    return path.read_text(encoding="utf-8-sig")


def analyze(issues):
    counts, priorities, ktx = Counter(), Counter(), Counter()
    details, stale, checked = {}, [], 0
    for issue in issues:
        rule = issue.get("id")
        if not rule or not rule.isalnum():
            raise ValueError("Invalid issue ID")
        priority = PRIORITY.get(rule, "REVIEW") if issue.get("severity") == "Warning" else "REVIEW"
        counts[rule] += 1
        priorities[priority] += 1
        location = issue.find("location")
        if location is None:
            stale.append(rule)
            continue
        path = Path(location.get("file"))
        line = location.get("line")
        if rule == "UseKtx":
            key = re.search(r"KTX (?:extension )?function `?([a-zA-Z.]+)",issue.get("message",""))
            ktx[key.group(1) if key else "other"] += 1
        if not line:
            continue
        checked += 1
        path = path.resolve()
        allowed = path == APP / "build.gradle.kts" or path.is_relative_to(SRC.resolve())
        if not allowed or not path.is_file():
            stale.append(rule)
            continue
        where = f"{path.name}:{int(line)}"
        details.setdefault(rule,[]).append(where)
        source = read(path).splitlines()
        if not 1 <= int(line) <= len(source) or source[int(line)-1].strip() != issue.get("errorLine1","").strip():
            stale.append(where)
    return dict(count=len(issues), rules=counts, priorities=priorities, ktx=ktx,
                lines_checked=checked, changed_or_missing=stale, locations=details)


def trust_evidence(issues):
    tls = [i for i in issues if i.get("id") == "TrustAllX509TrustManager"]
    if not tls:
        return {"reported":0}
    files = {Path(i.find("location").get("file")).resolve() for i in tls}
    if len(files) != 1:
        return {"review":"dependency set changed"}
    jar = files.pop()
    if not jar.is_file() or jar.name != "bcpkix-jdk15to18-1.72.jar" or digest(jar) != (
            "d9b97477b72499bcee02f5a906510810257ff36a94bf69fbca0b1e65e7ffdb6e"):
        return {"review":"dependency unavailable or changed"}
    # Read names and direct dependency references only. No library code is loaded.
    with ZipFile(jar) as z:
        candidates = sorted(n[:-6].replace("/",".") for n in z.namelist()
                            if n.endswith(".class") and b"checkServerTrusted" in z.read(n))
    path = jar.parents[4]/"com.tom-roush/pdfbox-android/2.0.27.0"
    poms = list(path.glob("*/*.pom"))
    archives = list(path.glob("*/*.aar"))
    if len(poms)!=1 or len(archives)!=1:
        return {"review":"PDFBox dependency cache unavailable or ambiguous"}
    deps = ET.parse(poms[0]).findall(".//{*}dependency")
    direct = any(d.findtext("{*}groupId")=="org.bouncycastle" and
                 d.findtext("{*}artifactId")=="bcpkix-jdk15to18" and
                 d.findtext("{*}version")=="1.72" for d in deps)
    with ZipFile(archives[0]) as aar, ZipFile(io.BytesIO(aar.read("classes.jar"))) as classes:
        refs = sum(b"org/bouncycastle/est/" in classes.read(n) for n in classes.namelist() if n.endswith(".class"))
    methods = Counter(k for issue in tls for k in ("checkClientTrusted","checkServerTrusted")
                      if k in issue.get("message",""))
    source = [p for d in ("main","ocr","network","release") for p in (SRC/d).rglob("*")
              if p.suffix in (".kt",".java")]
    custom = re.compile(r"org\.bouncycastle|TrustManager|SSLContext|SSLSocketFactory|HostnameVerifier|TrustAll",re.I)
    hits = sorted(str(p.relative_to(APP)) for p in source if custom.search(read(p)))
    return dict(jar=jar.name,methods=methods,candidate_classes=candidates,pdfbox_pom=direct,
                pdfbox_direct_est_references=refs,application_tls_review=hits)


def existing_artifacts():
    bundle = BUILD/"outputs/bundle/release/app-release.aab"
    archive = ROOT/"release/play-1.0.0-5/HANDWRITING-1.0.0-5-unsigned.aab"
    old = bundle.is_file() and archive.is_file() and digest(bundle)==digest(archive)
    results = {"default_bundle_matches_archive_5":old}
    for name in ("mapping","usage"):
        path = BUILD/"outputs/mapping/release"/(name+".txt")
        if path.is_file():
            data = read(path)
            results[name] = dict(predates_lint=path.stat().st_mtime<REPORT.stat().st_mtime,
                                 candidates_present=[n for n in ("JcaJceUtils$1","JcaJceUtils$2")
                                                     if "org.bouncycastle.est.jcajce."+n in data])
    return results


def update_text(document, result):
    if document.count(START) != 1 or document.count(END) != 1 or document.index(END)<document.index(START):
        raise ValueError("Missing or repeated boundaries")
    rules = result["rules"]
    priorities = result["priorities"]
    lines = [
        START,
        "## Letzter ausgewerteter XML-Stand",
        "",
        f"**0 Fehler, {result['count']} Warnungen.** P1 umfasst {priorities['P1']} Hinweise, "
        f"P2 umfasst {priorities['P2']} und P3 umfasst {priorities['P3']}. "
        f"Alle {result['lines_checked']} Einträge mit Quellzeile stimmen mit dem Arbeitsbaum überein.",
        "",
        "| Priorität | Regel | Aktuell |",
        "|---|---|---:|",
    ]
    for rule in sorted(PRIORITY,key=lambda name:(PRIORITY[name],name)):
        lines.append(f"| {PRIORITY[rule]} | {rule} | {rules[rule]} |")
    lines.extend(["", f"XML-Prüfsumme (SHA-256) `{result['xml_sha256']}`. "
                  "Ein entfallener Hinweis belegt allein keine erfolgreiche Geräteabnahme.", END])
    return document.split(START,1)[0] + "\n".join(lines) + document.split(END,1)[1]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--update-report",action="store_true",help="Replace only the marked V10_LINT summary")
    args = parser.parse_args()
    if not REPORT.is_file():
        sys.exit("Missing release lint XML. No build was started.")
    xml_bytes = REPORT.read_bytes()
    xml = ET.fromstring(xml_bytes)
    if xml.tag != "issues":
        sys.exit("Unexpected XML format")
    issues = xml.findall("issue")
    result = analyze(issues)
    result["xml_sha256"] = hashlib.sha256(xml_bytes).hexdigest()
    result["trust"] = trust_evidence(issues)
    result["artifacts"] = existing_artifacts()
    print(json.dumps(result,ensure_ascii=False,indent=2))
    if result["priorities"]["REVIEW"] or result["changed_or_missing"] or "review" in result["trust"]:
        sys.exit("Check updated findings or source locations. No automatic release approval.")
    if args.update_report:
        if digest(REPORT) != result["xml_sha256"]:
            sys.exit("The lint report changed during this run. Repeat with the completed report.")
        DOCUMENT.write_text(update_text(read(DOCUMENT),result), encoding="utf-8", newline="\n")


if __name__ == "__main__":
    try:
        main()
    except (OSError,ValueError,KeyError,ET.ParseError,BadZipFile):
        sys.exit("Cannot read the local lint or dependency evidence.")
