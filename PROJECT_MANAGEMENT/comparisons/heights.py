"""Measure real ink in exported V4 forms, independently of model box heights."""
import csv
from collections import defaultdict
from pathlib import Path
from statistics import median

import numpy as np
import pymupdf as pdf

folder = Path(__file__).parent / "v4"
scale = 6
with pdf.open(folder / "comparison-forms.pdf") as document:
    rendered = document[0].get_pixmap(matrix=pdf.Matrix(scale, scale), colorspace=pdf.csGRAY)
    ink = np.frombuffer(rendered.samples, dtype=np.uint8).reshape(rendered.height, rendered.width) < 140

with (folder / "comparison.tsv").open(encoding="utf-8") as handle:
    forms = [r for r in csv.DictReader(handle, delimiter="\t") if r["sheet"] == "forms"]
classes = {"x-height": "acenosuvxz", "ascender": "bdhlk", "descender": "gpqy", "digit": "0123456789"}
samples = defaultdict(list)
for row in forms:
    if row["origin"] != "SAMPLE":
        continue
    group = next((name for name, letters in classes.items() if row["label"] in letters), None)
    if not group:
        continue
    base = round(scale * float(row["baseline"]))
    x = float(row["x"])
    advance = float(row["advance"])
    # Discard both external edges to limit influence from joins or a neighbor.
    l = round((x + .09 * advance) * scale)
    r = round((x + .91 * advance) * scale)
    above = 24 * scale
    y, _ = np.where(ink[base-above:base+8*scale, l:r])
    if len(y) == 0:
        raise ValueError(f"No visible ink at glyph {row['index']}")
    samples[group].append(((above - int(y.min()))/scale, (int(y.max()) - above)/scale))
report = []
for name in classes:
    heights, depths = zip(*samples[name])
    report.append([name,len(heights),round(median(heights),2),round(median(depths),2)])
    print(report[-1])

xh, asc, desc, digits = report
if not (asc[2] > xh[2] + 3 and desc[3] > xh[3] + 2 and abs(digits[2] - asc[2]) < 3):
    raise ValueError("Check upper, lower and numeric dimensions in the actual Android export")
with (folder / "heights.csv").open("w",encoding="utf-8",newline="") as out:
    csv.writer(out, lineterminator="\n").writerows([["group","samples","median_above_pt","median_below_pt"],*report])
