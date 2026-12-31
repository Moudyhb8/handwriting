# V3 und V5 · Android-Ausgaben und Fachprüfung

Stand 30.12.2026 · [Kompakte Lösung](../comparisons/continuation/v35/compact.pdf) · [Vergleich bei gleicher Größe](../comparisons/continuation/v35/Vergleich.pdf) · [Messwerte](../comparisons/continuation/v35/Messung.json) · [Prüfprotokoll je Karte](../verification/continuation/v35.json)

## V3 · Wieso fünf zusätzliche Zeilen entstanden

Die [echte Antwort vom 29.12.](V03_ABNAHME.md) liegt dem erneuten Android-Satz zugrunde. Das Testgerät Handwriting01 mit API 37 verwendete den bestehenden Cache und glich Profilkennung und Revision mit dem gespeicherten Dokument ab. Persönliche Probe von Test 01, Revision 2, Seed −4774148085197798867. Die Instrumentierung liest das Ausgangsblatt lokal ein und prüft die gespeicherte Lösung erneut mit HybridWorksheetSolver. Weder der ursprüngliche Einmallauf noch ein anderer Modellaufruf wurde wiederholt.

| Android-Ausgabe | Sichtbare Zeilen | Auffällig |
|---|---:|---|
| [V2](../../Ergebnis_V2/Loesung_Handschrift_V2.pdf) | 18 | Andere Antwort, ältere Satzlogik |
| [Erster V3-Export](../../Ergebnis_V3/Hausaufgaben_Loesung_V3.pdf) | 23 | Formel folgt auf Einsetzung, Dauer allein auf einer Zeile |
| [V3 nach Formelkorrektur](../../Ergebnis_V3/Hausaufgaben_Loesung_V3_Neusatz.pdf) | 23 | Formel richtig vor der Einsetzung, übriger Platzbedarf unverändert |
| [V3 kompakt](../comparisons/continuation/v35/compact.pdf) | 18 | Formel zuerst, Tabelle und Antwortsätze vollständig lesbar |

Die Zählung umfasst Text-, Formel- und Tabellenzeilen einschließlich der Kennzeichnung „KI-Lernhilfe“. Die Seitenzahl ist ausgenommen. Vier A4-Einzelseiten wurden bei 144 dpi gerendert. Das Prüfskript zählt die horizontalen Tintenbänder dieser vier Seiten und filtert die feinen Tabellenlinien heraus. Der [Vergleich](../comparisons/continuation/v35/Vergleich.pdf) enthält je eine Doppelseite mit den ersten drei Ständen links und der neuen Fassung rechts. Die Sichtprüfung bestätigt fünf eingesparte Zeilen bei gleicher Schriftgröße, rund 22 % der bisherigen V3-Zeilen.

- Bei **a** beginnen die vier Zeiten unmittelbar nach dem Aufgabenzeichen. Die Ankündigung und der Satz mit der bereits ausgerechneten Gesamtdauer entfallen. Die frei stehende Schlusszeile „50 min.“ verschwindet. Die Addition enthält weiterhin 12 + 6 + 24 + 8 = 50 Minuten. Die vier Tabellenzeilen schließen von 07:38 über 07:50, 07:56 und 08:20 bis 08:28 Uhr aneinander an.
- Bei **b** ersetzen die explizite Umrechnung und die vorangestellte Formel zwei erklärende Wiederholungen. 24/60 h ergeben 0,4 h. Auf v = s/t folgen 12 km geteilt durch 0,4 h und der korrekte Antwortsatz mit 30 km/h.
- Bei **c** entfällt die Aufforderung zum Vergleich direkt vor der Zeitdifferenz. Der erklärende Satz zu den neun Minuten und dem Fußweg bleibt stehen. 07:56 + 9 + 24 + 8 Minuten ergeben 08:37. Der Unterricht beginnt um 08:35. Der Antwortsatz nennt die Verspätung von zwei Minuten.

Die [Satzlogik](../../android/app/src/main/java/com/handscript/app/ai/local/SolutionSheet.kt) und [Regeln](../../android/app/src/main/java/com/handscript/app/ai/local/CompactWorking.kt) prüfen jeweils die passende Gleichung und den Aufgabentyp. Eine abweichende Zeit, eine verlangte Begründung oder eine offene Unsicherheit verhindert die entsprechende Kürzung. Die Originaldaten der Lösung bleiben erhalten. Die Formelkorrektur aus dem letzten Durchgang bleibt aktiv. Kein Ausdruck wird durch Verkleinern der ganzen Seite eingepasst. Bei b erscheint die Geschwindigkeit auch im Satz, bei c steht die Verspätung zusätzlich als vollständige Aussage. Die Wiederholung macht dort die Bedeutung der Zahlen klar.

