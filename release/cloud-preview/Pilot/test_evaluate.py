"""Transient test values only. Never write a feedback row to disk."""
import csv
import io
import json
from pathlib import Path
import unittest

from evaluate import FIELDS, RATINGS, STEPS, summarize


def fixture(**updates):
    values = dict.fromkeys(FIELDS, "")
    values.update(code="000000000001", version_code="1", language="de", cloud_opt_in="yes")
    values.update(updates)
    return values


def run_csv(*rows):
    data = io.StringIO()
    writer = csv.DictWriter(data, fieldnames=FIELDS)
    writer.writeheader()
    writer.writerows(rows)
    data.seek(0)
    return summarize(data)


class PilotTests(unittest.TestCase):
    def test_blank_template_has_zero_participants(self):
        with Path(__file__).with_name("feedback.csv").open(encoding="utf-8-sig", newline="") as source:
            self.assertEqual(summarize(source), {"version_code": None, "participants": 0})

    def test_reject_unexpected_columns_and_ragged_rows(self):
        for text in ("code,private\n", ",".join(FIELDS)+"\nmissing,columns\n",
                     ",".join(FIELDS)+"\n"+","*len(FIELDS)+"\n"):
            with self.assertRaises(ValueError):
                summarize(io.StringIO(text))

    def test_both_languages_medians_and_no_code_output(self):
        a = fixture(sample="ok", recognition="1", save="help", first_pdf_s="15.5", preview_s="0")
        b = fixture(code="000000000002", language="en", sample="help", recognition="10", save="fail")
        result = run_csv(a, b)
        self.assertEqual(result["language"], {"de":1, "en":1})
        self.assertEqual(result["seconds"]["first_pdf_s"], {"n":1, "missing":1, "median":15.5})
        self.assertEqual(result["seconds"]["preview_s"]["median"], 0)
        self.assertEqual(result["ratings"]["recognition"]["median"], 5.5)
        self.assertNotIn(a["code"], json.dumps(result))
        self.assertNotIn(b["code"], json.dumps(result))

    def test_non_participation_is_not_failure(self):
        result = run_csv(fixture(cloud_opt_in="no", solve="skip"))
        self.assertIsNone(result["steps"]["solve"]["independent_rate"])
        self.assertEqual(result["steps"]["solve"]["attempted"], 0)
        self.assertEqual(result["steps"]["setup"]["missing"], 1)
        self.assertIsNone(result["ratings"]["solution_quality"]["median"])

    def test_denominator_excludes_unknown_and_skipped(self):
        rows = [fixture(code=f"{i:012x}", install=status)
                for i, status in enumerate(("ok", "help", "fail", "skip", ""))]
        step = run_csv(*rows)["steps"]["install"]
        self.assertEqual(step["attempted"], 3)
        self.assertEqual(step["independent_rate"], 1/3)

    def test_invalid_values_do_not_reveal_data(self):
        for field, bad in (("code", "not-a-code"), ("language", "fr"), ("version_code", "-1"),
                           ("cloud_opt_in", ""), ("install", "=unknown"), ("first_pdf_s", "-1"),
                           ("preview_s", "NaN"), ("preview_s", "inf"), ("preview_s", "1e9")):
            with self.assertRaises(ValueError) as error:
                run_csv(fixture(**{field:bad}))
            if bad:
                self.assertNotIn(bad, str(error.exception))

    def test_no_cloud_use_after_declining_or_rating_unseen_output(self):
        for changes in (dict(cloud_opt_in="no", solve="ok"), dict(solve="fail", solution_quality="7"),
                        dict(sample="skip", recognition="2"), dict(save="fail", first_pdf_s="50")):
            with self.assertRaises(ValueError):
                run_csv(fixture(**changes))

    def test_no_duplicate_codes_or_mixed_builds(self):
        for other in (fixture(),fixture(code="000000000002",version_code="2")):
            with self.assertRaises(ValueError):
                run_csv(fixture(),other)

    def test_all_ten_ratings_bounded(self):
        self.assertEqual(len(STEPS),10)
        self.assertEqual(len(RATINGS),10)
        good = fixture(**dict.fromkeys(STEPS,"ok"),**dict.fromkeys(RATINGS,"10"))
        self.assertTrue(all(v["median"] == 10 for v in run_csv(good)["ratings"].values()))
        for field in RATINGS:
            for bad in ("0","11","3.5"):
                with self.assertRaises(ValueError):
                    run_csv({**good,field:bad})


if __name__ == "__main__":
    unittest.main()
