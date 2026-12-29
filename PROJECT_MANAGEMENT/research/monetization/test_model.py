import unittest
from decimal import Decimal as D
from model import PLAN, booked, cases, infrastructure, month, price, scenarios, thresholds


class Calculations(unittest.TestCase):
    def test_historical_totals_match_source_report(self):
        rows = {r["name"]:r for r in cases()}
        x = rows["Test 01"]
        self.assertEqual((x["attempts"], x["input_tokens"], x["output_tokens"]), (7, 11624, 9938))
        self.assertEqual((x["standard_usd"], x["booked_usd"]), (D("0.0061314"), D("0.011399")))
        self.assertEqual(rows["Aufgabe Test 01"]["standard_usd"], D("0.0007494"))
        self.assertEqual(rows["Aufgabe Test 01"]["booked_usd"], D("0.001543"))
        self.assertEqual(rows["Aufgabe einschließlich Wiederholungen"]["booked_usd"], D("0.007856"))
        self.assertEqual(rows["Verworfene Antworten"]["attempts"], 5)

    def test_incomplete_cost_keeps_sql_reservation(self):
        for inp, out in [(None,None), (100,None), (-1,3), (0,0), (1,12001), (1050001,1)]:
            self.assertEqual(booked(inp,out), D("0.4"))
        self.assertEqual(booked(1050000,12000), D("0.29865"))

    def test_tariff_limits(self):
        self.assertEqual(price(10000,12000), D(".007"))
        for pair in [(272001,0), (1,12001), (200,-1)]:
            with self.assertRaises(ValueError):
                price(*pair)

    def test_quota_and_charges(self):
        base = month(1000)
        high = month(1000, load=True)
        self.assertEqual(base["pages"], 3400)
        self.assertEqual(high["pages"], 12250)
        self.assertEqual(base["gross_eur"], D("216.35"))
        self.assertEqual(base["refunds_eur"], D("4.327"))
        self.assertEqual(month(12,paying_share=1,yearly_share=1)["gross_eur"], D("39.99"))
        self.assertEqual(month(1,paying_share=1,yearly_share=0)["gross_eur"], D("4.99"))
        self.assertGreater(high["ai_usd"], base["ai_usd"])
        self.assertLess(month(1000,load=True,yearly_share=1)["partial_profit_eur"],0)

    def test_infrastructure_included_and_package_edges(self):
        basis = PLAN["basis"]
        self.assertEqual(infrastructure(100000,2000000,basis)["edge_usd"],0)
        self.assertEqual(infrastructure(100001,2000001,basis)["edge_usd"],2)
        self.assertEqual(infrastructure(100001,3000001,basis)["edge_usd"],4)
        self.assertEqual(infrastructure(100001,1,basis)["auth_usd"],D(".00325"))
        self.assertEqual(infrastructure(2000,1,basis)["email_usd"],D(".1"))
        self.assertEqual(infrastructure(1,1000000,basis)["transfer_usd"],0)
        self.assertEqual(infrastructure(1,2000000,basis)["transfer_usd"],D("22.50"))
        self.assertEqual(infrastructure(1,2000000,basis)["disk_usd"],D(".50"))
        self.assertEqual(infrastructure(1,1,basis | {"storage_gb":101})["storage_usd"],D(".0213"))

    def test_scenario_identities(self):
        rows=list(scenarios())
        self.assertEqual(len(rows),24)
        for r in rows:
            self.assertAlmostEqual(r["net_eur"]+r["vat_eur"]+r["refunds_eur"],r["gross_eur"])
            self.assertEqual(r["partial_profit_eur"],r["margin_eur"]-r["fixed_eur"])
            self.assertEqual(r["ai_usd"], r["free_ai_usd"]+r["pro_ai_usd"])
            if r["scenario"]=="Nur kostenlos":
                self.assertEqual(r["net_eur"],0)
                self.assertLess(r["margin_eur"],0)

    def test_variable_costs_and_conversion(self):
        a = month(100, abuse_rate=0, retry_rate=0)
        b = month(100, abuse_rate=D(".1"), retry_rate=D(".2"))
        self.assertEqual(b["ai_usd"],a["ai_usd"]*D("1.3"))
        self.assertEqual(month(100,eur_per_usd=D(".9"))["fixed_eur"],D("22.5"))
        self.assertEqual(month(100,refund_share=1)["net_eur"],0)

    def test_break_even_grid(self):
        for r in thresholds():
            if r["scenario"]!="Basis":
                continue
            share=r["minimum_percent"]/100
            self.assertGreaterEqual(month(r["users"],paying_share=share)["partial_profit_eur"],0)
            self.assertLess(month(r["users"],paying_share=share-D(".001"))["partial_profit_eur"],0)

    def test_invalid_plan_does_not_hide_loss(self):
        for params in [{"paying_share":2},{"free_pages":6},{"pro_pages":151},{"eur_per_usd":0},
                       {"refund_share":-1},{"wrong_key":1}]:
            with self.assertRaises(ValueError):
                month(1000,**params)


if __name__ == "__main__":
    unittest.main()
