"""Create a self-contained local gallery from the actual captures. No network resources."""
import html
from pathlib import Path
from PIL import Image

ROOT=Path(__file__).resolve().parents[1]
folder=ROOT/"screenshots"
labels={
    'welcome':'Willkommen','login':'Anmelden','validation':'Ungültige Adresse',
    'register':'Konto erstellen','confirm':'Bestätigung ausstehend','mail-confirm':'Bestätigungsmail',
    'profile':'Mein Konto','used-link':'Erneut geöffneter Link','settings':'Kontoeinstellungen',
    'saved':'Gespeicherter Anzeigename','logout':'Abgemeldet','forgot':'Passwort vergessen',
    'mail-reset':'Rücksetzmail','reset':'Neues Passwort','password':'Passwort ändern',
    'mail-password-changed':'Sicherheitsmeldung zum Passwort','email':'E-Mail ändern',
    'mail-email':'Bestätigung der neuen Adresse','mail-address-changed':'Sicherheitsmeldung zur Adresse',
    'delete':'Konto löschen','deleted':'Löschung bestätigt','offline':'Verbindung unterbrochen',
    'expired':'Sitzung abgelaufen','continue':'PDF vor der Versandfreigabe'}
cards=[]
for label,name in labels.items():
    pairs=[]
    for lang in ('de','en'):
        prefix='' if label.startswith("mail-") else "auth02-"
        file=folder/(prefix+label+"-"+lang+".png")
        if not file.exists(): continue
        with Image.open(file) as img:
            width,height=img.size
            img.verify()
        pairs.append(f'<a lang="{lang}" href="{file.name}"><b>{lang.upper()}</b><img alt="{html.escape(name)} · {lang.upper()}" src="{file.name}" width="{width}" height="{height}"></a>')
    if pairs:
        cards.append(f'<article data-type="{"mail" if label.startswith("mail-") else "app"}"><h2>{name}</h2><section>{"".join(pairs)}</section></article>')
page="""<!doctype html><html lang="de"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<meta http-equiv="Content-Security-Policy" content="default-src 'none'; style-src 'unsafe-inline'; img-src 'self' file:; script-src 'unsafe-inline'">
<title>Handwriting · Anmeldung und Konto</title><style>
*{box-sizing:border-box}body{margin:0 auto;padding:32px 4vw 60px;max-width:1460px;color:#191d36;background:#f4f5fa;font:16px/1.5 system-ui}
header{max-width:740px}small,b{font-size:.77rem;letter-spacing:.09em;color:#3a48c6;font-weight:700}
h1{font-size:clamp(2rem,4vw,3rem);line-height:1.04;letter-spacing:-.04em;margin:12px 0}
p{color:#515771}nav{display:flex;flex-wrap:wrap;gap:8px;margin:24px 0}
button{color:#303b9e;font:inherit;border:0;background:#fff;padding:10px 20px;border-radius:32px;cursor:pointer}
[aria-pressed=true]{color:white;background:#4249d9}
main{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,480px),1fr));gap:22px}
article{border-radius:24px;background:white;padding:clamp(12px,2vw,24px)}
section{display:grid;grid-template-columns:1fr 1fr;gap:12px}a{text-decoration:none;min-width:0}img{margin-top:8px;border:1px solid #e8ebfa;width:100%;height:auto;display:block;border-radius:14px}
h2{font-size:1.22rem;letter-spacing:-.02em;margin:0 0 15px}
</style><header><small>HANDWRITING · AUTH PREVIEW 09</small><h1>Anmeldung und Konto</h1>
<p>Android-Aufnahmen aus dem eigenen Emulator und lokal zugestellte Nachrichten aus Mailpit. Die Testadressen sind synthetisch. Mail-Links wurden vor der Aufnahme neutralisiert. Ein Klick öffnet das Originalbild.</p></header>
<nav><button data-show="all" aria-pressed="true">Alle</button><button data-show="app" aria-pressed="false">Android</button><button data-show="mail" aria-pressed="false">Posteingang</button></nav>
<main>"""+''.join(cards)+"""</main>
<script>for(const b of document.querySelectorAll('button'))b.onclick=()=>{
for(const n of document.querySelectorAll('button'))n.setAttribute('aria-pressed',String(n===b))
for(const a of document.querySelectorAll('article'))a.hidden=b.dataset.show!=='all'&&a.dataset.type!==b.dataset.show
}</script></html>"""
(folder/"index.html").write_text(page,encoding="utf-8")
print(len(cards),"states,",page.count('<img '),"captures")
if __name__=="__main__" and "--check" in __import__("sys").argv:
    from playwright.sync_api import sync_playwright
    with sync_playwright() as pw:
        browser=pw.chromium.launch(channel="msedge",headless=True)
        for width in (360,1280):
            p=browser.new_page(viewport={"width":width,"height":920},offline=True)
            p.goto((folder/"index.html").as_uri())
            assert p.evaluate("document.documentElement.scrollWidth <= innerWidth")
            assert p.evaluate("Array.from(document.images).every(i=>i.complete&&i.naturalWidth>0)")
            assert p.locator("article").count()==len(labels) and p.locator("img").count()==2*len(labels)
            for section,count in (("app",19),("mail",5),("all",24)):
                p.locator(f'button[data-show="{section}"]').click()
                assert p.locator("article:visible").count()==count
            print("Offline gallery, links, PNGs, filters, viewport",width,"OK")
        browser.close()
