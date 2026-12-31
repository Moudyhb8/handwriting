# Pilot · Lokale Prüfung / Local checks

30.12.2026 · Technische Vorbereitung mit synthetischen Eingaben. **0 Personen, 0 echte Bewertungen.** Pilotfreigabe, Einladung und echte Datenerhebung stehen aus. [Freigabehinweise / Approval requirements](START.md).

Synthetic test data only. **Zero participants and zero real ratings.** This package is for preparation. No invitations, real participation or distribution have been approved.

## Aus dem Pilotordner / From this folder

```powershell
python -B test_evaluate.py -v
python -B evaluate.py
python -B check_form.py
```

Die ersten beiden Befehle verwenden Python 3.11 oder neuer ohne Zusatzpakete. Die Browserprüfung erfordert lokal installiertes Playwright mit Edge oder Chromium. Sie läuft in Offline-Kontexten. Das [Formular](formular.html) selbst benötigt nur einen lokalen Browser mit JavaScript. Das Auswertungsskript akzeptiert als optionales Argument den Pfad zur geschützten UTF-8-CSV. Keine echten Antworten im Paket ablegen.

The first two commands use Python 3.11 or later with its standard library. The browser test requires a local installation of Playwright and Edge or Chromium and uses offline browser contexts. The [form](formular.html) itself needs only a local browser with JavaScript. The evaluator accepts an optional path to the protected UTF-8 CSV. Keep real records outside this package.

| Prüfung / Check | Befund / Result |
|---|---|
| CSV-Vorlage / Template | 26 Spalten, nur Kopfzeile / 26 columns, header only |
| Python | 9/9 bestanden / passed |
| Formulardownloads / Form downloads | 12 synthetische Dateien geprüft und im Test entfernt / 12 synthetic files validated and removed |
| Deutsch und Englisch / German and English | Je 320, 768 und 1440 Pixel / each at 320, 768 and 1440 pixels |
| Sitzungen / Sessions | 6/6 offline, hell und dunkel / light and dark |
| Beispiel-PDFs / Sample PDFs | Vier lokale Einzelseiten mit geprüftem Text / four local single pages with checked text |

Für jeden Schritt zählt die Quote selbstständiger Erfolge nur tatsächliche Versuche. Fehlende Werte und übersprungene Schritte werden getrennt gezählt. Bewertungen von 1 bis 10 und Zeiten enthalten jeweils den Median, die Anzahl gültiger Angaben und fehlende Werte. Der Versionscode bleibt ohne Teilnehmende leer. Unterschiedliche Builds werden getrennt ausgewertet.

For each step, the independent success rate includes only attempts. Skipped and missing responses are counted separately. Ratings from 1 to 10 and times are summarised with the median, valid count and missing count. The version code stays empty without participants. Evaluate different builds separately. The optional worksheet answers for the facilitator are 37 and 31.

[Anleitung DE](DE.md) · [Guide EN](EN.md) · [CSV](feedback.csv) · [Testleitung](PILOT.md)
