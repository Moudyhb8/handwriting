"""Build the Android acceptance fixtures with PyMuPDF, from the repository root."""
from pathlib import Path
import pymupdf as pdf

root = Path(__file__).resolve().parent
assets = root.parent / "android/app/src/androidTest/assets"
sentence = "So sieht es aus. So schreibe ich. Sie steht still."


def save(doc, name):
    (assets / name).write_bytes(doc.tobytes(garbage=4, deflate=True, no_new_id=True))


(assets / "demo-accept.pdf").write_bytes((root / "Demo.pdf").read_bytes())
sample = pdf.open()
page = sample.new_page(width=595, height=842)
page.insert_text((32, 90), sentence, fontsize=17, fontname="cour")
save(sample, "quality.pdf")

# 24 different page numbers, vector frames, two close lines and a shared raster image.
doc = pdf.open()
ref = None
pix = pdf.Pixmap(pdf.csRGB, pdf.IRect(0, 0, 900, 600), 0)
for y in range(600):
    pix.set_rect(pdf.IRect(0, y, 900, y+1), (12, 100+y//6, 215))
pix.set_rect(pdf.IRect(280, 130, 620, 480), (252, 205, 62))
for n in range(24):
    page = doc.new_page(width=595, height=842)
    for y in range(65, 305, 24):
        page.insert_text((32, y), sentence, fontsize=16, fontname="cour")
    page.draw_rect((32, 325, 557, 365))
    page.draw_line((91, 325), (91, 365))
    page.insert_text((34, 349), "ssssss", fontsize=15, fontname="cour")
    page.insert_text((93, 349), "Seite %d" % (n+1), fontsize=15, fontname="cour")
    box = pdf.Rect(32, 390, 557, 740)
    ref = page.insert_image(box, xref=ref) if ref else page.insert_image(box, pixmap=pix)
save(doc, "pages24.pdf")

# Keep the fill in the same graphics state as the clipping text.
doc = pdf.open()
page = doc.new_page(width=300, height=180)
page.insert_text((30, 95), "Clip", fontsize=60, render_mode=7)
stream = page.get_contents()[0]
content = doc.xref_stream(stream)
before, end = content.rsplit(b"Q", 1)
doc.update_stream(stream, before + b"0 0 1 rg 0 0 300 180 re f Q" + end)
save(doc, "clip-ink.pdf")
