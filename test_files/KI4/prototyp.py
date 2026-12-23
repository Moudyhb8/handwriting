"""Lokaler Schriftversuch. Aufruf: python test_files/KI4/prototyp.py
Benötigt Python 3.10+, PyMuPDF und NumPy. Keine Netzwerkzugriffe.
"""
from pathlib import Path
from collections import defaultdict, Counter
import csv
import hashlib
import math
import re
import numpy as np
import pymupdf as pdf

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent
SOURCE = ROOT / "HANDWRITING_Testtext.pdf"
if not SOURCE.exists():
    SOURCE = ROOT / "test_1_suppose.pdf"
OUTPUT = ROOT / "test_4_ki_prototyp.pdf"
PROBE = ROOT / "test_1_schrift.pdf"
PREVIOUS = ROOT / "test_3_ausgabe.pdf"
SENTENCE = "Am frühen Morgen glitzert das Licht auf den Wellen."
INK = (.094, .145, .179)
SCALE = .75
SEED = 35


# Manuell abgenommene Stiftmitten aus dem Kontaktbogen. Schlüssel = Zeile in
# Proben.tsv (ab 1). Rechts steht die Zielbreite in 1/100 Versalhöhe.
# Strichtrennung mit |, kein automatisches Verbinden getrennter Linien.
TRACES = {
 1:(57,"34 101 33 65 33 34|33 32 42 51 53 81 62 100|62 100 64 66 63 29"),
 2:(47,"148 97 147 61 149 40 158 35 171 31|148 66 160 60 171 56"),
 3:(55,"272 29 260 30 246 43 245 54 256 61 273 71 277 83 263 94 242 99"),
 4:(52,"381 27 367 28 352 31 349 47 347 62|347 62 358 61 374 67 376 81 365 98 352 105"),
 5:(53,"474 57 462 48 449 59 445 80 451 86 463 80 474 59|474 59 481 79 490 84"),
 6:(16,"567 33 573 57 579 92"),
 7:(39,"661 36 666 59 670 92|675 35 679 61 682 93"),
 8:(53,"764 50 765 69 767 85|767 85 778 52 790 39 800 45 804 70 805 86"),
 9:(54,"862 43 871 76 882 85 899 66 903 48|903 48 905 69 912 80"),
 10:(40,"984 59 984 89|984 73 989 54 1000 46 1009 46"),
 11:(45,"45 158 32 164 30 179 41 187 57 198 55 210 32 219"),
 12:(12,"156 166 155 173|157 196 156 203"),
 13:(80,"229 174 229 207|229 207 243 181 254 174 259 186 258 207|258 207 273 180 281 174 286 183 289 199"),
 14:(57,"347 169 361 160 379 167 386 187 380 205 357 220 343 207 343 183 351 168 363 166"),

 16:(52,"551 175 567 164 579 169 575 185 556 209|556 209 574 209 587 214"),
 17:(14,"678 161 679 183 672 206 667 214"),
 18:(10,"783 197 785 200"),
 19:(51,"864 194 886 185 889 170 879 169 866 184 865 204 882 215 904 211"),
 20:(50,"969 161 982 189 997 211 1008 205 1027 169"),
 21:(14,"48 282 48 312 51 333"),
 22:(46,"160 287 148 294 136 304 136 311 156 314 176 324 158 336"),
 23:(42,"256 283 255 309 258 337|239 318 258 315 276 312"),
 24:(14,"362 309 365 323 366 340|361 279 363 293"),
 25:(48,"449 337 457 308 469 292 480 297 489 314 493 338"),
 26:(62,"574 302 573 284 587 278 603 283 608 299 593 324 567 339 551 336 550 318 563 288 576 281"),

 28:(54,"758 292 772 281 785 285 794 300 781 319 760 334|760 334 775 331 798 339"),
 29:(45,"902 290 894 284 880 291 867 314 870 334 887 342 901 339"),
 30:(56,"999 307 991 305 978 323 977 337 984 339 998 317 1002 304|1002 281 1002 311 1007 332"),
 31:(48,"30 409 38 401 50 404 55 414 51 430 44 438|44 438 55 437 65 447 66 466 60 472 48 473"),
 32:(51,"153 410 142 402 137 410 140 421 150 419 155 410|155 410 161 425 166 451 162 463 151 462 140 453 139 440"),
 33:(55,"224 436 246 426 257 417 253 411 238 416 226 433 226 451 236 464 259 466 286 456"),
 34:(49,"343 396 350 429 352 461|371 423 361 442 352 453|357 448 364 456 384 450"),
 35:(73,"445 416 445 442 447 456 466 434 474 435 483 450 493 439 505 408"),
 36:(52,"558 401 563 421 564 459|564 459 578 439 583 439 590 454 598 464"),
 37:(52,"683 421 673 419 661 433 658 449 671 447 684 425|684 425 689 448 699 448"),
 39:(56,"903 429 891 418 877 422 865 438 864 451 877 451 900 429|900 429 908 441 917 453"),
 40:(43,"998 409 983 414 980 429 995 439 1011 449 995 459"),
 41:(49,"46 588 42 561 46 540 54 527 60 537 57 547 43 557"),
 42:(50,"141 544 151 543 165 550 164 568 148 575 133 561 140 548 146 545"),
 43:(16,"256 561 260 586|256 530 259 544"),
 44:(37,"365 588 360 546 367 529 377 527|345 566 363 565 375 563"),
 45:(52,"454 579 458 552 471 535 484 540 492 556 490 579"),
 46:(51,"550 561 569 554 577 543 571 537 554 543 548 561 558 580 572 585 587 579"),
 47:(14,"678 528 679 557 680 589"),
 48:(79,"751 550 751 581|751 581 756 547 767 538 778 544 780 562|780 562 790 540 806 538 813 549 813 572"),
 49:(48,"878 561 889 549 893 535 885 530 875 537 872 558 878 575 893 582 907 578"),
 50:(15,"993 561 995 582|996 530 995 541"),
 51:(54,"35 658 51 652 64 658 65 679 55 701 37 712 30 704 32 676 41 657"),
 52:(49,"178 645 159 646 138 653|135 654 130 690|130 690 144 680 161 682 168 697 162 713 148 719"),
 53:(45,"257 653 260 679 258 707|240 683 253 679 273 677"),
 54:(52,"379 670 366 658 353 663 339 686 339 700 349 704 367 693 377 672|377 672 379 688 391 697"),
 55:(43,"489 669 472 665 454 679 453 695 465 707 487 710"),
 56:(49,"553 666 568 664 583 682 582 696 571 698 554 682 553 666"),
 57:(80,"649 670 652 697|652 697 655 669 665 667 677 677 678 695|678 695 685 674 696 668 706 675 704 698"),
 59:(48,"879 660 885 683 893 703|893 703 903 678 912 652"),
 60:(46,"973 699 994 685 1004 670 995 662 984 674 981 693 987 709 1005 713"),
 61:(42,"61 794 55 784 43 792 39 808 46 823 62 829"),
 62:(38,"145 797 149 823|149 812 150 795 160 781 168 779"),
 63:(44,"265 780 253 778 241 790 244 802 258 807 269 818 264 828 249 832"),
 64:(61,"340 841 354 807 369 767 375 776 380 835|352 817 369 813 384 810"),
 65:(53,"480 813 473 807 462 810 451 824 451 838 467 829 480 813|479 769 481 813 489 831"),
 66:(51,"578 813 566 805 557 815 557 829 566 835 580 826 582 810|582 774 582 817 588 829"),
 67:(15,"677 811 680 832|680 786 687 769"),
 68:(51,"765 790 761 820 775 831 793 820 805 803 796 793 782 792 763 810"),
 69:(52,"856 832 867 811 887 790 901 788 905 802 895 831"),
 70:(60,"975 809 977 829|974 785 982 769|1007 773 1010 834|994 815 1024 807"),
 71:(110,"14 913 14 942 29 947 40 929 31 920 20 922 14 937|55 947 64 930 78 920 84 931 78 946"),
 72:(52,"128 897 155 900 181 906 179 915 145 963|145 963 168 964 181 960|142 933 176 934"),
 73:(52,"240 888 246 920 249 960|248 951 260 932 274 930 280 940 275 956 258 960 249 957"),
 74:(16,"358 890 363 923 368 960"),
 75:(55,"468 932 467 925 458 927 448 944 448 959 459 963 476 947 485 926|485 895 485 939 482 960"),
 76:(48,"547 910 558 932 573 953 581 938 591 906"),
 77:(45,"694 907 683 899 671 903 670 915 685 927 691 942 675 953"),
 78:(48,"767 951 761 935 772 911 783 906 798 915 794 935 773 951"),
 79:(40,"873 915 878 952|877 929 891 913 908 907"),
 80:(41,"981 905 989 925 992 955|975 938 1011 927"),
 81:(52,"52 1046 44 1038 31 1045 23 1065 29 1083 45 1077 53 1057|53 1047 58 1073 66 1081"),
 82:(50,"137 1019 139 1084|139 1082 145 1057 159 1048 168 1058 161 1081 142 1084"),
 84:(53,"356 1022 359 1086|347 1031 355 1019 373 1019 384 1030 381 1050 361 1062"),
 85:(56,"482 1023 466 1025 449 1044 451 1058 474 1061 494 1070 493 1083 481 1091 455 1089"),
 86:(76,"547 1062 549 1080|545 1038 549 1025|567 1075 582 1056 590 1051 598 1060 604 1080"), 87:(27,"674 1033 678 1021 680 1009|680 1009 680 1049 682 1087"),
}


