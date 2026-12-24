"""Build synthetic, local PDF fixtures and an independent arithmetic reference with Python and PyMuPDF."""
from fractions import Fraction
from math import isqrt
from pathlib import Path
import json
import pymupdf as pdf

folder = Path(__file__).parent
ink = (.08, .15, .26)
accent = (.12, .32, .59)

def create():
    doc = pdf.open()
    page = doc.new_page(width=595, height=842)
    def line(y, text, size=17, bold=False, x=48, color=ink):
        page.insert_text((x,y), text, fontname="hebo" if bold else "helv", fontsize=size, color=color)
    line(60, "MATHEMATIK    /    ÜBUNGSBLATT", 11, True, color=accent)
    line(110, "Rechenwege und Funktionen", 27, True)
    page.draw_line((48,136),(547,136),color=accent,width=1.5)
    line(198, "1a)  2x + 3 = 13")
    line(266, "1b)  1/2 + 1/4")
    line(350, "2)  3 Hefte kosten je 5 Euro.")
    line(380, "Wie viel kosten sie zusammen?", x=72)
    line(474, "3)  sqrt(81) + 2^3")
    line(570, "4)  y = 2x + 1")
    for x, val in zip([84,162,240,318,396], ["x","1","2","3","5"]):
        line(628, val, x=x)
    for x in range(50,441,78):
        page.draw_line((x,598),(x,690), color=accent,width=.7)
    for y in (598,644,690):
        page.draw_line((50,y),(440,y), color=accent,width=.7)
    (folder/"aufgaben.pdf").write_bytes(doc.tobytes(deflate=True))
    page.draw_rect((203,329,217,356), color=None, fill=(.05,.05,.05))
    image = page.get_pixmap(matrix=pdf.Matrix(2,2))
    scan = pdf.open()
    scan.new_page(width=595,height=842).insert_image(page.rect,stream=image.tobytes())
    assert not scan[0].get_text().strip()
    (folder/"scan.pdf").write_bytes(scan.tobytes(deflate=True))

if __name__ == "__main__":
    create()
    # Independent reference, never read by the application.
    x, = [i for i in range(-50,51) if 2*i+3 == 13]
    results = {
        "1a": f"x = {x}", "1b": str(Fraction(1,2)+Fraction(1,4)),
        "2": f"{sum([5,5,5])} Euro", "3": str(isqrt(81) + pow(2,3)),
        "4": "y = " + ", ".join(str(sum([v,v,1])) for v in [1,2,3,5])
    }
    (folder/"referenz.json").write_text(json.dumps(results,indent=2)+"\n", encoding="utf-8")
