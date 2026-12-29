"""Local-only fixture for test 03. The ledger controls the simulation, never a paid endpoint."""
import argparse
from base64 import b64encode
import json
import os
from pathlib import Path
import shutil
import sqlite3
import subprocess
import tempfile

import pymupdf

from evaluate import (HERE, ROOT, PDF, PDF_DIGEST, MAX_MICRO_USD, V2, baseline, digest,
                      evaluate_solution, pdf_report, previous_style, reference, require)


def reserve_ceiling(inputs, outputs):
    # ceil((input * 0.25 + output * 0.75) * 1.10), as in finish_ai. Integer micro-USD.
    require(type(inputs) is int and 1 <= inputs <= 1050000, "Invalid input bound")
    require(type(outputs) is int and 1 <= outputs <= 12000, "Invalid output bound")
    return ((inputs+3*outputs)*11+39)//40


def claim(path, worksheet, input_ceiling, output_ceiling):
    # A local test example only. Resets on deleting its isolated ledger. No live approval flag.
    require(worksheet == PDF_DIGEST, "Unrecognized worksheet")
    upper = reserve_ceiling(input_ceiling, output_ceiling)
    require(upper <= MAX_MICRO_USD, "The complete reservation must fit before the attempt")
    require(input_ceiling <= 272000, "Long context tariff excluded")
    db = sqlite3.connect(path, timeout=5)
    try:
        # Force a durable commit before any downstream attempt. Failure never frees the sole slot.
        db.execute("PRAGMA synchronous=FULL")
        db.execute("BEGIN IMMEDIATE")
        db.execute("""CREATE TABLE IF NOT EXISTS v03_fixture(
          singleton INTEGER PRIMARY KEY CHECK(singleton=1),
          reserved INTEGER NOT NULL CHECK(reserved BETWEEN 1 AND 100000))""")
        db.execute("INSERT INTO v03_fixture VALUES(1,?)", (upper,))
        db.commit()
    finally:
        db.close()
    return upper


def payload():
    reference()
    with pymupdf.open(PDF) as doc:
        page = doc[0]
        scale = 1500 / max(page.rect.width, page.rect.height)
        pix = page.get_pixmap(matrix=pymupdf.Matrix(scale,scale), alpha=False)
        image = pix.tobytes("jpg",jpg_quality=85)
        require(len(image)<=500000, "Unexpected test image")
        text = page.get_text().strip()
        require(100 <= len(text) <= 4000, "Unexpected text length")
        return {"number":1,"text":text,"image":b64encode(image).decode("ascii")}


def deno_fixture(page):
    deno = shutil.which("deno") or Path(os.environ.get("LOCALAPPDATA",".")) / (
        "npm-cache/_npx/05b6ef7b13673c57/node_modules/@deno/win32-x64/deno.exe")
    require(Path(deno).is_file(), "Local Deno is needed, no download attempted")
    raw = json.dumps({"page":page},ensure_ascii=False).encode("utf-8")
    args = [str(deno),"run","--cached-only","--no-lock","--no-prompt","--deny-net","--deny-env",
            "--deny-write","--deny-read","--deny-run","--deny-ffi",str(HERE/"fixture.ts")]
    result = subprocess.run(args,cwd=ROOT,input=raw,capture_output=True,timeout=30)
    require(result.returncode == 0, "Offline handler failed. Check local Deno dependency cache")
    parsed = json.loads(result.stdout)
    require(parsed["offline"] is True and parsed["mock_calls"] == 1 and parsed["duplicate_status"] == 409,
            "Unexpected simulation result")
    return parsed


def offline():
    page = payload()
    with tempfile.TemporaryDirectory() as work:
        ledger = Path(work)/"trial.sqlite"
        upper = claim(ledger, digest(PDF),272000,12000)
        result = deno_fixture(page)
        checks = evaluate_solution(result["solution"])
        require(all(value is True for key,value in checks.items() if key != "language_markers"),
                "Synthetic result failed the reference")
    return dict(
        simulation_only=True, live_enabled=False, real_requests=0, new_model_cost_usd=0,
        v3_measured_usage=None, v3_measured_ms=None, v3_pdf=None,
        input_sha256=PDF_DIGEST, offline_payload_sha256=result["request_sha256"],
        v2=baseline(), v2_prose=previous_style(), v2_pdf=pdf_report(V2),
        trial_cap_micro_usd=MAX_MICRO_USD, hypothetical_bounded_reservation_micro_usd=upper,
        existing_sql_reservation_micro_usd=400000, maximum_accepted_usage_sql_micro_usd=reserve_ceiling(1050000,12000),
        mock_calls=result["mock_calls"], duplicate_status=result["duplicate_status"], simulated_checks=checks,
    )


if __name__ == "__main__":
    argparse.ArgumentParser(description=__doc__).parse_args()
    print(json.dumps(offline(),indent=2))
