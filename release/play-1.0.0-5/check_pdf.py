"""Verify the stored outputs with PyMuPDF. Visual reading of handwriting is documented in TESTS.md."""
import hashlib
import json
from pathlib import Path
from fractions import Fraction
from math import isqrt
import pymupdf as pdf

assert __debug__
root = Path(__file__).parent
here = root / 'pdf'
answers = json.loads((here / 'reference.json').read_text('utf8'))
assert 4 * answers['1a'] - 6 == 22
assert Fraction(answers['1b']) == Fraction(2, 3) + Fraction(1, 6)
assert answers['2'] == f'{4 * 6} Euro'
assert answers['3'] == isqrt(36) + 5 ** 2
assert answers['4'] == [[x, 4*x+2] for x in [1, 2, 4]]
assert not pdf.open(here/'Scan4.pdf')[0].get_text().strip()
assert len(pdf.open(here/'Grenzen.pdf')) == 2

def open_result(label):
    path = here / (label + '-Ausgabe.pdf')
    d = pdf.open(path)
    assert len(d) == 1 and not d.is_repaired
    p = d[0]
    assert p.rect == pdf.Rect(0, 0, 595, 842)
    assert p.get_pixmap().width == 595
    print(label, path.stat().st_size, hashlib.sha256(path.read_bytes()).hexdigest())
    return p

def cells(page, xs, ys):
    cells = [[[] for _ in xs[1:]] for _ in ys[1:]]
    for obj in page.get_image_info(hashes=True):
        a,b,c,d = obj['bbox']
        x,y = (a+c)/2, (b+d)/2
        for j,(top,bottom) in enumerate(zip(ys,ys[1:])):
            for i,(left,right) in enumerate(zip(xs,xs[1:])):
                if left < x < right and top < y < bottom:
                    cells[j][i].append((x,obj['digest']))
    return [[[digest for _,digest in sorted(cell)] for cell in row] for row in cells]

def counts(grid):
    return [[len(cell) for cell in row] for row in grid]

p = open_result("Park")
src = pdf.open(here/'ParkDE.pdf')[0]
assert len(p.get_image_info()) == len(''.join(src.get_text().split())) == 154
xs,ys = [52,194,365,543],[330,383,436,489,542]
assert counts(cells(p,xs,ys)) == [[4,3,7],[5,3,5],[5,3,6],[5,5,5]]
edges = [item["rect"] for item in p.get_drawings()[-9:]]
for x,r in zip(xs,edges[:4]):
    assert abs(r.x0-x)<1 and abs(r.height-212)<1
for y,r in zip(ys,edges[4:]):
    assert abs(r.y0-y)<1 and abs(r.width-491)<1
print("Park: 154 masks, 12 filled cells, 9 matching grid lines")

english = open_result("ParkEN")
assert len(english.get_image_info()) == len(''.join(pdf.open(here/'ParkEN.pdf')[0].get_text().split())) == 157
assert counts(cells(english,xs,ys)) == [[4,5,8],[5,4,5],[5,4,6],[5,3,5]]
print("ParkEN: 157 masks, 12 filled cells")
grids = []
for name,expected in [('Uebung',191),('Scan',178),('Practice',189)]:
    p = open_result(name)
    assert len(p.get_image_info()) == expected
    rules = [item["rect"] for item in p.get_drawings()]
    xx = sorted((r.x0+r.x1)/2 for r in rules if abs(r.height-59.4)<1 and r.width<2)
    yy = sorted((r.y0+r.y1)/2 for r in rules if abs(r.width-194.4)<1 and r.height<2)
    assert len(xx)==5 and len(yy)==3
    table = cells(p,xx,yy)
    assert counts(table)==[[1,1,1,1],[1,1,2,2]]
    grids.append(table)
    print(name, expected, 'masks, 8 filled cells')
assert grids[0] == grids[1] == grids[2]
print("Same 10 glyph masks in corresponding cells of all 3 tables")
for lang, phrase, original, neutral in [
    ('de', 'PDF speichern', 'Handschrift bereit', '3 von 3'),
    ('en', 'Save PDF', 'Handwriting ready', '3 of 3'),
]:
    for report, word in [('PDF',phrase),('Probe',original),('Neutral',neutral)]:
        assert word in (root/'reports'/f'{report}-{lang}.txt').read_text('utf8')
assert 'Page 1 · Exercise 1b' in (root/'reports/Scan.txt').read_text('utf8')
assert 'Übersicht' in (root/'reports/Neustart-DE.txt').read_text('utf8')
assert 'A day in the park' in (root/'reports/Neustart-DE.txt').read_text('utf8')
assert 'Overview' in (root/'reports/Fallback.txt').read_text('utf8')
print("Bilingual Android screen reports and update checks passed")
print("OK")
