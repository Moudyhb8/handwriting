"""Generate the portable Android audit from screenshots and UIAutomator receipts."""
from pathlib import Path
import hashlib,json,html,re,shutil,csv
from PIL import Image
pm=Path(__file__).resolve().parents[2]
src=pm/'screenshots/FULL_APP_AUDIT'
qa=pm/'test-results/continuation'
def describe(n):
 values={
 0:('Vorher · Start','Die lange Liste der Rechenarten verdrängt Dokumente nach unten.'),
 1:('Vorher · Auswahl','Eine kurze Auswahl ohne Hinweis auf unterstützte Rechenarten.'),
 2:('Willkommen','Der Gaststart ist die einzige gefüllte Primäraktion. Das Beispiel lässt sich ohne Profil ansehen.'),
 3:('Lokaler Anzeigename','Der Name ist freiwillig. Die Hinweise erklären die Trennung von Name und Konto.'),
 4:('Erster Start','Eine hervorgehobene Aktion führt zur Einrichtung. Die Illustration hat kein zweites unsichtbares Klickziel mehr.'),
 5:('Einrichtungswege','Vorlage zuerst, daneben Notizen und ein vorhandenes Profil. Die Beschreibungen nennen die nötige Eingabe.'),
 6:('Allgemeine Vorlage','Die A4-Miniatur ist klein. Bedienen lässt sich die beschriftete Zeile darunter.'),
 7:('Mathematik','Die Auswahl wechselt sichtbar auf die zweite Zeile. Die PDF wird extern ausgefüllt.'),
 8:('Android-Dateidialog','Systemoberfläche mit eigener Sprache. Hier wird die Vorlage gespeichert oder eine ausgefüllte ausgewählt.'),
 10:('Übersicht','Ein kurzer Hinweis unter der lokalen Rechenaktion schafft mehr Platz für die letzten Dokumente.'),
 11:('Lokales Profil','Name und Sprache liegen oberhalb des separaten Online-Zugangs. Die Sprache gespeicherter Inhalte bleibt erhalten.'),
 12:('Datenschutz','Langer, scrollbar gesetzter Text. Betreiberangaben sind noch offen.'),
 13:('Anmelden','Kontozweck vor den Eingabefeldern. Leere Eingaben aktivieren keine Anmeldung.'),
 14:('Registrieren','Das Passwortfeld zeigt die Mindestanforderung. Es wurde kein Konto angelegt.'),
 15:('Passwort vergessen','Der Link benötigt eine Adresse. Kein Mailversand im Flugmodus.'),
 16:('Probe prüfen','Die kleine Probe wird vor der Übernahme gezeigt. Nur ein Buchstabe ist ausgefüllt.'),
 17:('Unvollständiges Profil','Eine Hauptaktion für die Ergänzung. Der Zahlenwert stammt aus dem Testimport.'),
 18:('Erkennungsdetails','Details werden erst auf Wunsch eingeblendet.'),
 19:('Profil verwalten','Umbenennen und Entfernen sind getrennt von der Ergänzung erreichbar.'),
 20:('Meine Dokumente','Suche, Sortierung und Menü sind getrennt von der Aktion zum Öffnen.'),
 21:('Beispiel','Die Vorschau benennt ausdrücklich die Beispielschrift.'),
 22:('Fehlendes Leserecht','Android hat kein Leserecht übergeben. Erneute Dateiwahl ist im Dialog erreichbar.'),
 23:('Wartende PDF','Mit Leserecht bleibt das Blatt während der Einrichtung erhalten.'),
 24:('Ergänzung prüfen','Sieben weitere Testzeichen werden dem vorhandenen Profil zugeordnet.'),
 25:('Direkt zur Vorschau','Das ursprüngliche Blatt erscheint nach der Ergänzung ohne nochmalige Auswahl.'),
 26:('Speichern','Der Systemdialog bietet den Dateinamen an. Die Sprache des Systems weicht vom App-Deutsch ab.'),
 27:('Gespeichertes Blatt','Nach dem Speichern bleibt die Vorschau erreichbar. Die PDF wurde separat geprüft.'),
 28:('Angenäherte Zeichen','Lange Listen bleiben hinter der Detailaktion.'),
 29:('Querformat','Die zweite Seite passt sich der Breite an. Kleine Schrift erfordert Vergrößerung.'),
 30:('Lokal rechnen','Beispiele stehen direkt vor der Dateiauswahl. Der Dialog ist auf kleinen Geräten scrollbar.'),
 31:('Teilen','Android zeigt die möglichen Ziel-Apps. Es wurde nichts versandt.'),
 32:('Sortieren','Drei Optionen, mit dem aktiven Kriterium am Listenkopf.'),
 33:('Dokumentmenü','Seltene Aktionen sind im Kontextmenü gebündelt.'),
 34:('Umbenennen','Der Dialog lässt sich ohne Änderung schließen.'),
 35:('Dokumentkopie','Die Kopie hat einen erkennbaren Titel.'),
 36:('Löschen bestätigen','Die Abfrage zeigt den Titel. Die Aktion wurde abgebrochen.'),
 37:('Suche','Die gefilterte Liste verändert das Original nicht.'),
 38:('Ungültige Eingabe','Die Testdatei hat keinen lesbaren PDF-Inhalt. Die Dateiauswahl bleibt erreichbar.'),
 39:('Neues Papier','Das Blatt passt nach dem Wechsel auf neues Papier in die Vorschau. Die Sprache des Dokuments bleibt erhalten.'),
 40:('PDF-Vorschau','Seitenformat und Seitenzahl sind erkennbar, Speichern ist hervorgehoben.'),
 41:('Stil ändern','Papier und Farbe sind oben erreichbar. Der Abschnitt kann nach oben geschoben werden.'),
 42:('Schriftoptionen','Die Vorschau im Blatt zeigt die aktuelle Tinte. Weitere Optionen erfordern Scrollen.'),
 43:('Zurück zum Blatt','Android-Zurück schließt zunächst die Stiloptionen.'),
 44:('Lokales Ergebnis','Zwei Beispielrechnungen im Flugmodus. Weder Konto noch Modellantwort erforderlich.'),
 45:('Aufgabe prüfen','Die ursprüngliche Zeile ist vor der Neuberechnung bearbeitbar.'),
 46:('Lösungsblatt','Die Lösung kann vor dem Speichern kontrolliert werden.'),
 47:('Notizprobe','Lokale Sichtprüfung vor der Aufnahme ins Profil.'),
 48:('Zuschnitt','Start und Ende des Ausschnitts lassen sich anpassen.'),
 49:('Einzelformen','Einzelne Ausschnitte können gezielt beschriftet werden.'),
 50:('Bilder auswählen','Systemdialog für lokale Fotos.'),
 51:('Fotoaufnahme','Android-Kamera mit virtuellem Sensor. Das Testbild ist weitgehend leer.'),
 52:('Bild prüfen','Die Vorschau zeigt die ausgewählte Seite vor dem Einlesen.'),
 53:('Bild anpassen','Ausschnitt und Ausrichtung sind vor dem Einlesen sichtbar.'),
 54:('Mehrere Bilder','Die Seiten können sortiert und einzeln entfernt werden.'),
 55:('Lokale Berechnung','Der Solver prüft die ausgewählten Seiten lokal.'),
 56:('Fehler im Flugmodus','Die App zeigt, dass kein Dienst erreichbar ist.'),
 57:('Prozessneustart','Das gespeicherte Dokument lässt sich nach einem Kaltstart wieder öffnen.'),
 58:('Importierte Schrift','Die Übersicht zeigt das bestätigte Profil und seine Abdeckung.'),
 59:('Ansicht nach Änderung','Vorschau der gewählten Papierart und Tinte.'),
 60:('Kleines Display','Die Primäraktion bleibt vor den weiteren Optionen sichtbar.'),
 61:('Dunkelmodus','Die Dokumentfläche behält ihren Papierkontrast.'),
 62:('Tablet','Zwei Spalten trennen Profil und Aktionen.'),
 63:('Tablet · Bibliothek','Die Dokumenttitel bleiben in der Liste lesbar.'),
 64:('Tablet · Beispiel','Der Dialog hält die Vorschau in einem begrenzten mittleren Bereich.'),
 65:('Tablet · Originalformat','Spalten bleiben erhalten. Einzelne Wortgrenzen wirken eng.'),
 66:('Systemschrift 140 %','Die Beschreibung braucht mehr Zeilen.'),
 67:('Klein und 140 %','Die PDF-Aktion bleibt oben. Weitere Funktionen sind per Scrollen erreichbar.'),
 68:('Dunkle Bibliothek','Der Kontrast der Suchfläche trennt die Filter von den Dokumenten.'),
 69:('Große Systemschrift','Prüfansicht der Bibliothek mit vergrößerten Texten.'),
 70:('Telefon 9∶16','Kürzere Vorschau der Startseite für die Store-Materialien.'),
 71:('Telefon · Bibliothek','Die wichtigsten Listenaktionen stehen direkt am Eintrag.'),
 72:('Telefon · Beispiel','Vorlage und Ergebnis sind im Dialog getrennt.'),
 73:('Telefon · Dokument','Der schmale Bildschirm macht die Kontrolle der Papiergröße wichtig.'),
 74:('Klein · weiter unten','Nach dem Scrollen werden weitere Aktionen sichtbar.'),
 75:('Kamerabild prüfen','Die virtuelle Kamera liefert ein fast leeres Bild. Vor dem Einlesen warnt die App vor fehlender Schärfe.'),
 76:('Keine lesbare Aufgabe','Seite und Abhilfe sind sichtbar. Das Fragezeichen steht für die unbekannte Nummer.'),
 77:('TalkBack · Start','Der grüne Rahmen zeigt den Fokus des Android-Dienstes.'),
 78:('TalkBack · Navigation','Im Profil steht der Fokus zunächst auf der Zurück-Schaltfläche.'),
 79:('TalkBack · Tastatur','Nach dreimal Tab liegt der Fokus auf der PDF-Auswahl.')}
 return values[n]
