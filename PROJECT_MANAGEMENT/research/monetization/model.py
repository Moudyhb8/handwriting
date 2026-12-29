"""V8.2 – offline estimates. Source reports are read-only, no network or third-party modules."""
import csv
import json
import re
from decimal import Decimal as D, ROUND_CEILING
from pathlib import Path

HERE = Path(__file__).resolve().parent
PROJECT = HERE.parents[2]
PLAN = json.loads((HERE / "plan.json").read_text(encoding="utf-8"), parse_float=D)
DATA = PROJECT / "HANDWRITING_Test_01/Ergebnis/Testbericht.md"
HISTORY = [
    (name, int(inp), int(out), status)
    for name, inp, out, status in re.findall(
        r"^\| (Schriftanalyse|Aufgabe) \| (\d+) \| (\d+) \| (verworfen|übernommen) \|",
        DATA.read_text(encoding="utf-8"), re.M)
]
if len(HISTORY) != 7:
    raise ValueError("Check Test 01 report format before replacing measured samples")


def ceiling(number):
    return int(D(number).to_integral_value(rounding=ROUND_CEILING))


def price(inp, out):
    """Standard with no cache effects. Our cases all stay below the long-context threshold."""
    rates = PLAN["model_usd_per_million"]
    if not (1 <= inp <= 272000 and 0 <= out <= 12000):
        raise ValueError("Outside modeled tariff or output limit")
    return (inp * rates["input"] + out * rates["output"]) / 1_000_000


def booked(inp, out):
    """SQL finish_ai uses ceiling on every call, in micro USD."""
    if inp is None or out is None or not (1 <= inp <= 1050000 and 0 <= out <= 12000):
        return D("0.4")
    return D(ceiling((inp * D("0.25") + out * D("0.75")) * D("1.10"))) / 1_000_000


def case(name, kind, pages, runs):
    return dict(name=name, basis=kind, pages=pages, attempts=len(runs),
                input_tokens=sum(i for i, o in runs), output_tokens=sum(o for i, o in runs),
                standard_usd=sum(price(i, o) for i, o in runs),
                booked_usd=sum(booked(i, o) for i, o in runs))


def cases():
    for name, (inp, out, pages, share) in PLAN["assumed_workloads"].items():
        yield case(name, "Annahme", pages, [(inp, out)])
    for name, mode, action, result in [
            ("Aufgabe Test 01", "übernommen", "Aufgabe", "übernommen"),
            ("Handschriftanalyse", "übernommen", "Schriftanalyse", "übernommen"),
            ("Verworfene Antworten", "gesamt", None, "verworfen"),
            ("Aufgabe einschließlich Wiederholungen", "gesamt", "Aufgabe", None),
            ("Schrift einschließlich Wiederholung", "gesamt", "Schriftanalyse", None),
            ("Test 01", "gesamt", None, None)]:
        yield case(name, "Test 01 "+mode, "", [(i, o) for a, i, o, r in HISTORY
                   if (not action or a == action) and (not result or r == result)])
    yield case("Profilergänzung", "Annahme", "", [PLAN["supplement"]])
    yield case("Volllast je Seite", "Annahme", 1, [PLAN["load_per_page"]])
    yield case("Volllast je Profilaufruf", "Annahme", "", [PLAN["load_per_profile"]])


def infrastructure(users, attempts, basis):
    p = PLAN["infra_usd"]
    disk = attempts * basis["months_stored"] * basis["record_kb"] / D(1_000_000)
    transfer = attempts * basis["egress_kb"] / D(1_000_000)
    return dict(
        disk_gb=disk, egress_gb=transfer,
        disk_usd=max(0, disk - p["included_disk"]) * p["disk_gb"],
        transfer_usd=max(0, transfer - p["included_egress"]) * p["egress_gb"],
        storage_usd=max(0, basis["storage_gb"] - p["included_files"]) * p["files_gb"],
        auth_usd=max(0, users - p["included_users"]) * p["extra_user"],
        edge_usd=ceiling(max(0, attempts - p["included_calls"]) / D(1_000_000)) * p["million_calls"],
        email_usd=users * basis["mail_per_user"] / D(1000) * p["thousand_emails"])


