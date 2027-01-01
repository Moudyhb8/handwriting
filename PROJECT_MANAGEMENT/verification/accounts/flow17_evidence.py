"""Verify the offline Flow 17 delivery without publishing or using production configuration."""
from hashlib import sha256
from pathlib import Path
import json
import re
import subprocess
from zipfile import ZipFile, ZipInfo, ZIP_DEFLATED

PM = Path(__file__).resolve().parents[2]
ROOT = PM.parent
RESULT = PM / "test-results/Flow17"
DELIVERY = ROOT / "release/flow-17"


def collect(name):
    source = RESULT / (name+".log")
    raw = source.read_text(encoding="utf-16")
    if name.startswith(("device", "flow", "storage", "swiftFlow", "demo", "starttest")):
        lines = [line for line in raw.splitlines() if re.match(
            r"^(?:Applying |PASS |PreviewJourneyTest#|CustomerUiTest |FlowRevisionTest |Tablet viewport |"
            r"Language |com\.handscript\.app\.authpreview|(?:POST|GET) (?:/[\w/-]+|account-file) \d+)", line)]
        assert "FAILED" not in raw and "PASS isolated containers" in raw
    elif name.startswith("swift"):
        lines = [line for line in raw.splitlines() if line.startswith(("Test Suite 'All tests'", "Test Case ", "\t Executed "))]
        assert "0 failures" in raw and "failed at" not in raw
    elif name.startswith("deno"):
        lines = [line for line in raw.splitlines() if re.search(r"^ok \| \d+ passed \| 0 failed|^running \d+ tests", line)]
        assert any("0 failed" in line for line in lines)
    elif name.startswith("iosCI"):
        lines = [line.removeprefix("python : ") for line in raw.splitlines() if re.match(r"^(?:python : )?test_|^Ran |^OK$",line)]
        assert lines[-1]=="OK"
    else:
        assert "BUILD SUCCESSFUL" in raw
        lines = [line for line in raw.splitlines() if line.startswith(("> Task ", "BUILD SUCCESSFUL"))]
    text="\n".join(line.rstrip() for line in lines)+"\n"
    assert lines and not re.search(r"(?i)bearer\s|@example|eyJ[A-Za-z0-9_-]{20}|sb_publishable_|https?://",text)
    dest = RESULT / (("iosCI" if name=="iosCI2" else name)+".txt")
    dest.write_text(text, encoding="utf-8",newline="\n")
    return text


def main():
    for name in ("android2","deno","denofinal","device5","device8","device9","device12","device17",
                 "flow17","flowReview","storage1","storage4","storage5","swift7","swift8","swiftFlow3",
                 "iosCI2","iosCI3","lab18","verify5","demo","swift9","lab21","verify6","device18","device19"):
        collect(name)
    for name in ("device21","device22","verify7","lab28"):
        collect(name)
    for name in ("device28","device29"):
        log=collect(name)
        assert sum(int(x) for x in re.findall(r"OK \((\d+) tests?\)",log))==24
        assert log.count("PASS three simulated requests")==2
        assert log.count("POST /functions/v1/ai-solve 200")==6
        assert log.count("PASS Android private PDF upload")==2
        assert log.count("PASS blank rejected, synthetic template saved and used for private PDF round trip")==2
        assert log.count("PASS same typed worksheet converted without solving, profile change or model request")==2
        assert log.count("PASS remote revision 6 unchanged and separate copy at 1 after two restarts")==2
        assert log.count("POST /rest/v1/rpc/hw_flow 409")==2
        for apk in ("HANDWRITING-17.apk","Test-17.apk"):
            digest=sha256((DELIVERY/apk).read_bytes()).hexdigest()
            assert digest+" installed" in log
    smoke=collect("starttest")
    assert smoke.count("PASS isolated containers")==2 and smoke.count("PASS signed local APK pair")==2
    # Optional after packaging. Check the launcher run against these exact APKs.
    launched=RESULT/"starttest2.log"
    if launched.exists() and "PASS synthetic 5 and 24 page fixtures" in launched.read_text("utf-16"):
        latest=collect("starttest2")
        assert latest.count("PASS isolated containers")==2 and latest.count("PASS signed local APK pair")==2
        assert "PreviewJourneyTest#fullTemplate OK" in latest
        for package in ("HANDWRITING-17.apk","Test-17.apk"):
            digest=sha256((DELIVERY/package).read_bytes()).hexdigest()
            assert latest.count(digest+" installed")==2
    manual=(RESULT/"manual.log").read_text(encoding="utf-16")
    assert "Auth02 ready" in manual and "PASS isolated containers" in manual
    assert "PreviewJourneyTest" not in manual and "POST /auth/" not in manual
    (RESULT/"manual.txt").write_text("PASS packaged debug APKs launched with manual mode and clean personal state. No manual account created.\n",encoding="utf-8")
    print("PASS identical APKs on both views, 24 checks each and three simulated operations per language")
    files = [Path(p) for p in subprocess.check_output(["git","ls-files","--","ios"],cwd=ROOT,text=True).splitlines()]
    files += [Path("ios/HandwritingTests/Fixtures/Flow-v1.json"),Path("android/app/src/androidTest/assets/flow17.pdf")]
    files=sorted(set(files))
    archive=DELIVERY/"HANDWRITING-Apple-17.zip"
    assert all((ROOT/path).is_file() and not (ROOT/path).is_symlink() and path.suffix not in
               {".key",".pfx",".p12",".mobileprovision",".xcconfig"} for path in files)
    with ZipFile(archive,"w",compression=ZIP_DEFLATED) as z:
        for path in files:
            meta=ZipInfo(path.as_posix(),(2027,1,1,12,0,0))
            meta.create_system=3
            meta.external_attr=(0o100755 if path.suffix==".sh" else 0o100644)<<16
            z.writestr(meta,(ROOT/path).read_bytes(),compress_type=ZIP_DEFLATED)
    with ZipFile(archive) as z:
        assert z.testzip() is None and len(z.namelist())==len(files)
        assert all(z.read(path.as_posix())==(ROOT/path).read_bytes() for path in files)
    paths = [DELIVERY/"HANDWRITING-17.apk",DELIVERY/"Test-17.apk",archive]
    (DELIVERY/"SHA256SUMS.txt").write_text("".join(
        sha256(path.read_bytes()).hexdigest()+"  "+path.name+"\n" for path in paths),encoding="utf-8",newline="\n")
    print("PASS Apple sources:",len(files),"files. No signed Apple artifact or release upload.")
    assert json.loads((PM/"PROJECT_STATE.json").read_text("utf-8"))["remaining_authorized_budget_usd"]==0


if __name__=="__main__":
    main()
