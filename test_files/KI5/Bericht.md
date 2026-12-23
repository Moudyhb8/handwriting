# HANDWRITING · Schriftprofil und Android-Ausgabe 5

[Android-PDF](../test_5_ki_ausgabe.pdf) · [Vergleich 3 und 5](Vergleich.pdf) · [Scan und Zeichen](Formen.png) · [Schalter](Schalter.pdf) · [Zweiter Export](Zweite-Ausgabe.pdf)

[Profilimport](Import.png) · [Stilmenü](Stil.png) · [Pausierte Variation](Pause.png) · [Android-Vorschau](Vorschau.png)

## Was aus der Handschrift stammt

Die beiden Seiten [Mathematiknotizen](../test_1_schrift.pdf) sind ein Scan. In Codex habe ich anhand des [Kontaktbogens](../KI4/Kontaktbogen.pdf) und der [Ausschnitte](../V3/Proben.tsv) die Zuordnungen und Stiftmitten aus Versuch 4 geprüft und in ein wiederverwendbares [Profil](Notizen.json) übertragen. Die 105 Einträge enthalten 78 nachgezeichnete Einzelproben, vier belegte Paare und 23 ergänzte Formen. Die Paare „ll“, „it“, „on“ und „in“ belegen die gemeinsame Form und den Abstand. Sie beweisen keinen durchgehenden Stiftkontakt.

Die leichte Linksneigung der schmalen Striche steckt in den Konturen. Die Schätzung an l und 1 ergibt rund −3,8°. Die Mittellinien einfacher Kleinbuchstaben liegen ungefähr zwischen 62 und 5 Einheiten über der Grundlinie, Oberlängen reichen bis 95, Unterlängen bis 25 darunter. Die gewählten Abstände betragen im Modell 7,6 Einheiten zwischen Buchstaben und 45 zwischen Wörtern bei 100 Einheiten Versalhöhe. Die gemeinsame Federbreite von 9,6 Einheiten und der lokale Druckverlauf sind Schätzungen anhand der Tinte. Der Scan enthält weder Druckdaten noch eine zeitliche Reihenfolge.

Im [Formvergleich](Formen.pdf) bleiben vier unterschiedliche s, der Querstrich des z und der kurze Ansatz des w erkennbar. Glatte Konturen und regelmäßige Abstände wirken geordneter als die Vorlage. Das große W ist aus dem kleinen w abgeleitet. Die 9 ist aus einer Rundung und einem Abstrich konstruiert. Für eine Beurteilung der persönlichen Ähnlichkeit fehlt ein von derselben Person geschriebener deutscher Vergleichsabsatz.

## Prüfung auf Android

Medium Phone, API 37, Flugmodus, Profil **Notizen 18.075** mit ID `b46542ab-9730-438a-83df-c62e47dfa165`, Revision 1, Seed 35. Import über **Handschrift einrichten → Schriftprofil importieren** und den Android-Dateidialog. Android speichert das Profil lokal. Die KI-gestützte Zuordnung der Zeichen aus dem Scan fand in Codex statt. Für die automatische Erstellung auf dem Handy fehlt ein lokales Modell zur Zuordnung und Rekonstruktion persönlicher Formen. Keine externe KI-API und kein Upload.

| Eingabe | Aus der Probe nachgezeichnet | Angenähert | Systemersatz | Tabellenzellen |
| --- | ---: | ---: | ---: | ---: |
| [Nachttext](../test_1_suppose.pdf) | 442 / 480 (92,1 %) | 38 (7,9 %) | 0 | 8 / 8 |
| [Am See](Zweite-Eingabe.pdf) | 136 / 147 (92,5 %) | 11 (7,5 %) | 0 | 12 / 12 |

`HANDWRITING_Testtext.pdf` wurde nicht gefunden. Die unveränderte Text- und Layoutquelle entspricht dem Versuch 3. Gezählt sind sichtbare Zeichen ohne Leerraum, ein Paar zählt zweimal. Die Prozentwerte messen die Herkunft der Formen. Sie messen keine Ähnlichkeit. Im Nachttext sind B, D, E, G, H, I, L, M, U, V, W, Z, ß, 9, ?, „, “, Ä, Ü und ü ganz oder teilweise ergänzt. Die Protokolle [Nachttext](main.tsv) und [Am See](extra.tsv) verknüpfen jede Form mit dem Eingabeoffset. Bei `trace-72-76` bezeichnet 72 die Probe im Kontaktbogen, 76 die interne Variante.