def month(users, load=False, **changes):
    unknown = set(changes) - PLAN["basis"].keys()
    if unknown:
        raise ValueError(f"Unknown settings {sorted(unknown)}")
    basis = PLAN["basis"] | changes
    free, pro = (PLAN["subscriptions"][name] for name in ("free", "pro"))
    if free["month_eur"] != 0 or pro["month_eur"] <= 0 or pro["year_eur"] <= 0:
        raise ValueError("Expected free plan and positive subscription prices")
    if any(type(plan["pages_month"]) is not int or plan["pages_month"] < 0 for plan in (free,pro)):
        raise ValueError("Cloud allowances must be finite nonnegative integers")
    for name, value in basis.items():
        if value < 0 or (name in ["fee", "refund_share", "yearly_share", "paying_share"] and value > 1):
            raise ValueError(name)
    if users <= 0 or basis["eur_per_usd"] <= 0:
        raise ValueError("users or currency")
    paid = users * basis["paying_share"]
    yearly = paid * basis["yearly_share"]
    gross = (paid - yearly)*pro["month_eur"] + yearly*pro["year_eur"]/D(12)
    refunds = gross*basis["refund_share"]
    net = (gross-refunds)/(1+basis["vat"])
    fee = net*basis["fee"]
    if load:
        pfree, ppro = free["pages_month"], pro["pages_month"]
        page_cost = price(*PLAN["load_per_page"])
        batches = D(1)
        profiles = D(2)
        profile_cost = profiles * price(*PLAN["load_per_profile"])
    else:
        pfree, ppro = basis["free_pages"], basis["pro_pages"]
        if pfree > free["pages_month"] or ppro > pro["pages_month"]:
            raise ValueError("Pages exceed selected plan")
        mix = PLAN["assumed_workloads"].values()
        if (sum(weight for i, o, pages, weight in mix) != 1 or
                any(weight < 0 or not 1 <= pages <= 6 for i, o, pages, weight in mix)):
            raise ValueError("Expected nonnegative weights adding to 1 for 1–6 pages")
        batches = sum(weight / D(pages) for i, o, pages, weight in mix)
        page_cost = sum(weight * price(i, o) / pages for i, o, pages, weight in mix)
        profiles = basis["profile_calls"] + basis["supplement_calls"]
        initial, = [price(i, o) for a, i, o, r in HISTORY if a == "Schriftanalyse" and r == "übernommen"]
        profile_cost = basis["profile_calls"]*initial + basis["supplement_calls"]*price(*PLAN["supplement"])
    pages = (users-paid)*pfree + paid*ppro
    factor = 1 + basis["retry_rate"] + basis["abuse_rate"]
    attempts = ceiling((pages*batches+users*profiles)*factor)
    free_ai = (users-paid)*(pfree*page_cost+profile_cost)*factor
    pro_ai = paid*(ppro*page_cost+profile_cost)*factor
    extra = infrastructure(users, attempts, basis)
    variable = sum(v for k, v in extra.items() if k.endswith("_usd"))
    margin = net-fee-(variable+free_ai+pro_ai)*basis["eur_per_usd"]
    fixed = basis["other_fixed_eur"] + PLAN["infra_usd"]["fixed"]*basis["eur_per_usd"]
    return dict(users=users, paid=paid, pages=pages, attempts=attempts, gross_eur=gross,
                refunds_eur=refunds, vat_eur=gross-refunds-net, net_eur=net, fee_eur=fee,
                free_ai_usd=free_ai, pro_ai_usd=pro_ai, ai_usd=free_ai+pro_ai, **extra,
                margin_eur=margin, fixed_eur=fixed, partial_profit_eur=margin-fixed)


def scenarios():
    for users in (100, 1000, 10000, 100000):
        for name, options in [
            ("Basis", {}), ("Volllast", {"load":True}),
            ("Nur kostenlos", {"paying_share":D(0)}),
            ("Nur Jahresabos unter Volllast", {"yearly_share":D(1), "load":True}),
            ("Störung", {"abuse_rate":D("0.5"), "retry_rate":D("0.2"), "refund_share":D("0.1")}),
            ("Zusatzkosten", {"other_fixed_eur":D(2000), "eur_per_usd":D("1.1")})]:
            yield dict(scenario=name, **month(users, **options))


def thresholds():
    """Scan 0.1 percentage point increments. Fractions represent expected customer counts."""
    for users in (100, 1000, 10000, 100000):
        for scenario, settings in [
                ("Basis", {}), ("Volllast", {"load":True}),
                ("Jahresabos Volllast", {"load":True, "yearly_share":D(1)}),
                ("Volllast mit Zusatzkosten", {"load":True, "other_fixed_eur":D(2000)})]:
            for decipct in range(1001):
                share = D(decipct) / 1000
                row = month(users, paying_share=share, **settings)
                if row["partial_profit_eur"] >= 0:
                    yield dict(users=users, scenario=scenario, minimum_percent=share*100)
                    break
            else:
                yield dict(users=users, scenario=scenario, minimum_percent="über 100")


def save(file, rows):
    rows = list(rows)
    with (HERE / file).open("w", encoding="utf-8", newline="") as out:
        writer = csv.DictWriter(out, fieldnames=rows[0], lineterminator="\n")
        writer.writeheader()
        for row in rows:
            writer.writerow({k: format(v, ".8f") if isinstance(v, D) else v for k, v in row.items()})


if __name__ == "__main__":
    save("cases.csv", cases())
    save("scenarios.csv", scenarios())
    save("thresholds.csv", thresholds())
    for row in scenarios():
        print(row["users"], row["scenario"], *(f"{row[k]:.2f}" for k in (
            "gross_eur", "net_eur", "fee_eur", "ai_usd", "margin_eur", "partial_profit_eur")))