# Frei ergänzte Mittellinien. Das W nimmt den steilen Anfang und den kleinen
# Mittelbogen von Probe 35 auf, die 9 die offene Rundung von 26 und den Abzug von 31.
DRAWN = {
    "B": (60,"7 7 9 51 9 95|4 12 22 3 43 7 51 20 46 34 31 44 12 48|14 48 39 44 58 54 62 70 53 86 31 94 9 95"),
    "D": (62,"7 8 10 54 9 94|1 9 21 5 43 14 60 39 62 62 46 84 23 93 9 94"),
    "E": (51,"51 3 9 7 5 29 6 65 7 93 27 94 56 91|6 51 37 47"),
    "G": (65,"57 20 48 7 31 7 14 22 6 52 10 81 27 94 48 88 61 74|61 74 61 53 36 56"),
    "H": (60,"4 5 7 57 7 95|61 6 62 49 62 91|5 54 32 51 65 47"),
    "I": (30,"2 8 33 4|15 7 17 51 19 95|3 96 34 93"),
    "L": (48,"6 4 9 55 10 94 35 93 53 89"),
    "M": (77,"3 96 5 56 7 7|7 7 17 30 39 79 53 42 70 6|70 6 74 48 79 93"),
    "U": (63,"3 4 5 43 8 79 19 93 37 90 55 65 62 34 62 5|62 36 62 80 66 91"),
    "V": (60,"2 8 14 48 28 93|28 93 44 46 61 5"),
    "W": (86,"4 6 9 66 15 94 26 74 41 34 49 50 61 88 70 73 88 5"),
    "Z": (60,"2 6 30 7 58 9|58 9 33 49 5 94|5 94 35 93 62 89|12 56 50 52"),
    "ß": (55,"5 98 4 52 8 20 21 5 37 8 43 25 27 48 44 60 55 78 48 92 31 93 23 86"),
    "9": (47,"48 31 41 9 23 6 7 18 3 37 12 52 30 49 47 28|47 28 46 52 40 77 25 96"),
    "?": (43,"1 20 14 6 30 7 44 19 41 34 25 52 20 66|20 91 21 94"),
    "„": (26,"2 2 3 8 0 16|22 1 23 8 20 15"),
    "“": (26,"3 1 0 7 1 16|23 1 20 8 21 15"),
}


