"""Offline pilot tally. No raw feedback, device identifiers or codes in the output."""
import csv
import json
import re
import sys
from pathlib import Path
from statistics import median

STEPS = ("install", "onboarding", "setup", "sample", "convert", "solve", "style", "save", "reopen", "review")
RATINGS = ("clarity", "usability", "design", "speed", "recognition", "resemblance",
           "naturalness", "solution_quality", "reliability", "willingness_to_pay")
TIMINGS = ("first_pdf_s", "preview_s")
FIELDS = ("code", "version_code", "language", "cloud_opt_in") + STEPS + RATINGS + TIMINGS
OUTCOMES = ("ok", "help", "fail", "skip", "")


def validate(row, line):
    def require(condition, field):
        if not condition:
            raise ValueError(f"Row {line}: check {field}")

    require(set(row) == set(FIELDS) and None not in row.values(), "column count")
    for field, pattern in (
        ("code", "[0-9a-f]{12}"), ("version_code", "[1-9][0-9]{0,9}"),
        ("language", "de|en"), ("cloud_opt_in", "yes|no")
    ):
        require(re.fullmatch(pattern, row[field]), field)
    for field in STEPS:
        require(row[field] in OUTCOMES, field)
    for field in RATINGS:
        require(not row[field] or re.fullmatch(r"[1-9]|10", row[field]), field)
    for field in TIMINGS:
        require(not row[field] or re.fullmatch(r"[0-9]{1,6}(?:\.[0-9]{1,3})?", row[field]), field)
    if row["cloud_opt_in"] == "no":
        require(row["solve"] == "skip", "solve")
    if row["solve"] not in ("ok", "help"):
        require(not row["solution_quality"], "solution_quality")
    if row["sample"] not in ("ok", "help"):
        require(not row["recognition"], "recognition")
    if row["save"] not in ("ok", "help"):
        require(not row["first_pdf_s"], "first_pdf_s")


def stats(values, total):
    return {"n": len(values), "missing": total - len(values),
            "median": median(values) if values else None}


def summarize(source):
    reader = csv.DictReader(source)
    if tuple(reader.fieldnames or ()) != FIELDS:
        raise ValueError("Check CSV header")
    codes = set()
    release = None
    rows = []
    for row in reader:
        validate(row, reader.line_num)
        if row["code"] in codes:
            raise ValueError(f"Row {reader.line_num}: duplicate code")
        if release is not None and row["version_code"] != release:
            raise ValueError(f"Row {reader.line_num}: mixed versions")
        release = row["version_code"]
        codes.add(row["code"])
        rows.append(row)
    result = {"version_code": release, "participants": len(rows)}
    if not rows:
        return result
    for field in ("language", "cloud_opt_in"):
        result[field] = {value: sum(row[field] == value for row in rows)
                         for value in sorted({row[field] for row in rows})}
    result["steps"] = {}
    for step in STEPS:
        counts = {value or "missing": sum(row[step] == value for row in rows) for value in OUTCOMES}
        attempted = counts["ok"] + counts["help"] + counts["fail"]
        counts["attempted"] = attempted
        counts["independent_rate"] = counts["ok"] / attempted if attempted else None
        result["steps"][step] = counts
    for group, fields, convert in (("ratings", RATINGS, int), ("seconds", TIMINGS, float)):
        result[group] = {
            field: stats([convert(row[field]) for row in rows if row[field]], len(rows))
            for field in fields
        }
    return result


if __name__ == "__main__":
    path = Path(sys.argv[1]) if len(sys.argv) == 2 else Path(__file__).with_name("feedback.csv")
    if len(sys.argv) > 2:
        sys.exit("Usage: python evaluate.py [pilot.csv]")
    try:
        with path.open(encoding="utf-8-sig", newline="") as handle:
            print(json.dumps(summarize(handle), indent=2, allow_nan=False))
    except (OSError, UnicodeError, csv.Error):
        sys.exit("Cannot read UTF-8 CSV")
    except ValueError as exc:
        sys.exit(str(exc))
