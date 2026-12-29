"""Offline V3 comparisons only. No account data, document text or model output is printed."""
import argparse
from decimal import Decimal as D
from hashlib import sha256
import json
from pathlib import Path
import re
from uuid import UUID

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
PDF = ROOT / "HANDWRITING_Test_01/Eingabe/Aufgabe.pdf"
V2 = ROOT / "Ergebnis_V2/Loesung_Handschrift_V2.pdf"
PDF_DIGEST = "a954716552caccf1695611ec1ad76b37cd574ae322304a147a9a5075f9ef5f18"
MAX_MICRO_USD = 100000


def require(condition, label):
    if not condition:
        raise ValueError(label)


def digest(path):
    return sha256(path.read_bytes()).hexdigest()


def read_json(path):
    require(path.is_file() and 1 <= path.stat().st_size <= 500000, "Invalid JSON input size")
    return json.loads(path.read_text(encoding="utf-8-sig"))


def estimate(usage):
    i, o = usage["input_tokens"], usage["output_tokens"]
    cached = usage.get("cached_tokens")
    written = usage.get("cache_write_tokens")
    elapsed = usage.get("elapsed_ms")
    require(type(i) is int and 1 <= i <= 1050000, "Invalid input token count")
    require(type(o) is int and 0 <= o <= 12000, "Invalid output token count")
    require(cached is None or type(cached) is int and 0 <= cached <= i, "Invalid cache reads")
    require(written is None or type(written) is int and 0 <= written <= i-(cached or 0), "Invalid cache writes")
    require(elapsed is None or type(elapsed) in (float,int) and 0 <= elapsed <= 86400000, "Invalid duration")
    require(i <= 272000, "Long context tariff excluded from this V3 comparison")
    # USD per million tokens, i.e. micro USD per individual token.
    def dollars(value):
        return format(value/D(1_000_000), ".10f")
    standard = D(".10")*i + D(".50")*o
    known_reads = cached or 0
    known_writes = written or 0
    scenario = standard - D(".09")*known_reads + D(".025")*known_writes
    upper = (scenario + (0 if written is not None else D(".025")*(i-known_reads))) * D("1.10")
    booked = ((i+3*o)*11 + 39)//40
    return dict(input_tokens=i, output_tokens=o, cached_tokens=cached, cache_write_tokens=written,
                elapsed_ms=elapsed, no_cache_usd=dollars(standard), known_cache_scenario_usd=dollars(scenario),
                maximum_with_unknown_writes_and_region_usd=dollars(upper), sql_formula_usd=dollars(D(booked)),
                within_cap_after_usage=upper <= MAX_MICRO_USD)


def baseline():
    source = (ROOT / "HANDWRITING_Test_01/Ergebnis/Testbericht.md").read_text(encoding="utf-8")
    measured = re.findall(r"^\| Aufgabe \| (\d+) \| (\d+) \| übernommen \|", source, re.M)
    require(measured == [("2779","943")], "Historical usage no longer unique")
    return estimate(dict(input_tokens=2779,output_tokens=943))


def style(lines):
    lines = [s.strip() for s in lines if s.strip()]
    return dict(lines=len(lines), words=sum(len(re.findall(r"\b\w+\b", s)) for s in lines),
                longest_line_words=max([0]+[len(s.split()) for s in lines]),
                imperatives=sum(bool(re.match(r"(?i)(addiere|berechne|teile|wandle|vergleiche|subtrahiere)\b",s))
                                 for s in lines),
                possible_boilerplate=sum(bool(re.match(r"(?i)(gerne|natürlich|hier ist|zusammenfassend)\b",s))
                                         for s in lines),
                semicolons=sum(s.count(";") for s in lines),
                duplicate_lines=len(lines)-len(set(lines)))


def previous_style():
    raw = (ROOT/"Ergebnis_V3/Sprachvergleich.md").read_text(encoding="utf-8")
    block = raw.split("### a)",1)[1].split("## Änderungen",1)[0]
    prose = [x.removeprefix("Ergebnis im gespeicherten Dokument: ") for x in block.splitlines()
             if not x.startswith(("###", "Formelfeld:"))]
    return style(prose)


