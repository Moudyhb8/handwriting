"""Build the bilingual local review from the actual notices. No tracking, forms or network."""
from html import escape
from pathlib import Path
import re
import sys

HERE = Path(__file__).resolve().parent
SITE = HERE / "site"
FILES = {
    "de": {"support":"Hilfe", "privacy":"Datenschutz", "terms":"Nutzungsbedingungen",
           "deletion":"Loeschung","data-safety":"Data-Safety"},
    "en": {"support":"Help","privacy":"Privacy","terms":"Terms",
           "deletion":"Deletion","data-safety":"Data-Safety"}
}
LABELS = {
    "de": ("Hilfe und Anbieter","Datenschutz","Nutzungsbedingungen","Konto löschen","Datensicherheit"),
    "en": ("Support and provider","Privacy","Terms of use","Delete account","Data safety")
}


def inline(text, lang):
    def link(match):
        label, target = match.groups()
        if target.startswith("https://"):
            url = target
        else:
            url = next(k+".html" for k,v in FILES[lang].items() if v+".md" == target)
        return f'<a href="{url}" rel="noreferrer">{label}</a>'
    safe = re.sub(r"\*\*([^*]+)\*\*",r"<strong>\1</strong>",escape(text))
    return re.sub(r"\[([^\]]+)\]\(([^)]+)\)", link, safe)


def body(lines, lang):
    output = []
    block = None
    for line in [*lines, ""]:
        new = ("table" if line.startswith("|") else "ol" if re.match(r"\d+\. ",line)
               else "ul" if line.startswith("- ") else None)
        first = block != new
        if first:
            if block:
                output.append(f"</{block}>")
            if new:
                output.append(f"<{new}>")
            block = new
        if not line:
            continue
        if block == "table":
            if line.startswith("|---"):
                continue
            tag = "th" if first else "td"
            cells = "".join(f"<{tag}>{inline(s.strip(),lang)}</{tag}>" for s in line.strip("|").split("|"))
            output.append(f"<tr>{cells}</tr>")
            continue
        tag = "li" if block else "h2" if line.startswith("## ") else "p"
        output.append(f"<{tag}>{inline(re.sub(r'^(## |- |[0-9]+[.] )','',line),lang)}</{tag}>")
    return "\n".join(output)


def render(lang, key, file):
    title, *lines = (HERE / lang / (file+".md")).read_text("utf8").splitlines()
    title = escape(title.removeprefix("# "))
    other = "de" if lang == "en" else "en"
    label, notice, top = (("English","Lokaler Entwurf · Kontakt und Versand noch nicht verfügbar","Nach oben")
                          if lang=="de" else ("Deutsch","Local draft · Contact and submission unavailable","Back to top"))
    links = []
    for name, text in zip(FILES[lang],LABELS[lang]):
        active = ' aria-current="page"' if key == name else ""
        links.append(f'<a href="{name}.html"{active}>{text}</a>')
    return f"""<!doctype html>
<html lang="{lang}">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<meta name="robots" content="noindex,nofollow">
<meta name="referrer" content="no-referrer">
<meta http-equiv="Content-Security-Policy" content="default-src 'none'; style-src 'self'; base-uri 'none'; form-action 'none'">
<title>{title}</title>
<link rel="stylesheet" href="../privacy.css">
</head>
<body id="top">
<header><strong>HANDWRITING</strong><a lang="{other}" hreflang="{other}" href="../{other}/{key}.html">{label}</a></header>
<p class="notice">{notice}</p>
<nav>{"".join(links)}</nav>
<main><h1>{title}</h1>
{body(lines,lang)}
</main>
<footer><a href="#top">{top}</a></footer>
</body></html>
"""


if __name__ == "__main__":
    verify = "--check" in sys.argv
    for lang, items in FILES.items():
        for key, file in items.items():
            dest = SITE / lang / (key+".html")
            html = render(lang,key,file)
            if verify:
                if not dest.is_file() or dest.read_text("utf8") != html:
                    sys.exit("Stale page "+str(dest.relative_to(SITE)))
            else:
                dest.parent.mkdir(exist_ok=True,parents=True)
                dest.write_text(html,encoding="utf8")
    print("10 local DE/EN pages", "up to date" if verify else "generated")
