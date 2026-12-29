# Dunkle Papierbereiche, Raster und schwache Tinte

Auf dem isolierten Android-Emulator Handwriting01 mit API 37 wurde unter Nutzer 10 dieselbe [synthetische PDF](Schatten-Raster-Probe.pdf) über „Import my notes“ eingelesen. Das Seitenbild enthält ein durchgängiges Raster, einen Grauverlauf von 120 bis 239 und zwei unterschiedlich blasse Zeilen in Caveat. Die PDF hat keine eingebettete Textebene.

| Schritt | Zeile 1 | Zeile 2 |
|---|---|---|
| Erste lokale Papierkorrektur, OCR auf dem ursprünglichen Bild | Eine kleine Notiz | ticht nd Tinte |
| Lokale Anpassung der Tintendichte und OCR auf dem bereinigten Bild | Eine kleine Notiz | Licht und Tinte |

Beide Vorschläge im zweiten Lauf entsprechen dem Kontrolltext. Das große L bleibt heller als die Buchstaben rechts. OCR-Vorschläge erfordern weiterhin eine Bestätigung. [Erster Versuch](../screenshots/31-Scan-EN.png) · [Zweiter Versuch](../screenshots/33-Scan-EN.png)

Die JVM-Tests in SampleLayoutTest prüfen jeden Vordergrundpixel in einem künstlichen Raster mit zwei sich kreuzenden Strichrichtungen sowie eine vollständig leere Schattenseite. Die Android-Prüfung umfasst zusätzlich drei Notizseiten, ein zweistrichiges Gleichheitszeichen und die Trennung von Einzelbuchstaben. [Android-Protokoll](android-continuation.txt)

Für leicht gedrehte Karos liegt ein [separater Vergleich](deskew.md) vor. Echte Kamerafotos bleiben offen. Die Verarbeitung für freie Notizen läuft lokal. Die Erkennung ausgefüllter Vorlagen hat einen eigenen Bildvergleich.

## Scharf begrenzter Schatten

Die [Kontrollseite](Schattenkante.pdf) enthält zwei Zeilen und eine schräge Kante zwischen Papierwerten 115 und 249. Zunächst erkannte die lokale Interpolation die Kante als zusammenhängenden Strich. Am ersten Wortübergang fehlte das „ne“ von „kleine“ im Ausschnitt. Bei der künstlichen Maske mit sich kreuzenden Strichen ergab der erste Test 15.658 statt 3.290 gesetzte Pixel.

Der Import prüft jetzt bei starken Unterschieden, ob eine dunklere Papierfläche aus Nachbarfeldern auch um den betreffenden Pixel herum ausreichend sichtbar ist. Die Tests prüfen die exakte Maske bei horizontalen und vertikalen schrägen Kanten, leeres Papier und einen gleichfarbigen Strich neben dem Schatten. Der letzte Kontrolllauf bestand alle drei Fälle. Bei unruhigen Hintergründen oder gleichfarbiger Tinte unmittelbar an der Kante bleibt ein Risiko.

Im deutschen Gastablauf zeigt dieselbe PDF [vorher](../screenshots/50-Schattenkante-vorher-DE.png) die Lücke und [nachher](../screenshots/51-Schattenkante-nachher-DE.png) die vollständige Zeile „Eine kleine Notiz“. In [Zeile zwei](../screenshots/52-Schattenkante-Zeile2-DE.png) ist „Licht und Tinte“ vollständig sichtbar. Die automatische Lesung beginnt fälschlich mit „Cicht“. Das h an der Kante bleibt etwas heller.