### Sprache und Nachweise

Die [Textprüfung](../../android/app/src/main/java/com/handscript/app/ai/local/AnswerReview.kt) erkennt die zwölf expliziten Operatoren auf Deutsch und Englisch und beachtet mehrere Arbeitsaufträge sowie direkte Zitate. Sie markiert fehlende Begründungen, wortgleiche Fragen, lange Sätze, überflüssige Übergänge, Zusammenfassungen und Auszeichnung zur Prüfung. SQL, Formeln und mehrzeilige Antworten bleiben unverändert. Sichtbare Klassenangaben von 1 bis 13 beeinflussen den Hinweis bei langen Sätzen. Für Klasse 1 bis 4 liegt die lokale Schwelle bei 18 Wörtern, für 5 bis 7 bei 25, sonst bei 34. Das sind Heuristiken. Ob eine Erklärung zum tatsächlichen Bildungsniveau passt, bleibt fachlich zu beurteilen.

Für „Berechne“ liegt eine echte deutsche Antwort mit nachgerechneten Ergebnissen vor. Für die anderen Operatoren belegen die [24 zweisprachigen Handlerfälle](../../supabase/tests/language_v3.test.ts) den Transport zu einem simulierten Anbieter. Die [JVM-Tests](../../android/app/src/test/java/com/handscript/app/CompactAnswersTest.kt) prüfen zusätzlich die Operatorerkennung und die lokale Ausgabe. Die sprachliche Qualität eines frei generierten Essays, eines Vergleichs oder Beweises lässt sich damit nicht bestätigen.

V3 hatte im früheren Aufruf 936 Ausgabetokens gegenüber 943 bei V2, zugleich 3.002 statt 2.779 Eingabetokens und null gelesene Cachetokens. Diese Werte betreffen andere Modellantworten und Eingaben. Die Satzkorrektur wirkt erst nach Empfang der Antwort. Sie spart auf diesem Blatt fünf Zeilen und verändert die damalige Abrechnung um 0 USD. Eine Reduktion der künftigen Ausgabe-Tokens oder ein wirksamer Cachetreffer ist weiterhin offen. [Kostenrechnung](../../Ergebnis_V3/Kostenanalyse.md).

## V5 · Eingaben und Fachgrenzen

Der [bisherige Android-Nachweis](V05_EINGABE.md) umfasst die lokale Dateiübernahme, Scans mit OCR, Aufnahme über die virtuelle Kamera, Bildschirmgrafiken im Android Photo Picker, Galerie, zwei umsortierte Bilder, Mehrseitenverarbeitung sowie Android-Teilen mit und ohne nutzbare Lesefreigabe. Die neuen Versuche ergänzen diesen Befund durch zwei frisch erzeugte, wieder eingelesene Text-PDFs. Ein Widerspruch zwischen Text und OCR muss die betroffene Aufgabe mit Seitenbezug offen lassen und die nächste Seite weiterhin erlauben. Die reale Kamera eines physischen Geräts, beschädigte Diagramme beim Anbieter und die Abnahme auf weiterem Gerätematerial bleiben offen.

[Aufgaben DE](../comparisons/continuation/v35/subjects-de-input.pdf) · [Lösung DE](../comparisons/continuation/v35/subjects-de.pdf) · [Aufgaben EN](../comparisons/continuation/v35/subjects-en-input.pdf) · [Lösung EN](../comparisons/continuation/v35/subjects-en.pdf)

Die beiden Android-Tests übergeben dem Solver bewusst die entgegengesetzte Rückfallsprache. Die App erkennt die Blattsprache und löst je 13 von 14 Aufgaben. Bei Nr. 14 fehlt das ausdrücklich verlangte Diagramm. Die Nummer und die betroffene Originalseite bleiben sichtbar. Die neuen [Berechnungen](../../android/app/src/main/java/com/handscript/app/ai/local/SubjectCalculations.kt) ergänzen den [bestehenden Solver](../../android/app/src/main/java/com/handscript/app/ai/local/Calculations.kt). Vollständige Eingabemuster, kleine ganze Zahlen und unterstützte Einheiten sind Voraussetzung. Die App führt keinen importierten Programmcode aus.

