# Grundlinie und Wortabstände · Version 12

Die [ursprüngliche Ausgabe](../test-results/continuation/Wasserkreislauf.pdf) entspricht dem eingesandten Ausschnitt. Die App hat die synthetischen Schriftproben B und C erneut eingelesen. Die acht gelernten Buchstaben decken 358 der 653 Zeichen ab. Für den Vergleich werden zwei Seiten im Originalformat mit festem Startwert 42 gesetzt.

In „erwärmt“ lag das Ende des mittleren Strichpfads von „ä“ etwa 2,7 pt über der Grundlinie. Beim Ergänzen fehlender Buchstaben wurde die Höhe mit den Punkten für die Grundlinie verwendet. Die Pfade stammten aber aus einem kleineren Koordinatensystem. Dazu verkürzte die Glättung schmale Bögen wie beim „w“. Bei der Abstandsberechnung blieb die tatsächliche Tinte nach der Formänderung unberücksichtigt.

## Vergleich auf demselben Text

[Direkter Vergleich](../../release/writing-12/Vergleich.pdf) · [Frühere Berechnung](../test-results/Schrift_12/Wasser-vorher.pdf) · [Neue Ausgabe](../../release/writing-12/Wasserkreislauf.pdf) · [Sechs weitere Sätze](../../release/writing-12/Schriftprobe.pdf)

Die Grundlinie bezieht sich auf den Buchstabenkörper. Für die Strichstärke bleibt am unteren Ende der Mittellinie etwas Platz. Die Strichstärke macht die Tinte bis zur Schreiblinie sichtbar. Punkte haben einen eigenen Abstand. Bei g, j, p, q und y bleibt die Unterlänge erhalten.

| Beobachtung im Wort „erwärmt“ | Vorher | Jetzt |
|---|---:|---:|
| Abstand des unteren Pfadendes von ä zur Grundlinie | 2,74 pt | 0,32 pt |
| Höhe des Pfads von w | 3,32 pt | 6,18 pt |
| Höhe des Pfads von m | 4,52 pt | 6,46 pt |

Die [Messwerte vorher](../test-results/Schrift_12/Vorher.tsv) und [nachher](../test-results/Schrift_12/Nachher.tsv) stammen aus dem gesetzten Dokument. Die untere Kante der Mittellinie ergibt sich aus dem größten y-Wert der Strichpunkte vor dem Auftragen der Tinte. Für die optische Kontrolle wurden die exportierten Vektor-PDFs erneut gerendert. Die Vergleichsseite enthält Ausschnitte dieser PDFs.

## Änderungen

- Die App vermisst ergänzte Pfade nach der Glättung. Unterschiedlich große Buchstabenkörper, Oberlängen, Punkte und Unterlängen werden getrennt ausgerichtet. Die Zeile erhält weniger zufällige Bewegung.
- Liegen Grundbuchstabe und geeignete Punkte in einer Probe vor, kann die App auch bei später ergänzten Profilen eine ältere Schätzung ersetzen. Der Renderer arbeitet auf einer Kopie. Ein tatsächlich geschriebenes ä behält Vorrang. Alte Schätzungen werden über ihre Herkunft und Variantenkennung erkannt.
- Für das Originalformat und den Neusatz zählen die tatsächlich belegte Breite, Neigung und Strichstärke. Zwischenräume zwischen Wörtern bleiben auch bei schmalen Spalten erkennbar. Der erste neue Abstandstest entdeckte bei einem Profil mit einem alten Vorgabewert einen Abstand von 16,79 Einheiten. Die Mindestweite für den Ausgangswert solcher Profile liegt nun bei 36 Einheiten je 100 Einheiten Versalhöhe.
- Beim Neusatz hat der zweite Abstandstest eine künstliche Verbindung von e zu r entdeckt. Eine ergänzte Form liefert keine zuverlässige Strichrichtung. Eine zusätzliche Verbindung kommt deshalb nur bei zwei geeigneten echten Schriftproben infrage. Die Prüfung umfasst zwölf Startwerte in beiden Seitenmodi.
- Die Android-Prüfung liest [B](../../android/app/src/androidTest/assets/B-Start.pdf) und [C](../../android/app/src/androidTest/assets/C-Ergaenzen.pdf) über die Importlogik und [den Text](../../android/app/src/androidTest/assets/positions.pdf) als getippte PDF. Die App rendert beide Seiten im Originalformat und sechs weitere Sätze auf neuem Papier. Der ursprüngliche Screenshot hatte einen eigenen Zufallswert. Die Vorher-Datei wurde mit der Berechnung aus Version 11 bei gleichem Startwert wie die Nachher-Datei erzeugt.

