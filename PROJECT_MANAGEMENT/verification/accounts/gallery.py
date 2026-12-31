"""Create the local bilingual index. Every link opens the original screenshot."""
from pathlib import Path
from html import escape
from PIL import Image,ImageStat

dest=Path(__file__).resolve().parents[2]/'screenshots/ACCOUNTS'
labels={
'welcome':'Start ohne Konto','login':'Anmelden','validation':'Eingabe prüfen',
'register':'Registrieren','confirm':'E-Mail bestätigen','resend':'Neuen Link anfordern',
'profile':'Bestätigtes Konto','used-link':'Bereits benutzter Link',
'settings':'Einstellungen','saved':'Gespeichertes Profil','sessions':'Andere Geräte abmelden',
'logout':'Abgemeldet','forgot':'Passwort vergessen','reset':'Passwort zurücksetzen',
'password':'Passwort ändern','email':'E-Mail-Adresse ändern','offline':'Ohne Verbindung',
'continue':'Zur gewählten Aufgabe zurückkehren','report':'KI-Ausgabe melden',
'received':'Eingang bestätigt','delete':'Konto löschen','deleted':'Konto entfernt'}
sections=[]
for index,(key,label) in enumerate(labels.items(),1):
    pictures=[]
    for language in ['de','en']:
        name='auth02-'+key+'-'+language+'.png'
        with Image.open(dest/name) as image:
            assert image.height>image.width and ImageStat.Stat(image.convert("L")).stddev[0]>15,name
        caption=escape(label)+' · '+language.upper()
        pictures.append(f'<a href="{name}"><img loading="lazy" src="{name}" alt="{caption}">{language.upper()}</a>')
    sections.append('<section><h2>'+str(index)+'. '+escape(label)+'</h2><div>'+''.join(pictures)+'</div></section>')
html="""<!doctype html><html lang="de"><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>Handwriting · Konten 10</title>
<style>
*{box-sizing:border-box}body{margin:0 auto;padding:24px;color:#192041;background:#f4f6fb;font:16px/1.5 system-ui;max-width:1260px}
header{max-width:680px}h1{font-size:clamp(28px,5vw,46px);letter-spacing:-.04em;margin:.4em 0}
main{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(345px,100%),1fr));gap:16px}
section{padding:16px;background:white;border-radius:22px;border:1px solid #e6e9fa}
h2{font-size:17px;margin:0 0 16px}div{display:flex;gap:12px}
a{color:#3342ba;text-align:center;text-decoration:none;font-weight:600;min-width:0}img{border-radius:12px;width:100%;height:auto;display:block;margin-bottom:8px}a:hover{text-decoration:underline}
</style><header><b>HANDWRITING · TESTVERSION 10</b><h1>Vom Start bis zur Kontolöschung</h1>
<p>Android-Aufnahmen aus dem lokalen Test mit Beispielkonten. Klick auf eine Aufnahme für die volle Größe. Die KI-Antwort ist simuliert. Die Kontodienste und das Testpostfach liefen lokal.</p></header>
<main>"""+''.join(sections)+'</main></html>'
(dest/'index.html').write_text(html,encoding='utf8')
print(len(sections)*2,'screenshots indexed')
