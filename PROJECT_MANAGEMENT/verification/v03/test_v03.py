from concurrent.futures import ThreadPoolExecutor
from copy import deepcopy
from decimal import Decimal as D
from pathlib import Path
import json
import sqlite3
import tempfile
import unittest

import pymupdf

from evaluate import (V2, PDF, PDF_DIGEST, compare, digest, estimate, baseline, reference,
                      evaluate_solution, paired_pdf, previous_style)
from offline import deno_fixture, payload, reserve_ceiling, claim


class OfflineAcceptance(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.mock=deno_fixture(payload())

    def test_reference_from_original_pdf(self):
        self.assertEqual(digest(PDF),PDF_DIGEST)
        r=reference()
        self.assertEqual(r["legs"],[("07:38",12,"07:50"),("07:50",6,"07:56"),
                                    ("07:56",24,"08:20"),("08:20",8,"08:28")])
        self.assertEqual((r["minutes"],r["speed"],r["late"],r["delay_min"]),(50,30,"08:37",2))

    def test_archived_observations(self):
        self.assertEqual(D(baseline()["no_cache_usd"]),D("0.0007494"))
        self.assertEqual(D(baseline()["sql_formula_usd"]),D("0.001543"))
        self.assertEqual(previous_style()["imperatives"],4)
        self.assertIsNone(baseline()["elapsed_ms"])

    def test_ceiling_before_any_attempt(self):
        self.assertEqual(reserve_ceiling(1050000,12000),298650)
        self.assertEqual(reserve_ceiling(272000,12000),84700)
        self.assertEqual(reserve_ceiling(327636,12000),100000)
        self.assertEqual(reserve_ceiling(327637,12000),100001)
        with tempfile.TemporaryDirectory() as work:
            file=Path(work)/"test.sqlite"
            for inp in [0,-15,True,272001,327637,1050000]:
                with self.assertRaises(ValueError):
                    claim(file,PDF_DIGEST,inp,12000)
            with self.assertRaises(ValueError):
                claim(file,"wrong",272000,12000)
            self.assertFalse(file.exists())

    def test_single_trial_even_after_interrupted_attempt(self):
        with tempfile.TemporaryDirectory() as work:
            ledger=Path(work)/"trial.sqlite"
            def attempt(_):
                try:
                    return claim(ledger,PDF_DIGEST,272000,12000)
                except sqlite3.IntegrityError:
                    return 0
            with ThreadPoolExecutor(max_workers=8) as pool:
                self.assertEqual(sum(pool.map(attempt,range(16))),84700)
            self.assertEqual(attempt(17),0)

    def test_mock_route_and_solution(self):
        self.assertEqual(self.mock["mock_calls"],1)
        self.assertEqual(self.mock["duplicate_status"],409)
        values=evaluate_solution(self.mock["solution"])
        self.assertTrue(all(v is True for k,v in values.items() if k != "language_markers"))

    def test_detect_mistakes_in_table_dates_and_results(self):
        doc=deepcopy(self.mock["solution"])
        doc["exercises"][0]["table"][2][3]="07:58"
        doc["exercises"][1]["finalResult"]="30 km"
        doc["exercises"][2]["finalResult"]="Mira ist 3 Minuten zu früh"
        values=evaluate_solution(doc)
        for key in ["table_times_and_durations","speed","delay","sentence_candidate"]:
            self.assertFalse(values[key])

    def test_missing_part_and_wrong_page(self):
        doc=deepcopy(self.mock["solution"])
        del doc["exercises"][1]
        doc["exercises"][0]["sourcePage"]=2
        values=evaluate_solution(doc)
        for key in ["ordered_parts","source_page","speed","hours_conversion"]:
            self.assertFalse(values[key])

    def test_bad_usage_refused(self):
        for patch in [{"input_tokens":272001},{"output_tokens":12001},{"cached_tokens":-1},
                      {"cached_tokens":100,"cache_write_tokens":1},{"output_tokens":True},
                      {"elapsed_ms":float("inf")},{"input_tokens":None}]:
            with self.assertRaises(ValueError):
                estimate(dict(input_tokens=100,output_tokens=10) | patch)

    def test_cache_scenarios_without_assuming_missing_values(self):
        rate=estimate(dict(input_tokens=100,output_tokens=10,cached_tokens=20))
        self.assertEqual(D(rate["known_cache_scenario_usd"]),D("0.0000132"))
        self.assertEqual(D(rate["maximum_with_unknown_writes_and_region_usd"]),D("0.00001672"))
        self.assertIsNone(rate["cache_write_tokens"])
        known=estimate(dict(input_tokens=100,output_tokens=10,cached_tokens=20,cache_write_tokens=40))
        self.assertEqual(D(known["known_cache_scenario_usd"]),D("0.0000142"))

    def test_mismatch_and_no_raw_contents_in_report(self):
        doc=self.mock["solution"]
        fees=dict(input_tokens=2779,output_tokens=943,elapsed_ms=1200)
        with self.assertRaises(ValueError):
            compare(doc,fees | {"run_id":"mismatch"},V2)
        report=compare(doc,fees,V2)
        self.assertTrue(report["same_render"])
        self.assertEqual(report["differences"]["output_tokens"],0)
        for value in [doc["cloudRunId"],doc["exercises"][2]["finalResult"],"Lokaler Prüffall"]:
            self.assertNotIn(value,json.dumps(report,ensure_ascii=False))

    def test_pdf_pair_does_not_replace_an_existing_file(self):
        with tempfile.TemporaryDirectory() as td:
            out=Path(td)/"test.pdf"
            paired_pdf(V2,PDF,out)
            with pymupdf.open(out) as rendered:
                self.assertEqual(len(rendered),1)
                self.assertIn("V2",rendered[0].get_text())
                self.assertIn("V3",rendered[0].get_text())
                self.assertGreater(rendered[0].rect.width,2*595)
            before=digest(out)
            with self.assertRaises(ValueError):
                paired_pdf(V2,PDF,out)
            self.assertEqual(before,digest(out))


if __name__=="__main__":
    unittest.main()
