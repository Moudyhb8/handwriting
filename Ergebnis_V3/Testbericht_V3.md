# Test 03 · Tatsächlicher Android-Vergleich

29. Dezember 2026 · Ein frischer Modellaufruf nach Freigabe und Budgetprüfung. Alle drei Teilaufgaben sind fachlich richtig. Die Tabelle ist vollständig. V3 verwendet weniger Aufforderungen, belegt auf dem Papier aber fünf Zeilen mehr. Der rechnerische Standardpreis der erfolgreichen Anfrage liegt 2,51 % über dem V2-Vergleichswert.

[Handschriftliche Lösung](Hausaufgaben_Loesung_V3.pdf) · [Android-Vorschau](Vorschau_V3.png) · [V2 und V3 nebeneinander](Vergleich_V2_V3.pdf) · [Sprachvergleich](Sprachvergleich.md) · [Kostenanalyse](Kostenanalyse.md) · [Messung](Messung_V3.json) · [Anonymisierte Prüfung](Auswertung_V3.json)

## Versuchsaufbau

- Die [Aufgabe aus Test 01](../HANDWRITING_Test_01/Eingabe/Aufgabe.pdf) blieb unverändert. Der Android-Test prüfte den Dateihash sowie die Zuordnung des gespeicherten Profils zum Ausgangsdokument und die Profilrevision. Die [V2-Vergleichsseite](../Ergebnis_V2/Loesung_Handschrift_V2.pdf) stammt aus dem damals gespeicherten Ergebnis.
- Das Profil aus der ursprünglichen Probe enthält 25 verschiedene Zeichen und 14 Wortformen. V3 verwendete Revision 2 und den Seed −4774148085197798867 aus dem Ausgangsdokument. Unterschiedliche Sätze führen trotz desselben Seeds zu anderen Positionen und Varianten. Die Schriftprobe wurde nicht erneut analysiert oder übertragen.
- [LiveAnswerTest](../android/app/src/androidTest/java/com/handscript/app/LiveAnswerTest.kt) lief auf Handwriting01 mit Android API 37 im primären Emulatorprofil, Android-Nutzer 0. Die Instrumentierung verwendete den echten Android-Import, den Cloud-Client, den lokalen Lösungsabgleich und den PDF-Renderer. Der Versuch prüft diesen Codepfad. Eine eigenständige Bedienprüfung jedes Bildschirms war kein Bestandteil dieses Laufs.
- Android übermittelte nach der Freigabe den extrahierten Text und das Bild der einen Seite mit deutscher Sprachvorgabe. Die nutzerseitige Anfrage umfasste 180.029 Bytes. Die Standardauswahl war „Mit Lösungsweg“. Die [aktuelle Serveranweisung](../supabase/functions/ai-solve/prompt.ts) ermittelt fachliche Hinweise aus der Aufgabe. Die archivierten [deutschen](Systemprompt_DE.txt) und [englischen](Systemprompt_EN.txt) Promptdateien dokumentieren einen früheren Stand.

## Eingrenzung und Abschluss des Tests

Nach Prüfung des Budgets wurde die separate temporäre Funktion `ai-solve-v3-test` mit aktivierter JWT-Prüfung verwendet. Der [Zugangsschutz](../PROJECT_MANAGEMENT/verification/v03/gate.ts) band die Freigabe an das bestätigte Testkonto, den exakten Anfrageinhalt und ein Fenster von fünf Minuten. Bei der Vorprüfung mit `X-V3-Stage: check` war HTTP 418 das erwartete Signal. Dabei wurde kein Modell aufgerufen.

Erst die anschließende Modellphase löste genau eine echte Anfrage an GPT‑6 Luna aus. Ein lokaler Einmalmarker und die transaktionale SQL-Sperre für identische Anfragen sicherten den Versuch ab. Das zehnminütige SQL-Fenster war länger als die Freigabe der Testfunktion. In diesem Sonderpfad wurde der reguläre Header für Wiederholungskennungen entfernt. Das reguläre Produktivbudget und seine Limits blieben unverändert.