| Aufgaben und Karten | Kontrollrechnung DE und EN | Umfang |
|---|---|---|
| 1 und 2 · V05-025, 027 | 3/8 + 1/8 = 4/8 = 1/2. 2 · 3 + 2 = 8 und 3 − 2 = 1 | Brüche und eindeutig lösbares lineares System mit zwei Variablen |
| 3 · V05-030 | 3 · (1 + 7)/2 = 12 und 3 · (2 + 14)/2 = 24 | Bestimmtes Integral einer affinen Funktion mit ganzzahligen Grenzen, Gegenprobe über Trapezfläche |
| 4 · V05-031 | 6 · 4 + 2 = 26 und 10 · 2 − 3 = 17 | Steigung einer quadratischen Funktion, Kontrolle per zentraler Differenz |
| 5 · V05-032 | Spalten (5, 11) und (−4, 14) | 2 × 2 mal Zweier-Spalte, gezeichnete Vektorklammern |
| 6 · V05-033 | 8 − 3 = 5 und −6 − 6 = −12 | Skalarprodukt zweier zweidimensionaler Vektoren |
| 7 · V05-035 | 3/8 und 4/10 = 2/5 | Einmalige gleichwahrscheinliche Ziehung aus zwei Gruppen |
| 8 · V05-036 | 7 · 4 = 28 cm² und 9 · 5 = 45 cm² | Rechteck mit identischer Längeneinheit |
| 9 · V05-037 | 180/30 = 6 m/s und 420/60 = 7 m/s | Mittlere Geschwindigkeit aus Metern und Sekunden |
| 10 · V05-043 | 16 · 12 · 3 = 576 Byte und 20 · 10 · 4 = 800 Bytes | Reine Nutzdaten ohne Dateiformat oder Metadaten |
| 11 · V05-044 | 2 + 3 + 5 + 7 = 17 und 4 + 1 + 8 + 2 = 15 | Spur einer fest abgegrenzten Summenschleife mit Startwert |
| 12 · V05-051 | (3, −1) und (−1, 3) | Mittelpunkt in zwei Dimensionen. Kein grafisches Koordinatensystem |
| 13 und 14 · V05-049, 050 | x = 1, 2, 3 ergibt y = 3, 5, 7. Bei 14 fehlen die Bilddaten | Lineare Wertetabelle und kontrollierte offene Aufgabe |

### Fachfälle außerhalb der beiden Textblätter

Der [Katalog](V05_FACHFAELLE.md) enthält 38 synthetische Eingaben. [SubjectCalculationsTest](../../android/app/src/test/java/com/handscript/app/SubjectCalculationsTest.kt) liest den Katalog im JVM-Test direkt. In 26 Fällen aus 13 Richtungen stimmen die Ergebnisse mit den Sollwerten überein. Zwölf Fälle aus sechs Richtungen bleiben erwartungsgemäß offen. Der zusätzliche Satz negativer Kontrollen umfasst fehlerhafte Vorzeichen, fehlende Werte, ungleiche Einheiten, widersprüchliche Paritätsbehauptungen, divergente Reihen und angehängte Programmanweisungen. Eine Schleife prüft zusätzlich 63 unabhängige Parameterpaare für quadratische Ableitungen.

- **V05-038, 045, 052** sind lokal in eng definierten Teilfällen geprüft. Die Anzahl der Sauerstoffatome ist zweimal die Zahl der CO₂-Moleküle. Bei der unendlichen geometrischen Reihe muss der positive Quotient kleiner als eins sein. 6/(1 − 1/4) = 8 und 10/(1 − 1/3) = 15. Beim Paritätsbeweis gilt allgemein n + (n + 2k + 1) = 2(n + k) + 1 für ganzzahliges n und k, analog 2(n + k) bei geradem Abstand. Die ausformulierten Antworten breiterer Themen und ihre Android-Abnahme stehen aus.
- **V05-039 bis 042** bleiben ohne fachliche KI-Abnahme. Lokale Berechnungsregeln beantworten keine freien biologischen, historischen oder sprachlichen Fragen. Für diese Richtungen stehen Sollwerte und Ausgabeproben zur Verfügung.
- **V05-047 und 050** bleiben für semantisches Bildverständnis offen. Die SVG-Referenzprüfung kontrolliert die Zahl ausgefüllter Kreise und den Höhenunterschied zweier Balken mit lesbarer Skala. Die App erfindet bei fehlendem Bild kein Ergebnis. Aus dieser Prüfung folgt keine automatische Bildinterpretation und kein Diagrammzeichner.

Alle genannten Funktionen arbeiten lokal mit festen Regeln und bekannten Daten. Der Abnahmeumfang der begrenzten Aufgabenarten umfasst jeweils die dokumentierten Eingabeformen, Rechenproben und Ausgaben. Komplexe allgemeine Fachfragen und freie Formulierungen müssen weiterhin an separat freigegebenen Beispielen geprüft werden.

