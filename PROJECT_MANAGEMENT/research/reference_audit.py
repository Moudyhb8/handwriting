"""Validate the public reference inventory locally without uploading or modifying samples."""
from collections import Counter
import csv
import hashlib
import json
from pathlib import Path

from PIL import Image
import pymupdf

output = Path(__file__).resolve().parent
data = (output.parent.parent / "HANDWRITING_DATA").resolve()
items = json.loads((data / "manifest.json").read_text(encoding="utf-8-sig"))
page_counts = {}
seen = set()
with (output / "reference_checks.csv").open("w", newline="", encoding="utf-8") as handle:
    writer = csv.writer(handle)
    writer.writerow(["id", "category", "license_label", "hash_ok", "size_ok", "page_exists", "unique_id"])
    for item in items:
        image, pdf = [(data / item[key]).resolve() for key in ("bild", "pdf")]
        if not all(path.is_relative_to(data) for path in (image, pdf)):
            raise ValueError(item["id"])
        if pdf not in page_counts:
            with pymupdf.open(pdf) as doc:
                page_counts[pdf] = len(doc)
        with Image.open(image) as img:
            size_ok = img.size == (item["breite"], item["hoehe"])
        checks = [hashlib.sha256(image.read_bytes()).hexdigest() == item["sha256"],
                  size_ok, 1 <= item["pdf_seite"] <= page_counts[pdf], item["id"] not in seen]
        writer.writerow([item["id"], item["kategorie"], item["lizenz"], *checks])
        if not all(checks):
            raise ValueError(item["id"])
        seen.add(item["id"])
print(len(items), "checked samples,", len(page_counts), "PDFs")
print(dict(Counter(item["lizenz"] for item in items)))
