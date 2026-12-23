"""Lokale Codex-Zuordnung aus den geprüften Stiftmitten von KI4. Kein Netz."""
import json, sys, tempfile
from pathlib import Path
import numpy as np
import pymupdf as pdf

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent / "KI4"))
import prototyp as ref

with tempfile.TemporaryDirectory() as tmp:
    ref.HERE = Path(tmp)
    forms = ref.samples()

# Weitere diakritische Ableitungen bleiben als Schätzungen markiert.
for label, base in zip("ÄÜüöä","AUuoa"):
    forms[label] = forms[base][:1]
forms["O"]=[(0,63,forms["o"][0][2],"O",0)]
entries = []
slants = []
for label, variants in forms.items():
    for k, width, paths, word, index in variants:
        top, bottom = ref.vertical(dict(zip("ÄÜüöä","AUuoa")).get(label,label))
        raw = np.vstack([p for p, _ in paths])
        lo = raw.min(axis=0)
        scale = np.array([max(1.5,width-9),bottom-top])/np.maximum(.01,np.ptp(raw,axis=0))
        strokes = []
        for path, relief in paths:
            xy = (path-lo)*scale
            if label in ("i","it","in") and xy[:,1].max()<30:
                xy[:,1] *= .68
            if label in ('l','1') and len(xy)>5:
                slants.append(np.degrees(np.arctan2(xy[0,0]-xy[-1,0],xy[-1,1]-xy[0,1])))
            # Inkflow nutzt relative, geglättete Tintendichte. Kein gemessener Druck.
            ids = sorted(set(range(0,len(path),2)) | {len(path)-1})
            strokes.append(np.column_stack((xy,1+.21*relief))[ids].round(3).flatten().tolist())
        if label in "ÄÜüöä":
            for fraction in (.27,.74):
                x = round((width-9)*fraction,2)
                strokes.append([x,-19,1,x+1,-15,.99])
        entries.append(dict(label=label, sample=k, estimated=not k or label in "ÄÜüöä",
                            word=word if label not in "ÄÜüöä" else label, index=index if label not in "ÄÜüöä" else 0,
                            baseline=-top, strokes=strokes))
profile = dict(format="handwriting/1", name="Notizen 18.075", pen=9.6,
               slant=round(float(np.median(slants)),2), gap=7.6, space=45, forms=entries)
(HERE/"Notizen.json").write_text(json.dumps(profile,ensure_ascii=False,separators=(',',':')),encoding='utf-8')
print(len(entries),profile["slant"],sorted(forms))
# Unabhängige zweite Eingabe mit anderer Spaltenzahl und Ausrichtung.
with pdf.open() as doc:
    p=doc.new_page(width=510,height=330)
    def write(x,y,s,size=13,bold=False,right=False):
        font='hebo' if bold else 'helv'
        if right: x-=pdf.get_text_length(s,fontname=font,fontsize=size)
        p.insert_text((x,y),s,fontsize=size,fontname=font)
    write(36,48,"Am See",21,True)
    write(36,80,"Ein Wind streicht über das Wasser. Wir sitzen am Steg")
    write(36,101,"und sehen, wie die ersten Sterne im Wasser glitzern.")
    xs=[36,160,358,474]
    ys=[132,172,212,252,292]
    p.draw_rect((36,132,474,292),width=.65)
    for x in xs[1:-1]: p.draw_line((x,132),(x,292),width=.65)
    for y in ys[1:-1]: p.draw_line((36,y),(474,y),width=.65)
    for j,row in enumerate([("Start","Ort","Minuten"),("10:15","Am Steg","15"),("10:30","Im Wald","20"),("10:50","Am Ufer","30")]):
        for i,s in enumerate(row):
            write(460 if i==2 else xs[i]+14,ys[j]+25,s,13,j==0,i==2)
    doc.save(HERE/"Zweite-Eingabe.pdf",no_new_id=True,deflate=True)
