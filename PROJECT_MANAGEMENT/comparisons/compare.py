"""Rebuild the V4 comparison from Android exports, without modifying the inputs."""
import csv
import json
from pathlib import Path
import pymupdf as pdf
import numpy as np
from PIL import Image

root = Path(__file__).parent
stages = ("vorher", "v4")
summary = {}
out = pdf.open()
for stage in stages:
    folder = root / stage
    with (folder / "comparison.tsv").open(encoding="utf-8") as handle:
        rows = list(csv.DictReader(handle, delimiter="\t"))
    report = summary[stage] = {}
    for i, label in enumerate("n20"):
        group = rows[10*i:10*i+10]
        assert all(r["label"] == label and r["origin"] == "SAMPLE" for r in group)
        report[label] = {k: len({r[k] for r in group}) for k in ("base", "paths")}
        report[label]["pen"] = sorted({float(r["thickness"]) for r in group})
        report[label]["baseline_span_pt"] = float(np.ptp([float(r["baseline"]) for r in group]))
    for kind in ("forms", "math"):
        doc = pdf.open(folder / f"comparison-{kind}.pdf")
        page = doc[0]
        raster = page.get_pixmap(matrix=pdf.Matrix(2, 2), colorspace=pdf.csGRAY)
        saved = np.frombuffer(raster.samples, np.uint8).reshape(raster.height, raster.width)
        preview = np.asarray(Image.open(folder / f"comparison-{kind}.png").convert("L"))
        h, w = preview.shape
        assert abs(raster.height-h) <= 1 and abs(raster.width-w) <= 1
        error = np.abs(saved[:h,:w].astype(float) - preview)
        active = (saved[:h,:w] < 220) | (preview < 220)
        report[kind] = dict(ink_mae=round(float(error[active].mean()),2),
                            sample=sum(r["sheet"]==kind and r["origin"]=="SAMPLE" for r in rows),
                            estimate=sum(r["sheet"]==kind and r["origin"]=="ESTIMATE" for r in rows))
        assert report[kind]["ink_mae"] < 25
        doc.close()

for title, kind, clip in [
    ("Formen und Schriftbild", "forms", pdf.Rect(36,43,555,447)),
    ("Bruch, Wurzel und Tabelle", "math", pdf.Rect(36,43,368,476)),
]:
    page = out.new_page(width=1120,height=620)
    page.insert_text((32,42),title,fontsize=23,fontname="hebo",color=(.09,.15,.25))
    for i, stage in enumerate(stages):
        x = 32 + 538*i
        page.insert_text((x,78),("Vorher","Nachher")[i],fontname="hebo",fontsize=15,color=(.1,.33,.56))
        with pdf.open(root/stage/f"comparison-{kind}.pdf") as doc:
            page.show_pdf_page(pdf.Rect(x,98,x+clip.width,98+clip.height),doc,0,clip=clip)
    page.insert_text((32,582),"HANDWRITING   /   Android API 37   /   Gleiche beschriftete Ausschnitte, Seed 81427, gleicher Maßstab",
                     fontsize=11,color=(.3,.33,.4))
out.save(root/"Vergleich-V4.pdf",garbage=4,deflate=True)
(root/"metrics.json").write_text(json.dumps(summary,indent=2)+"\n",encoding="utf8")
print(summary)
