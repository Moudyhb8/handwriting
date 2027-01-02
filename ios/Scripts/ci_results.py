"""Validate the Release application and export only portable simulator results."""
from __future__ import annotations

import argparse
import html
import json
import os
from pathlib import Path, PurePosixPath
import plistlib
import re
import shutil
import subprocess
import tempfile
from zipfile import ZipFile

FAMILIES = ("iPhone", "iPad")
MIN_TESTS = 65
IMAGE_FORMATS = {b"\x89PNG\r\n\x1a\n": "png", b"\xff\xd8\xff": "jpg"}


def require(valid, message):
    if not valid:
        raise ValueError(message)


def simulator_targets(devices):
    # Pick a compatible runtime, then choose a representative size within it.
    best = {}
    for platform, group in devices.items():
        match = re.search(r"\.iOS-(\d+)-(\d+)(?:-\d+)?$", platform)
        if not match or int(match[1]) < 17:
            continue
        version = tuple(map(int, match.groups()))
        for device in group:
            name = device.get("name", "")
            family = next((f for f in FAMILIES if name.startswith(f)), None)
            if not family or not device.get("isAvailable", True) or not device.get("udid"):
                continue
            priority = (version, name in {"iPhone 17", "iPhone 16", "iPad (A16)"})
            if family not in best or priority > best[family][0]:
                best[family] = (priority, device["udid"])
    return [(family, best[family][1]) for family in FAMILIES if family in best]


def verify_app(archive: Path):
    root = "Handwriting.app/"
    with ZipFile(archive) as bundle:
        names = bundle.namelist()
        require(names and len(set(names)) == len(names), "Leeres ZIP oder doppelte Einträge")
        for name in names:
            path = PurePosixPath(name)
            require(name.startswith(root) and ".." not in path.parts and "\\" not in name,
                    "Unerwartete Datei außerhalb des App-Pakets")
            require(not any(p.endswith((".xctest", ".xctrunner", ".xcresult")) for p in path.parts),
                    "Testziel im App-Paket")
            require(path.name != "Review-16.json" and
                    path.suffix.lower() not in {".pdf", ".mobileprovision", ".swift", ".p12", ".pem", ".key"},
                    "Prüfdatei, Quelltext oder Signiermaterial im App-Paket")
        require(bundle.testzip() is None, "Defekte ZIP-Datei")
        for filename in ("Handwriting", "Info.plist", "HandTraces.json", "Assets.car", "caveat.ttf", "PrivacyInfo.xcprivacy"):
            require(root + filename in names and bundle.getinfo(root + filename).file_size > 0,
                    "Fehlende App-Datei " + filename)
        info = plistlib.loads(bundle.read(root + "Info.plist"))
        require(info.get("CFBundleExecutable") == "Handwriting", "Falsches ausführbares Programm")
        require(info.get("CFBundlePackageType") == "APPL", "Kein App-Bundle")
        require(info.get("CFBundleSupportedPlatforms") == ["iPhoneSimulator"], "Kein iOS-Simulator-Build")
        require(set(info.get("UIDeviceFamily", ())) == {1, 2}, "iPhone oder iPad fehlt")
        require(len(json.loads(bundle.read(root + "HandTraces.json"))) >= 127, "Zeichenformen fehlen")
        print("Geprüftes Simulatorpaket für iPhone und iPad", archive.name)


def xcresult(*args):
    return subprocess.check_output(["xcrun", "xcresulttool", *map(str, args)])


def collect_files(source: Path, destination: Path):
    # Xcode can use opaque attachment filenames. Identify PDFs and images by
    # their data rather than copying the manifest, logs or diagnostic archives.
    files = []
    for path in sorted(source.rglob("*")):
        if path.is_symlink() or not path.is_file():
            continue
        with path.open("rb") as stream:
            header = stream.read(16)
        image = next((ext for magic, ext in IMAGE_FORMATS.items() if header.startswith(magic)), None)
        if header.startswith(b"%PDF-"):
            name = "Wasserkreislauf-iOS.pdf"
            if name in files:
                name = f"Dokument-{len(files) + 1}.pdf"
        elif image:
            name = f"Bild-{len(files) + 1:02d}.{image}"
        elif header[4:8] == b"ftyp" and header[8:12] in (b"heic", b"heix", b"mif1"):
            name = f"Bild-{len(files) + 1:02d}.png"
            subprocess.run(["sips", "-s", "format", "png", str(path), "--out", str(destination / name)],
                           check=True, stdout=subprocess.DEVNULL)
            files.append(name)
            continue
        else:
            continue
        shutil.copyfile(path, destination / name)
        files.append(name)
    return files


