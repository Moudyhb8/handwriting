# V10 · Lokale Qualitätsprüfung

[Fortsetzung vom 30.12.2026](V10_FORTSETZUNG.md) · 52 verbleibende Lint-Meldungen, 50 Android-Prüfungen und zusätzliche lokale Prüfungen mit simulierten Modellantworten. Frühere Messreihen bleiben zur Einordnung erhalten.

## Wiederholung mit denselben hundert PDFs

Im Flugmodus auf Handwriting01, Android API 37, Gast 10. Das Instrumentierungsverfahren OfflineCorpusTest erzeugt pro Lauf 100 kleine, einseitige PDFs mit markierbarem Text, 50 deutschen und 50 englischen Aufgaben. Es variiert Lage, Größe, Hoch- und Querformat, Sprache, Zahlen und Rechenart. Jedes Blatt durchläuft PdfInput.positioned, den lokalen Solver mit der extrahierten Textebene, preparePaper mit einem synthetischen Testprofil, PaperPainter.export und die Prüfung auf genau eine lesbare Ausgabeseite durch PdfRenderer. Das Instrumentierungsargument lautet `-e corpus 100 -e class com.handscript.app.OfflineCorpusTest`. Während dieses Tests wird weder eine KI noch die Bild-OCR aufgerufen. Er ersetzt keine manuelle Prüfung von 100 Handschriften oder fachlichen KI-Ergebnissen.

[Erstlauf](../test-results/corpus-before.txt) mit 20 offenen Ergebnissen. Die einfache Rechenregel verlangte bisher genau zwei Operanden. Bei einer Summe mit einem Produkt gab es keine Antwort. Der neue Pfad unterstützt eine Summe oder Differenz mit genau einem Produkt und prüft beide Schritte. Separate JVM-Tests prüfen exakte Dezimal- und Prozentwerte sowie die Ablehnung mehrdeutiger Trennzeichen, nicht endlicher Divisionen und fehlender Operanden.

[Wiederholung](../test-results/corpus-log.txt) mit [Messdaten](../test-results/corpus.csv). Die SHA-256-Werte stimmen für alle 100 Paare überein. Alle Sprachkennungen, Aufgabennummern, Ergebnisse und Exportprüfungen stimmen mit den Sollwerten überein. Die Zeitwerte messen den jeweiligen App-Schritt ab Öffnen des lokal erzeugten Eingangs bis zur fertigen privaten Datei. Auswahl, erneutes Öffnen und Teilen sind nicht enthalten. Die PSS-Messung umfasst zehn Stichproben des Testprozesses mit Debug-Instrumentierung. Die APK-Größe hängt vom Build ab.

| Messgröße | Median | 95. Perzentil | Maximum |
|---|---:|---:|---:|
| import_ms | 967 | 2022 | 2211 |
| solve_layout_ms | 12 | 29 | 95 |
| export_ms | 12 | 24 | 46 |
| pdf_bytes | 21995 | 26539 | 28775 |
| pss_kib | 185608 | 196348 | 196348 |
| total | 991.5 | 2049 | 2276 |

Import, Lösung mit Layout, Export und Gesamtzeit sind in Millisekunden angegeben. Dateigröße in Byte, PSS in KiB. Der Test deckt fünf Rechenmuster mit verschiedenen Eingaben ab. Die Prüfung umfasst keine universelle Mathematikerkennung.

## Weitere Belege

- [JVM](../test-results/jvm.txt), [Android](../test-results/android-qa.txt), [Debug-Build](../test-results/gradle-qa.txt) und [Deno](../test-results/deno-v10.txt).
- 234 JVM-Tests, 27 Android-Tests und ein separater 100er-Lauf, 128 Deno-Tests. Der 100er-Lauf erfolgte nach der Rechenkorrektur vor dem Wechsel der Debug-Billing-Bibliothek. Die 27 Android-Tests liefen nach diesem Wechsel erneut.
- [50 simulierte Fehlerszenarien](../test-results/fehler-v10.md) und 51 Prüfungen für den Play-Adapter sind in den 128 Deno-Tests enthalten. Reale Mailzustellung, echte Modellantworten, bezahlte Käufe und produktive Berechtigungen bleiben offen.
## Android nach der Korrektur

