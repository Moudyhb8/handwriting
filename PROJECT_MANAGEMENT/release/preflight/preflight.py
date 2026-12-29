"""Read-only inventory checks for HANDWRITING cloud RCs. Never assemble, sign or upload."""
import argparse
import hashlib
from pathlib import Path
import re
import stat
import struct
import sys
import xml.etree.ElementTree as ET
from zipfile import BadZipFile, ZipFile

ROOT = Path(__file__).resolve().parents[3]
PACKAGE = "com.handscript.app"
DEFAULT = ROOT / "release/cloud-rc1"
HASHES = "SHA256SUMS"
BUNDLE = "HANDWRITING.aab"
APK = "HANDWRITING.apk"
DOCS = {"TEST_REPORT.md", "KNOWN_ISSUES.md", "INSTALL.md", "PILOT.md", "PLAY_CHECKLIST.md"}
REQUIRED = DOCS | {BUNDLE, APK, "mapping.txt", "manifest.xml", "screens/index.md"}
LANGUAGES = ("de", "en")
NS = "{http://schemas.android.com/apk/res/android}"
PERMISSIONS = {"android.permission.INTERNET", "android.permission.ACCESS_NETWORK_STATE",
               PACKAGE+".DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION", "com.android.vending.BILLING"}
BLOCKED = re.compile(rb"sk-proj-[A-Za-z0-9_-]{20,}|sb_secret_[A-Za-z0-9_-]{12,}|"
                     rb"-----BEGIN [A-Z ]*PRIVATE KEY-----|"
                     rb"(?:OPENAI_API_KEY|SUPABASE_SERVICE_ROLE_KEY|storePassword|keyPassword)\s*[=:]\s*\S+", re.I)
MAX_ARCHIVE = 512 * 1024**2
MAX_EXPANDED = 1024 * 1024**2
MAX_FILE = 64 * 1024**2


class CheckError(Exception):
    """Fixed diagnostic codes only. No raw file contents or untrusted paths."""


def require(condition, message):
    if not condition:
        raise CheckError(message)


def no_links(path):
    info = path.lstat()
    require(not path.is_symlink() and not (getattr(info, "st_file_attributes", 0) & 0x400), "link or reparse point")
    return info


def inventory(folder, preview):
    require(folder.exists(), "package missing")
    require(stat.S_ISDIR(no_links(folder).st_mode), "package path is not a directory")
    dirs = {"screens", "screens/de", "screens/en"}
    result = {}
    pending = [folder]
    while pending:
        for path in pending.pop().iterdir():
            name = path.relative_to(folder).as_posix()
            info = no_links(path)
            if stat.S_ISDIR(info.st_mode):
                require(name in dirs, "unexpected subdirectory")
                pending.append(path)
                continue
            require(stat.S_ISREG(info.st_mode) and info.st_nlink == 1, "non-regular file or hard link")
            require(name in REQUIRED | {HASHES} or
                    re.fullmatch(r"screens/(de|en)/[0-9]{2}-[a-z0-9-]+\.png", name), "unexpected file")
            maximum = MAX_ARCHIVE if name in {BUNDLE, APK} else MAX_FILE
            require(0 < info.st_size <= maximum, "empty or oversized file")
            result[name] = path
            require(len(result) <= 120, "unexpected number of files")
    missing = (REQUIRED if preview else REQUIRED | {HASHES}) - result.keys()
    require(not missing, "missing " + ", ".join(sorted(missing)))
    for language in LANGUAGES:
        require(any(k.startswith("screens/"+language+"/") for k in result), "missing "+language+" screenshot")
    return result


def digest(path):
    h = hashlib.sha256()
    with path.open("rb") as handle:
        for chunk in iter(lambda: handle.read(1024**2), b""):
            h.update(chunk)
    return h.hexdigest()


def compare(text, computed):
    listed = {}
    for line in text.splitlines():
        match = re.fullmatch(r"([0-9a-f]{64})  ([a-zA-Z0-9./_-]+)", line)
        require(match, "checksum format")
        value, name = match.groups()
        require(name in computed and name not in listed, "duplicate or unknown checksum path")
        listed[name] = value
    require(listed == computed, "incomplete or mismatching checksums")


def manifest(data, code, version):
    require(b"<!DOCTYPE" not in data.upper(), "unexpected XML declaration")
    node = ET.fromstring(data)
    require(node.get("package")==PACKAGE, "package name")
    require(node.get(NS+"versionCode")==str(code) and node.get(NS+"versionName")==version, "version mismatch")
    sdk = node.find("uses-sdk")
    require(sdk is not None and sdk.get(NS+"minSdkVersion")=="26" and
            sdk.get(NS+"targetSdkVersion")=="36", "SDK differs from reviewed project")
    permissions = {child.get(NS+"name") for child in node if child.tag.startswith("uses-permission")}
    require("android.permission.INTERNET" in permissions and permissions <= PERMISSIONS, "review permissions")
    app = node.find("application")
    require(app is not None and all(app.get(NS+key)=="false" for key in ("allowBackup","usesCleartextTraffic"))
            and all(app.get(NS+key,"false")=="false" for key in ("testOnly","debuggable")), "release flags")


