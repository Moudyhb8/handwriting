import csv
from collections import defaultdict
from pathlib import Path
import pymupdf as pdf

project = Path(__file__).resolve().parents[2]
evidence = project / "PROJECT_MANAGEMENT" / "test-results"
release = project / "release"


def load_rows(path):
    with path.open(encoding="utf-8", newline="") as handle:
        return list(csv.DictReader(handle, delimiter="\t"))


def density(page):
    # Summed darkness rather than a hard black threshold also counts edge pixels.
    values = page.get_pixmap(matrix=pdf.Matrix(4, 4), colorspace=pdf.csGRAY).samples
    return 255 * len(values) - sum(values)


def check():
    a = load_rows(evidence / "Schrift_12" / "Nachher.tsv")
    b = load_rows(evidence / "Schrift_13" / "Schrift.tsv")
    assert len(a) == len(b) == 653
    for old, new in zip(a, b):
        assert old.keys() == new.keys()
        assert all(old[k] == new[k] for k in old if k != "pen"), old["offset"]
        assert float(old["pen"]) == 11 and abs(float(new["pen"]) - 6.24) < .001
    print("653/653 Zeichen, Positionen, Größen und Schreiblinien unverändert")
    print("Nennbreite 11,00 auf 6,24 je 100 Einheiten Versalhöhe")
    for filename in ["Wasserkreislauf.pdf", "Schriftprobe.pdf"]:
        with pdf.open(release / "writing-12" / filename) as old, pdf.open(release / "writing-13" / filename) as new:
            assert len(old) == len(new)
            for i, (left, right) in enumerate(zip(old, new)):
                assert left.rect == right.rect
                before, after = density(left), density(right)
                assert 0 < after < before
                print(f"{filename} Seite {i+1} · {right.rect.width} × {right.rect.height} pt · Flächendeckung um {100*(1-after/before):.1f} % geringer")
            if filename == "Wasserkreislauf.pdf":
                checked = defaultdict(int)
                for row in b:
                    ch = row["char"]
                    if ch not in "äöüÄÖÜi.":
                        continue
                    em = float(row["em"])
                    x = float(row["x"])
                    w = float(row["width"]) * em * float(row["fit"])
                    top = float(row["inkTop"])
                    mark = pdf.Rect(x - .08, top - 4*em, x + w + .08, top + 8*em)
                    pixels = new[int(row["page"])].get_pixmap(matrix=pdf.Matrix(12,12), clip=mark, colorspace=pdf.csGRAY)
                    assert any(c < 100 for c in pixels.samples), (ch, row["offset"])
                    if ch in "äöüÄÖÜ":
                        samples = pixels.samples
                        mid = pixels.width // 2
                        assert any(c < 100 and i % pixels.width < mid for i, c in enumerate(samples))
                        assert any(c < 100 and i % pixels.width >= mid for i, c in enumerate(samples))
                    checked[ch] += 1
                print("Sichtbare Punkte und Satzzeichen", dict(checked))


if __name__ == "__main__":
    check()