Im [erneuten Gradle-Lauf](../test-results/gradle-acceptance.txt) wurde mit HW_LUNA=true und Offline-Cache die Debug-APK samt Testpaket gebaut. Zunächst 234 und zuletzt je 254 Prüfungen unter [Debug](../test-results/jvm.txt) und [Release](../test-results/jvm-release.txt) liefen fehlerfrei. Beide Varianten verwenden dieselben Testfälle. Auf dem isolierten Gast blieben nach adb install -r das Beispielprofil und das Dokument „Rechenblatt“ zugänglich. Die [ausgewählten Android-Tests](../test-results/android-qa.txt) bestanden erneut. Ein Kaltstart mit am start -W dauerte 1954 ms. Dieser Einzelwert auf dem Emulator ist keine Zusage für echte Geräte.

[Manifest und Größe](../test-results/release-manifest.txt) · Paket com.handscript.app, Version 1.0.0 (6), targetSdk 36. Die Debug-APK des Zwischenstands hatte 80.380.945 Byte. Nach InkList-Import, Kontrastkorrektur und Einzelkorrektur hat die Debug-APK 73.720.505 Byte. Die Play-Verfügbarkeit von Code 6 ist unbestätigt. Keine Kameraberechtigung, keine allgemeinen Speicher-, Medien-, Werbe-ID- oder Kaufberechtigungen im zusammengeführten Release-Manifest. Die Kamera ist als optionale Hardware markiert. Exportiert sind MainActivity und der AndroidX-Empfänger ProfileInstallReceiver mit android.permission.DUMP.

Der [erste Lint-Lauf](../test-results/gradle-release-qa.txt) beanstandete eine implizite Kamerapflicht und die unklare Aktivitätsdeklaration im Netzwerk-Manifest. Kamera-Hardware ist jetzt optional und die Aktivität explizit exportiert. AndroidX ExifInterface wurde auf 1.4.2 aktualisiert. Der erneute Lauf hat 0 Fehler und 60 Warnungen. Vor Freigabe die drei TrustAllX509TrustManager-Funde im Abhängigkeitsbaum von PDFBox auf tatsächliche Verwendung im optimierten Release prüfen. Der Lint-Befund allein weist keine erreichbare Verbindung nach. Das Release-Bundle wurde nicht erzeugt.
## Geräteansichten und separates Erststartpaket

Bei einem kurzen Querformat lag die Aktion zunächst unterhalb des sichtbaren Bereichs. Home.kt nutzt ab 680 dp zwei Spalten. Auf schmalen Geräten mit weniger als 610 dp Höhe oder ab 130 Prozent Schriftgröße steht die PDF-Aktion vor dem Profil. [Die zehn Konfigurationen](../test-results/device-grid/checks.txt) fanden den Dokumentordner und die PDF-Aktion jeweils direkt. Die [20 Aufnahmen](../test-results/device-grid/index.html) zeigen beide Sprachen, kompakte und große Telefone, Tablet, Hoch- und Querformat, Lichtmodi und bis zu 140 Prozent Schriftgröße. Visuell überprüft wurden die Startseiten und die ergänzenden Store-Aufnahmen mit Beispiel, Bibliothek und Eingabeauswahl. Ein Emulator mit veränderter Anzeige ist keine Stichprobe von zehn physischen Geräten.

Reproduktion nur im isolierten, deutsch eingerichteten Handwriting01 mit synthetischem Profil, Dokument „Rechenblatt“, Benutzer 10 und Flugmodus. Die beiden Läufe von [device_grid.py](../verification/device_grid.py) verwenden das Argument `--synthetic`, der zweite zusätzlich `--store`. Nach jedem Lauf wurden die Ausgangswerte für Auflösung, Dichte, Nachtmodus, Sprache und Schriftgröße wiederhergestellt. [screenshot_index.py](../verification/screenshot_index.py) prüft 34 PNGs und erzeugt die Übersichten.

Der [separate Debug-Build](../test-results/gradle-isolated.txt) mit [isolated.gradle](../verification/isolated.gradle) änderte ausschließlich die Test-Paketkennung. com.handscript.app.debug.qa war vor der Installation im Gast nicht vorhanden. Keine Kontodaten oder vorhandenen Profile wurden in dieses Paket übernommen. [Vier UI-Tests](../test-results/android-first-start.txt) bestanden für Erststart, Einrichtung, verlorene Freigabe, Text-Intent und die beschriftete Checkbox. [Neun Offline-Tests](../test-results/android-offline.txt) bestanden für isolierte Altdatenbank, Profilrevision, Import, Schriftproben, defekte, zu große, leere und geschützte Dateien, simulierten Speichermangel, Exportabbruch, erneuten 10- und 30-Seiten-Export und Bild-OCR in DE/EN. Diese 13 Fälle wurden in einem getrennten Lauf geprüft. Beim Zusammenzählen der aktualisierten Suiten ist der Fall editableInk nur einmal zu zählen. Die Abnahme mit TalkBack und einer final signierten Play-Installation steht aus.
## Wiederholung nach den zusätzlichen Rechenregeln und der Stiftkorrektur

