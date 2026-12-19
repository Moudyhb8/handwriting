"""Check synthetic examples and Android reports. Run python verification/check.py."""
from argparse import ArgumentParser
from hashlib import sha256
import re
from pathlib import Path
from html.parser import HTMLParser
from struct import unpack
from xml.etree import ElementTree
from zipfile import ZipFile

import pymupdf

parser = ArgumentParser()
parser.add_argument("--device-log", type=Path, help="Read am instrument -w output instead of Gradle connected reports")
options = parser.parse_args()
root = Path(__file__).resolve().parent
build = root.parent / "android/app/build"
for name, pages in (("template-v1", 6), ("synthetic", 6), ("typed", 2),
                    ("result", 1), ("manual-export", 1), ("typed-export", 1),
                    ("Handwriting-Start", 1), ("Handwriting-Komplett", 2),
                    ("Handwriting-Mathe", 1), ("Demo", 2), ("Varianten", 1),
                    ("Mathe-Beispiel", 1), ("Mitschrift-Demo", 3), ("Mitschrift-Ausgabe", 1)):
    with pymupdf.open(root / (name + ".pdf")) as doc:
        assert len(doc) == pages
        for page in doc:
            assert (page.rect.width, page.rect.height) == (595, 842)
            pix = page.get_pixmap(colorspace=pymupdf.csGRAY)
            assert min(pix.samples) < 70
        if name == "Mitschrift-Demo":
            assert all(not page.get_text().strip() and page.get_images() for page in doc)
        if name == "Mitschrift-Ausgabe":
            # Two repeated words, five letters, then the taught sch and four letters.
            masks = doc[0].get_image_info(hashes=True)
            assert len(masks) == 14 and doc[0].get_text().strip() == "1 / 1"
            for first, second in [(0, 7), (1, 8)]:
                assert masks[first]["digest"] == masks[second]["digest"]
            assert masks[9]["width"] > masks[9]["height"]
        if name == "typed":
            assert [page.get_text().strip() for page in doc] == ["Mia mag", "Apfel"]
        if name.endswith("export") or name in ("result", "Mathe-Beispiel", "Varianten"):
            assert len(doc[0].get_images()) >= 4
        print(name, pages, "A4 OK")

# Independent measurement of the actual SAF export with the synthetic Demo.pdf profile.
# Its Helvetica source uses a cap height of 718/1000 em. Undo the demo masks' side
# bearing and shear to compare baseline origins rather than bounding-box edges.
with pymupdf.open(root / "Layout-Eingabe.pdf") as src, pymupdf.open(root / "Layout-Ausgabe.pdf") as dst:
    assert len(src) == len(dst) == 2
    for page, result, count in zip(src, dst, (415, 238)):
        assert page.rect == result.rect
        chars = [(char["c"], char["origin"], span["size"])
                 for block in page.get_text("rawdict")["blocks"] for line in block["lines"]
                 for span in line["spans"] for char in span["chars"] if not char["c"].isspace()]
        chars.sort(key=lambda t: (t[1][1], t[1][0]))
        masks = result.get_image_info()
        assert len(chars) == len(masks) == count
        errors = []
        for (char, (x, y), size), mask in zip(chars, masks):
            target = 70 if char in "acemnorsuvwxz" else 24 if char in ".," else 100
            k = min(target / mask["height"], 145 / mask["width"])
            width, height = mask["width"] * k, mask["height"] * k
            baseline = .7 if char in "gjpqy" else .6 if char == "," else 1
            sx, _, skew, sy, x0, y0 = mask["transform"]
            errors.extend((abs(x0 + skew * baseline - 4 * sx / width - x),
                           abs(y0 + sy * baseline - y),
                           abs(sy * 100 / height / .718 - size)))
        assert max(errors) < .01
        print("Layout", count, "origins and sizes, max error in pt", round(max(errors), 6))


assets = root.parent / "android/app/src/androidTest/assets"
assert (assets / "layers.pdf").read_bytes() == (root / "Ebenen-Eingabe.pdf").read_bytes()
with pymupdf.open(assets / "ocr.pdf") as scan:
    assert not scan[0].get_text().strip() and len(scan[0].get_images()) == 1
print("OCR fixture OK: image only")

# Compare the real layered SAF export and synthetic source independently of PDFBox.
def vectors(page):
    return [{k: v for k, v in path.items() if k != "seqno"} for path in page.get_drawings()]


