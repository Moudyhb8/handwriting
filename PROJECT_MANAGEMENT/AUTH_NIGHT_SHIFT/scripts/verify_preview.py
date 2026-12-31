"""Verify the isolated artifact and (optionally) count secret patterns in Auth02's latest log buffer."""
from pathlib import Path
import os,hashlib,zipfile,subprocess,re,sys

HERE=Path(__file__).absolute().parent.parent
ROOT=HERE.parents[1]
TOOLS=Path(os.environ["LOCALAPPDATA"])/"Android/Sdk/build-tools/36.0.0"
RELEASE=ROOT/"release/auth-preview"
APK=RELEASE/"HANDWRITING-Auth-Preview.apk"

def verify():
    badging=subprocess.check_output([TOOLS/"aapt.exe","dump","badging",APK],stderr=subprocess.DEVNULL).decode(errors="replace")
    assert "package: name='com.handscript.app.authpreview' versionCode='9'" in badging
    assert "application-debuggable" in badging and "android.permission.INTERNET" in badging
    manifest=subprocess.check_output([TOOLS/"aapt.exe","dump","xmltree",APK,"AndroidManifest.xml"]).decode()
    for entry in ("com.handscript.app.authpreview.auth","/confirm","/reset","/email","networkSecurityConfig"):
        assert entry in manifest
    for attr in ("allowBackup","usesCleartextTraffic"):
        assert any(attr in line and line.endswith("0x0") for line in manifest.splitlines())
    subprocess.run([TOOLS/"apksigner.bat","verify",APK],stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL,check=True)
    print("Signed debug APK com.handscript.app.authpreview 9. Callback paths, TLS policy, backup and cleartext flags OK.")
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
    print("ZIP integrity OK. Localhost target present. No private-key header, service secret pattern, OpenAI key, JWT, hosted ref, UI test class or seeded address detected.")
    print("APK SHA-256",hashlib.sha256(APK.read_bytes()).hexdigest())

def logs():
    from device import adb
    if adb("emu","avd","name").splitlines()[0]!="Auth02": raise RuntimeError("Wrong AVD")
    data=adb("logcat","-d",raw=True)
    for label,pat in [("Bearer",rb"Bearer [\w.-]{32,}"),("signed JWT",rb"eyJ[\w-]{20,}\.eyJ[\w-]{30,}\.[\w-]{16,}"),
                      ("callback code",rb"callback/(confirm|reset|email)\?code=[a-zA-Z0-9-]{12,}"),
                      ("raw tokens",rb'"(access_token|refresh_token|code_verifier|password)"\s*:\s*"[^"]{8,}"')]:
        print("Current Auth02 logcat buffer",label,"matches",len(re.findall(pat,data)))
if __name__=="__main__":
    verify()
    if "--logs" in sys.argv: logs()