## Prüfung wiederholen

Unter `android` die getrennte Android-Version mit dem lokalen Testschlüssel bauen. Die Paketkennung der Vorschau 11 bleibt für das Update erhalten.

```powershell
.\gradlew.bat :app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest :app:testReleaseUnitTest :app:assembleRelease :app:lintDebug :app:lintRelease -I ../PROJECT_MANAGEMENT/verification/writing-12.gradle -PHW_OCR=true -PHW_AUTH=false -PHW_LUNA=false -PHW_GOOGLE=false --offline --continue --max-workers=3
```

Zum Nachstellen die beiden Debug-APKs aus `app/build/ui12/outputs/apk` in einem isolierten Emulator installieren. [Android-Test](../../android/app/src/androidTest/java/com/handscript/app/WritingPageTest.kt) und [Geometrietests](../../android/app/src/test/java/com/handscript/app/LetterGeometryTest.kt) verwenden synthetische Daten.

```powershell
adb -s emulator-5582 shell am instrument -w -e class com.handscript.app.WritingPageTest com.handscript.app.ui11.qa.test/androidx.test.runner.AndroidJUnitRunner
```

Die Dateien `water.pdf`, `water.tsv` und `text.pdf` liegen danach im Cache der isolierten Test-App unter `exports`.

## Ergebnis am 31.12.2026

[Build und Prüfung](../test-results/Schrift_12/Pruefung.txt) · [Android-Einzelfälle](../test-results/Schrift_12/Android.csv) · [Installation](../../release/writing-12/INSTALLATION.md) · [Prüfsummen](../../release/writing-12/SHA256SUMS.txt)

- 286 Debug- und 277 Release-Tests bestanden. Alle 36 statischen Datenschutzprüfungen erfolgreich. Android Lint meldet je Variante 41 Warnungen und keine Fehler. 37 Hinweise betreffen Kotlin-Erweiterungen, einer ein Manifestattribut und drei die Zertifikatsprüfung in bcpkix-jdk15to18.
- Android auf dem isolierten Emulator mit API 37 im Flugmodus. 97 Fälle bestanden, 14 wegen fehlender Zusatzdaten oder Laufparameter übersprungen. Die synthetische alte Schätzung für ä wurde beim Öffnen aus dem vorhandenen a und geeigneten Punkten ergänzt. Die Quelldaten blieben unverändert. Kein Überlauf in den zwei Testseiten. Die Messwerte stammen aus der Android-Test-App mit derselben Schriftlogik wie der optimierte Build.
- Auf dem verbundenen Galaxy A51 mit Android 12 war zuvor nur Version 5 als getrennte Debug-App installiert. Version 11 wurde separat installiert, anschließend mit der signaturgleichen Version 12 (1.0.1) aktualisiert. Die Erstinstallation blieb bei 00:27:38, der letzte Updatezeitpunkt war 00:47:50. Die SHA-256-Prüfsumme der installierten APK stimmt mit der abgelegten Datei überein. Das Änderungsdatum der Debug-App ist unverändert. Keine Deinstallation oder Löschung.
- Der Kaltstart auf dem Telefon dauerte laut Android 520 ms. Auf der englischen Begrüßungsseite wurde „View example“ angetippt, der Beispieldialog und die aktive Schaltfläche „Save PDF“ geprüft und der Dialog wieder geschlossen. Keine persönlichen Dateien geöffnet oder Beispieldokumente auf dem Telefon gespeichert. Beim Kaltstart meldete Android vier ruckelnde Frames unter den ersten neun. Das ist eine einzelne Startmessung. Es wurde keine dauerhafte Leistungsmessung durchgeführt.

Die APK arbeitet offline und nutzt einen lokalen Testschlüssel. Keine Veröffentlichung, externe KI-Abfrage oder Aktivierung von Kontodiensten. Für ein persönliches Schriftbild ist die Qualität der Schriftprobe entscheidend. Ein Nutzerurteil zur Natürlichkeit steht noch aus. Bereits exportierte PDFs bleiben unverändert.