# This file is the fresh Android SAF acceptance export. Never fall back to the older reference.
accepted = root / "Ebenen-Abnahme.pdf"
assert accepted.read_bytes() != (root / "Ebenen-Ausgabe.pdf").read_bytes()
print("Checking saved SAF export", accepted.name, sha256(accepted.read_bytes()).hexdigest())
with pymupdf.open(root / "Ebenen-Eingabe.pdf") as src, pymupdf.open(accepted) as dst:
    assert len(src) == len(dst) == 5
    assert len(vectors(src[0])) == 7
    for i, (a, b) in enumerate(zip(src, dst)):
        assert (a.mediabox, a.cropbox, a.rotation) == (b.mediabox, b.cropbox, b.rotation)
        assert vectors(a) == vectors(b)
        images = b.get_image_info(hashes=True)
        for original in a.get_image_info(hashes=True):
            assert sum((img["digest"], img["bbox"]) == (original["digest"], original["bbox"])
                       for img in images) == 1
        if i in (1, 3, 4):
            assert a.get_pixmap().samples == b.get_pixmap().samples
            assert a.get_text() == b.get_text()
            continue
        assert a.get_text().strip() and not b.get_text().strip()
        assert not b.get_texttrace()
        assert not any("text" in kind for kind, _ in b.get_bboxlog())
        assert len(images) == (66 if i == 0 else 4)
        chars = [(ch["c"], ch["origin"], span["size"])
                 for block in a.get_text("rawdict")["blocks"] for line in block.get("lines", [])
                 for span in line["spans"] for ch in span["chars"] if not ch["c"].isspace()]
        source_images = {img["digest"] for img in a.get_image_info(hashes=True)}
        masks = [img for img in images if img["digest"] not in source_images]
        assert len(chars) == len(masks)
        dx, dy = [], []
        for (c, (x, y), size), m in zip(chars, masks):
            x0, y0, x1, y1 = m["bbox"]
            # Demo normalizes the descender of g to 30% of its mask height.
            baseline = y0 + (y1-y0) * (0.7 if c == "g" else 1)
            dx.append(abs(x0-x))
            dy.append(abs(baseline-y))
            assert dx[-1] < size * .31 and dy[-1] < .15, (i, c, dx[-1], dy[-1])
        print(f"Page {i+1}: {len(chars)} masks, max left edge vs origin {max(dx):.3f} pt, baseline {max(dy):.3f} pt")
        if i == 2:
            assert b.rotation == 90 and b.cropbox != b.mediabox
            word = pymupdf.Rect(a.get_text("words")[0][:4])
            assert all(word.contains(pymupdf.Rect(img["bbox"])) for img in images)
            assert all(abs(img["bbox"][3] - 88) < .15 for img in images)
        else:
            cells = [img["bbox"] for img in masks if 180 < img["bbox"][1] < 260]
            assert len(cells) == 17
            for x0, y0, x1, y1 in cells:
                assert 38 <= x0 < x1 <= 442 and (x1 <= 250 or x0 >= 250)
                assert y1 <= 220 or 220 <= y0 < y1 <= 260
print("Layered export OK: 5 pages, image digests, vectors, table, rotated crop, text removal and original pages")


comparison = root / "Vergleich"
assert (assets / "demo-accept.pdf").read_bytes() == (root / "Demo.pdf").read_bytes()
with pymupdf.open(assets / "quality.pdf") as source:
    sentence = source[0].get_text().strip()
    assert sentence == "So sieht es aus. So schreibe ich. Sie steht still."
letters = "".join(sentence.split())
for mode in ("Flow", "Layout"):
    renders = set()
    for setting in ("Fest", "Proben", "Natuerlich"):
        with pymupdf.open(comparison / f"{mode}-{setting}.pdf") as doc:
            assert len(doc) == 1
            images = doc[0].get_image_info(hashes=True)
            assert len(images) == len(letters)
            forms = {img["digest"] for char, img in zip(letters, images) if char == "s"}
            assert len(forms) == 1 if setting == "Fest" else len(forms) > 1
            renders.add(sha256(doc[0].get_pixmap(matrix=pymupdf.Matrix(2, 2)).samples).digest())
    assert len(renders) == 3
with pymupdf.open(root / "Schriftvergleich.pdf") as overview:
    assert len(overview) == 2 and all(len(page.get_image_info()) == len(letters)*3 for page in overview)
print("Six distinct mode/setting exports OK, fixed and multiple s masks")

with pymupdf.open(assets / "pages24.pdf") as src, pymupdf.open(comparison / "pages24-output.pdf") as dst:
    assert len(src) == len(dst) == 24
    for a, b in zip(src, dst):
        assert a.rect == b.rect and vectors(a) == vectors(b)
        assert not b.get_texttrace()
        original = a.get_image_info(hashes=True)[0]
        images = b.get_image_info(hashes=True)
        assert len(images) == len("".join(a.get_text().split())) + 1
        assert [(m["digest"],m["bbox"]) for m in images if m["width"]==900] == [(original["digest"],original["bbox"])]
        masks = [m["bbox"] for m in images if m["width"]!=900]
        cell = [r for r in masks if 325 < r[1] < 365]
        assert len([r for r in cell if 32 <= r[0] < r[2] <= 91]) == 6
        assert all(r[2] <= 91 or r[0] >= 91 for r in cell)
        # Horizontal writing, top-to-bottom, same size and tight cells in this specific fixture.
        for r, s in zip(masks, masks[1:]):
            assert r[2] <= s[0] + .02 or r[3] <= s[1] + .02, (b.number, r, s)
