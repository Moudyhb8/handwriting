"""Run from repository root with PyMuPDF. Only synthetic Android-generated input."""
from pathlib import Path
import pymupdf as pdf

fixtures = Path("android/app/src/androidTest/assets")
fixtures.mkdir(parents=True, exist_ok=True)
with pdf.open("verification/synthetic.pdf") as doc:
    doc.select([0])
    page = doc[0]
    page.set_cropbox(pdf.Rect(5, 5, 590, 837))
    page.set_rotation(90)
    doc.save(fixtures / "turned.pdf", garbage=4, deflate=True)

with pdf.open("verification/template-v1.pdf") as doc:
    doc.select([0])
    page = doc[0]
    ink = page.add_ink_annot([[(81, 224), (77, 231), (81, 256), (110, 255), (112, 218), (115, 259)]])
    ink.set_border(width=2)
    ink.update()
    doc.save(fixtures / "editable.pdf", garbage=4, deflate=True)

with pdf.open("verification/typed.pdf") as doc:
    doc.save(fixtures / "locked.pdf", encryption=pdf.PDF_ENCRYPT_AES_256,
             user_pw="fixture", owner_pw="fixture-owner")
