"""Check both merged manifests and the debug APK immediately after each Gradle build."""
from hashlib import sha256
from pathlib import Path
import json
import sys
from xml.etree import ElementTree
from zipfile import ZipFile

mode = sys.argv[1]
assert mode in ("standard","auth","ocr","combined")
root = Path(__file__).resolve().parent
build = root.parent/"android/app/build"
artifact = build/"outputs/apk/debug/app-debug.apk"
record = {"apkBytes":artifact.stat().st_size,"apkSHA256":sha256(artifact.read_bytes()).hexdigest()}
for variant in ["debug","release"]:
    path = build/f"intermediates/merged_manifests/{variant}/process{variant.title()}Manifest/AndroidManifest.xml"
    doc = ElementTree.parse(path)
    permissions = sorted(tag.get("{http://schemas.android.com/apk/res/android}name")
                         for tag in doc.findall("uses-permission"))
    if variant == "release":
        for permission in ["INTERNET","ACCESS_NETWORK_STATE"]:
            assert ("android.permission."+permission in permissions)==(mode in ("auth","combined")), permissions
        assert not {"android.permission.CAMERA","com.android.vending.BILLING"}.intersection(permissions)
    record[variant] = permissions
with ZipFile(artifact) as apk:
    assert apk.testzip() is None
    record["bundledOcr"] = any(name.endswith("libmlkit_google_ocr_pipeline.so") for name in apk.namelist())
    assert record["bundledOcr"] == (mode in ("ocr","combined"))
file = root/"build-matrix.json"
data = json.loads(file.read_text()) if file.exists() else {}
data[mode] = record
file.write_text(json.dumps(data,indent=2,sort_keys=True)+"\n", encoding="utf-8")
print(mode,record)