def parse(points):
    return [np.fromstring(piece, sep=" ").reshape(-1,2) for piece in points.split("|")]


def spline(points):
    # Kurze kubische Stücke durch die beobachteten Stützpunkte, rund an den Enden.
    q = np.vstack([2*points[0]-points[1], points, 2*points[-1]-points[-2]])
    result = []
    for a,b,c,d in zip(q, q[1:], q[2:], q[3:]):
        n = max(4, int(np.linalg.norm(c-b)/1.8))
        t = np.linspace(0,1,n,endpoint=False)[:,None]
        result.append(b + .5*t*((c-a)+t*((2*a-5*b+4*c-d)+t*(3*(b-c)+d-a))))
    return np.vstack(result+[points[-1:]])


def normals(line):
    tangent = np.gradient(line, axis=0)
    return np.column_stack((-tangent[:,1],tangent[:,0])) / np.maximum(
        .001, np.linalg.norm(tangent, axis=1, keepdims=True))


def smooth(values, radius=4):
    x = np.arange(-radius,radius+1)
    kernel = np.exp(-.5*(x/(radius*.56))**2)
    return np.convolve(np.pad(values,radius,mode="edge"), kernel/kernel.sum(),mode="valid")


def observe(path, scan):
    # Das lokale Querprofil lenkt die gezeichnete Achse behutsam zur Tinte.
    # An Kreuzungen und bei fehlender Tinte bleibt der manuelle Verlauf maßgeblich.
    normal = normals(path)
    offsets = np.linspace(-7,7,29)
    pts = path[:,None,:]+offsets[None,:,None]*normal[:,None,:]
    x,y = np.rint(pts).astype(int).transpose(2,0,1)
    a = scan[y.clip(0,scan.shape[0]-1), x.clip(0,scan.shape[1]-1)]
    a *= np.exp(-.5*(offsets/5)**2)
    moment = a.sum(axis=1)
    center = (a @ offsets)/np.maximum(.1,moment)
    shift = smooth(np.where(moment>3,center,0)).clip(-2.2,2.2)
    path = path + .48*shift[:,None]*normal
    # Relative Schwankung innerhalb des Strichs statt Übernahme der Scan-Deckkraft.
    width = smooth(moment)
    relief = ((width / max(4,np.median(width)))-1).clip(-.55,.55)
    return path, relief