Vor beiden Exporten wurde der App-Prozess beendet. Die PDFs kamen über Android Teilen in die App. Geprüft wurden der Inhalt aller Zellen und die Zeichenfolge gegen die Originale, die [Vorschau](Vorschau.png), ein erneutes Speichern über den Systemdialog, MuPDF und der [Android-PDF-Viewer](Android-Viewer.png). Beide Speicherwege ergaben bei dreifacher Rasterung dieselben Pixel. Die Originalrahmen sind im bereinigten PDF nicht mehr sichtbar. Acht beziehungsweise neun leicht geschwungene Vektorlinien bilden die neuen Raster. **19:30, 20:00 und 20:15** stehen unverändert in Spalte eins. Das zweite Beispiel enthält eine rechtsbündige Zahlenspalte.

## Schriftbild und Schalter

| Stelle | Breitenindikator 3 → 5 in pt | Deckkraft 3 → 5 |
| --- | ---: | ---: |
| W in Wie | 0,989 → 0,744 | 98,2 → 99,1 % |
| i in Wie | 0,473 → 0,610 | 86,1 → 98,9 % |
| z in zwischen | 0,383 → 0,717 | 88,2 → 99,1 % |
| w in zwischen | 0,480 → 0,692 | 87,4 → 99,0 % |

[Messung](Striche.tsv) an den gerenderten PDFs bei 30 Pixeln pro Punkt. Breitenindikator gleich doppelte Fläche geteilt durch Rasterumfang, mittlere Deckkraft für Pixel über 50 %. Beides hängt von der Zeichenform und Rasterung ab.

[Schaltervergleich](Schalter.png) mit Grundform, Variation, Inkflow, Neigung, 4 % Zusatzabstand und vollständiger Ausgabe. Letztere nutzt Variation, Bewegung und Inkflow bei 80 % Natürlichkeit, 100 % Schriftgröße und 0 % Zusatzabstand. 32 Kombinationen sind im JVM-Test abgedeckt. Im Stilmenü pausierte die Variation mit Neigung und die Bewegung wurde ausgeschaltet. Beim erneuten Aktivieren der Bewegung verschwand die Pause. Die ursprüngliche Neigung bleibt erhalten.

## Grenzen und Wiederholung

Der Neusatz im Originalformat unterstützt auswählbaren Text und erkennt vollständige, achsenparallele Linienraster mit mindestens zwei Zeilen und Spalten. Bildschrift, unsichere Formen, zusammengeführte Zellen und gedrehte Tabellen können im Original verbleiben. Bei nicht auflösbarem Platzmangel wird der Export gesperrt. Die persönliche Schrift wird als Grafik ausgegeben, ohne durchsuchbare Textebene.

`python -B test_files/KI5/profil.py` erzeugt das Importprofil und die zweite Eingabe lokal mit NumPy und PyMuPDF. Für die Ausgabe den Debug-Build und den Android-Test installieren. Im privaten Testverzeichnis `cache/exports` werden `personal-profile.json`, `personal-main.pdf` und `personal-extra.pdf` erwartet. `PersonalExportTest.sharePreviewSave` mit Argumenten `personal=yes trace=yes example=main` importiert und exportiert. Bei bereits über die UI importiertem Profil zusätzlich `reuse=yes` setzen. Nach Prozessneustart mit `example=extra reuse=yes` wiederholen. Die Dateien `personal-{main,extra}-out.pdf` und die gleichnamigen Protokolle entsprechen den hier verlinkten Ergebnissen. `vergleich.py` prüft die lokalen PDF- und TSV-Dateien und erzeugt die Vergleiche. Als optionales Argument kann ein Ordner mit den Android-Exporten `plain.pdf`, `vary.pdf`, `ink.pdf`, `tilt.pdf` und `space.pdf` übergeben werden.
