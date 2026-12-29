# RC2 · Lokales Pilotformular

**Vorbereitet, kein echter Pilot.** Es gibt laut Projektinhaber noch keine Testgruppe. Niemand wurde eingeladen. Es liegen keine erhobenen Bewertungen vor. Der technische Test erteilt keine Freigabe für Kontakte, Cloud-Tests, Kosten oder eine Verteilung der App.

## Formular verwenden

[Einzelne HTML-Datei](../release/pilot/formular.html) · [Testleitfaden](../release/pilot/PILOT.md) · [Deutsch](../release/pilot/DE.md) · [English](../release/pilot/EN.md)

1. Vor dem echten Einsatz Testversion, Testleitung, Information über die Teilnahme, Bedingungen für Datenverarbeitung und Rückzug, Abbruch, Speicherort und Löschfrist klären. Für die spätere Testgruppe einen lokalen Browser ohne Synchronisierung und einen geschützten Downloadordner außerhalb des Projekts verwenden.
2. Die Datei formular.html direkt im Browser öffnen. Sie enthält Markup, Gestaltung und Programmcode. Die Oberfläche folgt Deutsch oder Englisch und lässt sich umschalten. Die Sprache des getesteten App-Builds wird gesondert abgefragt.
3. Pro Person und Build eine Sitzung verwenden. Den lokal erzeugten Zufallscode für mögliche Rückfragen oder einen Rückzug aufbewahren. Die Testleitung nennt den Android-Versionscode. Nur nach freiwilliger Entscheidung fortfahren. Der lokale Teilnahmehaken wird nicht exportiert und ersetzt keine gesonderte Dokumentation einer erforderlichen Einwilligung.
4. Zehn Schritte können unabhängig als selbstständig, mit Hilfe, nicht geschafft, übersprungen oder unbekannt erfasst werden. Der optionale Onlinetest ist voreingestellt ausgeschaltet. Seine Freigabe im Formular vermerkt nur die Auswahl. Sie startet keine KI-Anfrage. Ein echter Onlinetest in der App benötigt eine getrennte Freigabe.
5. Die zehn Einschätzungen haben eine Skala von 1 bis 10 und können einzeln leer bleiben. Bewertungen der Erkennung und Lösungsqualität setzen voraus, dass die Probe bzw. Lösung tatsächlich vorlag. Die Zeit bis zur ersten PDF ist nur bei erfolgreichem Speichern verfügbar. Die Zeit bis zur Vorschau ist optional.
6. Einmal „CSV herunterladen“ wählen und die Datei HANDWRITING-Pilot.csv prüfen. Je Sitzung entsteht eine UTF-8-Datei mit Kopfzeile und genau einem Datensatz in den 26 Spalten der [Vorlage](../release/pilot/feedback.csv). Beim Überarbeiten bleibt der Code unverändert. Nur die abschließende Fassung verwenden. „Eingaben löschen“ entfernt die Eingaben aus der Ansicht und erzeugt einen neuen Code. Bereits heruntergeladene Kopien separat verwalten.

## English quick start

Open [formular.html](../release/pilot/formular.html) locally with JavaScript enabled. Choose English at the top if necessary. Read the [participant instructions](../release/pilot/EN.md). Record the build number supplied by the facilitator and the language tested in the app. Keep your random code for withdrawal. Continue only if participation is voluntary. Online testing is off by default and requires separate approval. Skip any step or rating. Download the final CSV once to the agreed protected folder, verify the download and clear this form before another participant starts. Clearing the form does not delete downloaded files.

## Lokale Auswertung

Die [Auswertung](../release/pilot/evaluate.py) akzeptiert eine Datei mit der gemeinsamen Kopfzeile und einem oder mehreren Datensätzen. Für mehrere Sitzungen derselben Version die Kopfzeile einmal übernehmen und die folgenden Datenzeilen unverändert zusammenführen. Keine automatische Zahlenumwandlung im Tabellenprogramm vornehmen, damit führende Nullen im Code erhalten bleiben. Doppelte Codes oder gemischte Versionen werden abgelehnt. Die [Vorlage](../release/pilot/feedback.csv) im Repository bleibt leer.

```powershell
python -B PROJECT_MANAGEMENT/release/pilot/evaluate.py $GeschuetzteCsv
```

Der Code ist ein Pseudonym. Das Formular verlangt keine Namen, Adressen, freien Kommentare, hochgeladenen Dateien oder Kontozugänge. Es führt weder eine dauerhafte Browserablage noch einen Versand aus. Sichtschutz, Downloadverzeichnis, Browserchronik, lokale Kopien und Löschung bleiben Aufgaben der Testleitung.

## Technische Prüfung

```powershell
python -B PROJECT_MANAGEMENT/release/pilot/check_form.py
python -B PROJECT_MANAGEMENT/release/pilot/test_evaluate.py -v
python -B PROJECT_MANAGEMENT/release/pilot/evaluate.py
```

- [Browsertest](../release/pilot/check_form.py) mit Python, Playwright und lokalem Edge. Sechs frische Offline-Kontexte mit Deutsch und Englisch auf 320, 768 und 1440 Pixel Breite, darunter helles und dunkles Farbschema. Keine unerwarteten Ressourcenanfragen, JavaScript-Fehler oder horizontalen Überläufe. Der deutsche Einstieg wurde zusätzlich bei 390 Pixeln visuell angesehen.
- Zwölf synthetische Downloads einschließlich Korrekturen und Rücknahme der Cloud-Auswahl wurden im temporären Verzeichnis gelesen und danach entfernt. Die Kopfzeile passte exakt. evaluate.summarize akzeptierte jede Datei einzeln. Sprachwechsel, Werte 1 und 10, Löschung einer Bewertung, gesperrte Folgefelder, ungültige Zeiten, Rückwärtsnavigation und Zurücksetzen wurden geprüft.
- Neun vorhandene [Auswertungstests](../release/pilot/test_evaluate.py) bestanden erneut. Die unveränderte Standardvorlage ergab null Personen. Die Testdaten sind keine Nutzerreaktionen. Eine Abnahme auf dem späteren Pilotgerät mit dessen Browser und Downloadverwaltung sowie echte Rückmeldungen bleiben offen.
