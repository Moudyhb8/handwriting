"""Independent offline PDF review. No access to a device, profile, model or private JSON."""
import argparse
from hashlib import sha256
import json
from pathlib import Path

import numpy as np
import pymupdf as pdf

PM = Path(__file__).resolve().parents[2]
ROOT = PM.parent
OUT = PM / "comparisons/continuation/v35"
HISTORY = [
    ("V2", ROOT / "Ergebnis_V2/Loesung_Handschrift_V2.pdf"),
    ("V3", ROOT / "Ergebnis_V3/Hausaufgaben_Loesung_V3.pdf"),
    ("V3 mit vorangestellter Formel", ROOT / "Ergebnis_V3/Hausaufgaben_Loesung_V3_Neusatz.pdf"),
    ("V3 kompakt", OUT / "compact.pdf"),
]


def require(condition, label):
    if not condition:
        raise ValueError(label)


def pixels(page):
    image = page.get_pixmap(matrix=pdf.Matrix(2, 2), colorspace=pdf.csGRAY)
    return np.frombuffer(image.samples, np.uint8).reshape((image.height, image.width))


def preview_match(path):
    # Android rounds the A4 bitmap height down. PDF renderers round it up to 1684 pixels.
    png = pdf.Pixmap(pdf.csGRAY, pdf.Pixmap(str(path.with_suffix(".png"))))
    preview = np.frombuffer(png.samples, np.uint8).reshape((png.height, png.width, png.n))[:, :, 0] < 145
    with pdf.open(path) as doc:
        page = pixels(doc[0]) < 145
    require(all(abs(a-b) <= 1 for a,b in zip(page.shape, preview.shape)), "Different preview scale")

    def hits(a,b):
        y, x = np.nonzero(a)
        require(len(y) > 500, "Empty preview")
        padded = np.pad(b, 4)
        neighbourhood = [padded[y+dy, x+dx] for dy in range(2, 7) for dx in range(2, 7)]
        return round(float(np.logical_or.reduce(neighbourhood).mean()), 6)

    a, b = hits(page,preview), hits(preview,page)
    require(min(a,b) > .995, "Different ink positions in " + path.name)
    return dict(pdf_to_preview=a, preview_to_pdf=b)


def visible_rows(page):
    # For these four ruled worksheets only. Omit the footer, pale rules and thin table borders.
    dark = pixels(page)[:1600, 70:-60] < 145
    y = np.where(dark.sum(axis=1) > 6)[0]
    groups = np.split(y, np.where(np.diff(y) > 6)[0]+1)
    return sum(len(group) >= 9 for group in groups)


def inspect(path):
    with pdf.open(path) as doc:
        require(doc.page_count > 0, path.name)
        for page in doc:
            p = pixels(page)
            require((p < 145).sum() > 500, "Blank page in " + path.name)
            require((p[:8] > 145).all() and (p[-8:] > 145).all() and
                    (p[:, :8] > 145).all() and (p[:, -8:] > 145).all(), "Ink at edge of " + path.name)
        return dict(pages=doc.page_count, sha256=sha256(path.read_bytes()).hexdigest())


def comparison():
    target = OUT / "Vergleich.pdf"
    with pdf.open() as pair:
        for index in (0, 1, 2):
            sheet = pair.new_page(width=1226, height=884)
            for column, (title, path) in enumerate((HISTORY[index], HISTORY[-1])):
                x = 12 + column*607
                sheet.insert_text((x, 20), title, fontsize=12)
                with pdf.open(path) as single:
                    rect = single[0].rect
                    require(abs(rect.width-595) < 1 and abs(rect.height-842) < 1, "Unexpected page format")
                    sheet.show_pdf_page(pdf.Rect(x,32,x+rect.width,32+rect.height),single,0)
        data = pair.tobytes(garbage=4, deflate=True)
    target.write_bytes(data)
    require(inspect(target)["pages"] == 3, "Incomplete comparison")


def run():
    data = {"history": {}, "worksheets": {}, "modes": {}, "first_page_match": {}}
    for path in sorted(OUT.glob("*.png")):
        data["first_page_match"][path.stem] = preview_match(path.with_suffix(".pdf"))
    require(len(data["first_page_match"]) == 9, "Missing Android previews")
    for label, path in HISTORY:
        data["history"][label] = inspect(path)
        with pdf.open(path) as doc:
            require(doc.page_count == 1, label)
            data["history"][label]["visible_lines"] = visible_rows(doc[0])
    require([x["visible_lines"] for x in data["history"].values()] == [18,23,23,18], "Check counts visually")
    body = (OUT / "compact.txt").read_text(encoding="utf-8")
    require(body.count("v = s/t") == 1 and body.index("v = s/t") < body.index("v = 12 km"), "Formula order")
    require(body.count("50 min") == 1 and body.count("\t") == 15 and
            all(t in body for t in ("07:38","07:50","07:56","08:20","08:28","0,4 h","30 km/h",
                                      "08:37 - 08:35 = 2 min","2 Minuten zu spät.","KI-Lernhilfe")), "Missing value")
    for lang in ("de", "en"):
        for suffix in ("-input", ""):
            file = f"subjects-{lang}{suffix}.pdf"
            for prefix in (("first/", "") if suffix else ("first/", "second/", "")):
                data["worksheets"][prefix+file] = inspect(OUT / (prefix+file))
            if suffix:
                with pdf.open(OUT / "first" / file) as old, pdf.open(OUT / file) as new:
                    require(old.page_count == new.page_count == 1 and
                            np.array_equal(pixels(old[0]), pixels(new[0])), "Input image differs")
        require(data["worksheets"][f"subjects-{lang}.pdf"]["pages"] == 2, "Unnecessary page break")
        require(data["worksheets"][f"first/subjects-{lang}.pdf"]["pages"] == 3, "Missing first export")
        require(data["worksheets"][f"second/subjects-{lang}.pdf"]["pages"] == 3, "Missing intermediate export")
        bodies = []
        for mode in ("result","working","detailed"):
            name = f"mock-{lang}-{mode}"
            data["modes"]["first/"+name] = inspect(OUT / "first" / f"{name}.pdf")
            data["modes"][name] = inspect(OUT / f"{name}.pdf")
            text = (OUT / f"{name}.txt").read_text(encoding="utf-8")
            require(("4 + 8" in text) == (mode != "result") and "4 · 5 cm = 20 cm" in text, name)
            require(("Das Bild fehlt." if lang == "de" else "The picture is missing.") in text, name)
            require(not any(line.strip() == "12" for line in text.splitlines()), "Repeated numeric result")
            bodies.append(text)
        require(len(set(bodies)) == 3, lang)
    return data


if __name__ == "__main__":
    cli = argparse.ArgumentParser()
    cli.add_argument("--write", action="store_true", help="Regenerate only Vergleich.pdf and Messung.json")
    args = cli.parse_args()
    measured = run()
    if args.write:
        comparison()
        (OUT / "Messung.json").write_text(json.dumps(measured,indent=2,ensure_ascii=False)+"\n", encoding="utf-8")
    else:
        require(measured == json.loads((OUT / "Messung.json").read_text(encoding="utf-8")), "Changed result")
    print("PASS old and new exports, DE/EN input pixels, six synthetic mode sheets")
