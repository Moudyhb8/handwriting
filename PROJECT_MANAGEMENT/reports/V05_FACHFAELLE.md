# V5.1 · Zweisprachige Fachfälle

[Fortsetzung vom 30.12.2026](V03_V05_FORTSETZUNG.md) · 26 von 38 Referenzfällen sind jetzt im begrenzten lokalen Rechner gelöst. Die [deutsche](../comparisons/continuation/v35/subjects-de.pdf) und [englische Android-PDF](../comparisons/continuation/v35/subjects-en.pdf) enthalten je 13 überprüfte Lösungen und eine offene Diagrammaufgabe.

Stand 29.12.2026 · [38 Prüffälle als TSV](../verification/v05_subjects/catalog.tsv) · [Lokale Prüfung](../verification/v05_subjects/check.py)

Alle 19 zum Erstellungszeitpunkt noch offenen Richtungen haben je eine deutsche und eine englische Aufgabe. Jede Zeile enthält ID, Fach, Sprache, Aufgabenoperator, vollständige Frage, Sollwert, Einheit, Bewertungskriterien und gegebenenfalls den Dateinamen der Grafik. „–“ steht für keine Einheit bzw. kein Bild. Die Aufgaben sind synthetisch und enthalten keine personenbezogenen Daten.

| Karten | Abgedeckte Fälle |
|---|---|
| V05-030 bis V05-033 | Bestimmtes Integral, Steigung, Matrix mal Spaltenvektor, Skalarprodukt |
| V05-035 bis V05-040 | Ziehen aus einer Urne, Rechteckfläche, Geschwindigkeit, Atomzahl, Baumarten und Chronologie anhand erfundener Einträge |
| V05-041 bis V05-045 | Deutsche und englische Grammatik, Bildspeicher, Schleife in Pseudocode, geometrische Reihe |
| V05-047 | Ausgefüllte Kreise zählen, [DE](../verification/v05_subjects/circles-de.svg) und [EN](../verification/v05_subjects/circles-en.svg) |
| V05-050 | Balkenhöhen über eine Literachse ablesen, [DE](../verification/v05_subjects/water-de.svg) und [EN](../verification/v05_subjects/water-en.svg) |
| V05-051 und V05-052 | Mittelpunkt zweier Koordinaten und allgemeine Begründung zur Parität |

## Wiederholen

```powershell
python -B PROJECT_MANAGEMENT/verification/v05_subjects/check.py
```

Der lokale Lauf meldete `PASS 19 categories, 38 cases, DE + EN, 4 graphics and 11 negative checks`. Python ab 3.10 mit Standardbibliothek genügt. Die Prüfung gleicht die Fachnamen mit `tasks.json` ab und prüft je Sprache eindeutige IDs, Vollständigkeit, Aufgabenverben, Einheiten und Sollwerte. Beim Integral wird die Trapezfläche verwendet, bei der quadratischen Funktion eine symmetrische Differenz. Beides ist für diese konkreten Funktionen exakt. Der Bildtest zählt ausgefüllte Kreisobjekte im SVG. Der Diagrammtest vergleicht die Oberkanten der Balken mit den tatsächlich beschrifteten Achsenmarken. Elf absichtliche Fehler in Arbeitsspeicherkopien wurden abgewiesen.

**Grenzen** · Der Sprachnachweis umfasst Kennung und Aufgabenverb. Bei Grammatik werden vorgegebene Wörter geprüft, beim Beweis die algebraische Identität. Eine fachlich überzeugende Antwort, die Begründung zur Konvergenz und der allgemeine Beweis müssen bei der späteren Lösungsabnahme gesondert beurteilt werden. Die Prüfung verarbeitet keine Nutzerdateien und startet weder App noch Modell. OCR, tatsächliche Lösung, PDF-Satz und Bildverständnis dieser Fälle bleiben offen.