def samples():
    with (ROOT/"V3"/"Proben.tsv").open(encoding="utf-8",newline="") as stream:
        boxes = list(csv.reader(stream, delimiter="\t"))
    # Die 1 im großen Zahleneintrag am oberen Rand: kurzer Anstrich statt Strichfragment.
    boxes.append([1,404,270,433,429,"1","1",0])
    forms = defaultdict(list)
    with pdf.open(PROBE) as source:
        grid = pdf.open()
        pg = grid.new_page(width=1050,height=1110)
        for k, row in enumerate(boxes):
            page,x0,y0,x1,y1=map(int,row[:5])
            x,y=k%10*105+4,k//10*123
            pg.insert_text((x,y+14),f"{k+1}   {row[5]}   {x1-x0}x{y1-y0}",fontsize=11,color=(0,.48,.42))
            pg.show_pdf_page(pdf.Rect(x,y+21,x+89,y+106),source,page-1,
                             clip=pdf.Rect(x0/4,y0/4,x1/4,y1/4))
        pix = pg.get_pixmap(colorspace=pdf.csGRAY)
        scan = 1-np.frombuffer(pix.samples,dtype=np.uint8).reshape(pix.height,pix.width)/255.
        grid.save(HERE/"Kontaktbogen.pdf",garbage=4,deflate=True,no_new_id=True)
        for k,(w,data) in TRACES.items():
            ch,word,index = boxes[k-1][5:8]
            col,row = (k-1)%10,(k-1)//10
            paths = [spline(p) for p in parse(data)]
            assert all(np.all((p[:,0]>=col*105)&(p[:,0]<(col+1)*105)
                              &(p[:,1]>row*123+14)&(p[:,1]<(row+1)*123)) for p in paths), k
            forms[ch].append((k,w,[observe(p,scan) for p in paths],word,int(index)))
    for ch,(width,data) in DRAWN.items():
        paths = [spline(p) for p in parse(data)]
        forms[ch].append((0,width,[(p,np.zeros(len(p))) for p in paths],ch,0))
    return forms


# Sichtbare Höhen bezogen auf die Grundlinie. Die Steigungen des konkreten
# Musters bleiben im Pfad erhalten. Doppelpunkte sitzen zwischen Ziffern.
def vertical(label):
    if label in ("ll","it","in"): return -95,-5
    if label=="on": return -62,-5
    if label in "acemnorsuvwxz": return -62,-5
    if label in "gpqy": return -62,25
    if label=="t": return -83,-5
    if label=="f": return -95,3
    if label==".": return -6,-4
    if label==",": return -9,9
    if label==":": return -57,-13
    if label=="„": return -8,5
    if label=="“": return -95,-82
    if label.isdigit(): return -90,-5
    return -95,-5


