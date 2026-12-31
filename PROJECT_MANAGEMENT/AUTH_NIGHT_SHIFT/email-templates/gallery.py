"""Generate and validate the local, non-delivering gallery. No real mail is read."""
from html import escape
from pathlib import Path
import argparse
from render import BASE, LANG, KINDS, URL, generate, render, write

HEAD = """<!doctype html>
<html lang="de"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<meta http-equiv="Content-Security-Policy" content="default-src 'none'; style-src 'unsafe-inline'; frame-src 'self' file:; base-uri 'none'; form-action 'none'">
<title>HANDWRITING · E-Mails zum Konto</title>
<style>
*{box-sizing:border-box}html{background:#fcfcff;color:#191939;font:16px/1.5 system-ui,sans-serif}
body{max-width:1160px;margin:auto;padding:28px 16px 70px}
header{max-width:780px}h1{font:normal clamp(2.2rem,6vw,4.2rem)/1.07 Georgia,serif;margin:20px 0}
h2{font-size:1.55rem;margin:14px 0}section{border-top:1px solid #dcdcec;margin-top:3rem;padding-top:1rem}
b,a{color:#353ab5}header b{font-size:13px;letter-spacing:2px}
nav{display:flex;flex-wrap:wrap;gap:8px}nav a{background:#eef0fc;border-radius:20px;padding:10px 14px;text-decoration:none}
a:focus-visible{outline:3px solid #ef7b32}a:hover{text-decoration:underline}
section div{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,410px),1fr));gap:18px}
article{min-width:0}iframe{display:block;width:100%;height:520px;border:none;border-radius:18px;background:#f3f4fd}
article p{font-size:15px;overflow-wrap:anywhere}p{color:#515371}
@media(max-width:480px){iframe{height:640px}}
@media(max-width:365px){iframe{height:780px}}
</style></head>
<body><header><b>HANDWRITING</b><h1>E-Mails zum Konto</h1>
<p>Sieben Anlässe auf Deutsch und Englisch. Die Schaltflächen bleiben im Beispiel. Es wird keine Nachricht verschickt.</p>
<nav>"""
LABELS = ["Adresse bestätigen", "Passwort zurücksetzen", "Adresse ändern", "Passwort geändert", "Adresse geändert", "Willkommen", "Konto gelöscht"]
TYPES = ['Supabase Auth']*3 + ['Sicherheitsmeldung · optional aktivieren']*2 + ['Zusätzlicher Serverablauf erforderlich']*2


def gallery(check):
    generate(True)
    sections, links = [], []
    for event, name, kind in zip(KINDS, LABELS, TYPES, strict=True):
        links.append(f'<a href="#{event}">{name}</a>')
        parts = []
        for lang in LANG:
            content = render(event, lang)
            sample = content["html"].replace(URL, '#preview').replace('<body ', '<body id="preview" ')
            assert '{{' not in sample and 'http:' not in sample and 'https:' not in sample
            path = f"samples/{event}-{lang}.html"
            write(path, sample, check)
            title = content['subject.txt']
            parts.append(f'<article lang="{lang}"><p><b>{lang.upper()}</b> &nbsp; {escape(title)}</p>'
                         f'<iframe title="{escape(title)}" src="{path}" sandbox=""></iframe>'
                         f'<p><a href="{path}">{"Einzelansicht" if lang == "de" else "Open preview"}</a></p></article>')
        sections.append(f'<section id="{event}"><b>{kind}</b><h2>{name}</h2><div>{"".join(parts)}</div></section>')
    write('index.html', HEAD + ''.join(links) + '</nav></header><main>' + ''.join(sections) + '</main></body></html>', check)
    print("OK offline gallery with 14 safe previews")


def verify_browser(capture):
    from playwright.sync_api import sync_playwright
    with sync_playwright() as pw:
        browser = pw.chromium.launch(channel='msedge', headless=True)
        page = browser.new_page(offline=True)
        external = []
        page.on('request',lambda r: external.append(r.resource_type) if not r.url.startswith("file:") else None)
        for width in [320,390,768,1280]:
            page.set_viewport_size(dict(width=width,height=820))
            page.goto((BASE/'index.html').as_uri())
            assert page.evaluate('document.documentElement.scrollWidth <= innerWidth')
            assert len(page.frames) == 15
            for frame in page.frames[1:]:
                assert frame.locator("h1").count()==1
                assert frame.evaluate("document.documentElement.scrollWidth <= innerWidth"), (frame.url,width)
                assert frame.evaluate("document.documentElement.scrollHeight <= innerHeight"), (frame.url,width)
        for event, title in [('confirmation','confirm'), ('recovery','reset')]:
            for lang in LANG:
                page.set_viewport_size(dict(width=390, height=460))
                page.goto((BASE/f'samples/{event}-{lang}.html').as_uri())
                button = page.locator("a")
                assert button.count()==1 and button.get_attribute("href")=='#preview'
                if capture:
                    page.screenshot(full_page=True, path=BASE.parent/f'screenshots/mail-{title}-{lang}.png')
                button.click()
                assert page.url.endswith("#preview")
        assert not external
        browser.close()
    print("OK Edge offline DE/EN 14 previews x 4 widths (320,390,768,1280), 4 local anchors, 0 external requests")


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--check',action='store_true')
    parser.add_argument('--browser',action='store_true')
    parser.add_argument('--capture',action='store_true')
    opts=parser.parse_args()
    gallery(opts.check)
    if opts.browser or opts.capture:
        verify_browser(opts.capture)
