"""Verify the V05.1 catalog with Python's standard library. No model or app is invoked."""
import csv
from fractions import Fraction
import json
from pathlib import Path
import re
from xml.etree import ElementTree

HERE = Path(__file__).resolve().parent
SCOPE = (30, 31, 32, 33, *range(35, 46), 47, 50, 51, 52)
LANGUAGES = {
    "de": {"Berechne", "Bestimme", "Multipliziere", "Zähle", "Vergleiche", "Ermittle", "Beweise"},
    "en": {"Calculate", "Find", "Multiply", "Count", "Compare", "Identify", "Determine", "Prove"},
}
UNITS = {
    36: ("cm²", "cm²"), 37: ("m/s", "m/s"), 38: ("Sauerstoffatome", "oxygen atoms"),
    39: ("Bäume", "trees"), 40: ("Jahre", "years"), 43: ("Byte", "bytes"),
    47: ("Kreise", "circles"), 50: ("L", "L"),
}
FIELDS = "id category language operator question answer unit criteria asset".split()


def require(condition, label):
    if not condition:
        raise ValueError(label)


def rows():
    with (HERE / "catalog.tsv").open(encoding="utf-8", newline="") as src:
        reader = csv.DictReader(src, delimiter="\t")
        require(reader.fieldnames == FIELDS, "Unexpected header")
        return list(reader)


def graphic(subject, lang, name):
    expected = {47: "circles", 50: "water"}[subject] + "-" + lang + ".svg"
    require(name == expected, "Unexpected image")
    doc = ElementTree.parse(HERE / expected).getroot()
    require(doc.tag == "{http://www.w3.org/2000/svg}svg", "SVG expected")
    if subject == 47:
        circles = doc.findall("{*}circle")
        require(any(c.get("fill") == "none" for c in circles), "Missing distractors")
        return sum(c.get("fill") == "#204866" for c in circles)

    labels = doc.findall("{*}text")
    require([el.text for el in labels] == [
        "Liter" if lang == "de" else "Litres", *map(str, range(8)), "A", "B"
    ], "Unexpected axis labels")
    levels = {}
    for axis, label in zip(doc.findall("{*}line"), labels[1:9], strict=True):
        height = int(axis.get("y1"))
        require(height == int(axis.get("y2")) == int(label.get("y"))-6, "Axis and label disagree")
        levels[height] = int(label.text)
    require(len(levels) == 8, "Missing scale")
    bars = [el for el in doc.findall("{*}rect") if el.get("fill") == "#204866"]
    values = {}
    for bar, label in zip(bars, labels[-2:], strict=True):
        x, y = int(bar.get("x")), int(bar.get("y"))
        require(x < int(label.get("x")) < x + int(bar.get("width")), "Mismatched bar label")
        require(levels[y+int(bar.get("height"))] == 0, "Inconsistent baseline")
        values[label.text] = levels[y]
    return values["B"] - values["A"]