def choose(forms, word, i, rng, last):
    # Nur die wirklich zusammen beobachteten Paare bleiben als Ganzes erhalten.
    pair=word[i:i+2]
    ch=word[i]
    key={"Ä":"A","Ü":"U","ü":"u"}.get(ch,ch)
    if len(pair)==2 and pair in forms and rng.random()<.54:
        key=pair
    def score(entry):
        k,_,_,source,pos=entry
        val = rng.random()
        if len(source)>1:
            val += .19*((pos==0)==(i==0))+.2*((pos+1==len(source))==(i+1==len(word)))
            val += .35*(source[pos+1:pos+2]==word[i+1:i+2] and i+1<len(word))
            val += .35*(pos>0 and i>0 and source[pos-1]==word[i-1])
        if last.get(key)==k: val -= .7
        return val
    form=max(forms[key],key=score)
    last[key]=form[0]
    return word[i:i+len(key)],form


def make_local(label,form,phase,rng):
    k,width,paths,_,_=form
    base={"Ä":"A","Ü":"U","ü":"u"}.get(label,label)
    top,bottom=vertical(base)
    all_points=np.vstack([p for p,_ in paths])
    lo=all_points.min(axis=0)
    span=np.maximum(all_points.max(axis=0)-lo, .01)
    width=width-9
    height=(bottom-top)*(1+.018*math.cos(phase)+rng.uniform(-.012,.012))
    scale=np.array([max(1.5,width)*(1+.022*math.sin(phase)),height])/span
    lean=.032*math.cos(phase+.4)+rng.uniform(-.012,.012)
    lines=[]
    for path,relief in paths:
        xy=(path-lo)*scale
        xy[:,1]+=bottom-height
        if base in ("i","it","in") and xy[:,1].max() < -63:
            xy[:,1]=.68*(xy[:,1]-top)+top
        xy[:,0]-=lean*xy[:,1]
        lines.append((xy,relief))
    if label!=base:
        # Punkte nach den kurzen, leicht schrägen i-Strichen der Probe.
        for u in (.29,.76):
            x=u*width
            y=top-19+rng.uniform(-1.5,1.5)
            lines.append((np.array([[x-1,y],[x+1,y+4.0]]),np.zeros(2)))
    return lines



def advance(a,b):
    if b in ".,?!“" or a=="„": return 5.2
    if a==":" or b==":": return 8.2
    if a+b in ("ch","ei","st","tt","en","ee","ll","ng","le","ht","te","au","hl"): return 5.2
    if a in "VWFT" and b.islower(): return 4.1
    if a in "ofvwr" or b in "co": return 6.7
    return 7.7


def build_word(forms,word,rng,last,phase):
    out=[]
    i=0
    while i<len(word):
        label,form=choose(forms,word,i,rng,last)
        lines=make_local(label,form,phase+.38*i,rng)
        pts=np.vstack([p for p,_ in lines])
        left=pts[:,0].min()
        wide=pts[:,0].max()-left
        for p,_ in lines: p[:,0]-=left
        # Der Rand ist Teil der Berechnung. Schmale i und l behalten ihren Strich.
        gap=advance(word[i-1],label[0]) if i else 0
        out.append((label,form[0],lines,wide,gap))
        i+=len(label)
    return out


def ribbon(p,relief,pen,phase):
    # Breite bleibt in Seitenkoordinaten, auch wenn ein Wort horizontal angepasst wird.
    n=normals(p)
    t=np.linspace(0,1,len(p))
    r=pen*.5*(1+.14*relief+.034*np.sin(phase+t*4)+.04*(n[:,0]**2-.5))
    r*=1-.09*np.exp(-t*15)-.12*np.exp((t-1)*15)
    a=p+n*r[:,None]
    b=p-n*r[:,None]
    def tip(j,sign):
        u=sign*n[j]
        v=np.array([u[1],-u[0]])
        angles=np.arange(1,9)*np.pi/9
        return p[j]+r[j]*(np.cos(angles[:,None])*u+np.sin(angles[:,None])*v)
    outline=np.vstack([a,tip(-1,1),b[::-1],tip(0,-1)])
    return outline


def contours(segments,pen,phase):
    # Nonzero-Füllung sorgt für satten, deckenden Strich auch bei Überkreuzungen.
    result=[]
    for j,(p,relief) in enumerate(segments):
        outline=ribbon(p,relief,pen,phase+j)
        result.append(outline)
    return result


def emit(paths,page_height):
    parts=[]
    for path in paths:
        xy=["%.4f %.4f"%(x,page_height-y) for x,y in path]
        parts.append(xy[0]+" m "+" ".join(s+" l" for s in xy[1:])+" h")
    return "\n".join(parts)+"\nf\n"


