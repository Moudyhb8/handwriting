"""Check both device exports. Run with the directory of the five Android style PDFs."""
import csv, sys
from pathlib import Path
import numpy as np
import pymupdf as pdf

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent
sys.path.insert(0,str(ROOT/"KI4"))
from prototyp import measure

def log(path):
    with path.open(encoding="utf-8") as file:
        return list(csv.DictReader(file,delimiter="\t"))

def check(mode,source,output,rows,xs,ys):
    original=pdf.open(source)
    result=pdf.open(output)
    assert len(original)==len(result)==1 and original[0].rect==result[0].rect
    text="".join(original[0].get_text().split())
    assert text=="".join(r["text"] for r in rows)
    assert all(r["source"] in ("trace","trace-estimate") for r in rows)
    source_words=original[0].get_text("words",sort=True)
    for a,b in zip(xs,xs[1:]):
        for c,d in zip(ys,ys[1:]):
            expected="".join(w[4] for w in source_words if a<w[0]<b and c<w[1]<d)
            cell=[r for r in rows if a<float(r["left"])<b and c<float(r["baseline"])<d]
            assert expected=="".join(r["text"] for r in cell),expected
            assert all(float(r["left"])+float(r["w"])<b for r in cell)
    frames=[g for g in result[0].get_drawings() if g["type"]=="s" and g["rect"].y0>ys[0]-1]
    assert len(frames)==len(xs)+len(ys) and all(len(g["items"])>1 for g in frames)
    assert not result[0].get_text().strip()
    print(mode,len(text),sum(len(r['text']) for r in rows if r['origin']=='SAMPLE'),len(frames))
    return result

old=pdf.open(ROOT/"test_3_ausgabe.pdf")
before=log(ROOT/"V3"/"Export.tsv")
after=log(HERE/"main.tsv")
new=check("main",ROOT/"test_1_suppose.pdf",ROOT/"test_5_ki_ausgabe.pdf",after,[57,159,538],[319,355,391,427,463])
extra=check("extra",HERE/"Zweite-Eingabe.pdf",HERE/"Zweite-Ausgabe.pdf",log(HERE/"extra.tsv"),[36,160,358,474],[132,172,212,252,292])
assert (HERE/"main.txt").read_text(encoding="utf-8").splitlines()[:3]==(HERE/"extra.txt").read_text(encoding="utf-8").splitlines()[:3]

# Rasterize both versions with the same renderer, zoom and 50% coverage threshold.
with (HERE/"Striche.tsv").open("w",encoding="utf-8",newline="") as stream:
    writer=csv.writer(stream,delimiter="\t")
    writer.writerow(["Version","Offset","Form","Breite_pt","Alpha_ab_50_Prozent","Maximum_Prozent"])
    for version,doc,trace in [(3,old,before),(5,new,after)]:
        row=[r for r in trace if abs(float(r["y"])-535.89)<.1]
        for j,r in enumerate(row):
            if r["text"] not in "Wizw": continue
            def boundary(a,b):
                return (float(a["left"])+float(a["w"])+float(b["left"]))/2
            left=boundary(row[j-1],r) if j else 53
            right=boundary(r,row[j+1])
            pix=doc[0].get_pixmap(matrix=pdf.Matrix(30,30),clip=pdf.Rect(left,523,right,540),alpha=True)
            alpha=np.frombuffer(pix.samples,np.uint8).reshape(pix.height,pix.width,pix.n)[:,:,-1]/255.
            writer.writerow([version,r["offset"],*measure(r["text"],alpha,1/30,1/30)])

ink=(.09,.16,.22)
accent=(.01,.39,.39)
def label(p,x,y,s,size=11,bold=False,tone=ink):
    p.insert_text((x,y),s,fontname="hebo" if bold else "helv",fontsize=size,color=tone)
def crop(p,doc,x,y,rect,k):
    src=pdf.Rect(rect)
    p.show_pdf_page(pdf.Rect(x,y,x+src.width*k,y+src.height*k),doc,0,clip=src)
