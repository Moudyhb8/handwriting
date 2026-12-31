# Feinere Stiftstärke · Version 13

Im [Vergleichsblatt der Version 12](../../release/writing-12/Wasserkreislauf.pdf) verwendeten alle 653 Zeichen eine Stiftbreite von 11 Einheiten je 100 Einheiten Versalhöhe. Die neue Berechnung verringert diese Breite beim Zeichnen auf 6,24. Das entspricht einer Verringerung um rund 43 Prozent. Die Druckschwankungen entlang der Schriftzüge bleiben erhalten.

Die Breite bleibt bis einschließlich vier Einheiten gleich. Darüber kommen für jede weitere Einheit 0,32 hinzu, bis maximal 6,4 erreicht sind. Für Formeln gilt die gleiche Regel vor der Umrechnung in die jeweilige Größe. Papierlinien, Tabellen, gespeicherte Schriftproben und alte Bildmasken ohne berechenbare Mittellinie bleiben erhalten. Die App verwendet denselben Zeichencode für Vorschau und PDF.

## Technischer Nachweis

[Neue Ausgabe](../../release/writing-13/Wasserkreislauf.pdf) · [Vergleich](../../release/writing-13/Vergleich.pdf) · [Sechs weitere Sätze](../../release/writing-13/Schriftprobe.pdf) · [Zeichenmesswerte](../test-results/Schrift_13/Schrift.tsv)

Die [Zeichenroutine](../../android/app/src/main/java/com/handscript/app/document/pdf/PaperPainter.kt) verwendet die angepasste Breite sowohl bei gleichmäßiger Feder als auch bei variablem Druck. Die Änderung erfolgt nach dem Satz. Die [Geometrie der Vorversion](../test-results/Schrift_12/Nachher.tsv) ist der Kontrollwert. Die [Einheitstests](../../android/app/src/test/java/com/handscript/app/FinePenTest.kt) prüfen feine und kräftige Stiftbreiten.

Der [Android-Test](../../android/app/src/androidTest/java/com/handscript/app/WritingPageTest.kt) verwendet wie in Version 12 die zwei synthetischen Schriftproben und die zwei Seiten des Wasserkreislaufs mit gleichem Startwert. Er verwendet für ein weiteres Blatt den Modus „Neues Papier“. Die App exportiert drei Dateien im Unterordner `exports` des Test-Cache. Die Messdaten erfassen die Mittellinien und die Nennbreite vor der individuellen Druckvariation.

### Prüfung wiederholen

Unter `android` die Android-Pakete und Tests für die lokale Installation erstellen.

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:testReleaseUnitTest :app:assembleRelease :app:lintDebug :app:lintRelease -I ../PROJECT_MANAGEMENT/verification/writing-13.gradle -PHW_OCR=true -PHW_AUTH=false -PHW_LUNA=false -PHW_GOOGLE=false --offline --continue --max-workers=3
```

Die Debug- und Android-Test-APK aus `app/build/ui13/outputs/apk` im isolierten Android-Emulator installieren. Der vollständige Lauf verwendet `adb -s emulator-5582 shell am instrument -w -r com.handscript.app.ui11.qa.test/androidx.test.runner.AndroidJUnitRunner`. Das [Vergleichsskript](../verification/pen_width.py) benötigt PyMuPDF und lässt sich mit `python PROJECT_MANAGEMENT/verification/pen_width.py` auf die gespeicherten Testausgaben anwenden.

Die [Berechnung](../verification/pen_width.py) prüft Zeichenpositionen, Linien und Blattgrößen. Für den Vergleich der Tintenmenge summiert sie die Helligkeitsdifferenz zu Weiß über jede Seite bei vier Pixeln je PDF-Punkt. Die Flächendeckung ist ein anderer Messwert als die Strichbreite. Kleine Punkte werden zusätzlich vergrößert auf sichtbare Tinte untersucht.

## Ergebnis am 31.12.2026

[Build und Prüfung](../test-results/Schrift_13/Pruefung.txt) · [Android-Einzelfälle](../test-results/Schrift_13/Android.csv) · [Messung](../test-results/Schrift_13/Breite.txt) · [Installation](../../release/writing-13/INSTALLATION.md)

- Die Geometriedaten aller 653 Zeichen stimmen mit Version 12 überein. Beide Seiten behalten ihre Größe. Die Flächendeckung der Schrift sinkt um 43,6 und 43,4 Prozent. Im weiteren Blatt sinkt sie um 34,2 Prozent. Der Test fand Tinte an allen 32 i-Punkten, zwölf Satzpunkten und beiden Punkten der sieben Umlaute auf den zwei Seiten. Die PDF-Ausschnitte wurden zusätzlich visuell verglichen.
- 288 Debug- und 279 Release-Tests bestanden. Alle 36 statischen Datenschutzprüfungen erfolgreich. Android Lint meldet je Variante 41 Warnungen und keine Fehler. 37 Hinweise betreffen Kotlin-Erweiterungen, einer ein Manifestattribut und drei die Zertifikatsprüfung in bcpkix-jdk15to18.
- Android auf dem isolierten Emulator mit API 37 im Flugmodus. 97 Fälle bestanden, 14 wegen fehlender Zusatzdaten oder Laufparameter übersprungen. Die Vergleichsblätter stammen aus diesem Lauf mit synthetischen Testdaten.
- Das Galaxy A51 mit Android 12 erhielt die signaturgleiche Version 13 (1.0.2) als Update von Version 12. Erstinstallation 00:27:38 blieb erhalten, Update 01:33:18. Die SHA-256-Prüfsumme der installierten Datei stimmt mit der abgelegten APK überein. Die getrennte Debug-App der Version 5 blieb erhalten.
- Android meldete beim Kaltstart 903 ms. In der App auf dem Galaxy A51 wurde „View example“ geöffnet, der Beispieldialog und die aktive Schaltfläche „Save PDF“ geprüft und der Dialog wieder geschlossen. Keine persönlichen Dateien geöffnet oder Beispieldokumente auf dem Telefon gespeichert. Android meldete sechs ruckelnde Frames unter den ersten zehn. Das ist eine einzelne Startmessung. Es wurde keine dauerhafte Leistungsmessung durchgeführt.

Diese Version verwendet einen lokalen Testschlüssel. Keine Veröffentlichung, Kontoanmeldung oder externe KI-Anfrage. Bereits exportierte PDFs bleiben unverändert. Für eine feinere Ausgabe erneut aus der App speichern.
