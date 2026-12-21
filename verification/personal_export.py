"""Run from the repo with Python 3 and PyMuPDF. Check real Android exports and produce a comparison."""
import csv
import hashlib
from collections import Counter, defaultdict
from pathlib import Path

import pymupdf as pdf

ROOT = Path(__file__).resolve().parents[1] / "test_files"
REPORT = ROOT / "V3"


def read_rows(file):
    with file.open(encoding="utf-8", newline="") as stream:
        return list(csv.DictReader(stream, delimiter="\t"))


def region(row):
    x, y = float(row["x"]), float(row["y"])
    if float(row["pt"]) == 25:
        return "Titel"
    if 318 < y < 463:
        return "Zeiten" if x < 159 and y > 355 else "Tabelle"
    return "Fließtext" if float(row["pt"]) == 12 else "Überschriften"


def check(source, result, name, table=True):
    original, out = pdf.open(source), pdf.open(result)
    assert len(original) == len(out) == 1
    page, rendered = original[0], out[0]
    assert page.rect == rendered.rect
    original_paths, output_paths = page.get_drawings(), rendered.get_drawings()
    assert len(original_paths) == len(output_paths)
    for before, after in zip(original_paths, output_paths):
        for key in ("type", "items", "width", "color", "fill"):
            assert before[key] == after[key]
    meta = (REPORT / (name + ".txt")).read_text(encoding="utf-8").splitlines()
    assert meta[4] == "[]", "Layout reported overflow or collision"
    body = "\n".join(meta[5:])
    rows = read_rows(REPORT / (name + ".tsv"))
    chars = [c for b in page.get_text("rawdict")["blocks"] for line in b["lines"]
             for span in line["spans"] for c in span["chars"] if c["c"].strip()]
    assert "".join(c["c"] for c in chars) == "".join(r["text"] for r in rows)
    # Text masks and residual font glyphs have separate PDF drawing streams.
    masks = iter(b for b in rendered.get_text("dict")["blocks"] if b["type"] == 1)
    fallback = iter(c for s in rendered.get_texttrace() for c in s["chars"])
    counts, sections, samples = Counter(), defaultdict(Counter), defaultdict(set)
    lines, cells = {}, defaultdict(str)
    offset = 0
    last = None
    intra, inter = [], []
    for r in rows:
        label = r["text"]
        start = int(r["offset"])
        assert body[start:start+len(label)] == label
        x, y = chars[offset]["origin"]
        assert abs(float(r["x"])-x) < .02 and abs(float(r["y"])-y) < .02
        offset += len(label)
        origin = r["origin"]
        counts[origin] += len(label)
        sections[region(r)][origin] += len(label)
        if origin == "FALLBACK":
            code, _, _, bounds = next(fallback)
            assert chr(code) == label and r["source"] == "system"
            box = pdf.Rect(bounds)
            # PDF font rectangles include ascender space. Check visible ink in this anchor.
            visible = pdf.Rect(float(r["left"]), y-float(r["pt"]), float(r["left"])+float(r["advance"]), y+2)
            pixels = rendered.get_pixmap(matrix=pdf.Matrix(8,8), clip=visible, colorspace=pdf.csGRAY)
            assert min(pixels.samples)<128
        else:
            image = next(masks)
            alpha = pdf.Pixmap(image["mask"])
            assert hashlib.sha256(alpha.samples).hexdigest() == r["mask"]
            box = pdf.Rect(image["bbox"])
            x0 = float(r["left"]) + float(r["shear"])*(image["transform"][5]-float(r["baseline"]))
            assert abs(x0-image["transform"][4]) < .02
            assert abs(float(r["w"])-image["transform"][0]) < .02
            assert abs(float(r["h"])-image["transform"][3]) < .02
            if origin == "SAMPLE":
                assert r["source"] == "notes"
                samples[label].add(r["variant"])
            else:
                assert origin == "ESTIMATE" and r["source"] in ("personal-umlaut", "caveat-estimate")
        assert box in rendered.rect
        if last and last[0] == y:
            gap = box.x0-last[1]
            if origin != "FALLBACK" and last[3] != "FALLBACK":
                assert gap >= -.02, (name, label, gap)
                (intra if start == last[2] else inter).append(gap)
        last = y, box.x1, start+len(label), origin
        lines.setdefault(y, pdf.Rect(box))
        lines[y] |= box
        if table and 318 < y < 463:
            left, right = (57, 159) if x < 159 else (159, 538)
            top = 318.89 + 36 * int((y-318.89)//36)
            assert box in pdf.Rect(left+1, top+1, right-1, top+35)
            cells[(top, left)] += label
    assert next(masks, None) is None and next(fallback, None) is None
    ordered = [lines[y] for y in sorted(lines)]
    assert all(a.y1 < b.y0 for a,b in zip(ordered, ordered[1:]))
    if table:
        assert len(rows) <= 480 and offset == 480
        assert len(cells) == 8
        assert [cells[k] for k in sorted(cells) if k[1] == 57][1:] == ["19:30", "20:00", "20:15"]
        for (top,left), value in cells.items():
            right = 159 if left == 57 else 538
            text = page.get_textbox(pdf.Rect(left,top,right,top+36))
            assert "".join(text.split()) == value
    print(name, dict(counts), "Masks", sum(r["mask"] != "-" for r in rows))
    print("Forms with several samples", {k:len(v) for k,v in samples.items() if len(v)>1})
    for key, values in sections.items():
        print(key, dict(values))
    print("Smallest adjacent letter and word gaps between masks", round(min(intra),2), round(min(inter),2))
    print("Connections", dict(Counter(r["text"] for r in rows if len(r["text"])>1)))
    return meta[:3]


def verify_previous():
    # Project test data only. The archived profile is known to be produced by
    # writeDemoSheet. "sheet-v2" alone is never evidence of a human writer.
    old = pdf.open(ROOT / "test_2_ausgabe.pdf")[0]
    rows = read_rows(ROOT / "Vergleich" / "Export.tsv")
    trace = read_rows(REPORT / "V2-Formen.tsv")
    masks = [b for b in old.get_text("dict")["blocks"] if b["type"] == 1]
    shapes = defaultdict(set)
    assert len(rows) == len(trace) == len(masks) == 480
    assert not old.get_texttrace()
    for row, item, image in zip(rows, trace, masks):
        assert row["text"] == item["Zeichen"] and row["offset"] == item["Offset"]
        assert row["origin"] == "SAMPLE" and row["source"] == "sheet-v2"
        digest = hashlib.sha256(pdf.Pixmap(image["mask"]).samples).hexdigest()
        assert digest == item["Alpha-SHA256"]
        shapes[row["text"]].add(digest)
    assert len(shapes) == 55
    assert {k:len(v) for k,v in shapes.items() if len(v)>1} == {"s":3}


def comparison():
    """Place source PDF clips side by side, without redrawing or retyping their contents."""
    out = pdf.open()
    v2 = pdf.open(ROOT / "test_2_ausgabe.pdf")
    v3 = pdf.open(ROOT / "test_3_ausgabe.pdf")
    control = pdf.open(REPORT / "Kontrolle-V2.pdf")
    notes = pdf.open(ROOT / "test_1_schrift.pdf")
    extra = pdf.open(REPORT / "Absatz.pdf")
    plain = pdf.open(REPORT / "Neuer-Absatz.pdf")
    ink = (.075, .16, .21)
    accent = (.02, .38, .36)
    quiet = (.27, .35, .39)
    rule = (.78, .84, .85)

    def label(x, y, value, size=12, bold=False, color=ink):
        page.insert_text((x,y), value, fontname="hebo" if bold else "helv", fontsize=size, color=color)

    def clip(doc, x, y, box, zoom=1):
        region = pdf.Rect(box)
        dest = pdf.Rect(x,y,x+zoom*region.width,y+zoom*region.height)
        page.show_pdf_page(dest,doc,0,clip=region)

    def header(index, title, caption):
        label(39, 38, "HANDWRITING    /    ANDROID    /    0"+str(index), 11, True, accent)
        label(38, 77, title, 26, True)
        label(39, 102, caption, 13, False, quiet)
        page.draw_line((38,121),(1082,121),color=rule)

    for index, left in enumerate([v2,control], 1):
        page = out.new_page(width=1120,height=692)
        if index == 1:
            header(1,"Nachthimmel  /  Schriftproben im Vergleich",
                   "Gleicher Ausschnitt und Maßstab. Die ursprüngliche Ausgabe 1 fehlt. Beide Testläufe nutzen die unveränderte test_1_suppose.pdf.")
            label(39,154,"Version 2   /   Synthetische Vorlage",16,True)
            label(39,175,"480 Zeichen aus der Demo-Vorlage. Nur das s hat mehrere Formen.",11,False,quiet)
        else:
            header(2,"Kontrolllauf  /  Was ändert das Schreibmodell?",
                   "Identische Notizproben, Revision 1, Seed 35 und Originalformat bei 100 %. Nur die Render-Version wurde umgeschaltet.")
            label(39,154,"Renderer 2   /   Kontrolllauf mit den Notizen",16,True)
            label(39,175,"Neu erzeugte Kontrolle mit dem Profil der rechten Seite.",11,False,quiet)
        label(579,154,"Version 3   /   Gescanntes Notizprofil",16,True,accent)
        label(579,175,"442 Zeichen aus den Notizen, 33 Annäherungen, 5 in Ersatzschrift.",11,False,quiet)
        for x,doc in [(38,left),(578,v3)]:
            for y, box in [(196,(45,58,550,120)),(267,(45,128,550,251)),(409,(45,271,550,472))]:
                clip(doc,x,y,box)
        page.draw_line((560,143),(560,608),color=rule)
        page.draw_line((38,625),(1082,625),color=rule)
        label(39,652,"Uhrzeiten",12,True,accent)
        label(112,652,"Die 9 in 19:30 kommt rechts aus der Ersatzschrift. Für alle übrigen Stellen der Zeiten gab es persönliche Proben.",12)
        label(39,673,"Die Notizen belegen die sichtbaren Formen. Die Zuordnung zur Handschrift von Version 1 bleibt offen.",11,False,quiet)
    page=out.new_page(width=1120,height=720)
    header(3,"Neuer Absatz  /  Übertragung auf unbekannte Wörter",
           "Bei beiden Ausschnitten bleibt das Seitenformat erhalten. Der neue Text wurde als eigene getippte PDF importiert.")
    label(39,155,"Eingabe",15,True)
    clip(plain,38,172,(45,103,550,168),1.85)
    label(39,319,"Ausgabe 3   /   97 Zeichen aus Proben und 12 Annäherungen",15,True,accent)
    clip(extra,38,333,(45,103,550,168),1.85)
    page.draw_line((38,477),(1082,477),color=rule)
    label(39,508,"Schriftquelle   /   test_1_schrift.pdf, Seite 1",15,True)
    label(39,532,"Ausschnitt aus den mathematischen Notizen. Ein handgeschriebener Vergleichsabsatz liegt nicht vor.",12,False,quiet)
    clip(notes,38,547,(91,154,531,218),2.18)
    out.set_metadata({"title":"HANDWRITING · Vergleich der Schriftproben und des Schreibmodells"})
    out.save(REPORT / "Vergleich.pdf", garbage=4, deflate=True)


if __name__ == "__main__":
    verify_previous()
    typed = ROOT / "test_1_suppose.pdf"
    assert hashlib.sha256(typed.read_bytes()).hexdigest() == "949d5578eb64a8750401227200a0d0178f6c4f514dd012a7c5079940cbf5415e"
    identity = check(typed, ROOT / "test_3_ausgabe.pdf", "Export")
    assert check(typed, REPORT / "Kontrolle-V2.pdf", "Kontrolle-V2") == identity
    assert check(REPORT / "Neuer-Absatz.pdf", REPORT / "Absatz.pdf", "Absatz", False) == identity
    comparison()