Der Android-Client erhielt HTTP 200 nach 7,648 Sekunden. Die Messung reicht vom Start des HTTP-Aufrufs im Interceptor bis zur Rückkehr der Antwort an diesen. PDF-Import, Export, spätere Dateikopie und visuelle Prüfung sind darin nicht enthalten. Die Messung ist keine isolierte Inferenzzeit. Die App prüfte, dass die Antwort eine andere Vorgangskennung als die V2-Grundlage trägt. Die private Antwort bleibt außerhalb des Ergebnisordners.

Nach erfolgreichem Android-Lauf wurde die temporäre Funktion entfernt. Die Prüfung per CLI bestätigte die Entfernung. Die regulären Funktionen `ai-solve` und `delete-account` waren vor und nach dem Test unverändert auf Version 1. Das Ergebnis belegt den befristeten Test des neuen Codes. Eine allgemeine Bereitstellung von V3 ist damit weiterhin offen.

## Fachliche Kontrolle

| Abschnitt | Beginn | Dauer | Ende |
|---|---:|---:|---:|
| Fußweg zur Haltestelle | 07:38 | 12 min | 07:50 |
| Warten auf den Bus | 07:50 | 6 min | 07:56 |
| Busfahrt | 07:56 | 24 min | 08:20 |
| Fußweg zur Schule | 08:20 | 8 min | 08:28 |

**Teil a.** Die vier Dauern ergeben 12 + 6 + 24 + 8 = 50 Minuten. Ausgehend von 07:38 Uhr ist 08:28 Uhr korrekt. Die vier Übergänge stimmen auch in der gerenderten Tabelle.

**Teil b.** 24 Minuten entsprechen 0,4 Stunden. 12 km geteilt durch 0,4 h ergeben 30 km/h. Die Gegenprobe 30 km/h × 0,4 h ergibt die vorgegebenen 12 km. Die App zeigt die Einheit sowohl in der Rechnung als auch im Antwortsatz.

**Teil c.** Die neun Minuten Verspätung verschieben die Ankunft auf 08:37 Uhr. Vor Unterrichtsbeginn um 08:35 Uhr waren ursprünglich sieben Minuten Reserve vorhanden. Neun Minuten Verzögerung abzüglich dieser Reserve ergeben zwei Minuten Verspätung. Der geforderte vollständige Antwortsatz steht auf der Seite.

Alle 13 automatischen Prüfindikatoren im [Messprotokoll](Auswertung_V3.json) sind positiv. Dazu gehören die Reihenfolge a bis c, der Seitenbezug, die Tabellenzeiten und Dauern, beide Ankunftszeiten und die Geschwindigkeit. Die unabhängige Rechnung oben und die Sichtprüfung ergänzen die formalen Textprüfungen.

## Sichtprüfung

Beide Android-PDFs wurden mit PyMuPDF bei 144 dpi gerendert und zusätzlich im [maßstabsgleichen Vergleich](Vergleich_V2_V3.pdf) sowie in vergrößerten Ausschnitten geprüft. Beide haben eine Seite mit 595 × 842 PDF-Punkten. Die vier Spalten, fünf Tabellenzeilen einschließlich Kopfzeile, alle Rechenwege und die Kennzeichnung „KI-Lernhilfe“ sind sichtbar. In der geprüften Ansicht sind keine Überschneidungen oder abgeschnittenen Tabellenwerte erkennbar. Die Tinte wirkt innerhalb der Wörter überwiegend gleichmäßig. Einige kleine e sind schwach ausgeprägt, das große Z in „Zeit“ ähnelt einer 2. Die Tabelle folgt den leicht unregelmäßigen Linien der Handschrift.

Die V3-Vorschau entstand im Android-Renderer aus demselben vorbereiteten Blatt wie der PDF-Export. Die Vorschau misst 1.190 × 1.683 Pixel, das unabhängige PDF-Raster 1.190 × 1.684 Pixel. Auf der gemeinsamen Fläche wurden ohne Verschiebung oder Skalierung Pixel mit Grauwert unter 145 verglichen. Die Übereinstimmung der dunklen Flächen nach dem Dice-Maß beträgt 97,8 %. Die Rasterung unterscheidet sich im Kantendetail. Positionen von Tabelle, Ergebnissen und Zeilenumbrüchen stimmen in der Ansicht überein.

