"""Validate and index only local, synthetic emulator screenshots."""
from pathlib import Path
from html import escape
from PIL import Image

pm = Path(__file__).resolve().parents[1]
for store, folder, count in [(False, 'test-results/device-grid', 20), (True, 'marketing/screens', 14)]:
    path = pm / folder
    pages = sorted(path.glob('*.png'), key=lambda p: (p.name[:2], len(p.name)))
    if len(pages) != count:
        raise ValueError(f'Expected {count} screenshots in {folder}')
    title = 'Play-Entwürfe' if store else 'Android-Anzeigeprüfung'
    html = ['''<!doctype html><html lang="de"><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Handwriting · ''' + title + '''</title>
<style>
:root{color-scheme:light dark;font:16px/1.5 system-ui}
body{max-width:1180px;padding:24px;margin:auto}main{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(250px,100%),1fr));gap:26px}
a{color:inherit;text-decoration:none}a:hover{text-decoration:underline}img{background:#8797ba14;width:100%;height:440px;object-fit:contain;display:block;margin-bottom:12px;border-radius:12px}
small{display:block;opacity:.8}h1{line-height:1.2}
</style><h1>''' + title + '''</h1><p>Handwriting01 · Debug mit synthetischen Testdaten · Stand 29.12.2026</p>
<p>Die Aufnahmen zeigen den Entwicklungsstand. Die sichtbare Luna-Option wurde offline geprüft. Für die Veröffentlichung müssen die Aufnahmen zur freigegebenen Variante passen.</p><main>''']
    for page in pages:
        code, lang, size, dpi, scale, theme, *extra = page.stem.split('-')
        with Image.open(page) as im:
            w, h = im.size
            if (im.format != 'PNG' or size != f'{w}x{h}' or
                    (store and (max(w,h) > min(w,h)*2 or not (320 <= min(w,h) <= max(w,h) <= 3840)))):
                raise ValueError(page)
            im.verify()
        caption = {'library':'Dokumente', 'sample':'Beispiel', 'source':'Aufgabenauswahl', '':'Startseite'}[''.join(extra)]
        label = f"{lang} · {caption} · {'Dunkel' if theme == 'yes' else 'Hell'}"
        name = escape(page.name)
        html.append(f'<a href="{name}"><img loading="lazy" src="{name}" alt="{label}">{label}<small>{size} · {dpi} dpi · Schrift {float(scale):.0%}</small></a>')
    (path/'index.html').write_text('\n'.join(html + ['</main></html>'])+'\n', 'utf8')
    print(folder, count, 'OK')
