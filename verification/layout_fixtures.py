"""Generate freely reusable text-only material with known PDF point coordinates."""
from pathlib import Path
import pymupdf as pdf

root = Path(__file__).resolve().parent
assets = root.parent / "android/app/src/androidTest/assets"
assets.mkdir(parents=True, exist_ok=True)

with pdf.open() as doc:
    def line(x, y, size, text, strong=False):
        page.insert_text((x, y), text, fontsize=size, fontname="hebo" if strong else "helv",
                         color=(.10, .16, .29) if strong else (.18, .24, .33))

    page = doc.new_page(width=480, height=610)
    line(38, 42, 11, "BIOLOGIE   /   KAPITEL 03", True)
    line(386, 42, 11, "12. März")
    line(38, 111, 34, "Der Wasserkreislauf", True)
    line(38, 145, 15, "Wie gelangt das Wasser vom Meer in die Wolken?")
    line(38, 211, 20, "1   Verdunstung", True)
    line(260, 211, 20, "2   Kondensation", True)
    line(38, 240, 13, "Die Sonne erwärmt das Meer.")
    line(38, 262, 13, "Wasser verdunstet und steigt")
    line(38, 284, 13, "als Wasserdampf auf.")
    line(260, 240, 13, "Die Luft kühlt sich ab.")
    line(260, 262, 13, "Kleine Tropfen entstehen")
    line(260, 284, 13, "und bilden Wolken.")
    line(38, 348, 20, "3   Niederschlag", True)
    line(38, 378, 13, "Werden die Tropfen zu schwer, fallen sie als Regen zur Erde.")
    line(38, 400, 13, "Über Flüsse gelangt das Wasser zurück ins Meer.")
    line(38, 474, 14, "Aufgabe", True)
    line(38, 499, 14, "Zeichne den Kreislauf und beschrifte die drei Stationen.")
    line(38, 571, 10, "Lernblatt   /   Natur und Umwelt")
    line(415, 571, 10, "1 / 2")
    page = doc.new_page(width=640.5, height=402.25)
    line(38, 40, 11, "BIOLOGIE   /   KAPITEL 03", True)
    line(38, 99, 30, "Wasser im Alltag", True)
    line(38, 139, 14, "Ordne den Beobachtungen den passenden Fachbegriff zu.")
    for x, label, first, second in (
        (38, "Beispiel A", "Ein nasses Handtuch", "trocknet in der Sonne."),
        (240, "Beispiel B", "Der Spiegel beschlägt", "nach dem Duschen."),
        (441, "Beispiel C", "Aus dunklen Wolken", "fallen Regentropfen.")):
        line(x, 209, 18, label, True)
        line(x, 241, 13, first)
        line(x, 263, 13, second)
    line(38, 367, 10, "Lernblatt   /   Natur und Umwelt")
    line(572, 367, 10, "2 / 2")
    data = doc.tobytes(garbage=4, deflate=True, no_new_id=True)
    (assets / "positions.pdf").write_bytes(data)
    (root / "Layout-Eingabe.pdf").write_bytes(data)

with pdf.open() as doc:
    for rotation in (0, 90, 180, 270):
        page = doc.new_page(width=400, height=500)
        page.insert_text((82, 128), "ABC", fontsize=17.5)
        page.insert_text((230, 270), "D", fontsize=9, rotate=90)
        page.set_cropbox(pdf.Rect(20, 40, 380, 460))
        page.set_rotation(rotation)
    doc.new_page(width=216, height=300)
    doc.save(assets / "geometry.pdf", garbage=4, deflate=True, no_new_id=True)
