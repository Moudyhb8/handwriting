"""Build a research-only SQLite catalogue. Input is restricted to the public manifest."""
import csv
import hashlib
import json
import sqlite3
from pathlib import Path
import numpy as np
from PIL import Image

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent.parent / "HANDWRITING_DATA"

SCHEMA = """
PRAGMA foreign_keys=ON;
CREATE TABLE reference_licenses(
 id INTEGER PRIMARY KEY, label TEXT NOT NULL, evidence TEXT NOT NULL,
 reviewed_by TEXT, reviewed_on TEXT, scope TEXT,
 commercial INTEGER NOT NULL DEFAULT 0 CHECK(commercial IN (0,1)),
 CHECK(commercial=0 OR (length(trim(coalesce(reviewed_by,'')))>0 AND
   date(reviewed_on) IS NOT NULL AND scope='commercial' AND length(trim(evidence))>0)));
CREATE TABLE handwriting_references(
 id TEXT PRIMARY KEY, category TEXT NOT NULL, source TEXT NOT NULL,
 checksum TEXT NOT NULL, license INTEGER NOT NULL REFERENCES reference_licenses);
CREATE TABLE handwriting_features(
 ref TEXT PRIMARY KEY REFERENCES handwriting_references,
 stroke_width REAL, gap_width REAL, row_pitch REAL, band_height REAL);
CREATE TABLE layout_patterns(
 ref TEXT PRIMARY KEY REFERENCES handwriting_references, left_margin REAL, top_margin REAL,
 right_margin REAL,bottom_margin REAL,horizontal_rules INTEGER,vertical_rules INTEGER);
CREATE TABLE quality_scores(ref TEXT PRIMARY KEY REFERENCES handwriting_references,
 contrast REAL, coverage REAL, detected_bands INTEGER);
CREATE TABLE writing_styles(ref TEXT PRIMARY KEY REFERENCES handwriting_references,
 verified_style TEXT NOT NULL, evidence TEXT NOT NULL);
CREATE TABLE letter_variants(ref TEXT REFERENCES handwriting_references,
 label TEXT NOT NULL, variant INTEGER NOT NULL, features TEXT NOT NULL,PRIMARY KEY(ref,label,variant));
CREATE TABLE math_patterns(ref TEXT REFERENCES handwriting_references,
 kind TEXT NOT NULL, evidence TEXT NOT NULL,PRIMARY KEY(ref,kind));
CREATE VIEW approved_features AS
 SELECT f.* FROM handwriting_features f JOIN handwriting_references r ON f.ref=r.id
 JOIN reference_licenses l ON r.license=l.id WHERE l.commercial=1;
"""


def bands(mask):
    return np.flatnonzero(np.diff(np.r_[False, mask, False])).reshape((-1, 2))


def median(values):
    return round(float(np.median(values)), 3) if len(values) else None


def measure(image):
    # Relative geometry only. Do not infer identity or transcribe a page.
    gray = image.convert("L")
    gray.thumbnail((1280, 1600))
    data = np.asarray(gray, dtype=np.int16)
    if np.median(data) < 128:
        data = 255-data
    h,w = data.shape
    paper = np.percentile(data, 85)
    mask = data < paper-52
    hr,vr = mask.mean(axis=1)>.55,mask.mean(axis=0)>.55
    mask[hr,:] = False
    mask[:,vr] = False
    ys,xs = np.nonzero(mask)
    margins = [round(float(v),5) for v in (xs.min()/w,ys.min()/h,
        (w-1-xs.max())/w,(h-1-ys.max())/h)] if len(xs) else [None]*4
    rows = mask.mean(axis=1) > .015
    for a,b in bands(~rows):
        if a>0 and b<h and b-a<=3:
            rows[a:b]=True
    lines = [(a,b) for a,b in bands(rows) if 5 <= b-a <= h*.12]
    widths, gaps = [], []
    for a,b in lines:
        for y in range(a,b,3):
            widths.extend(end-start for start,end in bands(mask[y]) if end-start <= 20)
        used = mask[a:b].any(axis=0)
        gaps.extend(j-i for i,j in bands(~used) if i and j<w and .3*(b-a)<=j-i<=2*(b-a))
    pitch = np.diff([(a+b)/2 for a,b in lines])
    return (median(widths),median(gaps),median(pitch),median([b-a for a,b in lines]),
            *margins,len(bands(hr)),len(bands(vr)),float(paper-np.percentile(data,1)),
            round(float(mask.mean()),5),len(lines))