def answer(subject, lang, prompt, asset):
    # All numbers used in these checks come directly from the exercise or its graphic.
    values = [int(x.replace(" ", "")) for x in re.findall(r"-? *[0-9]+", prompt)]
    if subject == 30:
        a, b, low, high = values
        # The trapezoid rule is exact for an affine function.
        return Fraction((a*low + b + a*high + b)*(high-low), 2)
    if subject == 31:
        a, b, x = values
        require("x²" in prompt, "Expected quadratic")
        def f(t):
            return a*t*t + b*t
        return Fraction(f(x+1) - f(x-1), 2)
    if subject == 32:
        a, b, c, d, x, y = values
        return (a*x + b*y, c*x + d*y)
    if subject == 33:
        a, b, c, d = values
        return a*c + b*d
    if subject == 35:
        red, blue = values
        return Fraction(red, red+blue)
    if subject == 36:
        length, width = values
        require(prompt.count(" cm") == 2, "Lengths must be in cm")
        return length*width
    if subject == 37:
        distance, seconds = values
        require(" m " in prompt and " s" in prompt and "m/s" in prompt, "Speed units")
        return Fraction(distance, seconds)
    if subject == 38:
        molecules, = values
        require("CO₂" in prompt, "Expected carbon dioxide")
        return molecules*2
    if subject == 39:
        oaks, birches, grasses = values
        require(grasses > 0, "Missing distractor")
        return oaks+birches
    if subject == 40:
        past, later = values
        require(later > past, "Inverted chronology")
        return later-past
    if subject in (41, 42):
        # Fixed grammar references, not an automatic assessment of arbitrary natural language.
        word = {41: {"de": "singen", "en": "fährt"}, 42: {"de": "green", "en": "small"}}[subject][lang]
        require(re.search(r"\b"+word+r"\b", prompt), "Expected word absent")
        return word
    if subject == 43:
        width, height, size = values
        return width*height*size
    if subject == 44:
        initial, first, second, third = values
        return initial + sum([first, second, third])
    if subject == 45:
        first, numerator, denominator = values
        ratio = Fraction(numerator, denominator)
        require(abs(ratio) < 1, "Divergent series")
        return Fraction(first, 1)/(1-ratio)
    if subject in (47, 50):
        return graphic(subject, lang, asset)
    if subject == 51:
        x1, y1, x2, y2 = values
        require((x1+x2) % 2 == (y1+y2) % 2 == 0, "Expected integral midpoint")
        return ((x1+x2)//2, (y1+y2)//2)
    if subject == 52:
        # Compare coefficients over the integers. This does not grade the written proof.
        offset, = values
        target = (2, 1) if lang == "de" else (2, 2)
        require((1+1, 0+offset) == target, "Wrong polynomial identity")
        return "2n + 1" if lang == "de" else "2(n + 1)"
    raise ValueError("No reference for subject")


def check(catalog):
    tasks = json.loads((HERE.parents[1] / "tasks.json").read_text(encoding="utf-8"))
    categories = {t["id"]: t["description"] for t in tasks}
    required = {f"V05-{n:03}-{lang.upper()}" for n in SCOPE for lang in LANGUAGES}
    seen = set()
    for entry in catalog:
        require(set(entry) == set(FIELDS) and all(v and v.strip() for v in entry.values()), "Incomplete row")
        key = entry["id"]
        require(key in required and key not in seen, "Unexpected or duplicate ID "+key)
        seen.add(key)
        code, suffix = key.rsplit("-", 1)
        n = int(code[-3:])
        lang = entry["language"]
        require(entry["category"] == categories[code], "Wrong category "+key)
        require(lang == suffix.lower(), "Wrong language "+key)
        require(entry["operator"] in LANGUAGES[lang], "Wrong operator language "+key)
        require(entry["question"].startswith(entry["operator"] + " "), "Operator missing "+key)
        unit = UNITS.get(n, ("–", "–"))[int(lang == "en")]
        require(unit == entry["unit"], "Unexpected unit "+key)
        require(len(entry["criteria"]) >= 25, "Incomplete criteria "+key)
        if n not in (47, 50):
            require(entry["asset"] == "–", "Unexpected asset "+key)
        expected = answer(n, lang, entry["question"], entry["asset"])
        require(str(expected) == entry["answer"], "Incorrect reference "+key)
    require(required == seen, "Missing IDs "+str(sorted(required - seen)))


def negative_checks(catalog):
    # Mutations exist only in memory. Running with python -O does not disable checks.
    for patch in ({"language":"en"}, {"operator":"Find"}, {"question":""}, {"unit":"kg"},
                  {"category":"Statistik"}, {"answer":"13"}, {"criteria":"?"}, {"asset":"unknown.svg"},
                  {"id":catalog[1]["id"]}, {"id":"V05-999-DE"}, None):
        altered = [catalog[0] | patch, *catalog[1:]] if patch else catalog[1:]
        try:
            check(altered)
        except ValueError:
            continue
        raise RuntimeError(f"Undetected invalid catalog {patch}")


if __name__ == "__main__":
    catalog = rows()
    check(catalog)
    negative_checks(catalog)
    print(f"PASS {len(SCOPE)} categories, {len(catalog)} cases, DE + EN, 4 graphics and 11 negative checks")
