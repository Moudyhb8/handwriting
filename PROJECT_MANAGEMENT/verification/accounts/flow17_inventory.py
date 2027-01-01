"""Read the current Android build output and local test delivery. No device or network."""
from collections import Counter
import hashlib
from pathlib import Path
import xml.etree.ElementTree as ET
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[3]
BUILD = ROOT / "android/app/build"
DELIVERY = ROOT / "release/flow-17"


def check(ok, label):
    if not ok:
        raise SystemExit("FAIL " + label)


def inventory():
    for suite in ("testDebugUnitTest", "testReleaseUnitTest"):
        totals = Counter()
        for path in (BUILD / "test-results" / suite).glob("TEST-*.xml"):
            result = ET.parse(path).getroot()
            totals.update({k: int(result.attrib[k]) for k in ("tests", "failures", "errors", "skipped")})
        check(totals["tests"] and sum(totals.values()) == totals["tests"], suite)
        print(suite, dict(totals))
    lint = ET.parse(BUILD / "reports/lint-results-release.xml").getroot()
    warnings = Counter(issue.attrib["id"] for issue in lint.findall("issue") if issue.attrib["severity"]=="Warning")
    check(not any(issue.attrib["severity"] in {"Error", "Fatal"} for issue in lint.findall("issue")), "Release lint")
    print("0 errors,", sum(warnings.values()), "warnings")
    print(warnings)
    for artifact in ("bundle/release/app-release.aab", "apk/release/app-release-unsigned.apk"):
        with ZipFile(BUILD / "outputs" / artifact) as archive:
            check(archive.testzip() is None, artifact)
            for name in archive.namelist():
                check(not name.lower().endswith((".rsa",".dsa",".ec",".sf",".key",".p12","loopback.pem")), artifact)
        print(artifact, "clean ZIP, no JAR signature and no laboratory certificate or key files by name")
    with ZipFile(DELIVERY / "HANDWRITING-Apple-17.zip") as archive:
        files=archive.namelist()
        check(archive.testzip() is None and len(set(files))==len(files), "Apple archive")
        for name in files:
            path=(ROOT/name).resolve()
            check(path.is_relative_to(ROOT) and path.read_bytes()==archive.read(name), "Apple source mismatch")
        print("Apple archive",len(files),"files compared to workspace, valid ZIP and no duplicate names.")
    entries = {}
    for line in (DELIVERY / "SHA256SUMS.txt").read_text("utf8").splitlines():
        expected,name=line.split("  ")
        check(name not in entries and Path(name).name==name,"file name")
        entries[name]=expected
    check(set(entries)=={"HANDWRITING-Apple-17.zip","HANDWRITING-17.apk","Test-17.apk"},"inventory")
    for name,digest in entries.items():
        check(hashlib.sha256((DELIVERY/name).read_bytes()).hexdigest()==digest,name)
        print("SHA256 verified",name)


if __name__=="__main__":
    inventory()
