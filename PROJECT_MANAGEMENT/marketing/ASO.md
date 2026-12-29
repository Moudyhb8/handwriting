# V11.3 · Auffindbarkeit und Wiedererkennung

Stand 29. Dezember 2026. Grundlage sind die aktuellen lokalen Store-Entwürfe, [die Marktbeobachtung](MARKT.md) und die auf dem Emulator aufgenommenen Abläufe. Die vorgeschlagenen Suchanfragen sind Hypothesen über die Absicht der Nutzer. Für Reichweite, Suchvolumen, Platzierung und Abschlussraten liegen noch keine Daten vor.

## Welche Suchanfragen zur App passen

| Priorität | Suchfrage auf Deutsch | Search in English | Was die Person erwartet und wo sie die Antwort findet |
|---|---|---|---|
| 1 | PDF in eigene Handschrift umwandeln | convert typed PDF to my handwriting | Eine bereits getippte Datei in eigenen Buchstaben. Kurztext und erste Zeilen der Beschreibung, danach das Beispiel im ersten Bild. |
| 2 | Handschrift aus Vorlage erstellen | make a handwriting profile from a template | Eigene Schriftprobe statt einer vorgegebenen Schriftart. Im Abschnitt zur Probe den Weg über die ausgefüllte PDF zeigen. |
| 2 | Handgeschriebene Notizen importieren | import handwritten notes as a sample | Die Probe wird zur Grundlage für das Profil. Die FAQ erklären die nötige Lesbarkeit und fehlende Zeichen. |
| 3 | Lernblatt als PDF speichern | make a handwritten study sheet | Papier, Tintenfarbe und exportiertes PDF. Diese Absicht eignet sich als Frage für die Website und den [Kurzfilm](STORYBOARD.md). |
| 3 | Aufgabenblatt aus Fotos erstellen | make a worksheet from photos | Bildauswahl, Reihenfolge und einfache Rechnungen. Im Übungsabschnitt sichtbar machen, dass der Funktionsumfang begrenzt ist. |

**Abgrenzung.** Wer „Handschrift in Text“, „Schriftart als TTF“, „Unterschrift kopieren“ oder „solve every assignment“ sucht, erwartet eine andere Leistung. Diese Absichten nicht als Versprechen übernehmen. Im Suchergebnis den lokalen PDF-Weg zuerst erklären. Fremde Markennamen, Kontingente und unbelegte Qualitätsvergleiche weglassen.

## Abgleich mit den tatsächlich vorhandenen Texten

| Merkmal | Deutsch | Englisch |
|---|---|---|
| Titel | [Handwriting – Eigene Schrift](play-de/title.txt) | [Handwriting – Personal PDFs](play-en/title.txt) |
| Kurztext | [PDFs mit eigener Schriftprobe umwandeln und einfache Rechenaufgaben lösen](play-de/short.txt) | [Handwriting sample, typed PDFs und basic maths](play-en/short.txt) |
| Hauptteil | [Schriftprobe, markierbarer Text, neue Papierart, Tintenfarbe, bis zu sechs Bilder und lokale Nutzung ohne Konto](play-de/full.txt) | [Sample, selectable text, paper, ink colour, up to six images and local use without an account](play-en/full.txt) |
| Leitmotiv auf Website und Store-Grafik | [Deine PDF. Deine Schrift.](site/index.html) · [Grafik](play-de/feature.png) | [Your PDF. Your writing.](site/en.html) · [Graphic](play-en/feature.png) |
| Optionale Ergänzung | [Online-Funktionsbeschreibung](play-de/cloud.txt) | [Online feature copy](play-en/cloud.txt) |

Im deutschen Titel steht die eigene Schrift, im englischen die persönliche PDF. Im deutschen Kurztext bleibt die Art der PDF offen. Die [deutsche FAQ](play-de/FAQ.md) und die [englische FAQ](play-en/FAQ.md) unterscheiden getippten Text für die Umwandlung von Scans für Aufgaben. In den ersten Bildern diese Grenze sichtbar machen. Den Cloud-Zusatz erst verwenden, wenn das gewählte Release die darin beschriebenen Modi, Freigabe und Meldung erfolgreich durchlaufen hat.

## Einheitlicher Auftritt

- Der zweizeilige Leitsatz, das blaue [App-Symbol](site/icon.svg) und der sprachlich passende Android-Startbildschirm verbinden Store und Website. Die Grafik nutzt kräftige serifenlose Schrift für kleine Ansichten. Die Website kombiniert größere Serifentitel mit serifenloser Bedienung. In beiden steht der zweite Teil des Leitsatzes in Blau.
- Pro Sprache zuerst die eingebaute Vorher-Nachher-Ansicht zeigen. Danach die Übersicht mit dem Schriftprofil und das Dokumentenarchiv zeigen. Die Aufgabenauswahl folgt zuletzt und ist als separater Modus erkennbar. Auf die Beispielschrift hinweisen.
- Beide abgebildeten Startseiten enthalten einen sichtbaren Luna-Einstieg. Für eine rein lokale Variante die Aufnahme mit genau dieser Variante wiederholen. Die aktuellen Aufnahmen des Debug-Builds belegen die Oberfläche. Sie belegen keine Freigabe der Cloud-Funktion.

## Wie sich das später überprüfen lässt

1. Im Pilot nach einer kurzen Betrachtung fragen, welcher Dateityp hineingeht, woher die Schrift kommt und welches Ergebnis gespeichert wird. Verwechslungen mit der umgekehrten Texterkennung je Sprache erfassen.
2. Nach Freigabe zunächst die tatsächlichen Suchbegriffe, Store-Besuche und Erstinstallationen je Sprache im gleichen Zeitraum auswerten, soweit aggregierte Daten vorliegen. Suchanfragen nach den fünf Absichten oben gruppieren. Fehlende Werte offen lassen.
3. Das erste Bild einzeln prüfen. Eine Gruppe sieht die übersichtliche Startseite, die zweite den eingebauten direkten Vergleich. Titel, Text, Sprache und weitere Bilder beibehalten. Der [Messplan](LAUNCH.md) beschreibt Vergleich und Grenzen. Bei häufigen Missverständnissen zuerst den Dateityp klären. Bei zu kleiner Stichprobe keine Rangfolge behaupten.

**Lokaler Nachweis.** `python PROJECT_MANAGEMENT/marketing/check_aso.py` prüft den Leitsatz in beiden HTML-Quellen, die gemeinsame Icon- und Bildreferenz, die vier Aufnahmen je Sprache, Bildmaße, sechs Textmerkmale und die getrennten Cloud-Absätze. Am 29.12.2026 bestanden beide Sprachen. Die [Prüfung](check_aso.py) liest ausschließlich vorhandene Dateien. Sie ergänzt die visuelle Kontrolle beider Grafiken. Die Play Console, ein veröffentlichter Store-Eintrag und die Wirkung bei echten Besuchern wurden nicht geprüft.