[Ausgabe](../test-results/corpus-ink.txt) und [CSV](../test-results/corpus-ink.csv) belegen erneut dieselben 100 SHA-256-Werte und 100 korrekte Resultate. Je 50 deutsche und englische Blätter. Die Testklasse führt nun auch einen gesondert aktivierbaren zweiten Test. Der Hilfsbefehl zum CSV-Schreiben erwartete noch „OK (1 test)“ und wurde für das tatsächlich gemeldete „OK (2 tests)“ korrigiert. Die Zählung verwendet nur die 100 protokollierten Einzelergebnisse. Die beiden neuen Statistik- und Gleichungssystemblätter wurden separat geprüft.

| Messgröße | Median | 95. Perzentil | Maximum |
|---|---:|---:|---:|
| Import ms | 663,5 | 744 | 793 |
| Lösen und Layout ms | 8 | 14 | 63 |
| Export ms | 8 | 10 | 18 |
| Größe in Byte | 22203 | 26718 | 28958 |
| PSS in KiB | 185317,5 | 201361 | 201361 |
| Gesamtzeit ms | 680 | 758 | 860 |

Die Laufzeiten hängen von Gerätelast und bereits geladenen Bibliotheken ab. Der Abstand zum ersten Lauf belegt keinen isolierten Geschwindigkeitsgewinn. Die beiden Zeitreihen sind aus demselben Emulator. Nach gleichzeitiger Bearbeitung der Spracherkennung und des dazugehörigen Tests war der erste Release-Durchlauf unvollständig. Beim erneuten Build mit synchronisiertem Quellstand bestanden alle Sprachtests.
- Nach der InkList-Korrektur bestanden 33 ausgewählte Android-Fälle einschließlich sechs Auth-Tests, InkTapTest und editableInk. Die vier UI- und neun Offline-Tests des Zusatzpakets sowie die beiden separaten PDF-Prüfungen sind separat protokolliert. Zu diesem Zeitpunkt liefen je 249 JVM-Tests erfolgreich. Der aufgetretene Drittabhängigkeitsbefund ist in [V9](V09_DATENSCHUTZ.md) bewertet.
## Bedienbarkeit und Vorschau

Bei mehreren Bedienelementen lagen die rechnerischen Textkontraste unter dem internen Prüfwert 4,5 zu 1. Das helle Ende des Primärverlaufs hatte zu Weiß 3,81 und erreicht nun 5,01. Die dunkle Profilfläche erhöhte den Kontrast der Beschriftung von 3,22 auf 6,33. Beim hellen Statuswort auf der Profilkarte stieg er von 4,29 auf 5,24. Der Profilknopf spricht auch mit Namensinitiale „Mein Profil“ bzw. „My profile“. Rolle, Klick, Name, 48 dp und beide Farbschemata sind in [StudioAccessibilityTest](../../android/app/src/androidTest/java/com/handscript/app/StudioAccessibilityTest.kt) geprüft. Dies betrifft die getesteten Farbkombinationen und ersetzt keinen manuellen TalkBack-Test.

Auf dem Zwischenstand mit unveränderter Geometrie meldete die Android-Hierarchie für [sichtbare Aktionen](../test-results/targets.txt) in der Übersicht eine kleinste Seite von 48 dp und in der Vorschau 47,6 dp. Die 125 Pixel bei 420 dpi ergeben eine Differenz von einem Pixel zur nominalen 48-dp-Fläche. Andere Dialoge und Motoriktests mit Anwendern stehen aus.

[preview_cpu.py](../verification/preview_cpu.py) öffnete im isolierten Gast dreimal die gespeicherte Kopie „Rechenblatt“. Vom simulierten Antippen bis zum ersten gefundenen unveränderten Vorschauausschnitt vergingen [1135, 1152 und 1135 ms](../test-results/preview-cpu.csv). Dabei verbrauchte der Hauptprozess 1110, 970 und 980 ms CPU-Zeit (Nutzer- plus Systemzeit aus /proc, 100 Ticks je Sekunde). Diese Messung umfasst ADB und Bildschirmabruf. Sie liefert eine obere Grenze für das Wiederöffnen einer gespeicherten Lösung und keine Zeit für einen Erstimport oder eine Cloud-Antwort. Die Prüffläche stimmt in allen drei Aufnahmen mit der Referenz überein. Akku und reale Geräte bleiben offen.

