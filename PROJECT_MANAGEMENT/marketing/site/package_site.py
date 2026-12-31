"""Build a portable offline preview. Extract the ZIP and open index.html."""
import argparse
from io import BytesIO
from pathlib import Path
import posixpath
import re
from urllib.parse import unquote, urlsplit
from zipfile import ZIP_DEFLATED, ZipFile, ZipInfo


SITE = Path(__file__).resolve().parent
ROOT = SITE.parents[2]
PAGES = ("support", "privacy", "terms", "deletion", "data-safety")
SCREENS = ("10-start", "21-example", "40-preview", "20-library", "30-solver")
ASSETS = ("index.html", "en.html", "icon.svg", "style.css", "site.js",
          "pen.svg", "cycle.svg", "clip.svg", "grain.svg", "original.png", "output.png")


def manifest():
    """Map exact source paths relative to SITE to their portable paths."""
    files = {name: name for name in ASSETS}
    files["../../../release/cloud-preview/Beispiele/Eingaben/A-Wasser.pdf"] = "pdf/A-Wasser.pdf"
    files["../../../release/writing-13/Wasserkreislauf.pdf"] = "pdf/Wasserkreislauf.pdf"
    for name in ("caveat.ttf", "OFL-Caveat.txt"):
        files[f"../../../android/app/src/main/assets/fonts/{name}"] = f"fonts/{name}"
    privacy = "../../release/privacy/site"
    files[f"{privacy}/privacy.css"] = "privacy/privacy.css"
    for lang in ("de", "en"):
        for slug in PAGES:
            files[f"{privacy}/{lang}/{slug}.html"] = f"privacy/{lang}/{slug}.html"
        for slug in SCREENS:
            name = f"{lang.upper()}-{slug}.png"
            files[f"../../screenshots/FULL_APP_AUDIT/{name}"] = f"screens/{name}"
    return files


def portable_text(text, name, files):
    for source, target in files.items():
        if source != target:
            text = text.replace(source, target)
    if name.startswith("privacy/"):
        # Retain the source names in the draft notices as plain text offline.
        text = re.sub(r'<a href="https://[^"]+"[^>]*>(.*?)</a>', r'\1', text, flags=re.S)

    links = re.findall(r'''(?:href|src)\s*=\s*["']([^"']+)["']''', text, re.I)
    if name.endswith((".css", ".svg", ".html")):
        links += re.findall(r'''url\(\s*["']?([^)"'\s]+)''', text, re.I)
    for link in links:
        url = urlsplit(link)
        path = unquote(url.path)
        target = posixpath.normpath(posixpath.join(posixpath.dirname(name), path))
        if url.scheme or url.netloc or (path and target not in files.values()):
            raise ValueError(f"{name} contains a non-local or missing reference: {link}")
    return text.encode("utf-8")


def package(output):
    output = output.resolve()
    if output.suffix.lower() != ".zip" or any(output.is_relative_to(folder) for folder in
            (ROOT / "release", ROOT / "PROJECT_MANAGEMENT/release")):
        raise ValueError("Choose a new .zip file outside the release folders.")
    files = manifest()
    # Validate everything before creating the destination. Never overwrite an archive.
    buffer = BytesIO()
    with ZipFile(buffer, "w") as archive:
        for source, name in files.items():
            path = SITE / source
            if path.suffix in {".html", ".css", ".svg", ".js"}:
                data = portable_text(path.read_text(encoding="utf-8"), name, files)
            else:
                data = path.read_bytes()
            archive.writestr(ZipInfo(name), data, compress_type=ZIP_DEFLATED)
    with output.open("xb") as dest:
        dest.write(buffer.getbuffer())
    print(f"{output} ({len(files)} files)")


if __name__ == "__main__":
    cli = argparse.ArgumentParser(description=__doc__)
    cli.add_argument("output", type=Path, help="Path to a new .zip file")
    try:
        package(cli.parse_args().output)
    except (OSError, ValueError) as error:
        cli.error(str(error))