def line_words(page):
    # Dieselbe Zeile kann zwei Zellen enthalten. Die Position der Textläufe
    # bleibt erhalten, auch wenn in der rechten Spalte viel Platz frei ist.
    for block in page.get_text("rawdict")["blocks"]:
        for line in block.get("lines",[]):
            for span in line["spans"]:
                chars=span["chars"]
                text="".join(c["c"] for c in chars)
                runs=[]
                for m in re.finditer(r"\S+",text):
                    start=chars[m.start()]["bbox"][0]
                    end=chars[m.end()-1]["bbox"][2]
                    runs.append((m.group(),start,end))
                if runs: yield span["size"],span["origin"][1],runs


def layout_line(forms, size, baseline, runs, number, rng,last):
    unit=size*(.81 if size>=20 else .78 if size>=14 else SCALE)/100
    phase=rng.uniform(0,2*math.pi)
    pen=9.85 if size<14 else (9.30 if size<20 else 8.7)
    words=[]
    for k,(word,start,end) in enumerate(runs):
        angle=phase+k*.84+rng.uniform(-.28,.28)
        glyphs=build_word(forms,word,rng,last,angle)
        natural=sum(width+pen+gap for _,_,_,width,gap in glyphs)
        words.append((angle,glyphs,natural))
    # Fixierte Zeilenränder, mit optischem Anteil an der Wortbreite.
    x0=runs[0][1]
    total=(runs[-1][2]-x0)/unit
    spaces=[max(43,min(52,(b[1]-a[2])/unit+9.0)) for a,b in zip(runs,runs[1:])]
    room=total-sum(spaces)
    normal=sum(w[-1] for w in words)
    source=sum(end-start for _,start,end in runs)
    x=x0
    for j,((angle,glyphs,natural),(word,start,end)) in enumerate(zip(words,runs)):
        allocation=room*(.83*natural/normal+.17*(end-start)/source)
        # Zuerst variable Abstände, danach nur die Mittellinien horizontal anpassen.
        gaps=sum(g[-1] for g in glyphs)
        gap_factor=np.clip(1+(allocation/natural-1)*1.6,.68,1.30)
        stretch=(allocation-len(glyphs)*pen-gaps*gap_factor)/(natural-len(glyphs)*pen-gaps)
        # Getrennte Zahlenspalten: schmale Einsen im Ziffernplatz zentrieren,
        # Trennzeichen in jeder Zeile am selben relativen Ort belassen.
        numeric=len(words)==1 and all(c.isdigit() or c==":" for c in word)
        if numeric:
            weights=[.5 if c==":" else 1. for c in word]
            slots=np.array(weights)*allocation/sum(weights)
        else:
            assert .64<stretch<1.48,(word,stretch)
        for k,(label,sample,lines,width,gap) in enumerate(glyphs):
            if numeric:
                anchor=x
                stretch=min(1.17,(slots[k]-pen-7)/width)
                x+=unit*(slots[k]-width*stretch)*.5
            else:
                x+=unit*(gap*gap_factor+.5*pen)
            beat=angle+k*.38
            y=baseline+unit*(1.60*math.sin(beat)+.85*math.sin((x-x0)/40+phase))
            transformed=[(p*np.array([unit*stretch,unit])+np.array([x,y]),r) for p,r in lines]
            outlines=contours(transformed,pen*unit,beat)
            pts=np.vstack(outlines)
            box=pdf.Rect(*pts.min(axis=0),*pts.max(axis=0))
            yield dict(line=number,word=j+1,source=word,text=label,probe=sample or "-",
                       base=baseline,size=size,stretch=float(stretch),width=pen*unit,
                       x0=box.x0,y0=box.y0,x1=box.x1,y1=box.y1),outlines
            x=anchor+slots[k]*unit if numeric else x+unit*(width*stretch+.5*pen)
        if j<len(spaces): x+=unit*spaces[j]
    assert abs(x-runs[-1][2])<.002


def set_stream(doc,page,content):
    xref=doc.get_new_xref()
    doc.update_object(xref,"<<>>")
    doc.update_stream(xref,content)
    page.set_contents(xref)


