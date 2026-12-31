# Handwriting · Website

[Deutsch](index.html) und [English](en.html) lassen sich im Projekt direkt im Browser öffnen. Für die portable Fassung [HANDWRITING-Website-15.zip](../../../HANDWRITING-Website-15.zip) vollständig entpacken und die enthaltene `index.html` öffnen. Die Website läuft selbstständig im Browser. Ab Version 15 braucht die App für alle Funktionen einschließlich PDF-Erstellung eine Anmeldung mit bestätigtem Konto. Beim Start prüft sie die Sitzung online. Dokumente und Schriftprofile bleiben bei der Anmeldung auf dem Gerät.

## Vorschau und Beispiele

- Auf der Startseite wechselt der Schalter zwischen getipptem Text und einer illustrierten Beispielnotiz. „Webdemo öffnen“ startet die separate Textdemo mit drei Tintenfarben, drei Papierarten und PNG-Export. Die Demo nutzt [Caveat](../../../android/app/src/main/assets/fonts/OFL-Caveat.txt). Eigene Schriftproben und die PDF-Erstellung gehören zur App.
- Der Schieberegler vergleicht die erste Seite der [Vorlage](../../../release/cloud-preview/Beispiele/Eingaben/A-Wasser.pdf) mit der [Android-Ausgabe von Version 13](../../../release/writing-13/Wasserkreislauf.pdf). Die Vorschauen `original.png` und `output.png` sind vollständige Renderings der jeweiligen ersten Seite mit PyMuPDF und Faktor 2. Die beiden deutschsprachigen PDFs mit synthetischen Testdaten sind vollständig verlinkt.
- Die Galerie zeigt pro Sprache fünf echte Bildschirmaufnahmen der [Android-Vorschau 8](../../screenshots/FULL_APP_AUDIT/index.html). Die Seite kennzeichnet diese als frühere App-Ansichten. Die früheren Website-Aufnahmen und das [Archiv von Version 13](../../../HANDWRITING-Website.zip) bleiben als historische Belege erhalten.
- Die Texte zu Hilfe, Datenschutz, Nutzungsbedingungen, Kontolöschung und Datensicherheit sind lokale Entwürfe. Der Supportkontakt, Betreiberangaben und die Freigabe zur Veröffentlichung stehen aus. Es gibt keinen Store-Download.

## Pflege und Prüfung

Die Texte und das HTML beider Sprachen werden in `build.py` gepflegt. Nach Änderungen dort zuerst die Seiten erzeugen. Das Paketwerkzeug kopiert nur die 36 einzeln aufgeführten Dateien, passt relative Pfade an und belässt externe Verweise der Rechtstexte als Quellennamen. Ein bestehendes Archiv wird nicht überschrieben.

```powershell
python PROJECT_MANAGEMENT/marketing/site/build.py
python PROJECT_MANAGEMENT/marketing/site/build.py --check
python PROJECT_MANAGEMENT/marketing/site/check.py
python PROJECT_MANAGEMENT/marketing/check_aso.py
python PROJECT_MANAGEMENT/marketing/check_brand.py
python PROJECT_MANAGEMENT/release/privacy/check_site.py
python PROJECT_MANAGEMENT/marketing/site/package_site.py Vorschau.zip
python PROJECT_MANAGEMENT/marketing/site/check.py --archive Vorschau.zip
```

Am 31.12.2026 bestanden die Arbeitskopie und das isoliert entpackte Archiv jeweils 24 Layoutprüfungen in Edge mit Python Playwright, je zwei Sprachen und Farbschemata bei 320, 390, 768, 900, 1024 und 1440 Pixeln. Geprüft wurden auch die lokale Schriftdatei, Textwechsel, Tinte, Papier, PNG-Download, Zurücksetzen, Vergleich per Tastatur, Galerie, sechs FAQ, zehn verlinkte Hilfeseiten und Sprachwechsel. Die Touch-Emulation prüfte zusätzlich die deutsche Mobilansicht. Keine externen Anfragen und keine Browserfehler. Ein Test auf physischen Mobilgeräten steht aus.

[Prüfprotokoll 15](../../test-results/Accounts_15/website-checks.txt) · [Desktop](../../test-results/Accounts_15/website/de-1440.png) · [Mobil](../../test-results/Accounts_15/website/de-390.png) · [Tablet im Dunkelmodus](../../test-results/Accounts_15/website/de-768.png) · [Desktop EN](../../test-results/Accounts_15/website/en-1440.png) · [Mobil EN](../../test-results/Accounts_15/website/en-390.png) · [Tablet EN](../../test-results/Accounts_15/website/en-768.png)

Für weitere Aufnahmen unterstützt `check.py` die Option `--screenshots` mit einem eigenen Zielordner. Die Prüfung mit `--archive` vergleicht zuerst sämtliche Einträge mit einer frischen lokalen Paketierung.
