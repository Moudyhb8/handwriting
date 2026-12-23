# HANDWRITING · Lokaler Schriftversuch 4

[Ausgabe](../test_4_ki_prototyp.pdf) · [Vorher und nachher](Vergleich.png) · [Zusatzsatz](Zusatzsatz.pdf) · [Kontaktbogen](Kontaktbogen.pdf)

**Grundlage.** Die Datei `HANDWRITING_Testtext.pdf` lag nicht vor. Wie bei Version 3 diente die unveränderte [test_1_suppose.pdf](../test_1_suppose.pdf) als Text- und Layoutquelle. Die Schrift stammt aus den beiden Seiten mathematischer Notizen in [test_1_schrift.pdf](../test_1_schrift.pdf). Die Identität der schreibenden Person kann ich nicht bestätigen. Version 3 diente dem Vergleich. Das Experiment lief lokal ohne externe KI, Upload oder Änderung an der App.

**Vorgehen.** Ich habe die Stiftmitten ausgewählter Buchstaben am Kontaktbogen von Hand mit Stützpunkten beschrieben. Das Skript korrigiert ihren Verlauf vorsichtig anhand der dunklen Pixel quer zum Strich. Die Strichkonturen sind deckend, die Breite variiert mit dem lokalen Tintenprofil. Das erhält Merkmale wie den Querstrich des z, die Form des w und die kurzen i-Punkte. Es rekonstruiert keine gemessenen Stiftbewegungen. Die Zeilen und Zellen behalten ihre Grenzen. Innerhalb der Wörter beeinflussen Nachbarn, Rundungen und Satzzeichen die Abstände. Die Vorlage bleibt als unsichtbare, durchsuchbare Textebene erhalten.

**Ergänzungen.** 442 von 480 sichtbaren Zeichen sind nach Proben gezeichnet. 38 Stellen sind ganz oder teilweise ergänzt. Die frei konstruierten Formen sind B, D, E, G, H, I, L, M, U, V, W, Z, ß, 9, das Fragezeichen und beide Anführungszeichen. Ä, Ü und ü erhalten ergänzte Punkte. Das W folgt der Bewegung des kleinen w, die 9 kombiniert die Rundung einer 0 mit einem Abstrich. Die 1 stammt aus dem großen Zahleneintrag oben auf Seite 1. Das [Zeichenprotokoll](test_4_ki_prototyp.tsv) verweist auf die Nummern im Kontaktbogen. Ein Strich in der Spalte `probe` kennzeichnet frei gezeichnete Formen.

**Prüfung.** 94 Wörter bzw. Zahlengruppen, 480 Zeichen ohne Leerraum, 472 sichtbare Formen einschließlich acht Buchstabenpaaren, alle acht Tabellenzellen, sieben Grafikelemente und die Uhrzeiten 19:30, 20:00 und 20:15 stimmen mit der Eingabe überein. Kein Überschneiden der geprüften Bereiche. Die wiederholte Ausführung lieferte eine bytegleiche PDF.

| Stelle in der Frage | Breite V3 / V4 in pt | Mittlere Deckkraft V3 / V4 |
|---|---:|---:|
| W in Wie | 1,004 / 0,698 | 98,2 / 98,8 % |
| i in Wie | 0,473 / 0,576 | 86,1 / 98,5 % |
| z in zwischen | 0,385 / 0,713 | 88,7 / 98,9 % |
| w in zwischen | 0,479 / 0,667 | 87,5 / 98,7 % |

Die [Messwerte](Striche.tsv) beschreiben die Darstellung. Der Breitenindikator ist die doppelte Fläche geteilt durch den Rasterumfang bei 50 % Deckkraft. Die Alpha-Mittelwerte berücksichtigen Pixel über 50 % Deckkraft. Version 3 wurde an ihren eingebetteten Masken gemessen, Version 4 an 24-fach gerasterten Konturen mit Kantenglättung. Die Werte hängen auch von der Auflösung und Buchstabenform ab.

## Reproduktion

Vom Repository-Stamm aus `python test_files/KI4/prototyp.py` ausführen. Getestet mit Python 3.13.4, NumPy 2.5.5 und PyMuPDF 2.2. Das Skript liest zusätzlich `V3/Proben.tsv`, `V3/Export.tsv` und `test_3_ausgabe.pdf` unter `test_files`. Es ist auf diese lokale Testseite und diesen Zeichenvorrat zugeschnitten. Der Zufallsstartwert ist 35.
