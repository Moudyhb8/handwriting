"""Qualitative findings paired with real per-screen Android measurements."""
from pathlib import Path
import csv,json
from PIL import Image,ImageStat
pm=Path(__file__).resolve().parents[2]
qa=pm/'test-results/continuation'
gallery=pm/'screenshots/FULL_APP_AUDIT'
steps={0:'0 · Übersicht',1:'1 · lokal rechnen',2:'0 · Erststart',3:'1 · als Gast starten',4:'1 · weiter',5:'1 · PDF erstellen',6:'1 · Vorlage',7:'1 · Mathematik',8:'1 · Dateidialog',10:'0 · Start',11:'1 · Profil',12:'1 · Datenschutz',13:'1 · Online-Konto',14:'1 · Konto erstellen',15:'1 · Passwort vergessen',16:'1 · Vorlage auswählen',17:'1 · bestätigen',18:'1 · Details',19:'1 · Profilmenü',20:'1 · Dokumente',21:'1 · Beispiel',22:'0 · externe Übergabe',23:'0 · externe Übergabe',24:'1 · weitere Vorlage auswählen',25:'1 · Profil bestätigen',26:'1 · Speichern',27:'1 · Systemdialog bestätigen',28:'1 · Details',29:'1 · Folgeseite',30:'1 · lokal rechnen',31:'1 · Teilen',32:'1 · Sortieren',33:'1 · Menü',34:'1 · Umbenennen',35:'1 · Kopie',36:'1 · Löschen',37:'1 · Suchfeld plus Texteingabe',38:'1 · defekte Datei auswählen',39:'2 · neues Papier und fertig',40:'1 · Dokument öffnen',41:'1 · Stil ändern',42:'1 · scrollen',43:'1 · System-Zurück',44:'1 · Blatt auswählen',45:'1 · Korrektur öffnen',46:'1 · Vorschau öffnen',47:'1 · Notiz auswählen',48:'1 · Ausschnitt öffnen',49:'1 · Einzelzeichen öffnen',50:'1 · Bilder auswählen',51:'1 · Foto aufnehmen',52:'1 · eine Seite entfernen',53:'1 · anpassen',54:'3 · zwei Bilder und bestätigen',55:'1 · Blatt einlesen',56:'1 · Anmeldung versuchen',57:'1 · Dokument öffnen',58:'1 · Handschrift',59:'3 · Papier, Farbe, fertig',75:'2 · Aufnahme und bestätigen',76:'1 · Blatt einlesen',77:'0 · Start mit TalkBack',78:'1 · Profil öffnen',79:'3 · Tab'}
for i in [60,61,62,66,67,70]:steps[i]='0 · Ansicht nach Konfigurationswechsel'
for i in [63,68,69,71]:steps[i]='1 · Dokumente'
for i in [64,72]:steps[i]='1 · Beispiel'
for i in [65,73]:steps[i]='1 · Dokument öffnen'
steps[74]='1 · scrollen'
guide={'Vorher':'Alte Fassung, längere Erklärung bereits auf der Übersicht.','Einrichtung':'Kontrolle vor Übernahme. Große Beispielansicht erleichtert die Zuordnung, Miniaturen nur zur Orientierung.','Dokumente':'Titel und Zeit strukturieren die Liste. Seltene Befehle erfordern den Menüschritt.','PDF & Stil':'Das Blatt dominiert. Der feste untere Bereich hält die Hauptaktion erreichbar, verkleinert aber die Lesefläche.','Aufgaben':'Schritte getrennt nach Auswahl, Prüfung und Ergebnis. Die Beispielzeilen benötigen Platz.','Profil & Konto':'Kontofunktionen vom lokalen Profil getrennt. Lange Hinweise benötigen Scrollen.','Geräte':'Gleiche Reihenfolge der Kernaktionen in den Gerätevarianten. Platzbedarf hängt von der Schriftgröße ab.'}
errors={22:'Abhilfe durch erneute Auswahl.',38:'Sammelmeldung für fehlerhafte PDF bleibt technisch.',55:'Konkrete OCR-Warnung zu Vorzeichen und Einheiten.',56:'Dienst nicht erreichbar. Die App empfiehlt die Verbindung zu prüfen.',59:'Seiten und Handlung genannt, rote Markierung zusätzlich zum Text.',76:'Leeres Kamerabild als negativer Fall.'}
with (qa/'screens.csv').open(encoding='utf-8-sig') as f: rows=list(csv.DictReader(f))
with (qa/'ux.csv').open('w',encoding='utf-8-sig',newline='') as f:
 w=csv.writer(f,delimiter=';')
 w.writerow(['Datei','Version','Sprache','Bildschirm','Einfachheit und Führung','Schritte ab jeweiligem Ausgangspunkt','Hierarchie und Konsistenz','Raum und Schrift','Farben','Abstand und Berührung','Fehlermeldung'])
 for x in rows:
    p=gallery/x['name'];m=json.loads((qa/(p.stem+'.json')).read_text('utf8'));n=int(x['nr'])
    sys=n in (8,26,31,50,51)
    label=steps[n] if n!=25 or x['lang']=='DE' else '1 · PDF auswählen'
    line='Systemdialog, separate Gestaltung.' if sys else guide[x['category']]
    with Image.open(p) as im:
        gray=im.convert('L').resize((100,100))
        light=ImageStat.Stat(gray).median[0]
    palette=('Überwiegend hell' if light>=180 else 'Überwiegend dunkel' if light<=85 else 'Gemischte Flächen')+f' · Median {light}/255'
    space=f"{round(int(m['size'].split('x')[0])*160/int(x['dpi']))} dp breit · Schriftfaktor {m['font']}"
    if n in (66,67,69,74):space+=' · mehr Umbrüche'
    if n in (7,8,21,29,39,40,44,55,64,65,72,73):space+=' · Details teils nur vergrößert lesbar'
    touch='Android-Dialog' if sys else f"{x['below']} sichtbare Grenzen unter 48 dp, nach Scrollen nachprüfen" if int(x['below']) else 'Keine kleine sichtbare Grenze im Auszug' if int(x['targets']) else 'Kein messbares App-Ziel'
    w.writerow([p.name,x['version'],x['lang'],x['title'],x['note'],label,line,space,palette,touch,errors.get(n,'Kein gesonderter Fehlerfall')])
print(len(rows),'screen reviews')
