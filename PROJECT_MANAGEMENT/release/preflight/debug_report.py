"""Read the locally built debug APK and generated reports. No credential values in output."""
import json
from pathlib import Path
from zipfile import ZipFile
from preflight import BLOCKED, digest, native, require

pm = Path(__file__).resolve().parents[2]
apk_dir = pm.parent / "android/app/build/outputs/apk/debug"
meta = json.loads((apk_dir/"output-metadata.json").read_text("utf8"))
require(meta["applicationId"] == "com.handscript.app.debug", "wrong package")
apk = apk_dir / "app-debug.apk"
signature = digest(apk)
require(signature in (pm/"test-results/release-manifest.txt").read_text("utf8"), "refresh local APK digest")
native_abis = {}
dex = 0
with ZipFile(apk) as packages:
    for member in packages.infolist():
        require(member.file_size < 128 * 1024**2, "oversized local resource")
        data = packages.read(member)
        require(not BLOCKED.search(data), "private marker in debug package")
        name = member.filename
        if name.endswith(".so"):
            native(data)
            abi = name.split("/")[-2]
            native_abis[abi] = native_abis.get(abi,0) + 1
        if name.endswith(".dex"):
            dex += 1
        require(not name.endswith((".jks",".keystore",".pem",".p12",".pdf","local.properties",".env")),
                "unexpected resource type")
require(native_abis and dex, "missing components")

count = 0
for result in (pm/"test-results").rglob("*"):
    if result.is_file() and result.suffix in {".txt",".csv",".md",".log"}:
        data=result.read_bytes()
        if data[:2] in (b"\xff\xfe",b"\xfe\xff"):
            data=data.decode("utf-16").encode()
        require(not BLOCKED.search(data),"private marker in test results")
        count += 1
summary = [
    "Local debug APK only, SHA256 " + signature,
    "DEX files " + str(dex),
    "ELF load alignment checked " + json.dumps(native_abis,sort_keys=True),
    f"Private marker scan passed for local APK entries and {count} test result files.",
    "Limited pattern checks. No proof of clean source history or device logs.",
    "No AAB, release signature, archive alignment or 16 KiB runtime test."
]
print("\n".join(summary))