Die Aufgabe passt trotz der zusätzlichen Zeilen auf eine Seite. Besonders bei b würde die allgemeine Formel vor dem Einsetzen den Weg verständlicher machen. Die Wiederholung der Formel nach dem Zahlenwert kostet Platz. Dieser Befund beschreibt ein einzelnes deutsches Arbeitsblatt und ein Profil. Eine Aussage zur allgemeinen Qualität anderer Fächer, Sprachen und Schriftstile erfordert weitere Prüfungen.

## Frühere lokale Prüfungen

- 16 isolierte Tests des Edge-Handlers mit simuliertem Anbieter, bestätigtem Testnutzer und simulierten Reservierungs-RPCs. Sie prüfen den tatsächlich gebauten Request, fachabhängige Anweisungen, Antwortnormalisierung und genau einen Provider-Aufruf pro Fall. Fälle umfassen DE/EN-Mathematik, Physik, Vorzeichen, Uhrzeiten, Bruch, Prozent, SQL mit Semikolons und Einrückung, Fakten, Begründung, Beweis, Vergleich, Tabelle und mehrere Teile.
- Debug-APK und Instrumentierungs-APK mit HW_LUNA=true gebaut. 203 JVM-Tests bestanden. Neue Tests prüfen u. a. Ergebniswiederholungen, vollständige Antwortsätze, Unicode-Minus und Erhalt von SQL.
- Drei Android-Tests auf Handwriting01, API 37, bestanden. Der V3-Vorlauf prüfte die aktuelle Anmeldung, Dateiprüfsumme, PDF-Import und die Übereinstimmung von Profil und Revision. Der V2-Regressionstest prüfte Strichkonturen nach erneutem Laden, Neumischen und Tabellensatz. Ein weiterer Test prüfte den Formelsatz auf Android.
- Tatsächliche V2-Nutzung per Leseabfrage in ai_runs verifiziert. Produktionslimits unverändert. In diesem früheren Vorlauf gab es keinen neuen kostenpflichtigen Aufruf.

[Technischer Nachweis und unabhängige Offline-Prüfung](../PROJECT_MANAGEMENT/reports/V03_ABNAHME.md)

## Neusatz mit derselben Modellantwort

Beim Lesen fiel auf, dass die Grundformel für die Geschwindigkeit hinter der Rechnung stand. SolutionSheet setzt eine einfache symbolische Regel jetzt vor den Schritt mit demselben Formelzeichen und Operator, sobald dort Zahlen eingesetzt werden. Ein Regressionstest prüft die Reihenfolge und schützt Formeln mit anderen Variablen. Der Testmodus replay hat die gespeicherte Antwort wiederverwendet. Sie blieb bytegleich, ohne Netzwerkzugriff oder zweite Modellanfrage. Die neue einseitige Ausgabe wurde in PyMuPDF geöffnet. Die vier Tabellenzeilen und die Ergebnisse sind vollständig, die Regel steht vor dem Einsetzen.

[Neusatz als PDF](Hausaufgaben_Loesung_V3_Neusatz.pdf) · [Android-Vorschau](Vorschau_Neusatz.png). Die frühere Vergleichsdatei und die Zeitmessung beziehen sich auf die unveränderte Erstfassung des Live-Laufs.

[Direkter Vergleich mit dem korrigierten Export](Vergleich_V2_V3_Neusatz.pdf) · [Bildansicht](Vergleich_V2_V3_Neusatz.png). Die Funktion paired_pdf aus PROJECT_MANAGEMENT/verification/v03/evaluate.py platziert beide PDF-Seiten in Originalgröße. In der gerenderten Gegenüberstellung steht rechts bei b) die Regel v = s/t oberhalb der Rechnung mit den Zahlen. Die Tabelle hat auf beiden Seiten vier Datenzeilen. V3 erklärt mehr Schritte und lässt unten weniger Platz frei.
