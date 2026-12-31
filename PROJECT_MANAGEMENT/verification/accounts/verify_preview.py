"""Verify the isolated artifact."""
from pathlib import Path
import os,hashlib,zipfile,subprocess,re,sys

HERE=Path(__file__).absolute().parent.parent
ROOT=HERE.parents[1]
TOOLS=Path(os.environ["LOCALAPPDATA"])/"Android/Sdk/build-tools/36.0.0"
RELEASE=ROOT/"release/accounts-10"
APK=RELEASE/"HANDWRITING-Konten-10.apk"

def verify():
    receipt=(RELEASE/"SHA256SUMS.txt").read_text().strip()
    assert receipt==hashlib.sha256(APK.read_bytes()).hexdigest()+"  "+APK.name
    badging=subprocess.check_output([TOOLS/"aapt.exe","dump","badging",APK],stderr=subprocess.DEVNULL).decode(errors="replace")
    assert "package: name='com.handscript.app.authpreview' versionCode='10'" in badging
    assert "application-debuggable" in badging and "android.permission.INTERNET" in badging
    manifest=subprocess.check_output([TOOLS/"aapt.exe","dump","xmltree",APK,"AndroidManifest.xml"]).decode()
    for entry in ("com.handscript.app.authpreview.auth","/confirm","/reset","/email","networkSecurityConfig"):
        assert entry in manifest
    for attr in ("allowBackup","usesCleartextTraffic"):
        assert any(attr in line and line.endswith("0x0") for line in manifest.splitlines())
    subprocess.run([TOOLS/"apksigner.bat","verify",APK],stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL,check=True)
    sys.path.insert(0,str(ROOT/"PROJECT_MANAGEMENT/release/privacy"))
    import check_apk
    check_apk.apk=APK
    check_apk.resources=check_apk.dump("resources")
    tree=check_apk.dump("xmltree","--file","AndroidManifest.xml")
    assert check_apk.attribute(tree,"debuggable","true")
    assert check_apk.attribute(tree,"networkSecurityConfig",check_apk.resource("auth02"))
    policy=check_apk.dump("xmltree","--file","res/xml/auth02.xml")
    assert policy.count("E: domain ")==1 and "T: 'localhost'" in policy
    assert "cleartextTrafficPermitted=false" in policy and "cleartextTrafficPermitted=true" not in policy
    assert "E: base-config " not in policy
    check_apk.check_shared_resources(tree,"com.handscript.app.authpreview")
    print("Signed debug APK com.handscript.app.authpreview 10. Callback paths, TLS policy, backup and cleartext flags OK.")
    patterns=[rb'-----BEGIN (?:RSA |EC |OPENSSH )?PRIVATE KEY-----',rb'sb_secret_[\w-]{12,}',
              rb'sk-(?:proj-)?[A-Za-z0-9_-]{20,}',rb'eyJ[a-zA-Z0-9_-]{20,}\.eyJ[a-zA-Z0-9_-]{30,}\.[A-Za-z0-9_-]{12,}',
              rb'rxdujzuesgdrbpaaztwu',rb'PreviewJourneyTest',rb'auth02-[a-z0-9-]+@example.com']
    with zipfile.ZipFile(APK) as z:
        assert not z.testzip()
        endpoint=False
        for name in z.namelist():
            content=z.read(name)
            if name.endswith(".dex") and b"https://localhost:56343" in content: endpoint=True
            assert not any(re.search(p,content) for p in patterns), "Review sensitive pattern in "+name
        assert endpoint
    sys.path.insert(0,str(ROOT/"PROJECT_MANAGEMENT/release/preflight"))
    from preflight import native
    subprocess.run([TOOLS/"zipalign.exe","-c","-P","16","4",APK],check=True)
    with zipfile.ZipFile(APK) as archive:
        libs=[name for name in archive.namelist() if name.startswith("lib/") and name.endswith(".so")]
        assert libs
        for name in libs:native(archive.read(name))
    print("Static alignment checks OK for",len(libs),"native libraries and APK. Runtime page size on Auth02: 4096.")
    print("ZIP integrity OK. Localhost target present. No private-key header, service secret pattern, OpenAI key, JWT, hosted ref, UI test class or seeded address detected.")
    print("APK SHA-256",hashlib.sha256(APK.read_bytes()).hexdigest())

if __name__=="__main__": verify()