def reference():
    import pymupdf
    require(digest(PDF)==PDF_DIGEST, "Unexpected worksheet")
    with pymupdf.open(PDF) as doc:
        require(doc.page_count == 1, "Wrong page count")
        text = doc[0].get_text()
    durations = [int(x) for x in re.findall(r"(?m)^(\d+) min$", text)]
    require(durations==[12,6,24,8] and "07:38" in text and "08:35" in text and
            "12 km" in text and "neun Minuten" in text, "Missing source data")
    start = 7*60+38
    def clock(m):
        return "%02d:%02d" % divmod(m, 60)
    legs = []
    for duration in durations:
        legs.append((clock(start),duration,clock(start+duration)))
        start += duration
    return dict(legs=legs, normal=clock(start), minutes=sum(durations), speed=12*60//durations[2],
                late=clock(start+9), delay_min=start+9-(8*60+35))


def plain(source):
    text = source.replace("{:}",":").replace("{,}",",").replace("\\,"," ")
    return re.sub(r"\s+", " ", re.sub(r"\\(?:text|mathrm)\{([^{}]+)\}", r"\1", text)).strip()


def evaluate_solution(doc):
    ref = reference()
    rows = doc["exercises"]
    require(isinstance(rows,list) and 1 <= len(rows) <= 60, "Invalid exercise list")
    parts, prose, order = {}, [], []
    for ex in rows:
        key = ex["exerciseId"].strip().rstrip(".)").lower()[-1:]
        order.append(key)
        parts[key] = ex
        prose.extend(step["explanation"] for step in ex.get("steps",[]))
        prose.append(ex.get("finalResult",""))
    def content(k):
        ex=parts.get(k,{})
        lines=[ex.get("finalResult",""),ex.get("finalMathLatex") or ""]
        for step in ex.get("steps",[]):
            lines.extend([step["explanation"],step.get("mathLatex") or ""])
        return plain(" ".join(lines))
    table = parts.get("a",{}).get("table",[])
    def has_time(line,value):
        return re.search(r"(?<!\d)0?"+value.lstrip("0")+r"(?!\d)", line) is not None
    def check_row(row,leg):
        start,duration,end=leg
        return (len(row)==4 and has_time(row[1],start) and has_time(row[3],end)
                and re.search(rf"(?<!\d){duration}(?!\d)",row[2]) is not None)
    a,b,c = map(content, "abc")
    final_c = parts.get("c",{}).get("finalResult","").strip()
    return dict(
        german=doc.get("detectedLanguage")=="de",
        ordered_parts=order==list("abc"),
        source_page=all(x.get("sourcePage",1)==1 for x in rows),
        no_unresolved_parts=all(not x.get("uncertainty") and x.get("finalResult") for x in rows),
        working=all(any(s.get("explanation") or s.get("mathLatex") for s in x.get("steps",[])) for x in rows),
        table_times_and_durations=(len(table) in (4,5) and
                                   all(check_row(row,leg) for row,leg in zip(table[-4:],ref["legs"]))),
        arrival=has_time(a,ref["normal"]) or (bool(table) and has_time(" ".join(table[-1]),ref["normal"])),
        total_minutes=bool(re.search(rf"(?<!\d){ref['minutes']}\s*(?:min\b|minuten\b)",a,re.I)),
        hours_conversion=bool(re.search(r"(?<!\d)0[,.]4(?!\d)",b)),
        speed=bool(re.search(rf"(?<!\d){ref['speed']}\s*km\s*/\s*h\b", b,re.I)),
        new_arrival=has_time(c,ref["late"]),
        delay=bool(re.search(rf"(?<!\d)(?:{ref['delay_min']}|zwei)\s*min(?:uten)?\b",c,re.I)
                   and re.search(r"zu spät|verspät",c,re.I)),
        sentence_candidate=bool(re.search(r"[.!?]$",final_c) and len(final_c.split())>=5),
        language_markers=style(prose))


