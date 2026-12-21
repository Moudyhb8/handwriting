"""Cross-check the optional night-sky fixture with MuPDF, independent of Android's PDF renderer.

Run python verification/night_sky.py INPUT.pdf OUTPUT.pdf night.tsv [--control].
The TSV comes from NightSkyTest and binds each mask in drawing order to its source.
"""
import argparse
import csv
import statistics
from collections import defaultdict
from pathlib import Path

import pymupdf as pdf


def stroke_width(image):
    """Estimate 2 * area / perimeter from the alpha mask in physical page units."""
    mask = pdf.Pixmap(image["mask"])
    w, h = mask.width, mask.height
    sx, sy = image["transform"][0] / w, image["transform"][3] / h
    alpha = mask.samples
    area = sum(alpha) * sx * sy
    perimeter = 0.0
    for i, v in enumerate(alpha):
        perimeter += sy * abs(v - (alpha[i-1] if i % w else 0))
        perimeter += sx * abs(v - (alpha[i-w] if i >= w else 0))
        if (i+1) % w == 0:
            perimeter += v * sy
        if i >= w*(h-1):
            perimeter += v * sx
    return 2*area/perimeter


def check(source, result, trace, control):
    with trace.open(encoding="utf-8", newline="") as stream:
        rows = list(csv.DictReader(stream, delimiter="\t"))
    original = pdf.open(source)
    export = pdf.open(result)
    assert len(original) == len(export) == 1
    page, out = original[0], export[0]
    assert page.rect == out.rect
    assert not out.get_texttrace(), "Unexpected typeset text in the complete sample"
    before, after = page.get_drawings(), out.get_drawings()
    assert len(before) == len(after) == 7
    for a, b in zip(before, after):
        for key in ("type", "items", "width", "color", "fill"):
            assert a[key] == b[key], key
    chars = [c for block in page.get_text("rawdict")["blocks"] for line in block["lines"]
             for span in line["spans"] for c in span["chars"] if c["c"].strip()]
    masks = out.get_text("dict")["blocks"]
    weights = []
    body_intra, body_inter = [], []
    assert len(chars) == len(rows) == len(masks) == 480
    heights = defaultdict(list)
    times = defaultdict(str)
    intra, inter = [], []
    previous = None
    line_boxes = {}
    for c, row, image in zip(chars, rows, masks):
        ch = row["text"]
        assert ch == c["c"] and row["origin"] == "SAMPLE", row
        x, y = c["origin"]
        assert abs(float(row["x"])-x) < .02 and abs(float(row["y"])-y) < .02
        if not control:
            assert abs(float(row["baseline"])-y) < .02
        box = pdf.Rect(image["bbox"])
        assert box in out.rect and image["mask"]
        pt = int(float(row["pt"]))
        if ch.isalpha() and pt == 12:
            weights.append(stroke_width(image))
        if ch in "acemnorsuvwxz":
            heights[pt].append(box.height)
            if not control:
                expected = float(row["cap"])*pt*.74
                assert abs(box.height-expected) < .01 and abs(box.y1-y) < .01
        if previous and abs(previous[0]-y) < .01:
            gap = box.x0-previous[1]
            assert gap >= -.01, row
            if pt == 12:
                (body_intra if int(row["offset"]) == previous[2]+1 else body_inter).append(gap)
            if pt == 25:
                (intra if int(row["offset"]) == previous[2]+1 else inter).append(gap)
        previous = y, box.x1, int(row["offset"])
        if y not in line_boxes:
            line_boxes[y] = pdf.Rect(box)
        else:
            line_boxes[y] |= box
        if 318 < y < 463:
            left, right = (57, 159) if x < 159 else (159, 538)
            top = 318.89 + 36 * int((y-318.89)//36)
            assert box in pdf.Rect(left+1, top+1, right-1, top+35)
            if left == 57 and y > 355:
                times[y] += ch
    assert list(times.values()) == ["19:30", "20:00", "20:15"]
    lines = sorted(line_boxes.values(), key=lambda box: box.y0)
    assert all(a.y1 < b.y0 for a, b in zip(lines, lines[1:]))
    if not control:
        assert max(intra) < min(inter) and max(body_intra) < min(body_inter)
    print(f"Relative stroke deviation {statistics.pstdev(weights)/statistics.mean(weights):.2%}")
    print(f"Body: widest letter gap {max(body_intra):.2f}, smallest word gap {min(body_inter):.2f} pt")
    print("Glyphs", len(masks), "graphics", len(after), "times", *times.values())
    for pt, values in heights.items():
        print(f"{pt} pt x-height {min(values):.2f} to {max(values):.2f} pt")
    for label, gaps in (("Title letters", intra), ("Title words", inter)):
        print(f"{label} gaps {min(gaps):.2f} to {max(gaps):.2f} pt, median {statistics.median(gaps):.2f}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ("source", "result", "trace"):
        parser.add_argument(name, type=Path)
    parser.add_argument("--control", action="store_true")
    check(**vars(parser.parse_args()))
