"""Generate original, bilingual, synthetic review sheets. No application imports."""
from pathlib import Path
import json
from fractions import Fraction
from math import isqrt
import pymupdf as pdf

here = Path(__file__).parent / "pdf"
blue = (.12,.28,.56)
ink = (.09,.16,.29)

def page(title):
    d = pdf.open()
    p = d.new_page(width=595, height=842)
    p.insert_text((52,85),title,fontsize=27,fontname="hebo",color=blue)
    p.draw_line((52,109),(543,109),color=blue,width=1)
    return d,p

def exercises(en):
    d,p = page("Practice sheet" if en else "Übungsblatt")
    def put(y,text,x=52):
        p.insert_text((x,y),text,fontsize=18,fontname="helv",color=ink)
    put(167,"1a)  4x - 6 = 22")
    put(242,"1b)  2/3 + 1/6")
    put(328,"2)  6 cards cost 4 euros each." if en else "2)  6 Karten kosten je 4 Euro.")
    put(359,"How much do they cost in total?" if en else "Was kosten sie insgesamt?",78)
    put(447,"3)  sqrt(36) + 5^2")
    put(534,"4)  y = 4x + 2")
    for x, val in zip([84,162,240,318], ["x","1","2","4"]):
        put(600,val,x)
    for x in range(52,365,78):
        p.draw_line((x,568),(x,660),color=blue,width=.7)
    for y in (568,614,660):
        p.draw_line((52,y),(364,y),color=blue,width=.7)
    d.save(here/("Practice.pdf" if en else "Uebung.pdf"),deflate=True,no_new_id=True)
    if en: return
    bad = p.search_for("2/3")[0]
    p.draw_rect((bad.x0-1,bad.y0,bad.x1+1,bad.y1),color=None,fill=(.12,.12,.12))
    scan = pdf.open()
    scan.new_page(width=595,height=842).insert_image(p.rect,stream=p.get_pixmap(matrix=pdf.Matrix(2,2)).tobytes())
    assert not scan[0].get_text().strip()
    scan.save(here/"Scan4.pdf",deflate=True,no_new_id=True)

def timetable(en):
    d,p=page("A day in the park" if en else "Ein Tag im Park")
    def put(x,y,text,size=18):
        p.insert_text((x,y),text,fontsize=size,fontname="cour",color=ink)
    for i,words in enumerate(["We meet at the gate and walk to the lake.", "Bring a notebook and a pen."] if en else
        ["Wir treffen uns am Tor und gehen zum See.", "Nimm ein Heft und einen Stift mit."]):
        put(52,177+i*36,words)
    put(52,293,"Our plan" if en else "Unser Plan",22)
    xs=[52,194,365,543]
    rows=[["Time","Place","Activity"],["10:10","Gate","Start"],["10:30","Lake","Sketch"],["11:00","Oak","Break"]] if en else [
        ["Zeit","Ort","Aufgabe"],["10:10","Tor","Start"],["10:30","See","Skizze"],["11:00","Eiche","Pause"]]
    for x in xs: p.draw_line((x,330),(x,542),color=blue,width=1)
    for y in range(330,543,53):p.draw_line((52,y),(543,y),color=blue,width=1)
    for j,row in enumerate(rows):
        for x,t in zip(xs,row):put(x+15,363+53*j,t,20)
    put(52,634,"What can you hear at the lake?" if en else "Was hörst du am See?",20)
    d.save(here/("ParkEN.pdf" if en else "ParkDE.pdf"),deflate=True,no_new_id=True)

for english in (False,True):
    exercises(english)
    timetable(english)
x, = [v for v in range(-99,100) if v+v+v+v-6==22]
answers = {"1a":x, "1b":str(Fraction(2,3)+Fraction(1,6)), "2":str(sum([4]*6))+" Euro",
           "3":isqrt(36)+5*5,"4":[[v,sum([v]*4)+2] for v in (1,2,4)]}
(here/"reference.json").write_text(json.dumps(answers,indent=2)+"\n",encoding="utf-8")


# An unsupported task and a missing diagram must not interrupt either page.
def limits():
    d,p = page("Gemischte Aufgaben")
    for number, tasks in enumerate([["1a)  63 : 9","1b)  Beschreibe das Diagramm.","2)  12 + 30"],
                                    ["3)  18 * 3","4)  2x + 1 = 6","5)  81 - 7"]]):
        if number: p=d.new_page(width=595,height=842)
        for i,t in enumerate(tasks): p.insert_text((52,150+68*i),t,fontsize=18,fontname="helv",color=ink)
    d.save(here/"Grenzen.pdf",deflate=True,no_new_id=True)

limits()


# No words or headings that could determine a solution language.
neutral = pdf.open()
p = neutral.new_page(width=595, height=842)
for i, line in enumerate(('1) 4x - 6 = 22', '2) 2/3 + 1/6', '3) 12 + 30')):
    p.insert_text((52,150+68*i),line,fontsize=18,fontname="helv",color=ink)
neutral.save(here/'Neutral.pdf',deflate=True,no_new_id=True)