Der Zwischenlauf mit [35 Android-Tests](../test-results/android-qa.txt) umfasst die vorigen 33 Fälle und zwei neue Prüfungen zur Bedienbarkeit. Die beiden Rechenblätter wurden nochmals exportiert. Die Eingabeprüfsummen und die Kontrollwerte für die Tinte sind unverändert. [android_checks.py](../verification/android_checks.py) unterstützt auf dem isolierten AVD die getrennten Argumente `local`, `structured` und `digital`.
- Getrennter 100er-Lauf nach Farbkorrektur über android_checks.py digital. Die damalige Auswertung belegte wieder 100 identische Eingaben und 100 korrekte lokale Ausgaben. Die Gesamtzeit aus Import, Lösung mit Layout und Export lag im Median bei 626 ms und im 95. Perzentil bei 757 ms. Die Hausaufgaben enthalten fünf unterschiedliche Rechenmuster, keine echten KI-Antworten.
## Stand nach Einzelkorrektur

Die [Android-Suite](../test-results/android-qa.txt) enthält jetzt 37 Fälle. Sie umfasst den vorherigen Lauf und zwei Tests des Korrekturdialogs. Die beiden Dialogfälle wurden zunächst separat wiederholt. Beide sind in den 37 Prüfungen enthalten. Ein Test hatte gezeigt, dass bei einem mehrzeiligen Einfügen die Bestätigung noch aktiv bleiben konnte. Die Eingabe bleibt nun zur Korrektur sichtbar. Eine erneute Prüfung über denselben Compose-Test bestätigt die gesperrte Aktion bei mehr als einer Zeile. Nach der Umstellung des Vorschauergebnisses wurden die älteren Testzugriffe in HomeworkTest und PersonalExportTest angepasst. Beide Testklassen wurden kompiliert. Die vom Vorhandensein persönlicher Testdateien abhängigen Methoden wurden dabei nicht ausgeführt.

Je 254 JVM-Tests unter Debug und Release sowie 168 Deno-Tests bestanden. Die XML-Summen zählen keine übersprungenen oder fehlgeschlagenen JVM-Fälle. Neben den 37 Android-Tests liegen separate Protokolle für das Erststartpaket, die [beiden strukturierten Aufgabenblätter](../test-results/android-structured.txt) und den [100er-Lauf](../test-results/corpus-final.txt) vor. Der Test zu den beiden Blättern umfasst eine einzige Testmethode. Die [zugehörigen Lösungen](V05_EINGABE.md) wurden erneut als Dateien aus der privaten Android-Testablage entnommen. Kein Live-Modell, keine kostenpflichtige Transaktion.

## Letzter Test nach Einzelkorrektur und Prüfung des Speicherplatzes

Die [finalen Messdaten](../test-results/corpus-final.csv) enthalten 100 verschiedene Eingaben. Alle SHA-256-Werte der Eingaben stimmen einzeln in Reihenfolge, Sprache und Sollwert mit dem Erstlauf überein. Alle 100 Durchgänge bestanden. Zeiten des Debug-Prozesses im Emulator, ausgewertet ohne die UI-Auswahl oder Wartezeit eines externen Dienstes. p95 ist der aufgerundete Rang der sortierten Messwerte.

| Messgröße | Median | p95 | Maximum |
|---|---:|---:|---:|
| Import in ms | 910,5 | 1.834 | 3.700 |
| Lösen und Layout in ms | 10 | 29 | 271 |
| PDF-Export in ms | 9 | 23 | 32 |
| Gesamt je Blatt in ms | 932,5 | 1.877 | 4.003 |
| Ergebnisgröße in Byte | 22.203 | 26.718 | 28.958 |
| PSS in KiB, zehn Stichproben | 181.258,5 | 189.282 | 189.282 |

Parallel liefen zeitweise ein R8-Build und UI-Prüfungen. Die Zeiten sind deshalb kein isolierter Vorher-Nachher-Vergleich. Das Ergebnis ist auf diese 100 kleinen Rechenblätter und das synthetische Profil beschränkt. Der Import beansprucht den größten Teil der Laufzeit. Den Erfolg der freien Handschrifterkennung zeigt der [getrennte Vergleich](../test-results/recognition.md).

## Speicherplatz vor Fotoimport und PDF-Aufbereitung

