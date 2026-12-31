"""Read the actual Android PDFs. Reuse the reference annotations. Never feed outputs back into the app."""
import csv,statistics,math,json
from pathlib import Path
import numpy as np
import pymupdf as pdf
pm=Path(__file__).resolve().parents[2]
root=pm.parent
dest=pm/'comparisons/continuation'
def page(f,scale=4):
    with pdf.open(f) as doc:
        raster=doc[0].get_pixmap(matrix=pdf.Matrix(scale,scale),colorspace=pdf.csGRAY)
        return np.frombuffer(raster.samples,dtype=np.uint8).reshape((raster.height,raster.width))
def stats(a):
    mask=a<145
    y,x=np.where(mask)
    assert len(x)
    w=np.ptp(x)+1;h=np.ptp(y)+1
    perimeter=np.diff(np.pad(mask,1).astype(int),axis=0)
    perimeter=np.abs(perimeter).sum()+np.abs(np.diff(np.pad(mask,1).astype(int),axis=1)).sum()
    return [w/h,2*len(x)/perimeter/h,math.degrees(math.atan2(-np.cov(x,y)[0,1],np.var(y)+.1))]
def med(v):return [round(float(statistics.median(col)),3) for col in zip(*v)]
source=page(root/'test_files/test_1_schrift.pdf')
reference={}
for row in csv.reader((root/'test_files/V3/Proben.tsv').open(encoding='utf8'),delimiter='\t'):
    if row[0]!='1' or row[5] not in ('e','n','2','0'):continue
    a,b,c,d=map(int,row[1:5]); reference.setdefault(row[5],[]).append(stats(source[b:d,a:c]))
table=[]
for c,values in reference.items():table.append(['source',c,len(values),'-','-',*med(values)])
side=pdf.open()
for mode in ('forms','math'):
    dst=side.new_page(width=2*595+52,height=900)
    for k,version in enumerate(['baseline','revised']):
        x=16+k*612
        folder=dest/version
        path=folder/('comparison-'+mode+'.pdf')
        with pdf.open(path) as src:
            assert len(src)==1
            dst.insert_text((x,26),['Bisher','Neue Fassung'][k],fontsize=14,fontname='hebo')
            dst.show_pdf_page(pdf.Rect(x,40,x+595,882),src,0)
        if mode!='forms':continue
        samples=list(csv.DictReader((folder/'comparison.tsv').open(encoding='utf8'),delimiter='\t'))
        image=page(path,6)
        for j,c in enumerate('ne2Z0'):
            group=samples[j*10:j*10+10]
            assert all(p['label']==c for p in group)
            baseline=[float(p['baseline']) for p in group]
            values=[]
            for p in group:
                x0=float(p['x']);y=float(p['baseline'])
                values.append(stats(image[round(6*(y-24)):round(6*(y+4)),round(6*(x0-1)):round(6*(x0+float(p['advance'])+1))]))
            assert len(set(baseline))==1 and len(set(p['thickness'] for p in group))==1
            table.append([version,c,len(set(p['base'] for p in group)),len(set(p['paths'] for p in group)),p['thickness'],*med(values)])
side.save(dest/'Schriftvergleich.pdf',deflate=True,garbage=4)
side.close()
with pdf.open(dest/'Schriftvergleich.pdf') as doc:
    assert len(doc)==2
    for p in doc: assert p.get_pixmap().width>1100
with (dest/'geometry.csv').open('w',newline='',encoding='utf8') as f:
    csv.writer(f).writerows([['version','glyph','variants','paths','pen','width_height','ink_diameter_height','centroid_angle'],*table])
print(table)
# Recheck all ten source attestations and compare baseline and gap distributions across categories.
with (root/'HANDWRITING_DATA/Quellen.csv').open(encoding='utf-8-sig') as f:
    sources={x['id']:x for x in csv.DictReader(f,delimiter=';')}
rows=list(csv.DictReader((pm/'research/reference_features.csv').open(encoding='utf-8-sig')))
assert len(rows)==len(sources)==100 and all(r['commercial']=='0' for r in rows)
styles=rows[-10:]
assert len(set(sources[r['id']]['repository'] for r in styles))==10
with (dest/'references.csv').open('w',newline='',encoding='utf8') as f:
    w=csv.writer(f)
    fields=['stroke_width','gap_width','row_pitch','band_height','left_margin','top_margin','right_margin','bottom_margin','horizontal_rules','vertical_rules']
    w.writerow(['group','pages','sources',*fields])
    for key in dict.fromkeys(r['category'] for r in rows):
        group=[r for r in rows if r['category']==key]
        w.writerow([key,len(group),len({sources[r['id']]['repository'] for r in group}),*[statistics.median([float(x[field]) for x in group if x[field]] or [0]) for field in fields]])
