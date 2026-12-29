# Lokaler Abgleich bekannter Formen

Die 86 manuell beschrifteten Rechtecke aus der vorhandenen zweitseitigen Notizprobe im V3-Test dienen als Kontrolle. Der Test lief in der Android-Debugvariante auf Handwriting01, API 37, als separater Nutzer im Flugmodus. Die beiden temporären Dateien im privaten App-Cache wurden vor dem Test per SHA-256 abgeglichen und direkt danach entfernt. Kein Konto, keine KI-Anfrage und kein gespeichertes Testprofil.

## Methode

NoteRecognitionTest.heldOutCrops rendert die Seiten wie PersonalExportTest bei vierfacher Auflösung. Pro Durchgang bleiben der zu prüfende Ausschnitt und identische PNG-Masken aus dem Vergleichsprofil ausgeschlossen. Die anderen beschrifteten Formen werden über learn mit den üblichen Profilgrenzen eingelesen. Der Test vergleicht den lokalen Vorschlag von NoteMatch mit der hinterlegten Beschriftung. Die Zuordnung läuft für bereits zugeschnittene Formen. Sie misst weder die automatische Segmentierung noch die Qualität der Seiten-OCR.

| Vergleich | Richtig | Falsch | Kein Vorschlag |
|---|---:|---:|---:|
| [Feines Raster](recognition-before.txt) | 4 | 0 | 82 |
| Zusätzlich gröberes Raster bei ursprünglichen Grenzwerten | 6 | 0 | 80 |
| [Beide Raster und angepasste Toleranz](recognition.txt) | 11 | 0 | 75 |

Für 19 Formen fehlte eine andere Probe der gleichen Beschriftung. Von den 67 Fällen mit Referenz ergaben 11 einen richtigen Vorschlag. Die App bewertet die Verteilung der Tinte auf 24 × 12 und 8 × 6 Feldern. Ein größerer Mindestabstand zum zweitbesten Kandidaten schützt vor knappen Entscheidungen. Vorschläge bleiben manuell prüfbar.

Die Messergebnisse beziehen sich auf das Material, mit dem die Toleranzen gewählt wurden. Sie erlauben keine Aussage zur allgemeinen Fehlerquote. Der unabhängige Pilot mit neuen Schreibenden ist offen. Die Form einer unbekannten Schrift lässt sich mit dieser Methode allein nicht zuverlässig transkribieren.

## Wiederholung

1. Im isolierten Debug-Testnutzer die beiden Repository-Eingaben test_files/V3/Proben.tsv und test_files/test_1_schrift.pdf temporär als review-boxes.tsv und review-notes.pdf im privaten App-Cache bereitstellen.
2. Nur NoteRecognitionTest mit dem Instrumentierungsargument recognition=local ausführen. Ohne dieses Argument überspringt die Instrumentierung den Test.
3. Nur review-counts.txt und das Testergebnis für die Dokumentation übernehmen. Die drei temporären Cachedateien anschließend entfernen. Der Vergleich mit den früheren vier Treffern beruht auf dem gespeicherten Ausgangslauf.

### Gegenprobe mit widersprüchlicher Beschriftung

Bei identischer Tinte für a und b gab die erste Android-Prüfung fälschlich a zurück. Die unterschiedlichen optischen Maße der beiden Buchstaben hatten eine Variante schon vor dem Vergleich ausgeschlossen. NoteMatch merkt sich jetzt widersprüchlich beschriftete Dichtegitter vor der Größenprüfung. NotesTest.smallPenDisplacementRequiresAnUnambiguousMatch verlangt bei verschobenem Strich einen passenden Vorschlag und bei der Doppelbelegung einen leeren Vorschlag. Die Wiederholung der 86 Vergleiche nach dieser Korrektur ergab weiterhin elf richtige Vorschläge.

## Zweiter Vergleich am 29.12.2026

[NoteMatch.kt](../../android/app/src/main/java/com/handscript/app/document/sample/NoteMatch.kt) liest für die Geometrie die ursprünglichen PNG-Abmessungen aus dem Kopf der gespeicherten Maske. Alte Profile benötigen keine Migration. Zuvor konnten optische Breitenkorrekturen für den Druck auch die Auswahl der Vergleichszeichen verändern. Die lokale Erkennung gleicht die Richtung der geglätteten Dichtevektoren auf dem vorhandenen 24 × 12-Raster ab. Die Schriftmasken werden weder geglättet noch überschrieben. Das Verfahren gewichtet Abweichungen bei Seitenverhältnis und Tintenmenge. Es prüft jetzt auch, ob die vorgeschlagene Referenz selbst zu nah an einem anders beschrifteten Zeichen liegt. Bei Verwechslungsgefahr zwischen Zahlen und Buchstaben oder bei Groß- und Kleinschreibung gelten strengere Grenzen.

| Test auf denselben 86 Rechtecken | Richtige Einzelvorschläge | Falsche Einzelvorschläge | Keine eindeutige Empfehlung |
|---|---:|---:|---:|
| [Bisheriger Vergleich](recognition.txt) | 11 | 0 | 75 |
| Zwischenstand mit Formabstand | 22 | 2 | 62 |
| [Aktueller Android-Lauf](recognition-v2.txt) | 23 | 0 | 63 |
| Kontrolle mit nur einer Variante pro Beschriftung | 14 | 0 | 72 |

Die Zwischenfassung verwechselte e mit p und o mit 0. Die neue Regel vermeidet beide Fehlvorschläge auf diesem Blatt. Bei 37 der 63 übrigen Ausschnitte gibt die Oberfläche zwei Zeichen zur Auswahl. 30 dieser 37 Paare enthalten die richtige Form. Die sieben weiteren Paare sind unbrauchbar. 26 Ausschnitte bleiben ohne Vorschlag. Die Paare zählen ausdrücklich nicht als erkannte Zeichen. Der Nutzer kann die richtige Form eintippen und muss eine übernommene Empfehlung bestätigen. Zwei Compose-Tests prüfen die leere Vorauswahl und die explizite Auswahl.

In der zusätzlichen Gegenprobe wurden vor jedem Versuch alle Referenzen der jeweils gesuchten Beschriftung entfernt. Bei 8 von 86 Ausschnitten schlug der Vergleich dann eine andere vorhandene Beschriftung vor. Die Grenzwerte wurden auf dieser einen Probe entwickelt. Weder der Test mit 86 Ausschnitten noch die Gegenprobe ersetzt eine unabhängige Probe oder den vollständigen Ablauf vom unbearbeiteten PDF bis zur Zuordnung.

Erneut mit `python -B PROJECT_MANAGEMENT/verification/recognition.py --approved-test-01` ausgeführt. Der [Prüfer](../verification/recognition.py) vergleicht die beiden Eingabedateien byteweise, erhebt Summen und entfernt die eigenen temporären Dateien im privaten Cache von Handwriting01 Nutzer 10. Das bestätigte Profil von Nutzer 0 bleibt unverändert.
