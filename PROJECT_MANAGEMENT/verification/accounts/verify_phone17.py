"""Verify the signed phone APK locally. Never log build configuration or key material."""
import hashlib
import re
import subprocess
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
sys.path.insert(0, str(ROOT / "PROJECT_MANAGEMENT/release/privacy"))
import check_apk

CODE, VERSION = (18, "1.0.4") if "--18" in sys.argv else (17, "1.0.3")
DIR = ROOT / f"android/app/build/phone{CODE}"
APK = DIR / "outputs/apk/release/app-release.apk"
OLD = ROOT / "release/writing-13/HANDWRITING-13.apk"
PACKAGE = "com.handscript.app.ui11"
SCHEME = "com.handscript.app.auth"


def signing_certificate(path):
    result = subprocess.check_output(
        [check_apk.aapt.with_name("apksigner.bat"), "verify", "--print-certs", path],
        stderr=subprocess.DEVNULL,
    )
    certs = re.findall(rb"Signer #\d+ certificate SHA-256 digest: ([0-9a-f]{64})", result)
    if len(certs) != 1:
        raise SystemExit("Single verified signer required")
    return certs[0]


def verify():
    require = check_apk.require
    require(signing_certificate(APK) == signing_certificate(OLD), "same signer as version 13")
    check_apk.apk = APK
    manifest = check_apk.dump("xmltree", "--file", "AndroidManifest.xml")
    check_apk.resources = check_apk.dump("resources")
    badge = check_apk.dump("badging")
    require(f"package: name='{PACKAGE}' versionCode='{CODE}' versionName='{VERSION}'" in badge
            and badge.count("launchable-activity:") == 1, "in-place phone ID, version and launcher")
    require(check_apk.attribute(manifest, "allowBackup", "false")
            and check_apk.attribute(manifest, "usesCleartextTraffic", "false")
            and "networkSecurityConfig(" not in manifest and "debuggable(" not in manifest,
            "release without lab trust, backup, cleartext or debugging")
    require(all(f'"{item}"' in manifest for item in (SCHEME, "callback", "/confirm", "/reset", "/email"))
            and f'"{PACKAGE}.auth"' not in manifest, "release callback scheme and paths")
    check_apk.check_shared_resources(manifest, PACKAGE)
    config = (DIR / "generated/source/buildConfig/release/com/handscript/app/BuildConfig.java").read_text()
    require(all(flag in config for flag in (
        "HW_AUTH = true;", "HW_LUNA = true;", "USE_MOCK_AI = false;", f'AUTH_SCHEME = "{SCHEME}";'
    )), "account enabled, no mock AI, matching client redirect")
    with zipfile.ZipFile(APK) as archive:
        dex = b"".join(archive.read(name) for name in archive.namelist() if name.endswith(".dex"))
    url = re.search(r'SUPABASE_URL = "(https://[a-z0-9-]+[.]supabase[.]co)";', config)
    require(url and url.group(1).encode() in dex and b"sb_publishable_loopback" not in dex,
            "configured HTTPS service packaged instead of the loopback lab")
    if CODE == 18:
        require(signing_certificate(APK) == signing_certificate(ROOT / "release/phone-17/HANDWRITING-17.apk"),
                "same signer as version 17")
    print(hashlib.sha256(APK.read_bytes()).hexdigest(), f" HANDWRITING-{CODE}.apk")


if __name__ == "__main__":
    verify()