report=pdf.open()
p=report.new_page(width=1060,height=494)
for x,doc,title in [(24,old,"03    Bisherige Ausgabe"),(545,new,"05    Android mit Schriftprofil")]:
    label(p,x,31,title,16,True)
    p.draw_line((x,43),(x+490,43),color=accent,width=1)
    for y,name,area,k in [(70,"TITEL",(50,59,469,102),1.16),(163,"TABELLE",(49,311,546,471),.99),
                          (374,"FRAGE",(51,519,322,543),1.8),(444,"ZWISCHEN",(182,524,257,540),2.6)]:
        if name=="ZWISCHEN":
            line=before if doc==old else after
            lo,hi=[next(float(r["left"]) for r in line if r["offset"]==o) for o in ("499","508")]
            area=(lo-2,524,hi-1.6,540)
        label(p,x,y,name,9,True,accent)
        crop(p,doc,x,y+4,area,k)
p.draw_line((530,15),(530,480),color=(.81,.85,.86))
report.save(HERE/"Vergleich.pdf",garbage=4,deflate=True,no_new_id=True)
p.get_pixmap(matrix=pdf.Matrix(2,2)).save(HERE/"Vergleich.png")

# Compare unmodified scan excerpts to their actual occurrences in the device PDF.
scan=pdf.open(ROOT/"test_1_schrift.pdf")
areas=list(csv.reader((ROOT/"V3"/"Proben.tsv").read_text(encoding="utf-8").splitlines(),delimiter="\t"))
proof=pdf.open()
p=proof.new_page(width=700,height=253)
label(p,22,30,"Von der Probe zur Ausgabe",17,True)
label(p,22,49,"Gleiche Zeichen aus dem Scan und aus der Android-PDF, für den Formvergleich vergrößert.",11)
for row,title in enumerate(["Scan","Ausgabe 5"]):
    label(p,22,112+row*77,title,11,True,accent)
for idx,offset in enumerate([54,57,175,199,473,499,500,336]):
    r=next(item for item in after if item["offset"]==str(offset))
    k=int(r['variant'].split('-')[1])
    sheet,a,b,c,d=map(int,areas[k-1][:5])
    x=100+idx*74
    label(p,x+8,76,r["text"]+"  /  "+str(k),10,True,accent)
    p.show_pdf_page(pdf.Rect(x,85,x+54,134),scan,sheet-1,clip=pdf.Rect(a/4,b/4,c/4,d/4))
    a,b=float(r["left"]),float(r["baseline"])
    c=a+float(r["w"])
    top=b-float(r["h"])-.5
    p.show_pdf_page(pdf.Rect(x,159,x+54,208),new,0,clip=pdf.Rect(a-.64,top-.62,c+.64,b+.42))
label(p,22,236,"Die Nummern verweisen auf die Ausschnitte im Kontaktbogen. Die Breite wurde im Profil normalisiert.",10)
proof.save(HERE/"Formen.pdf",deflate=True,garbage=4,no_new_id=True)
p.get_pixmap(matrix=pdf.Matrix(2,2)).save(HERE/"Formen.png")

if len(sys.argv)>1:
    styles=pdf.open()
    p=styles.new_page(width=790,height=561)
    for j,(key,name) in enumerate([("plain","Ohne Zusätze"),("vary","Variation"),("ink","Inkflow"),
        ("tilt","Neigung · Variation pausiert"),("space","Zusatzabstand 4 % · Variation pausiert"),
        (None,"Ausgabe 5 · Variation, Bewegung und Inkflow")]):
        doc=pdf.open(Path(sys.argv[1])/(key+".pdf")) if key else new
        label(p,22,25+j*92,name,12,True,accent)
        crop(p,doc,20,29+j*92,(51,521,337,542),2.6)
    styles.save(HERE/"Schalter.pdf",deflate=True,garbage=4,no_new_id=True)
    p.get_pixmap(matrix=pdf.Matrix(1.7,1.7)).save(HERE/"Schalter.png")