def native(data):
    # Same ELF program-header checks as verification/check_rc.py, without reading the old release.
    require(data[:4] == b"\x7fELF" and data[4:6] in (b"\x02\x01",b"\x01\x01"), "ELF format")
    wide = data[4] == 2
    word = "<Q" if wide else "<I"
    start = struct.unpack_from(word, data, 32 if wide else 28)[0]
    size, count = struct.unpack_from("<HH",data,54 if wide else 42)
    require(size == (56 if wide else 32) and 0 < count <= 4096 and
            start + size*count <= len(data), "ELF header bounds")
    alignments = [struct.unpack_from(word,data,i+size-struct.calcsize(word))[0]
                  for i in range(start,start+size*count,size) if struct.unpack_from("<I",data,i)[0]==1]
    require(alignments and all(n >= (16384 if wide else 4096) and n & (n-1) == 0
                               for n in alignments), "ELF load alignment")


def archive(path, bundle):
    mandatory = ({"BundleConfig.pb","base/manifest/AndroidManifest.xml","base/dex/classes.dex"} if bundle
                 else {"AndroidManifest.xml","classes.dex"})
    libs = {}
    with ZipFile(path) as z:
        members = z.infolist()
        require(len(members) <= 50000 and sum(item.file_size for item in members)<=MAX_EXPANDED,
                "archive expansion limit")
        names = {item.filename for item in members}
        require(len(names)==len(members) and mandatory <= names, "archive structure")
        for item in members:
            name = item.filename
            require(not name.startswith("/") and "\\" not in name and ".." not in name.split("/")
                    and not stat.S_ISLNK(item.external_attr >> 16), "archive entry")
            require(not re.search(r"(^|/)(\.env(\..*)?|local\.properties|google-services\.json|"
                                  r"feedback\.csv|[^/]*\.(jks|keystore|p12|pfx|pem|sqlite|db|pdf))$", name, re.I),
                    "private or unexpected archive material")
            require(item.file_size <= MAX_FILE, "oversized archive member")
            data = z.read(item)
            if name in mandatory:
                require(data, "empty component")
            require(not BLOCKED.search(data), "sensitive marker in archive")
            if name.endswith(".dex"):
                require(data.startswith(b"dex\n") and b"MockAiSolver" not in data, "DEX release check")
            if name.endswith(".so"):
                native(data)
                relative = name.removeprefix("base/") if bundle else name
                require(relative not in libs, "ambiguous native library")
                libs[relative] = hashlib.sha256(data).digest()
    require("lib/arm64-v8a/libmlkit_google_ocr_pipeline.so" in libs, "missing arm64 OCR")
    return libs


def verify(folder, code, version, preview=False):
    require(code > 6 and re.fullmatch(r"[0-9]+\.[0-9]+\.[0-9]+",version), "choose a version beyond the archive")
    files = inventory(folder, preview)
    hashes = {name:digest(path) for name,path in sorted(files.items()) if name != HASHES}
    if not preview:
        compare(files[HASHES].read_text(encoding="utf-8-sig"),hashes)
    manifest(files["manifest.xml"].read_bytes(),code,version)
    for name,path in files.items():
        if name in (BUNDLE,APK,HASHES):
            continue
        data = path.read_bytes()
        require(not BLOCKED.search(data), "sensitive marker in package")
        if name.endswith(".md"):
            require(data.decode("utf-8-sig").strip(), "empty release note")
        elif name == "mapping.txt":
            require(b"# compiler: R8" in data and b" -> " in data, "missing R8 mapping")
        elif name.endswith(".png"):
            require(data.startswith(b"\x89PNG\r\n\x1a\n") and data[12:16]==b"IHDR"
                    and data.endswith(b"IEND\xaeB\x60\x82"), "PNG structure")
    index = files["screens/index.md"].read_text(encoding="utf-8-sig")
    require(all(name.removeprefix("screens/") in index for name in files if name.endswith(".png")), "gallery index")
    bundle_libs = archive(files[BUNDLE],True)
    require(archive(files[APK],False)==bundle_libs, "different native libraries in APK and AAB")
    return hashes


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--version-code",type=int,required=True)
    parser.add_argument("--version-name",required=True)
    parser.add_argument("--print-checksums",action="store_true",help="Print a proposal only. No hash verification.")
    options = parser.parse_args()
    try:
        hashes = verify(DEFAULT,options.version_code,options.version_name,options.print_checksums)
    except CheckError as error:
        sys.exit("BLOCKED: "+str(error))
    except (OSError,ValueError,RuntimeError,ET.ParseError,struct.error,BadZipFile,EOFError):
        sys.exit("BLOCKED: invalid or unreadable package data")
    if options.print_checksums:
        print("\n".join(f"{h}  {name}" for name,h in hashes.items()))
    else:
        print(f"Inventory and SHA-256 verified for {len(hashes)} files. No signing or release approval.")


if __name__ == "__main__":
    main()
