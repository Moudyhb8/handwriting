"""Generate a synthetic two-column page and a maths worksheet for the Android acceptance test."""
from pathlib import Path
import pymupdf as pdf

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "android/app/src/androidTest/assets/rc-layout.pdf"

def generate():
    doc = pdf.open()
    left = doc.new_page(width=595, height=842)
    for i in range(4):
        for x, label in ((40, "LinkeSeite"), (326, "RechteSeite")):
            left.insert_text((x, 84+36*i), label+str(i), fontsize=16, fontname="cour")
    page = doc.new_page(width=595, height=842)
    for x in (40,260,530):
        page.draw_line((x,170),(x,276), width=.8)
    for y in (170,223,276):
        page.draw_line((40,y),(530,y), width=.8)
    for x,y,size,t in [(40,64,24,"Aufgaben"), (40,118,20,"x"), (54,109,12,"2"),
                        (72,118,20,"+ 4 = 8"),(60,200,15,"Wert"),(302,200,15,"Zahl"),
                        (60,250,15,"sin(0)"),(302,250,15,"0")]:
        page.insert_text((x,y),t,fontsize=size,fontname="cour")
    OUT.write_bytes(doc.tobytes(no_new_id=True,deflate=True))

if __name__=="__main__":
    generate()
