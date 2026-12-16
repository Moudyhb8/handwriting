"""Check synthetic examples and Android reports. Run python verification/check.py."""
from hashlib import sha256
from pathlib import Path
from html.parser import HTMLParser
from struct import unpack
from xml.etree import ElementTree
from zipfile import ZipFile

import pymupdf

root = Path(__file__).resolve().parent
build = root.parent / "android/app/build"
for name, pages in (("template-v1", 6), ("synthetic", 6), ("typed", 2),
                    ("result", 1), ("manual-export", 1), ("typed-export", 1),
                    ("Handwriting-Start", 1), ("Handwriting-Komplett", 2),
                    ("Handwriting-Mathe", 1), ("Demo", 2), ("Varianten", 1),
                    ("Mathe-Beispiel", 1)):
    with pymupdf.open(root / (name + ".pdf")) as doc:
        assert len(doc) == pages
        for page in doc:
            assert (page.rect.width, page.rect.height) == (595, 842)
            pix = page.get_pixmap(colorspace=pymupdf.csGRAY)
            assert min(pix.samples) < 70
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


with pymupdf.open(root / "Ebenen-Eingabe.pdf") as src, pymupdf.open(root / "Ebenen-Ausgabe.pdf") as dst:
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
        assert len(images) == (66 if i == 0 else 4)
        if i == 2:
            assert b.rotation == 90 and b.cropbox != b.mediabox
            word = pymupdf.Rect(a.get_text("words")[0][:4])
            assert all(word.contains(pymupdf.Rect(img["bbox"])) for img in images)
            assert all(abs(img["bbox"][3] - 88) < .15 for img in images)
        else:
            for x0, y0, x1, y1 in (img["bbox"] for img in images if 180 < img["bbox"][1] < 260):
                assert 38 <= x0 < x1 <= 442 and (x1 <= 250 or x0 >= 250)
                assert y1 <= 220 or 220 <= y0 < y1 <= 260
print("Layered export OK: 5 pages, image digests, vectors, table, rotated crop, text removal and original pages")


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
assert len(gallery.images) == 38 and len(gallery.pages) == 10
print("Gallery OK", len(gallery.images), "unique PNGs,", len(gallery.pages), "PDF links")

for reports in ("test-results/testDebugUnitTest", "outputs/androidTest-results/connected/debug"):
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
