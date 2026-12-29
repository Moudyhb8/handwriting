# Import gedrehter Karoseiten

Auf dem isolierten Android-Emulator Handwriting01 (API 37, Gast, Deutsch) wurde dieselbe [Test-PDF](Schraeg-Raster.pdf) aus der Dateiauswahl geöffnet. Sie enthält ein synthetisches Raster mit 54 Pixeln Abstand und zwei Zeilen Caveat bei 2,5° Drehung.

| Schritt | Beobachtung |
|---|---|
| [Vorher](../screenshots/44-Raster-vorher-DE.png) | Keine Zeile erkannt. |
| [Nur gerade drehen](../screenshots/45-Raster-nachher-DE.png) | Auf benachbarte Pixel verteilte Rasterreste erzeugten 13 vermeintliche Zeilen. |
| [Rasterbänder entfernen](../screenshots/47-Raster-Zeile2-DE.png) | Zwei Zeilen, aber Teile der i-Striche fehlten. |
| [Erste](../screenshots/48-Raster-Stift-DE.png) und [zweite Zeile](../screenshots/49-Raster-Stift2-DE.png) mit Schutz dunkler Tinte | Zwei Zeilen mit sichtbaren i-Punkten und ohne sichtbare Karos. Die Vorschläge „Eine tleine Notiz“ und „Cicht und Tinte“ müssen zu „Eine kleine Notiz“ und „Licht und Tinte“ korrigiert werden. |

Die App sucht in 48 Spalten nach mindestens drei langen parallelen Linien. Anschließend dreht sie die Arbeitskopie mit Platz für die Ecken. Die Originaldatei bleibt unverändert. Die Rasterunterdrückung berücksichtigt die zusätzliche Unschärfe der Drehung. Deutlich dunklere Stiftspuren bleiben auch dann erhalten, wenn sie auf einer Linie enden.

Der [Android-Test](android-continuation.txt) prüft beide Zeilen und die Maße der Ausschnitte bei −2,5°, 0° und +2,5°. [JVM-Tests](jvm.txt) prüfen die Neigung, den Verzicht bei nur zwei Linien und den Punkt auf einer Hilfslinie. Die Schätzung ist auf ungefähr ±5,7° und deutlich erkennbare Linien begrenzt. Ohne diese Anhaltspunkte erfolgt keine automatische Drehung. Eine Perspektivkorrektur ist ein gesonderter Arbeitsschritt.