def report(source: Path, output: Path, run=xcresult) -> bool:
    output.mkdir(parents=True, exist_ok=True)
    records = []
    for family in FAMILIES:
        target = output / family
        target.mkdir(exist_ok=True)
        bundle = source / (family + ".xcresult")
        record = {"device": family, "passed": 0, "total": 0, "files": [], "issues": []}
        records.append(record)
        issues = record["issues"]
        if not bundle.is_dir():
            issues.append("Kein Xcode-Ergebnis. Prüfe das Build-Protokoll.")
            continue
        try:
            stats = json.loads(run("get", "test-results", "summary", "--path", bundle))
            record["passed"] = int(stats.get("passedTests", 0))
            record["total"] = int(stats.get("totalTestCount", 0))
            if (record["passed"] != record["total"] or record["passed"] < MIN_TESTS or
                    stats.get("failedTests", 0) or stats.get("skippedTests", 0)):
                issues.append("Die Tests sind unvollständig oder fehlgeschlagen.")
        except (OSError, ValueError, TypeError, subprocess.CalledProcessError):
            issues.append("Xcode konnte die Testzahlen nicht liefern.")
        try:
            with tempfile.TemporaryDirectory() as tmp:
                folder = Path(tmp) / "attachments"
                run("export", "attachments", "--path", bundle, "--output-path", folder)
                record["files"] = collect_files(folder, target)
            if "Wasserkreislauf-iOS.pdf" not in record["files"]:
                issues.append("Die Vergleichs-PDF fehlt.")
            if sum(name.endswith((".png", ".jpg")) for name in record["files"]) < 4:
                issues.append("Es fehlen Bildschirmaufnahmen.")
        except (OSError, subprocess.CalledProcessError):
            issues.append("Der Export der Anhänge ist fehlgeschlagen.")

    (output / "Ergebnisse.json").write_text(json.dumps(records, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    page = ['''<!doctype html><html lang="de"><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Handwriting · Simulatortests</title>
<style>
body{font:1rem/1.5 system-ui,sans-serif;background:#f5f6fb;color:#192342;margin:0 auto;padding:4vw;max-width:1180px}
header{color:#4246c9;font-weight:700}h1{font-size:clamp(2rem,4vw,3rem);margin:.3em 0;letter-spacing:-.04em}
section{padding:1.5rem;background:white;border-radius:22px;margin-top:1.5rem}
h2{margin:0}a{color:#303eb0;font-weight:600}strong{color:#92253d}
.gallery{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,210px),1fr));gap:16px;margin-top:20px}
img{width:100%;height:auto;border-radius:12px;border:1px solid #e1e4f0}
</style><header>Handwriting</header><main><h1>Simulatortests</h1>
<p>Öffne eine Aufnahme für die volle Größe. Die Bilder zeigen die Testläufe in Xcode.</p>''']
    summary = ["## Simulatortests", ""]
    for record in records:
        family = record["device"]
        result = f'{record["passed"]} von {record["total"]} Tests bestanden'
        page += [f"<section><h2>{family}</h2><p>{result}</p>"]
        summary.append(f"- **{family}** · {result}")
        for issue in record["issues"]:
            page.append(f"<p><strong>{html.escape(issue)}</strong></p>")
            summary.append("  - " + issue)
        gallery = []
        for name in record["files"]:
            href = family + "/" + name
            if name.endswith(".pdf"):
                page.append(f'<p><a href="{href}">{name}</a></p>')
            else:
                gallery.append(f'<a href="{href}"><img alt="{family} · {name}" src="{href}"></a>')
        page += ['<div class="gallery">', *gallery, "</div></section>"]
    page.append("</main></html>")
    (output / "index.html").write_text("\n".join(page) + "\n", encoding="utf-8")
    summary += ["", "Für die Galerie das Testarchiv entpacken und **index.html** öffnen."]
    text = "\n".join(summary) + "\n"
    print(text)
    if os.environ.get("GITHUB_STEP_SUMMARY"):
        with open(os.environ["GITHUB_STEP_SUMMARY"], "a", encoding="utf-8") as file:
            file.write(text)
    return all(not record["issues"] for record in records)


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    commands = parser.add_subparsers(dest="action", required=True)
    commands.add_parser("targets").add_argument("devices", type=Path)
    commands.add_parser("app").add_argument("archive", type=Path)
    reports = commands.add_parser("results")
    reports.add_argument("source", type=Path)
    reports.add_argument("output", type=Path)
    args = parser.parse_args()
    if args.action == "targets":
        devices = json.loads(args.devices.read_text(encoding="utf-8"))["devices"]
        for family, udid in simulator_targets(devices):
            print(family, udid)
    elif args.action == "app":
        verify_app(args.archive)
    elif not report(args.source, args.output):
        raise SystemExit(1)