### Sichtkontrolle und drei Sätze derselben Aufgaben

1. Die erste [deutsche](../comparisons/continuation/v35/first/subjects-de.pdf) und [englische Lösung](../comparisons/continuation/v35/first/subjects-en.pdf) benötigten je drei Seiten. Bei Aufgabe 1 stand vor und nach dem Gleichheitszeichen dieselbe Bruchsumme. Bei Aufgabe 5 stand der Ergebnisvektor allein am Anfang der Folgeseite.
2. In [Durchgang zwei DE](../comparisons/continuation/v35/second/subjects-de.pdf) und [EN](../comparisons/continuation/v35/second/subjects-en.pdf) steht die Addition der Brüche direkt neben 4/8, gefolgt von der Kürzung zu 1/2. Überflüssige Einsen und Klammern der Stammfunktion entfallen. Der Vektor gehört nun sichtbar zu seinen Zeilenprodukten. Die dritte Seite enthielt nur zwei Hinweise auf die unlesbare Abbildung.
3. Der aktuelle Android-Satz fasst die Pixelrechnung und die beiden Mittelpunktkoordinaten jeweils in einer Zeile zusammen. Aufgabe 14 nennt die Abbildung und die betroffene Quellseite in einem Hinweis. **Beide Lösungen benötigen zwei Seiten.** Auf Seite 1 stehen die Aufgaben 1 bis 5 vollständig. Auf Seite 2 bleiben die Brüche samt Vorzeichen und Einheiten lesbar, der Tabellenrahmen ist vollständig und die offene Aufgabe folgt unmittelbar darunter. Erste und letzte Eingabe sind pro Sprache bytegleich. Die Prüfung umfasst diese Umbrüche bei Seed 81427. Andere Seitenlängen können weiterhin zu einem Seitenwechsel innerhalb eines Rechenwegs führen.

### V5.2 · Ausgabe der drei Antwortmodi

| Modus | Deutsch | Englisch |
|---|---|---|
| Nur Ergebnis | [Ergebnis](../comparisons/continuation/v35/mock-de-result.pdf) | [Result only](../comparisons/continuation/v35/mock-en-result.pdf) |
| Mit Lösungsweg | [Rechnung](../comparisons/continuation/v35/mock-de-working.pdf) | [Show working](../comparisons/continuation/v35/mock-en-working.pdf) |
| Ausführlich erklärt | [Erklärung](../comparisons/continuation/v35/mock-de-detailed.pdf) | [Explain in detail](../comparisons/continuation/v35/mock-en-detailed.pdf) |

**Diese sechs Modellantworten sind simuliert.** Die PDFs stammen aus dem Android-Renderer. Jede Sprache verwendet in allen drei Modi denselben synthetischen Datensatz mit neun Aufgaben. [RemoteAiSolver](../../android/app/src/main/java/com/handscript/app/ai/remote/RemoteAiSolver.kt) setzt den Modus anhand der lokalen Auswahl. [SolutionDocument](../../android/app/src/main/java/com/handscript/app/ai/model/SolutionDocument.kt) speichert die Wahl und behandelt frühere Dateien als „Mit Lösungsweg“.

Beim Ergebnismodus zeigen die ersten beiden Aufgaben nur 12 bzw. 0,5 h oder 0.5 h. Die Aufgabe zum Quadrat behält in allen Modi die ausdrücklich verlangte Begründung und die Rechnung über vier gleich lange Seiten. Der Standardmodus zeigt die Umrechnung, die ausführliche Fassung zusätzlich die Erklärung. Die App fügt keine eigene fachliche Begründung hinzu. Bei komplexen oder nicht rein numerischen Antworten können Zwischenschritte des Anbieters auch im Ergebnismodus erhalten bleiben. Das zeigen die Baumarten und der Vergleich der Jahreszahlen. In allen Varianten bleiben „singen“, „fährt“, „green“ und „small“ in der jeweiligen Originalsprache. Die letzten beiden Aufgaben benennen ein fehlendes Bild bzw. die unleserliche Skala. Die hinzugefügten Modi benötigen eine kompatible Edge Function und eine gesondert freigegebene echte Abnahme.