def group(n):
 if n in (0,1):return 'Vorher'
 if n<9 or n in (16,17,18,19,23,24,47,48,49,58):return 'Einrichtung'
 if n<16 or n==56:return 'Profil & Konto'
 if n in (20,21,32,33,34,35,36,37,57):return 'Dokumente'
 if n in [75,76]:return 'Aufgaben'
 if n>=60:return 'Geräte'
 if n==30 or 44<=n<=55:return 'Aufgaben'
 return 'PDF & Stil'
data=[]
def audit():
 for p in sorted(src.glob('*.png'),key=lambda p:(p.name[3:5],p.name[:2])):
    lang,idx,key=p.stem.split('-',2);n=int(idx)
    caption,note=describe(n)
    if n==25 and lang=='EN':caption,note='Eingabe im Originalformat','Eine vorhandene deutsche PDF bleibt auch im englischen Ablauf auf Deutsch.'
    if n==59:caption,note='Platzwarnung','Die Vorschau markiert betroffene Stellen rot und nennt Seiten und Abhilfe. Die Schaltflächen für Export und Teilen sind gesperrt.'
    if n==55:caption,note='Bild lokal gelesen','Ein Bild aus der Galerie, beide Ergebnisse stimmen. Die App empfiehlt die Prüfung der Vorzeichen.'
    meta=json.loads((qa/(p.stem+'.json')).read_text('utf8'))
    assert meta['checksum']==hashlib.sha256(p.read_bytes()).hexdigest()
    with Image.open(p) as im:
        w,h=im.size
        assert meta['size']==f'{w}x{h}'
        im.verify()
    boxes=meta['targets'];dpi=meta['density']
    narrow=[b for b in boxes if min(b[2]-b[0],b[3]-b[1])<48*dpi/160-1]
    revision='7' if n<2 else '8a' if n in [10,11,12,13,14,15,20,21,30,40,41,42,43] else '8'
    data.append(dict(name=p.name,lang=lang,title=caption,note=note,category=group(n),nr=n,version=revision,
       size=f"{w} × {h}",targets=len(boxes),below=len(narrow),font=meta['font'],dpi=dpi))
 with (qa/'screens.csv').open('w',encoding='utf-8-sig',newline='') as f:
    tab=csv.DictWriter(f,fieldnames=data[0].keys());tab.writeheader();tab.writerows(data)