def build():
    items = json.loads((ROOT/"manifest.json").read_text("utf-8-sig"))
    with (ROOT/"Quellen.csv").open(encoding="utf-8-sig") as file:
        sources = list(csv.DictReader(file,delimiter=";"))
    by_id = {row["id"]:row for row in sources}
    if len(items)!=len(sources) or len(by_id)!=len(items):
        raise ValueError("Inconsistent source inventory")
    db = sqlite3.connect(":memory:")
    db.executescript(SCHEMA)
    for index,row in enumerate(items):
        key = str(row["id"])
        if any(by_id[key][k] != str(row[k]) for k in ("sha256","link","lizenz","bild","kategorie")):
            raise ValueError("Source mismatch: "+key)
        path = (ROOT/row["bild"]).resolve()
        if not path.is_relative_to(ROOT) or hashlib.sha256(path.read_bytes()).hexdigest()!=row["sha256"]:
            raise ValueError("Unverified file: "+key)
        with Image.open(path) as image:
            metrics = measure(image)
        db.execute("INSERT INTO reference_licenses(id,label,evidence) VALUES(?,?,?)",
                   (index,row["lizenz"],row["lizenz_nachweis"]))
        db.execute("INSERT INTO handwriting_references VALUES(?,?,?,?,?)",
                   (key,row["kategorie"],row["link"],row["sha256"],index))
        db.execute("INSERT INTO handwriting_features VALUES(?,?,?,?,?)",(key,*metrics[:4]))
        db.execute("INSERT INTO layout_patterns VALUES(?,?,?,?,?,?,?)",(key,*metrics[4:10]))
        db.execute("INSERT INTO quality_scores VALUES(?,?,?,?)",(key,*metrics[10:]))
    db.commit()
    return db


if __name__=="__main__":
    db = build()
    assert db.execute("PRAGMA integrity_check").fetchone()==("ok",)
    assert not db.execute("PRAGMA foreign_key_check").fetchall()
    assert not db.execute("SELECT * FROM approved_features").fetchall()
    try:
        db.execute("UPDATE reference_licenses SET commercial=1")
    except sqlite3.IntegrityError:
        db.rollback()
    else:
        raise RuntimeError("Approval without evidence")
    records = db.execute("""SELECT r.id,r.category,f.stroke_width,f.gap_width,f.row_pitch,f.band_height,
        l.left_margin,l.top_margin,l.right_margin,l.bottom_margin,l.horizontal_rules,l.vertical_rules,
        q.contrast,q.coverage,q.detected_bands,c.label,c.commercial
        FROM handwriting_references r JOIN handwriting_features f ON r.id=f.ref
        JOIN layout_patterns l ON l.ref=r.id JOIN quality_scores q ON q.ref=r.id
        JOIN reference_licenses c ON c.id=r.license ORDER BY r.id""")
    with (HERE/"reference_features.csv").open("w",encoding="utf8",newline="") as file:
        writer=csv.writer(file,lineterminator="\n")
        writer.writerow([field[0] for field in records.description])
        writer.writerows(records)
    print(db.execute("SELECT category,count(*),round(avg(detected_bands),1) FROM handwriting_references JOIN quality_scores ON id=ref GROUP BY category").fetchall())
    print("Approved",db.execute("SELECT count(*) FROM approved_features").fetchone()[0])
