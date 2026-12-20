"""Fictional, typed source pages for the Play screenshots, in German and English."""
from pathlib import Path
import pymupdf as pdf

ROOT = Path(__file__).resolve().parents[1]
def write(name, title, first, second, third):
    doc=pdf.open()
    p=doc.new_page(width=470,height=558)
    accent=(.23,.33,.79)
    teal=(.05,.48,.43)
    p.draw_rect((25,28,445,110),color=None,fill=(.935,.948,1),radius=.16)
    p.draw_circle((393,68),21,color=None,fill=accent)
    p.draw_circle((405,60),10,color=None,fill=(.935,.948,1))
    p.draw_line((38,329),(430,329),color=(.81,.85,.93),width=1)
    def line(x,y,size,text):
        assert pdf.get_text_length(text,fontname="cour",fontsize=size) < 442-x, text
        p.insert_text((x,y),text,fontsize=size,fontname="cour")
    line(45,82,30,title)
    for i,words in enumerate(first):
        line(43,164+36*i,19,words)
    line(45,385,23,second)
    for i,words in enumerate(third):
        top=419+45*i
        p.draw_circle((49,top),5,color=None,fill=teal if i==0 else accent)
        line(70,top+6,18,words)
    (ROOT/f"release/rc1/pdf/{name}.pdf").write_bytes(doc.tobytes(no_new_id=True,deflate=True))

if __name__=="__main__":
    write("Lernblatt","Der Mond",["Der Mond umkreist die Erde.","Wir sehen ihn im Licht der Sonne.",
        "Seine Form scheint sich jede","Nacht etwas zu verändern."],"Zum Beobachten",["Den Himmel genau ansehen","Die Mondphase skizzieren","Die Uhrzeit aufschreiben"])
    write("Worksheet","The Moon",["The Moon orbits Earth.","It reflects light from the Sun.",
        "The shape we see changes","a little each night."],"A night outside",["Look up at the sky","Sketch the shape of the Moon","Write down the time"])
