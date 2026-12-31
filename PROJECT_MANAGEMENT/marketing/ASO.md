# V11.3 · Auffindbarkeit und Wiedererkennung

Anmeldepflicht ab Version 15 · Bildnachweise aus Vorschau 1.0.0 (8). Grundlage sind die lokalen Store-Entwürfe, [die Marktbeobachtung](MARKT.md) und die auf dem Emulator aufgenommenen Abläufe. Die vorgeschlagenen Suchanfragen sind Hypothesen über die Absicht der Nutzer. Für Reichweite, Suchvolumen, Platzierung und Abschlussraten liegen noch keine Daten vor.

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
| Kurztext | [Verwandle getippte PDFs mit deiner Handschrift in persönliche Lernblätter.](play-de/short.txt) | [Turn typed PDFs into personal study sheets in your own handwriting.](play-en/short.txt) |
| Hauptteil | [Schriftprobe, markierbarer Text, neue Papierart, Tintenfarbe, bis zu sechs Bilder und Anmeldung mit bestätigtem Konto](play-de/full.txt) | [Sample, selectable text, paper, ink colour, up to six images and sign-in with a confirmed account](play-en/full.txt) |
| Leitmotiv auf Website und Store-Grafik | [Deine PDF. Deine Schrift.](site/index.html) · [Grafik](play-de/feature.png) | [Your PDF. Your writing.](site/en.html) · [Graphic](play-en/feature.png) |
| Optionale Ergänzung | [Online-Funktionsbeschreibung](play-de/cloud.txt) | [Online feature copy](play-en/cloud.txt) |

Beide Kurztexte nennen getippte PDFs und das persönliche Lernblatt. Die [deutsche FAQ](play-de/FAQ.md) und die [englische FAQ](play-en/FAQ.md) unterscheiden getippten Text für die Umwandlung von Scans für Aufgaben. Die Gesamtentwürfe [DE](play-de/preview-15.txt) und [EN](play-en/preview-15.txt) enthalten den Hinweis auf Freigabe und Verarbeitung der Online-Funktionen. Die aktuelle Vorschau hat kein Abonnement. Der produktive Stand von Luna bleibt auf Version 1, die geänderten Antwortmodi werden nicht beworben.

## Einheitlicher Auftritt

- Der zweizeilige Leitsatz, das blaue [App-Symbol](site/icon.svg) und die sprachlich passende Beispielansicht verbinden Store und Website. Die Grafik nutzt kräftige serifenlose Schrift für kleine Ansichten. Die Website kombiniert größere Serifentitel mit serifenloser Bedienung. In beiden steht der zweite Teil des Leitsatzes in Blau.
- Pro Sprache zuerst die eingebaute Vorher-Nachher-Ansicht zeigen. Danach die Übersicht mit dem Schriftprofil und das Dokumentenarchiv zeigen. Die Aufgabenauswahl folgt zuletzt und ist als separater Modus erkennbar. Auf die Beispielschrift hinweisen.
- Beide abgebildeten Startseiten enthalten einen sichtbaren Luna-Einstieg. Die zehn Aufnahmen aus dem optimierten, mit einem Testschlüssel signierten Build 8 belegen die Oberfläche. Für eine rein lokale Variante die Aufnahmen mit der tatsächlichen Ausstattung wiederholen. Die Funktionsabnahme der Cloud steht aus.

## Wie sich das später überprüfen lässt

1. Im Pilot nach einer kurzen Betrachtung fragen, welcher Dateityp hineingeht, woher die Schrift kommt und welches Ergebnis gespeichert wird. Verwechslungen mit der umgekehrten Texterkennung je Sprache erfassen.
2. Nach Freigabe zunächst die tatsächlichen Suchbegriffe, Store-Besuche und Erstinstallationen je Sprache im gleichen Zeitraum auswerten, soweit aggregierte Daten vorliegen. Suchanfragen nach den fünf Absichten oben gruppieren. Fehlende Werte offen lassen.
3. Das erste Bild einzeln prüfen. Eine Gruppe sieht die übersichtliche Startseite, die zweite den eingebauten direkten Vergleich. Titel, Text, Sprache und weitere Bilder beibehalten. Der [Messplan](LAUNCH.md) beschreibt Vergleich und Grenzen. Bei häufigen Missverständnissen zuerst den Dateityp klären. Bei zu kleiner Stichprobe keine Rangfolge behaupten.

**Lokaler Nachweis.** `python PROJECT_MANAGEMENT/marketing/check_aso.py` prüft den Leitsatz, die gemeinsame Icon- und Bildreferenz, fünf Aufnahmen je Sprache, Bildmaße, sechs Textmerkmale, Version, Online-Hinweise und das fehlende Abo. Die [Prüfung](check_aso.py) liest ausschließlich vorhandene Dateien. Die Play Console, ein veröffentlichter Store-Eintrag und die Wirkung bei echten Besuchern wurden nicht geprüft.