def pdf_report(path):
    import pymupdf
    require(path.is_file() and 1 <= path.stat().st_size <= 64*1024*1024,"Invalid export size")
    with pymupdf.open(path) as doc:
        require(doc.is_pdf and not doc.needs_pass and 1 <= doc.page_count <= 10,"Unexpected export")
        pages = []
        for page in doc:
            require(100 <= page.rect.width <= 1500 and 100 <= page.rect.height <= 2000, "Page out of bounds")
            pix = page.get_pixmap(dpi=144, colorspace=pymupdf.csGRAY, alpha=False)
            pixels = pix.samples
            pages.append(dict(size_pt=[round(page.rect.width,1),round(page.rect.height,1)],
                              ink_pixels=sum(p < 145 for p in pixels), render_sha256=sha256(pixels).hexdigest()))
    return dict(sha256=digest(path), pages=pages)


def compare(doc, usage, pdf):
    # File consistency is not attestation. Do not output user/run IDs or any document content.
    run = doc.get("cloudRunId")
    require(isinstance(run,str) and str(UUID(run)) == run.lower() and UUID(run).int != 0, "Missing run identifier")
    require(doc.get("documentId") == run and usage.get("run_id",run) == run, "Inconsistent run identifiers")
    before, after = baseline(), estimate(usage)
    old_pdf, new_pdf = pdf_report(V2), pdf_report(pdf)
    return dict(source="supplied files, provenance requires independent confirmation",
                v2=before, v3=after, differences=dict(
                    input_tokens=after["input_tokens"]-before["input_tokens"],
                    output_tokens=after["output_tokens"]-before["output_tokens"],
                    no_cache_usd=str(D(after["no_cache_usd"])-D(before["no_cache_usd"]))),
                v2_language=previous_style(), checks=evaluate_solution(doc),
                v2_pdf=old_pdf, v3_pdf=new_pdf,
                same_render=old_pdf["pages"]==new_pdf["pages"])


def paired_pdf(old, new, output):
    """Keep 1 PDF point per source point on both sides. Do not copy interactive annotations."""
    import pymupdf
    require(output.suffix.lower()==".pdf" and not output.exists(), "Use a new PDF destination")
    with pymupdf.open(old) as left, pymupdf.open(new) as right, pymupdf.open() as out:
        require(all(1 <= len(src) <= 10 for src in (left,right)), "Source page count")
        for i in range(max(len(left),len(right))):
            pages=[src[i] if i<len(src) else None for src in (left,right)]
            width=max(p.rect.width for p in pages if p is not None)
            height=max(p.rect.height for p in pages if p is not None)
            require(width <= 1500 and height <= 2000, "Invalid source dimensions")
            pair=out.new_page(width=2*width+54,height=height+58)
            for j,(src,p) in enumerate(zip((left,right),pages)):
                x=18+j*(width+18)
                label=f"V{j+2}   /   Seite {i+1}" if p is not None else f"V{j+2}   /   Keine weitere Seite"
                pair.insert_text((x,25),label,fontname="hebo",fontsize=12,color=(.10,.18,.27))
                if p is not None:
                    frame=pymupdf.Rect(x,40,x+p.rect.width,40+p.rect.height)
                    pair.show_pdf_page(frame,src,i,keep_proportion=True)
                    pair.draw_rect(frame,width=.5,color=(.8,.82,.85))
        data=out.tobytes(garbage=4, deflate=True)
        with pymupdf.open(stream=data,filetype="pdf") as check:
            require(len(check)==len(out),"Comparison page count")
            for page in check:
                page.get_pixmap(dpi=72)
        with output.open("xb") as target:
            target.write(data)


if __name__ == "__main__":
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--solution",type=Path,required=True)
    parser.add_argument("--receipt",type=Path,required=True)
    parser.add_argument("--pdf",type=Path,required=True)
    parser.add_argument("--comparison",type=Path,help="New side-by-side PDF, same physical scale")
    args=parser.parse_args()
    try:
        report=compare(read_json(args.solution),read_json(args.receipt),args.pdf)
        if args.comparison:
            require(not report["same_render"],"Refusing to label identical source renders as V2 and V3")
            paired_pdf(V2,args.pdf,args.comparison)
    except Exception:
        parser.exit(1,"Invalid candidate, receipt or PDF. No contents printed.\n")
    print(json.dumps(report,indent=2))