def gallery(folder,links):
 categories=['Alle','Einrichtung','Profil & Konto','Dokumente','PDF & Stil','Aufgaben','Geräte','Vorher']
 content="""<!doctype html><html lang="de"><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>Handwriting · Android-Rundgang</title>
<style>
*{box-sizing:border-box}body{font:16px/1.53 system-ui;margin:auto;max-width:1450px;padding:24px;color:#192342;background:#f4f6fb}
h1{font-size:clamp(29px,4vw,48px);letter-spacing:-.05em;line-height:1.07;margin:.55em 0}header{max-width:860px}
a{color:#2645ad}p{margin:.5em 0 1em}small,.sub{color:#485674}header b{font-size:12px;letter-spacing:2px;color:#384ec0}
nav,.links{display:flex;flex-wrap:wrap;gap:8px;margin:1.25em 0}button,select{background:white;border:1px solid #d5daea;border-radius:20px;padding:10px 15px;font:inherit;color:inherit;cursor:pointer}
button[aria-pressed=true]{background:#243eae;color:white;border-color:#243eae}
main{display:grid;grid-template-columns:repeat(auto-fill,minmax(min(100%,255px),1fr));gap:18px}
article{background:white;border-radius:20px;padding:16px;box-shadow:0 2px 6px #223a5610}
article img{width:100%;height:390px;display:block;object-fit:contain;background:#eef0f6;border-radius:12px}
h2{font-size:19px;line-height:1.25;margin:.6em 0}article p{font-size:14px;color:#425172}
dialog{background:#12192c;color:white;border:none;max-width:98vw;padding:16px;border-radius:18px}dialog img{max-height:76vh;max-width:85vw;display:block;margin:auto}dialog button{background:#283254}dialog::backdrop{background:#10182bdc}dialog div{display:flex;flex-wrap:wrap;align-items:center;justify-content:center;gap:8px;margin-top:8px}
#results{margin:12px 0;font-weight:600}.links a{margin-right:15px}button:hover,select:hover{border-color:#3959cf}
@media(max-width:500px){body{padding:14px}article img{height:470px}button,select{font-size:14px}}
</style>
<header><b>HANDWRITING &nbsp; / &nbsp; ANDROID 1.0.0 · API 37</b><h1>Vom ersten Start zum eigenen Blatt</h1>
<p>Offline-Audit auf zwei isolierten Emulatoren. Tippe auf eine Aufnahme, um sie zu vergrößern. Die Pfeiltasten wechseln das Bild.</p>
<p class="sub">8 ist die finale Testversion. 8a bezeichnet den vorherigen Lauf desselben Versionscodes vor der letzten Korrektur doppelter Rechenergebnisse. Die beiden Aufnahmen von 7 dienen zum Vergleich. Android-Dialoge folgen der Systemsprache.</p></header>"""
 content+='<div class="links">'+''.join(f'<a href="{href}">{text}</a>' for text,href in links)+'</div>'
 content+='<nav>'+''.join('<button type="button" aria-pressed="'+str(i==0).lower()+'">'+s+'</button>' for i,s in enumerate(categories))+'<button type="button" aria-pressed="false">Vergleich</button><select aria-label="App-Sprache"><option value="">DE + EN</option><option>DE</option><option>EN</option></select></nav>'
 content+='<div id="results" aria-live="polite"></div><main></main><dialog><img alt=""><div><button id="prev" aria-label="Vorheriges Bild">←</button><span></span><button id="after" aria-label="Nächstes Bild">→</button><button id="exit">Schließen</button></div></dialog><script>const rows='+json.dumps(data,ensure_ascii=False)+';'
 content+="""const g=document.querySelector('main'),dlg=document.querySelector('dialog'),ls=document.querySelector('select'),bs=Array.from(document.querySelectorAll('nav button'));let view=[],pos=0,kind='Alle';
function display(i){pos=(i+view.length)%view.length;let r=view[pos];dlg.querySelector('img').src=r.name;dlg.querySelector('img').alt=r.title;dlg.querySelector('span').textContent=r.lang+' · '+r.title;if(!dlg.open)dlg.showModal()}
function draw(){view=rows.filter(r=>(!ls.value||r.lang===ls.value)&&(kind==='Alle'||r.category===kind));if(kind==='Vergleich'){ls.value='DE';view=[0,10,1,30].map(n=>rows.find(r=>r.nr===n&&r.lang==='DE'))}
document.querySelector('#results').textContent=view.length+' Aufnahmen';g.innerHTML=view.map((r,i)=>`<article><a href="${r.name}"><img loading="lazy" src="${r.name}" alt="${r.lang} · ${r.title}"></a><h2>${r.title}</h2><small>${r.lang} · Version ${r.version} · ${r.size}</small><p>${r.note}</p></article>`).join('');
g.querySelectorAll('a').forEach((a,i)=>a.onclick=e=>{e.preventDefault();display(i)})}
bs.forEach(b=>b.onclick=()=>{kind=b.textContent;bs.forEach(t=>t.setAttribute('aria-pressed',String(t===b)));draw()});ls.onchange=()=>{if(kind==='Vergleich')bs[0].click();else draw()};
document.querySelector('#exit').onclick=()=>dlg.close();document.querySelector('#prev').onclick=()=>display(pos-1);document.querySelector('#after').onclick=()=>display(pos+1);document.onkeydown=e=>{if(dlg.open&&e.key==='ArrowRight')display(pos+1);if(dlg.open&&e.key==='ArrowLeft')display(pos-1)};draw()</script></html>"""
 (folder/'index.html').write_text(content+'\n','utf8')
if __name__=='__main__':
 audit()
 gallery(src,[('Testbericht','../../reports/V06_VOLLSTAENDIG.md'),('Einzelbewertung','../../test-results/continuation/ux.csv'),('Messwerte','../../test-results/continuation/screens.csv'),('PDF-Export','../../test-results/continuation/Wasserkreislauf.pdf'),('Erkennungsvergleich','../../comparisons/continuation/Schriftvergleich.pdf')])
 target=pm.parent/'release/cloud-preview/Galerie';target.mkdir(parents=True,exist_ok=True)
 for p in src.glob('*.png'):shutil.copyfile(p,target/p.name)
 gallery(target,[('Testbericht','../TESTBERICHT.md'),('Einzelbewertung','../Pruefung/ux.csv'),('Anleitung','../INSTALLATION.md'),('PDF-Export','../Beispiele/Wasserkreislauf.pdf')])
 print(len(data),'captures',sum(x['targets'] for x in data),'controls',sum(x['below'] for x in data),'smaller visible bounds')
