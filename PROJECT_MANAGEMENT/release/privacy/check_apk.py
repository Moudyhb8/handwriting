"""Inspect compiled Android resources in the existing preview, without installing the APK."""
from pathlib import Path
import hashlib
import os
import re
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[3]
SDK = os.environ.get("ANDROID_SDK_ROOT") or os.environ.get("ANDROID_HOME")
sdk = Path(SDK) if SDK else Path(os.environ["LOCALAPPDATA"]) / "Android/Sdk"
aapt = sdk/"build-tools/36.0.0"/("aapt2.exe" if os.name=="nt" else "aapt2")
apk = ROOT/"release/cloud-preview/HANDWRITING-Preview.apk"
domains = {"root","file","database","sharedpref","external","device_root","device_file",
           "device_database","device_sharedpref"}


def dump(*args):
    return subprocess.check_output([aapt,"dump",*args,apk],stderr=subprocess.DEVNULL).decode(
        "utf8","replace").replace("\r","")


def require(ok, label):
    if not ok:
        sys.exit("FAILED "+label)
    print("PASS",label)


def resource(name):
    match = re.search(r"resource (0x[a-f0-9]+) xml/"+name+r"\s",resources)
    if not match:
        sys.exit("Missing XML resource")
    return "@"+match.group(1)


def compiled_xml(name):
    # Resource shrinking may rename XML files, so use the APK's resource table.
    entry = re.search(r"resource 0x[a-f0-9]+ xml/"+re.escape(name)+
                      r"\s+\(\) \(file\) (res/\S+[.]xml)\s", resources)
    if not entry:
        sys.exit("Missing compiled XML file for "+name)
    return dump("xmltree", "--file", entry.group(1))


def attribute(data, name, value):
    return bool(re.search(r":"+name+r"\(0x\w+\)="+re.escape(value)+r"(?:\s|$)",data))


def exclusions(data):
    return (len(re.findall("E: exclude ",data))==len(domains) and "E: include " not in data
            and set(re.findall(r'domain="([^"]+)"',data))==domains and data.count('path="."')==len(domains))


def check_shared_resources(manifest, package):
    require(attribute(manifest,"fullBackupContent",resource("backup_rules"))
            and attribute(manifest,"dataExtractionRules",resource("data_extraction_rules")),
            "both compiled backup resources referenced")
    require(exclusions(compiled_xml("backup_rules")),"nine legacy exclusions")
    settings = compiled_xml("data_extraction_rules")
    cloud, transfer = settings.split("E: device-transfer ")
    require("E: cloud-backup " in cloud and exclusions(cloud) and exclusions(transfer),
            "nine cloud and nine transfer exclusions")
    provider = next(part for part in manifest.split("E: provider ") if '"androidx.core.content.FileProvider"' in part)
    require(attribute(provider,"exported","false") and attribute(provider,"grantUriPermissions","true")
            and attribute(provider,"resource",resource("file_paths")),"private FileProvider")
    paths = compiled_xml("file_paths")
    require(re.findall(r"E: ([\w-]+) ",paths)==["paths","cache-path","cache-path"] and
            sorted(re.findall('path="([^"]+)"',paths))==["exports/","worksheets/"], "two private cache shares")
    require(any(attribute(s,"isolatedProcess","true") and attribute(s,"exported","false")
                for s in re.split(r"\n +E: (?:service|receiver|activity|provider) ",manifest)),
            "private isolated service")
    permissions = set(re.findall(r'uses-permission: name=[\'"]([^\'"]+)',dump("permissions")))
    require(permissions=={"android.permission.ACCESS_NETWORK_STATE","android.permission.INTERNET",
                          package+".DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"},
            "no broad file, media, camera or billing permission")


if __name__=="__main__":
    if not __debug__ or not aapt.is_file() or not apk.is_file():
        sys.exit("Use Python, Android SDK Build Tools 36.0.0 and the generated preview APK.")
    print("Preview APK SHA256",hashlib.sha256(apk.read_bytes()).hexdigest())
    manifest = dump("xmltree","--file","AndroidManifest.xml")
    resources = dump("resources")
    require(attribute(manifest,"allowBackup","false") and attribute(manifest,"usesCleartextTraffic","false")
            and "networkSecurityConfig(" not in manifest and "debuggable(" not in manifest,
            "private release configuration, no cleartext")
    check_shared_resources(manifest,"com.handscript.app")