Bei der [ersten Simulation](../comparisons/continuation/v35/first/mock-de-working.pdf) stand unter der Klartextrechnung „4 + 8 = 12“ eine weitere 12. Der bisherige Abgleich erkannte nur Gleichungen aus dem Formelfeld. Jetzt prüft der Satz auch reine Zahlenrechnungen mit genau passendem Ergebnis. Abweichende Einheiten und Zuweisungen wie „score = 12“ bleiben erhalten. Die erneute Sichtprüfung aller sechs PDFs und die Regressionstests bestätigen das Entfernen der Doppelung.

### Reproduzierbare Kontrolle

Die [zentrale JVM-Prüfung](../test-results/continuation/acceptance-final.txt) ergab laut lokalen JUnit-XML-Dateien 280 Debug- und 271 Release-Fälle ohne Fehler oder ausgelassene Tests. Darin enthalten sind sieben CompactAnswersTest- und neun SubjectCalculationsTest-Fälle je Variante. Die drei Android-Instrumentierungen [gespeicherte Antwort](../test-results/continuation/v35-replay.txt), [Fachblätter](../test-results/continuation/v35-subjects.txt) und [Modi](../test-results/continuation/v35-modes.txt) bestanden. 50 von 50 Deno-Tests mit simulierten Anbietern bestanden. Die Katalogprüfung bestätigte 38 Einträge, vier Bildquellen und elf negative Kontrollen. Die [PDF-Messung](../comparisons/continuation/v35/Messung.json) ergab bei allen neun aktuellen ersten Vorschauseiten in beiden Prüfrichtungen einen Anteil von 1,000000 innerhalb der unten angegebenen Toleranz. Der Vergleich wurde nach dem Speichern erneut ausgeführt und bestand. Alle Seiten der neuen Lösungs-PDFs wurden zusätzlich visuell kontrolliert.

Von den 57 anfänglichen TESTING-Karten in V3 und V5 sind 15 im dokumentierten Umfang nachgewiesen. Das betrifft V03-003, 004, 013, 023 sowie V05-030 bis 033, 035 bis 037, 043, 044, 051 und 055. 42 Karten bleiben in TESTING. Für alle 57 enthält das [Protokoll](../verification/continuation/v35.json) den individuellen Nachweis, die Einschränkung und die nächste Prüfung. Die nächste kostenfreie Kontrolle ist der lokale PDF-Prüfer nach jeder Satzänderung. Weitere echte Modellversuche erfordern eine separate Freigabe.

Die [Android-Instrumentierung](../../android/app/src/androidTest/java/com/handscript/app/ContinuationWorksheetTest.kt) ist nur bei expliziter Moduswahl aktiv. Die optionalen Läufe auf Handwriting01 verwenden die private Testkopie im vorhandenen Nutzerprofil. Für das erneute Rendern der echten Antwort müssen die bereits gespeicherten Testdateien vorliegen. Eine Ersatzantwort wird dann nie erzeugt. Befehlsargumente für den zentralen Android-Runner sind `-e v35 replay -e class com.handscript.app.ContinuationWorksheetTest#renderSaved`, `-e v35 subjects -e class com.handscript.app.ContinuationWorksheetTest#renderSubjects` und `-e v35 modes -e class com.handscript.app.ContinuationWorksheetTest#renderModes`. Alle drei Wege erzeugen ihre Dateien unter `cache/v35-review`. Für die öffentliche Weitergabe der persönlichen Schriftprobe gibt es keine Freigabe. Die Ergebnisse verbleiben lokal.

Die folgenden Kontrollen laufen im Projektverzeichnis ohne Gerät oder neuen Modellaufruf.

```powershell
python -B PROJECT_MANAGEMENT/verification/v05_subjects/check.py
python -B PROJECT_MANAGEMENT/verification/continuation/v35_review.py
deno test --cached-only --no-lock supabase/tests/language_v3.test.ts supabase/tests/v3.test.ts supabase/tests/maths_v5.test.ts
```

Der [PDF-Prüfer](../verification/continuation/v35_review.py) nutzt PyMuPDF und NumPy. Er öffnet alle archivierten Lösungen, prüft leere Seiten und dunkle Randpixel und vergleicht die ersten Vorschauseiten mit der jeweils exportierten PDF. Als dunkel gilt hier ein Grauwert unter 145 von 255. Die Messung toleriert je zwei Rasterpunkte in x- und y-Richtung bei 144 dpi. Eine hohe Übereinstimmung belegt die Position der Striche auf den geprüften ersten Seiten. Sie misst weder die Echtheit der Handschrift noch pixelgenau identische Kantenglättung. Mit `--write` erneuert das Skript ausschließlich die Messdatei und die Gegenüberstellung. Die Android-PDFs bleiben dabei unverändert.

