"""Reconcile 59 historical warnings with production lint XML and seven removed findings."""
from collections import Counter
import csv
import io
from pathlib import Path
import re
import subprocess
import sys
import xml.etree.ElementTree as ET

sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
import lint_review as lint

BASE = "570713d253f691ec8add3321a80247ca2775c898"
RESULTS = lint.ROOT/"PROJECT_MANAGEMENT/test-results/continuation"
OUTPUT = RESULTS/"v10-lint.tsv"
RES = lint.SRC/"main/res"


def require(condition,message):
    if not condition:
        raise ValueError(message)


def old(path):
    name = path.relative_to(lint.ROOT).as_posix()
    return subprocess.check_output(["git","show",BASE+":"+name],cwd=lint.ROOT).decode("utf8")


def classify(issue, path, message):
    rule = issue.get("id")
    if rule == "TrustAllX509TrustManager":
        return "R8 geprüft", "Vor jeder Freigabe EST-Entfernung im Mapping und in usage erneut nachweisen."
    if rule == "UsableSpace":
        return "Offen", "Eine Vorprüfung in PdfInput. Volle Partition und Fehler während des Kopierens prüfen."
    if rule == "UnusedAttribute":
        return "Beibehalten", "localeConfig ab API 33. Sprachwahl der App für frühere Versionen erhalten."
    if rule == "GradleDependency":
        if "room:" in message:
            return "Wartung", "Room-Laufzeit, KTX und Compiler gemeinsam mit Datenbankmigration prüfen."
        if "test.ext:" in message:
            return "Wartung", "Nur Instrumentierung. Gegen den Android-Runner prüfen."
        return "Wartung", "Kompatibilität und Regression vor Versionswechsel prüfen."
    if rule == "UseKtx":
        if path.name=="SessionVault.kt":
            return "Beibehalten", "Erfolg von commit() wird ausgewertet. Fehler dürfen nicht verschwinden."
        if "SharedPreferences" in message:
            return "Optional", "Schreibmodus und Persistenz über Prozesswechsel erhalten."
        if "toUri" in message:
            return "Optional", "Inhalts-URI und Berechtigungsprüfung beibehalten."
        if "Canvas" in message:
            return "Optional", "Transformation und Wiederherstellung mit PDF-Vergleich kontrollieren."
        return "Optional", "Abmessungen, Bitmapformat und Speicherbedarf gegenprüfen."
    raise ValueError("Unclassified rule")


def run():
    historical = old(lint.DOCUMENT).split(lint.START)[1].split(lint.END)[0]
    totals = Counter({k:int(n) for k,n in re.findall(r"\| P\d \| (\w+) \| (\d+) \|",historical)})
    require(sum(totals.values())==59,"Unknown historical totals")
    current=ET.parse(lint.REPORT).findall("issue")
    checked=lint.analyze(current)
    require(not checked["changed_or_missing"] and not checked["priorities"]["REVIEW"],"Changed lint evidence")
    require("EST JcaJceUtils$1 and $2 removed." in lint.read(RESULTS/"cloud-preview.txt"),"Missing R8 check")
    require("BUILD SUCCESSFUL" in lint.read(RESULTS/"acceptance-final.txt"),"No final build")
    result=[]
    for issue in current:
        loc=issue.find("location")
        path=Path(loc.get("file"))
        rule=issue.get("id")
        message=issue.get("message")
        label,reason=classify(issue,path,message)
        source=path.name if not loc.get("line") else path.relative_to(lint.APP).as_posix()+":"+loc.get("line")+":"+loc.get("column")
        result.append((lint.PRIORITY[rule],rule,source,label,reason,message))
    removed={"tagline","transparency_notice","nav_home","nav_documents","nav_handwriting","nav_settings"}
    for language in ("values","values-de"):
        path=RES/language/"strings.xml"
        before={x.get("name") for x in ET.fromstring(old(path)).findall("string")}
        after={x.get("name") for x in ET.parse(path).findall("string")}
        require(before-after==removed,"Unexpected strings delta")
    for name in sorted(removed):
        result.append(("P3","UnusedResources",name,"Entfallen","Aus values und values-de entfernt.",""))
    for name in ("ic_launcher.xml","ic_launcher_round.xml"):
        before=RES/"mipmap-anydpi-v26"/name
        after=RES/"mipmap-anydpi"/name
        require(not before.exists() and old(before).splitlines()==lint.read(after).splitlines(),"Launcher mismatch")
    result.append(("P3","ObsoleteSdkInt","mipmap-anydpi-v26","Entfallen","Beide adaptiven Startsymbole unverändert unter mipmap-anydpi.",""))
    require(Counter(row[1] for row in result)==totals,"Totals mismatch")
    require(len(current)==52 and len(result)==59,"Unexpected warning count")
    stream=io.StringIO()
    writer=csv.writer(stream,delimiter="\t",lineterminator="\n")
    writer.writerow(("Nr","Priorität","Regel","Ort","Status","Prüfbedarf","Aktuelle XML-Meldung"))
    for i,rec in enumerate(result,1):
        writer.writerow((i,*rec))
    return stream.getvalue()


if __name__=="__main__":
    data=run()
    if sys.argv[1:]==["--write"]:
        OUTPUT.write_text(data,encoding="utf-8",newline="\n")
    elif not sys.argv[1:]:
        require(data==lint.read(OUTPUT),"Review changed warnings")
    else:
        raise SystemExit("Pass --write to regenerate the TSV")
    print("PASS 59 prior findings by category, 52 current XML entries, 7 documented removals")
