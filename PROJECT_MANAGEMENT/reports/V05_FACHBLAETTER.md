# Zusätzliche Offline-Aufgaben im Kontenbuild 10

| Sprache | Eingabe aus dem Test | Import | Lösung aus dem Android-Renderer | Text |
|---|---|---|---|---|
| DE | [Aufgaben](../comparisons/accounts/extras-de-input.pdf) | [Erkannt](../comparisons/accounts/extras-de-import.txt) | [PDF](../comparisons/accounts/extras-de.pdf) | [Satz](../comparisons/accounts/extras-de.txt) |
| EN | [Aufgaben](../comparisons/accounts/extras-en-input.pdf) | [Erkannt](../comparisons/accounts/extras-en-import.txt) | [PDF](../comparisons/accounts/extras-en.pdf) | [Satz](../comparisons/accounts/extras-en.txt) |

Der Instrumentierungstest `ContinuationWorksheetTest.renderExtendedSubjects` erzeugt markierbare Aufgaben-PDFs. PdfInput liest den Text mit Positionen. LocalWorksheetSolver erhält als Rückfallsprache jeweils die andere Sprache. Die App rendert mit synthetischem Testprofil, geschätzten Formen und Seed 17341. Beide PDF-Dateien wurden zusätzlich mit PyMuPDF geöffnet und visuell geprüft. Der Durchlauf verwendet weder ein persönliches Profil noch eine externe Modellanfrage.

| Nr. | Prüfung | DE | EN |
|---|---|---|---|
| 1 | Zwei Sauerstoffatome je CO₂-Molekül | 8 × 2 = 16 | 9 × 2 = 18 |
| 2 | Geometrische Reihe. Ergebnis durch Einsetzen | 9 + 12/4 = 12 | 8 + 10/5 = 10 |
| 3 | Parität für ganzzahliges n | 2n + 9 ist ungerade | 2n + 4 ist gerade |
| 4 | Quotient 1, keine endliche Summe | offen mit Seite 1 | offen mit Seite 1 |
| 5 | Weiterverarbeitung nach offener Aufgabe | 31 + 18 = 49 | 42 + 19 = 61 |
| 6 | Zwei im Text genannte Gruppen, dritte Gruppe ausgeschlossen | 19 − 4 = 15 Vögel | 25 − 8 = 17 birds |
| 7 | Frühere Jahreszahl abziehen | 1914 + 13 = 1927 | 1938 + 12 = 1950 |
| 8 | Finites deutsches Verb | fahren | läuft |
| 9 | Attributives englisches Adjektiv | new | happy |

Bei der ersten Sichtprüfung fehlten die Nummern 8 und 9. Der bisherige Satz schrieb eine Nummer nur zusammen mit einem Zwischenschritt oder einer Tabelle. Der korrigierte Ausgabeweg versieht auch einzelne Ergebnisse mit einer Nummer. Der neue Test prüft die komplette Nummernfolge vor dem Rendern. Die Wiederholung zeigt alle Nummern und den Umlaut in „läuft“, keine abgeschnittenen Zeilen und keine Überlagerung.

## Grenzen

ReadingExercises prüft vollständige Aufgaben in wenigen Satzmustern. Bestand und Zuordnung müssen ausdrücklich im Text stehen. Für Jahresabstände werden genau zwei fiktive Einträge benötigt. Die Syntaxprüfung kennt einen kleinen Wortschatz und einfache Sätze mit Subjekt und Prädikat. Freie Antworten, historische Begründungen, allgemeine Fachanalysen und semantische Bildauswertung sind damit offen. Die Ausgabe für Quotient 1 enthält einen Prüfvermerk und keinen Divergenzbeweis.

Der [Fachkatalog](../verification/v05_subjects/catalog.tsv) umfasst 38 Aufgaben, davon 34 mit passender lokaler Antwort und vier Bild- bzw. Diagrammfälle mit Enthaltung. Unabhängige weitere Zahlen, Wortformen, abweichende Reihenfolgen, widersprüchliche Gruppen, mehrere Verben, unvollständige Jahreszahlen und angehängte Handlungsaufforderungen sind Gegenstand der JVM-Tests. Die alten Berichte und Beispielantworten bleiben erhalten.