Vor jeder Übernahme eines Fotos und vor dem Kameraaufruf prüft WorksheetImages den Platz für die nächste Datei von maximal 16 MiB und den Arbeitsbereich von 48 MiB für PdfInput. Vor dem Schreiben der lokalen Zwischen-PDF prüft die App die kumulierten JPEG-Daten zuzüglich 64 KiB für die Struktur und den Arbeitsbereich erneut. Die Meldung empfiehlt, Platz zu schaffen oder eine Seite zu entfernen. Die Prüfung ist eine Momentaufnahme. Andere Prozesse können während der Verarbeitung Speicherplatz belegen.

Zwei zusätzliche Fälle in WorksheetImagesTest simulieren die Unterschreitung der Grenze vor dem Öffnen eines Anbieters und beim Aufbau des Zwischen-PDFs. Die bereits ausgewählte Fotodatei bleibt erhalten. Der zweite Test prüft auch das Aufräumen der temporären Ausgabe. Die simulierten Grenzfälle prüfen die Ausnahme und Dateien, nicht die Anzeige auf einem real gefüllten Gerät.

[39 Android-Tests](../test-results/android-qa.txt) nach Installation der aktualisierten Debug-APK bestanden. Die beiden strukturierten Blätter und alle 100 PDF-Importe liefen erneut. [254 Tests pro JVM-Variante](../test-results/gradle-acceptance.txt) und [175 Backend-Tests](../test-results/deno-final.txt) bestanden. [Release-Lint](V10_LINT.md) meldet nach Umstellung der geteilten Bilder auf eine unveränderliche Listenschnittstelle 59 Warnungen und 0 Fehler. Der aktuelle Debug-Build ist 73.721.442 Byte groß. [Prüfsumme](../test-results/release-manifest.txt)

## Erholung nach absichtlichem Absturz

Aus der Übersicht des isolierten Android-Testnutzers die gespeicherte „Korrektur · Rechenblatt“ geöffnet und den Vorschauzustand erfasst. Über `am crash --user 10` ausschließlich die Prozess-ID des Debug-Pakets beendet. Nachgewiesen wurden das Ende des alten Prozesses, ein Kaltstart und eine neue Prozess-ID. Das vorhandene Profil und die Korrektur waren weiterhin verfügbar. Die Speichern-Aktion erschien erneut und die RGB-Werte im Ausschnitt x 70 bis 529, y 735 bis 1179 stimmten pixelgenau überein. Es wurde ein bereits gespeichertes Dokument geprüft. Das Verhalten während einer laufenden Datenbanktransaktion bleibt separat zu prüfen.

[Messung](../test-results/recovery.txt) · [Vorschau nach Absturz](../test-results/after-crash.png) · [Getrennte Abnahme der optimierten Variante](RC01_PROBELAUF.md)

Der [Systemneustart](RC01_PROBELAUF.md) auf einem eigenen leeren Emulator bestätigte die Erststartentscheidung und den lokalen Anzeigenamen der optimierten APK. Eine Akkumessung erfordert ein reales Testgerät. Die CPU-Stichproben des Emulators lassen sich nicht belastbar in Energieverbrauch umrechnen.

## Letzter Prüflauf nach den V3- und Profiländerungen

Die zuvor genannten historischen Zwischenstände sind durch folgende Wiederholung ergänzt. [Gradle](../test-results/gradle-v3-acceptance.txt) mit 262 [Debug-JVM-Tests](../test-results/jvm.txt), 255 [Release-JVM-Tests](../test-results/jvm-release.txt) und [42 Android-Tests](../test-results/android-qa.txt) ohne Fehler. Sieben zusätzliche Tests betreffen die Kaufanbindung im Debug-Build. [Release-Lint](V10_LINT.md) mit 59 Warnungen und 0 Fehlern. [183 lokale Backend-Tests](../test-results/deno-verified.txt) und [zwei zusätzliche Sperrprüfungen](../test-results/v3-gate.txt) bestanden.

Separat [100 von 100 PDF-Eingaben](../test-results/corpus-final.txt) erfolgreich, je 50 auf Deutsch und Englisch mit denselben Eingabedateien wie beim Erstlauf. Die Tabelle zu corpus-final.csv zeigt die aktualisierten Messwerte. Die beiden strukturierten Rechenblätter liegen auch mit dem persönlichen Profil vor, [Deutsch](../comparisons/personal/personal-de-answers.pdf) und [Englisch](../comparisons/personal/personal-en-answers.pdf). Der einzelne [echte Modellversuch](../../Ergebnis_V3/Testbericht_V3.md) und die [Updateprobe mit Fokusprüfung](RC01_UPDATE.md) liefen separat. Der optimierte Update-Build ist keine Freigabe für Play.