def generate(doc,forms,target):
    assert len(doc)==1
    page=doc[0]
    assert page.rotation==0 and page.rect.x0==page.rect.y0==0
    before=page.get_text()
    frame=page.get_drawings()
    # Quelltext als Such- und Kopierebene erhalten. Textmodus 3 zeichnet keine
    # Tinte. Nur die neuen Pfade sind sichtbar. Die Grafikoperatoren bleiben.
    raw=page.read_contents()
    assert b" Tr" not in raw
    hidden=re.sub(rb"\bBT\b",b"BT 3 Tr",raw)
    assert hidden!=raw
    rng=np.random.default_rng(SEED)
    parts=["q %.4f %.4f %.4f rg\n"%INK]
    trace=[]
    last={}
    for idx,(pt,y,words) in enumerate(line_words(page),1):
        previous=None
        for r,paths in layout_line(forms,pt,y,words,idx,rng,last):
            if previous:
                gap=r["x0"]-previous["x1"]
                assert gap>0, (r,gap)
                if previous["word"]!=r["word"]: assert gap>pt*.20
            previous=r
            trace.append(r)
            parts.append(emit(paths,page.rect.height))
    parts.append("Q\n")
    set_stream(doc,page,b"q\n"+hidden+b"\nQ\n"+"".join(parts).encode("ascii"))
    doc.save(target,garbage=4,deflate=True,no_new_id=True)
    with pdf.open(target) as saved:
        pg=saved[0]
        assert pg.get_text()==before
        assert pg.rect==page.rect
        assert all(t["type"]==3 for t in pg.get_texttrace())
        assert "".join(r["text"] for r in trace)=="".join(before.split())
        drawings=pg.get_drawings()
        assert len(drawings)==len(frame)+len(trace)
        for a,b in zip(frame,drawings):
            for k in ("items","type","width","color","fill"):
                assert a[k]==b[k]
        by_line={}
        for d,r in zip(drawings[len(frame):],trace):
            box=d["rect"]
            assert d["type"]=="f" and d["fill_opacity"]==1 and box in pg.rect
            assert np.max(np.abs(np.array(list(box))-np.array([r[k] for k in ("x0","y0","x1","y1")])))<.03, (box,r)
            by_line.setdefault(r["line"],pdf.Rect(box))
            by_line[r["line"]]|=box
        rectangles=list(by_line.values())
        assert not any(a.intersects(b) for k,a in enumerate(rectangles) for b in rectangles[k+1:])
        if frame:
            cells=defaultdict(str)
            for r in trace:
                if 318<r["base"]<463:
                    left,right=(57,159) if r["x0"]<159 else (159,538)
                    top=318.89+36*int((r["base"]-318.89)//36)
                    assert left+1<r["x0"]<r["x1"]<right-1 and top+1<r["y0"]<r["y1"]<top+35
                    cells[top,left]+=r["text"]
            assert len(cells)==8
            for (top,left),value in cells.items():
                source=pg.get_textbox(pdf.Rect(left,top,159 if left==57 else 538,top+36))
                assert value=="".join(source.split())
            assert [cells[k] for k in sorted(cells) if k[1]==57][1:]==["19:30","20:00","20:15"]
        print(target.name,len(before.split()),"Wörter,",len("".join(before.split())),"Zeichen,",len(trace),"Formen")
        print("Ergänzt:",Counter(r["text"] for r in trace if r["probe"]=="-" or r["text"] in "üÄÜ"))
    with (HERE/(target.stem+".tsv")).open("w",encoding="utf-8",newline="") as stream:
        writer=csv.DictWriter(stream,fieldnames=trace[0].keys(),delimiter="\t")
        writer.writeheader()
        writer.writerows(trace)
    return trace


def measure(label,mask,dx,dy):
    # Robuste Vergleichsgröße in Punkt: 2 * Fläche / Umfang der 50%-Kontur.
    # Rasterumfang in x und y; kein absoluter physischer Federdurchmesser.
    solid=(mask>.5).astype(float)
    perimeter=(np.abs(np.diff(solid,axis=0,prepend=0,append=0)).sum()*dx+
               np.abs(np.diff(solid,axis=1,prepend=0,append=0)).sum()*dy)
    assert perimeter>0
    return (label,round(2*solid.sum()*dx*dy/perimeter,3),
            round(mask[mask>.5].mean()*100,1),round(mask.max()*100,1))


def comparison(trace):
    # Identische Seitenkoordinaten, gleicher Maßstab, unveränderte Quellseiten.
    before,after=pdf.open(PREVIOUS),pdf.open(OUTPUT)
    assert before[0].rect==after[0].rect
    y=sorted({r["base"] for r in trace})[-2]
    frame=pdf.Rect(50,y-16,321,y+6)
    report=pdf.open()
    pg=report.new_page(width=865,height=278)
    grey=(.25,.33,.36)
    green=(.01,.36,.33)
    pg.insert_text((26,30),"Die vorletzte Zeile",fontname="hebo",fontsize=17,color=INK)
    pg.insert_text((650,29),"Identischer Ausschnitt   /   300 %",fontsize=11,color=grey)
    for row,(doc,label) in enumerate([(before,"03    Android"),(after,"04    Lokaler Vektorversuch")]):
        top=58+row*105
        pg.insert_text((26,top),label,fontname="hebo",fontsize=11,color=green)
        pg.show_pdf_page(pdf.Rect(26,top+8,839,top+74),doc,0,clip=frame)
    pg.draw_line((26,143),(839,143),width=.65,color=(.79,.84,.85))
    pg.insert_text((26,260),"Gleiche Seitenbreite und Grundlinie. Die neue Zeile besteht vollständig aus gezeichneten Konturen.",fontsize=10,color=grey)
    report.save(HERE/"Vergleich.pdf",deflate=True,garbage=4)
    pg.get_pixmap(matrix=pdf.Matrix(2,2)).save(HERE/"Vergleich.png")

    # Für die alte Ausgabe direkt mit den gespeicherten Alphakanälen rechnen.
    with (ROOT/"V3"/"Export.tsv").open(encoding="utf-8",newline="") as stream:
        oldrows=list(csv.DictReader(stream,delimiter="\t"))
    masks=iter(im for im in before[0].get_text("dict")["blocks"] if im["type"]==1)
    readings=[]
    for r in oldrows:
        if r["mask"]=="-": continue
        im=next(masks)
        if abs(float(r["y"])-y)>.02: continue
        bm=pdf.Pixmap(im["mask"])
        assert hashlib.sha256(bm.samples).hexdigest()==r["mask"]
        alpha=np.frombuffer(bm.samples,np.uint8).reshape(bm.height,bm.width)/255.
        readings.append((3,*measure(r["text"],alpha,float(r["w"])/bm.width,float(r["h"])/bm.height)))
    # Transparente Neurasterung der echten PDF-Pfade in 24-facher Auflösung.
    k=24
    for r in trace:
        if r["base"]!=y: continue
        clip=pdf.Rect(r["x0"]-.07,r["y0"]-.07,r["x1"]+.07,r["y1"]+.07)
        bm=after[0].get_pixmap(matrix=pdf.Matrix(k,k),clip=clip,alpha=True)
        a=np.frombuffer(bm.samples,np.uint8).reshape(bm.height,bm.width,bm.n)[:,:,-1]/255.
        readings.append((4,*measure(r["text"],a,1/k,1/k)))
    with (HERE/"Striche.tsv").open("w",encoding="utf-8",newline="") as stream:
        writer=csv.writer(stream,delimiter="\t")
        writer.writerow(["Version","Form","Breitenindikator_pt","Mittleres_Alpha_ab_50_Prozent","Maximum_Prozent"])
        writer.writerows(readings)
    for version,form,width,alpha,peak in readings:
        if form in ("W","i","z","w"):
            print(f"V{version} {form}  {width:.3f} pt  {alpha:.1f} %")
    for version in (3,4):
        widths=[r[2] for r in readings if r[0]==version and r[1].isalpha()]
        print(version,"Breite in der Frage, Median und relative Streuung",np.median(widths),round(np.std(widths)/np.mean(widths),3))
    with pdf.open(HERE/"Zusatzsatz.pdf") as doc:
        doc[0].get_pixmap(matrix=pdf.Matrix(3,3)).save(HERE/"Zusatzsatz.png")

if __name__=="__main__":
    forms=samples()
    with pdf.open(SOURCE) as source:
        trace=generate(source,forms,OUTPUT)
    with pdf.open() as extra:
        extra.new_page(width=405,height=78).insert_text((25,45),SENTENCE,fontname="helv",fontsize=15)
        generate(extra,forms,HERE/"Zusatzsatz.pdf")
    with pdf.open(OUTPUT) as doc:
        doc[0].get_pixmap(matrix=pdf.Matrix(2,2)).save(HERE/"Seite.png")
    comparison(trace)
