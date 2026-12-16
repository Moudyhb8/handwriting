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
assert len(gallery.images) == 28 and len(gallery.pages) == 8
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
