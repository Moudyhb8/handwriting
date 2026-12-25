"""Verify stored bilingual outputs. Visual reading of handwriting is documented in TESTS.md."""
import hashlib
import json
from pathlib import Path
from fractions import Fraction
from math import isqrt
import pymupdf as pdf

assert __debug__
root = Path(__file__).parent
here = root / "pdf"
answers = json.loads((here / "reference.json").read_text("utf8"))
assert 4 * answers["1a"] - 6 == 22
assert Fraction(answers["1b"]) == Fraction(2, 3) + Fraction(1, 6)
assert answers["2"] == f"{4 * 6} Euro"
assert answers["3"] == isqrt(36) + 5 ** 2
assert answers["4"] == [[x, 4 * x + 2] for x in [1, 2, 4]]
assert not pdf.open(here / "Scan4.pdf")[0].get_text().strip()
assert len(pdf.open(here / "Grenzen.pdf")) == 2


def open_pdf(name):
    path = here / name
    doc = pdf.open(path)
    assert len(doc) == 1 and not doc.is_repaired
    page = doc[0]
    assert page.rect == pdf.Rect(0, 0, 595, 842)
    print(name, path.stat().st_size, hashlib.sha256(path.read_bytes()).hexdigest())
    return page


def report(name):
    return (root / "reports" / name).read_text("utf8")


park_de = open_pdf("Erststart-DE-Park-Ausgabe.pdf")
assert len(park_de.get_image_info()) == len("".join(pdf.open(here / "ParkDE.pdf")[0].get_text().split())) == 154
park_en = open_pdf("ParkEN-Erststart-Ausgabe.pdf")
assert len(park_en.get_image_info()) == len("".join(pdf.open(here / "ParkEN.pdf")[0].get_text().split())) == 157
print("Park DE 154 masks, Park EN 157 masks")

for name, expected in [
    ("Uebung-Ausgabe.pdf", 191),
    ("Practice-Erststart-Ausgabe.pdf", 189),
]:
    page = open_pdf(name)
    assert len(page.get_image_info()) == expected
    print(name, expected, "masks")

de_sheet = pdf.open(here / "Handwriting-Komplett.pdf")
en_sheet = pdf.open(here / "Handwriting-Complete.pdf")
assert len(de_sheet) == len(en_sheet) == 2
de_text = "\n".join(page.get_text() for page in de_sheet)
en_text = "\n".join(page.get_text() for page in en_sheet)
assert "Meine Schrift" in de_text and "Schreibe mit dunkler Tinte" in de_text
assert "Großbuchstaben & Extras" in de_text and "Eckmarken frei lassen" in de_text
assert "My handwriting" in en_text and "Use dark ink" in en_text
assert "Capital letters & extras" in en_text and "Keep corner marks clear" in en_text
assert "Meine Schrift" not in en_text and "My handwriting" not in de_text
print("Templates DE/EN headers and instructions")

checks = [
    ("Erststart-DE.txt", "Deine PDF."),
    ("Erststart-EN.txt", "Your PDF."),
    ("Erststart-FR.txt", "Your PDF."),
    ("Erststart-FR-AppDE.txt", "Deine PDF."),
    ("Erststart-DE-AppEN.txt", "Your PDF."),
    ("Erststart-DE-Probe.txt", "Handschrift bereit"),
    ("Erststart-EN-Probe.txt", "Handwriting ready"),
    ("Erststart-DE-PDF.txt", "PDF speichern"),
    ("Erststart-EN-PDF.txt", "Save PDF"),
    ("Erststart-DE-Uebung.txt", "5 von 5 Aufgaben lokal gelöst"),
    ("Erststart-EN-Practice.txt", "5 of 5 exercises solved locally"),
    ("Lang-DE-Home.txt", "A day in the park"),
    ("Lang-DE-Home.txt", "Übersicht"),
    ("Lang-EN-Home.txt", "Lösungen"),
    ("Lang-EN-Home.txt", "Solutions"),
    ("Lang-DE-Profil.txt", "App-Sprache"),
    ("Lang-EN-Profil.txt", "App language"),
    ("Lang-DE-DocEN.txt", "157 von 157"),
    ("PDF-DE-now.txt", "154 von 154"),
    ("PDF-EN-now.txt", "157 of 157"),
    ("Practice-AppDE-now.txt", "5 von 5 Aufgaben lokal gelöst"),
    ("Uebung-AppEN-now.txt", "5 of 5 exercises solved locally"),
    ("Neutral-DE-now.txt", "3 von 3 Aufgaben lokal gelöst"),
    ("Neutral-en.txt", "3 of 3 exercises solved locally"),
    ("Neutral-EN-now.txt", "3 of 3 exercises solved locally"),
    ("Fehler-DE-now.txt", "Getippte PDF benötigt"),
    ("Fehler-EN-now.txt", "Typed PDF required"),
    ("Vorlagen-de.txt", "Schreibvorlagen"),
    ("Vorlagen-EN-now.txt", "Writing sheets"),
    ("Stil-DE.txt", "Stil ändern"),
    ("Stil-EN.txt", "Change style"),
    ("Hand-DE.txt", "Meine Handschrift"),
    ("Hand-EN-now.txt", "My handwriting"),
    ("Neustart-DE.txt", "Übersicht"),
    ("Neustart-DE.txt", "A day in the park"),
]
for name, word in checks:
    assert word in report(name), (name, word)
print("Bilingual Android screen reports passed")
print("OK")
