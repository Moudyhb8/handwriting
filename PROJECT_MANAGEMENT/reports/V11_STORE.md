# V11 · Produkt und Store-Vorbereitung

**Aktuelle Vorschau 1.0.0 (8) vom 30.12.2026** · [Neue Texte, echte Bilder, App-Symbol und Prüfergebnisse](V11_VORSCHAU_8.md). Die Textlängen, Bildliste und Prüfungen unten dokumentieren den vorherigen Stand. Für die aktuelle Vorschau gelten die zusammengefügten Texte in `play-de/preview-8.txt` und `play-en/preview-8.txt`.

Stand 29.12.2026 auf ai_mode. Diese Unterlagen sind lokale Entwürfe. Der Einstieg zeigt eine getippte Seite und das daraus entstehende persönliche PDF. Der bestehende Name Handwriting, das Symbol und die Android-Farben bilden die Grundlage. Die endgültige Namensfreigabe, Wiedererkennung und Verständlichkeit sind mit dem Betreiber und im Pilot zu prüfen.

## Texte und Material

| Bestandteil | Deutsch | Englisch |
|---|---|---|
| Titel | [28 Zeichen](../marketing/play-de/title.txt) | [27 Zeichen](../marketing/play-en/title.txt) |
| Kurztext | [72 Zeichen](../marketing/play-de/short.txt) | [75 Zeichen](../marketing/play-en/short.txt) |
| Haupttext | [1390 Zeichen](../marketing/play-de/full.txt) | [1205 Zeichen](../marketing/play-en/full.txt) |
| Zusatz für eine bestätigte Cloud-Version | [340 Zeichen](../marketing/play-de/cloud.txt) | [300 Zeichen](../marketing/play-en/cloud.txt) |
| Versionshinweise | [206 Zeichen](../marketing/play-de/notes.txt) | [192 Zeichen](../marketing/play-en/notes.txt) |
| FAQ und Hilfe | [DE](../marketing/play-de/FAQ.md) | [EN](../marketing/play-en/FAQ.md) |
| Feature-Grafik | [DE](../marketing/play-de/feature.png) | [EN](../marketing/play-en/feature.png) |
| Produktvorschau | [DE](../marketing/site/index.html) | [EN](../marketing/site/en.html) |

Die Textlängen sind einschließlich Leerzeichen ohne Dateizeilenumbruch ermittelt. Beide Haupttexte bleiben auch mit dem Cloud-Zusatz unter 4000 Zeichen. Die zwei Grafiken sind RGB-PNGs mit 1024 × 500 Pixeln. Grundlage sind die [Store-Felder](https://support.google.com/googleplay/android-developer/answer/9859152?hl=en) und [Vorgaben für Vorschaumaterial](https://support.google.com/googleplay/android-developer/answer/9866151?hl=en). Vor Veröffentlichung erneut die tatsächlichen Play-Console-Vorgaben prüfen.

[14 Android-Aufnahmen](../marketing/screens/index.html) im Debug-Build enthalten je vier Telefonansichten mit 1080 × 1920 und drei Tabletansichten mit 1600 × 2560. Die Texte „Rechenblatt“ und „My writing“ sind Namen gespeicherter Testdaten und bleiben beim Sprachwechsel erhalten. Die Startseiten zeigen die Luna-Option. Ein Modellaufruf wurde dabei nicht durchgeführt. Bei rein lokalem Release sind diese Bilder und beide Feature-Grafiken neu zu erzeugen. Das gezeigte Muster stammt aus der Beispielansicht der App. Die [20 Prüfbilder](../test-results/device-grid/index.html) beinhalten auch schmale 1080 × 2400-Aufnahmen für die Webseite. Diese sind keine Play-Telefonbilder.

## Positionierung und Tests

- [Marktanalyse](../marketing/MARKT.md) mit sechs Produkten, Preisen, Geschäftsmodellen und Rezensionen. [Suchabsichten und Testplan](../marketing/ASO.md), [24-Sekunden-Storyboard](../marketing/STORYBOARD.md) und [30-Tage-Plan](../marketing/LAUNCH.md). Es liegen keine Kampagnen- oder Conversion-Daten vor.
- [Browserprüfung](../marketing/site/README.md) für beide Sprachen in je fünf Größen und zwei Farbschemata. Alle 20 Kombinationen, FAQ, Sprachwechsel und lokalen Links bestanden nach Erneuerung der Bildschirmaufnahmen. Der Browser lud keine externen Ressourcen.
- Lokal mit Python prüfen. In dieser Reihenfolge `marketing/site/build.py --check`, `marketing/site/check.py`, `marketing/store_assets.py`, `marketing/check_aso.py` und `verification/screenshot_index.py` unter PROJECT_MANAGEMENT. Die Prüfungen für Inhalte, Medien und gemeinsame Begriffe bestanden.
- Supportadresse, Betreiber, öffentliche Rechtstexte und externer Löschweg bleiben offen. Die [Pilotunterlagen](../release/pilot/PILOT.md) sind vorbereitet, echte Rückmeldungen fehlen. Erst nach Variantenwahl die zutreffenden Absätze zusammenführen, finale Bilder aufnehmen, das konkrete Bundle prüfen und Freigabe einholen. Nichts wurde veröffentlicht.
- Die [zehn aktuellen Startseiten](../test-results/device-grid/home-checks.txt) und [beide Telefonformate](../marketing/screens/home-checks.txt) wurden nach der Anpassung von Farbkontrast und Aufgabenhinweis neu aufgenommen. Anschließend bestanden Browser-, Sprach-, Medien- und Größenkontrollen erneut.
