"""Offline pilot tally. Empty outcome cells are unknown. No sample text or names."""
import csv
from collections import defaultdict
from pathlib import Path
from statistics import median
import sys


def summarize(rows):
    limits = {"v1-start": 6, "v2-start": 64, "v2-math": 46, "v2-full": 126}
    groups = defaultdict(list)
    people = defaultdict(dict)
    for row in rows:
        mode = row["mode"]
        if mode not in ("editable", "flattened") or not row["code"]:
            raise ValueError("Check code and mode")
        n, k = int(row["filled"]), int(row["correct"])
        sheet = row.get("sheet", "v1-start")
        if sheet not in limits:
            raise ValueError("Check sheet")
        if not 0 <= k <= n <= limits[sheet] or int(row["false_positive"]) < 0:
            raise ValueError("Check sample counts")
        for field in ("writing_s", "preview_s", "ten_ms", "first_pdf_s"):
            if row[field] and not 0 <= float(row[field]) < float("inf"):
                raise ValueError(field)
        groups[(mode, sheet)].append(row)
        individual = people[row["code"]]
        for field in ("blind_hit", "returned_7d", "second_export"):
            if row[field]:
                if row[field] not in ("0", "1") or individual.setdefault(field, row[field]) != row[field]:
                    raise ValueError(field)
    print("Personen", len(people))
    for (mode, sheet), data in groups.items():
        print(mode, sheet, "Versuche", len(data))
        count = sum(int(r["filled"]) for r in data)
        print("Felder korrekt", sum(int(r["correct"]) for r in data), "/", count)
        print("Fehlannahmen", sum(int(r["false_positive"]) for r in data))
        print("Vorschau", sum(bool(r["preview_s"]) for r in data), "/", len(data))
        for field in ("writing_s", "preview_s", "ten_ms", "first_pdf_s"):
            values = [float(r[field]) for r in data if r[field]]
            print(field, "Median", median(values) if values else "offen", "n", len(values))
        for field in ("order_ok", "thirty_restart_ok"):
            known = [r[field] for r in data if r[field] in ("0", "1")]
            print(field, known.count("1"), "/", len(known))
    for field in ("blind_hit", "returned_7d", "second_export"):
        known = [p[field] for p in people.values() if field in p]
        print(field, known.count("1"), "/", len(known))


if __name__ == "__main__":
    with Path(sys.argv[1]).open(encoding="utf-8-sig", newline="") as source:
        summarize(csv.DictReader(source))