print("24 illustrated pages OK, table bounds and adjacent mask separation checked")


def blue_ink(page):
    return page.get_pixmap(matrix=pymupdf.Matrix(2, 2)).samples.count(bytes.fromhex("204198")) > 0


with pymupdf.open(root / "Ebenen-Eingabe.pdf") as src, pymupdf.open(root / "Originalformat-Blau.pdf") as dst:
    assert len(src) == len(dst) == 5
    for i, (a, b) in enumerate(zip(src, dst)):
        assert (a.mediabox, a.cropbox, a.rotation) == (b.mediabox, b.cropbox, b.rotation)
        assert vectors(a) == vectors(b)
        images = b.get_image_info(hashes=True)
        for original in a.get_image_info(hashes=True):
            assert any(img["digest"] == original["digest"] and img["bbox"] == original["bbox"] for img in images)
        if i in (0, 2):
            assert not b.get_texttrace() and len(images) == (66 if i == 0 else 4)
        else:
            assert a.get_pixmap().samples == b.get_pixmap().samples
    assert blue_ink(dst[0])

with pymupdf.open(root / "Neues-Papier.pdf") as dst:
    assert len(dst) == 1
    page = dst[0]
    assert (page.rect.width, page.rect.height) == (595, 842)
    assert len(page.get_image_info()) == 69 and len(vectors(page)) == 95
    assert page.get_text().strip() == "1 / 1" and blue_ink(page)
print("Blue ink, five original pages and 69 masks on squared A4 OK")


class Gallery(HTMLParser):
    def __init__(self):
        super().__init__()
        self.images = set()
        self.pages = set()

    def handle_starttag(self, tag, attrs):
        values = dict(attrs)
        if tag not in ("a", "img"):
            return
        target = values["src" if tag == "img" else "href"]
        if target.startswith("#"):
            return
        path = (root.parent / "Bilder_APP" / target).resolve()
        assert path.is_file(), path
        if tag == "img":
            raw = path.read_bytes()
            assert raw[:8] == bytes.fromhex("89504e470d0a1a0a")
            assert unpack(">II", raw[16:24]) == (int(values["width"]), int(values["height"]))
            self.images.add(sha256(raw).digest())
        elif path.suffix == ".pdf":
            self.pages.add(path)


gallery = Gallery()
gallery.feed((root.parent / "Bilder_APP/index.html").read_text(encoding="utf-8"))
assert len(gallery.images) == 56 and len(gallery.pages) == 14
print("Gallery OK", len(gallery.images), "unique PNGs,", len(gallery.pages), "PDF links")

for reports in ("test-results/testDebugUnitTest", "outputs/androidTest-results/connected/debug"):
    if options.device_log and reports.startswith("outputs/"):
        raw = options.device_log.read_bytes()
        log = raw.decode("utf-16" if raw.startswith((b"\xff\xfe", b"\xfe\xff")) else "utf-8-sig")
        result = re.search(r"OK \((\d+) tests\)\s*$", log)
        assert result and "FAILURES" not in log and "INSTRUMENTATION_FAILED" not in log
        assert "ProfilePdfTest:..." in log and "SmokeNavigationTest:..." in log
        print(options.device_log.name, result.group(1), "passed")
        continue
    cases = []
    for path in (build / reports).rglob("TEST-*.xml"):
        cases.extend(ElementTree.parse(path).findall(".//testcase"))
    assert cases, reports
    assert all(not list(test.iter("failure")) and not list(test.iter("error"))
               and not list(test.iter("skipped")) for test in cases)
    print(reports, len(cases), "passed")

for name in ("apk/debug/app-debug.apk", "bundle/release/app-release.aab"):
    path = build / "outputs" / name
    with ZipFile(path) as output:
        assert output.testzip() is None
        if name.endswith(".aab"):
            assert not any(file.upper().endswith((".RSA", ".DSA", ".EC")) for file in output.namelist())
    print(name, path.stat().st_size, sha256(path.read_bytes()).hexdigest())

manifest = build / "intermediates/merged_manifests/release/processReleaseManifest/AndroidManifest.xml"
permissions = {p.get("{http://schemas.android.com/apk/res/android}name")
               for p in ElementTree.parse(manifest).findall("uses-permission")}
assert not permissions.intersection({"android.permission.CAMERA", "android.permission.INTERNET",
                                    "android.permission.ACCESS_NETWORK_STATE", "com.android.vending.BILLING"})
print("release permissions", sorted(permissions))
