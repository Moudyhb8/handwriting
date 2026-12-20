# Geräte- und PDF-Prüfung · 20.12.2026

Sämtliche Dateien und Profile sind synthetisch. Kein Goodnotes- oder Personentest. Der [Rundgang](../../Bilder_APP/index.html#rc1) beginnt mit den zehn neuen Aufnahmen und enthält danach historische Abläufe. Die aktuellen Store-Bilder stehen unter [play/de](play/de) und [play/en](play/en).

## Testmatrix

| Lauf | Konfiguration | Ergebnis |
| --- | --- | --- |
| [JVM Debug](reports/testDebugUnitTest.zip) und [Release](reports/testReleaseUnitTest.zip) | HW_OCR=true, HW_AUTH=false | je 168 bestanden, keine Fehler oder Auslassungen |
| [Medium_Phone](reports/android-avd.txt) | Android 17, API 37, x86_64, Flugmodus, com.handscript.app.debug | 29/29 in 82,968 s |
| [Galaxy A51](reports/android-a51.txt) | SM-A515F, Android 12, separate ID com.handscript.app.a51test | 29/29 in 198,619 s |
| [Release aus dem AAB](reports/test-apk.txt) | com.handscript.app, R8, API 37, universelle APK von bundletool mit lokalem Testschlüssel | Update und Neuinstallation, Deutsch und Englisch |
| [Build](reports/build.txt), [Archiv](reports/regression.txt), [RC](reports/rc-check.txt) | Lint, Testberichte, PDF-Prüfung, Store-Bilder, Manifest, native Bibliotheken und R8 | siehe Einzelberichte |

Die AndroidJUnitRunner-Suiten nutzen die instrumentierbare Debug-App mit identischen Funktionsschaltern. Die minifizierte Release-APK wurde separat über die Android-Oberfläche geprüft. Das Galaxy bekam ausschließlich temporäre Testpakete. Beide wurden nach Sicherung der synthetischen Belege entfernt. Die vorherige App com.handscript.app.debug war anschließend weiterhin installiert. Keine persönlichen Dateien gelesen oder übertragen.

Für den A51-Lauf erhielt der Build ein eigenes Ausgabeverzeichnis im temporären Ordner und ausschließlich für Debug das Suffix .a51test. [Wiederholbares Init-Skript](../../verification/a51.gradle) mit frei wählbarem Ausgabepfad. Vor der Installation Test-IDs in output-metadata.json und freien Paketnamen prüfen. Nur die beiden frisch erstellten Testpakete mit adb -s GERÄT install -t installieren. Der Runner-Aufruf lautet `adb -s GERÄT shell am instrument -w com.handscript.app.a51test.test/androidx.test.runner.AndroidJUnitRunner`. Auf dem entbehrlichen Emulator lautet das Testpaket com.handscript.app.debug.test. Der separate Build lässt sich im Verzeichnis android ausführen.

```powershell
.\gradlew.bat -I ..\verification\a51.gradle assembleDebug assembleDebugAndroidTest -PHW_OCR=true -PHW_AUTH=false --offline --no-build-cache --max-workers=3
```

## Was auf dem Bildschirm geprüft wurde

- Die Vorversion (lokaler Code 1, SHA-256 des AAB `2e40f115d4698dfa5d207286d767795833d34ed91191a54ec9834461b6986b14`) enthielt ein Testprofil „Meine Schrift“ und ein gespeichertes Dokument „Meine Notizen“. Update über bundletool install-apks. Erstinstallation 01:30:43 blieb gleich, Update 01:33:06. Schrift und Vorschau danach geöffnet. Lokaler Testschlüssel auf beiden Seiten. Kein Nachweis einer künftigen Play-Signatur.
- Unter 720 × 1280, Dichte 320 und 150 % Schrift Start, Profil, Vorschau und Stil stichprobenartig geprüft. Bei der Bestätigung unveränderter Seiten ein zweites unbeschriftetes Kontrollkästchen im UI-Baum gefunden. Jetzt eine gemeinsame beschriftete Zeile mit Kontrollkästchenrolle und Zustand. Auf dem letzten Build mit TalkBack und Tastatur [den Fokus geprüft](reports/TalkBack.png). ToggleAccessibilityTest prüft den Zustandswechsel und genau ein umschaltbares Ziel. Keine akustische Abnahme im fensterlosen Emulator.
- Frische Installation im bereits aktiven Flugmodus, ohne Anmeldung. [Mitschrift](../../verification/Mitschrift-Demo.pdf) mit 15 Zeilen. Die lokale OCR lieferte „Ioh sehreibe“. Aus der Einrichtung zurück zur allgemeinen Vorlage, [Demo](../../verification/Demo.pdf) importiert. Über die automatische Dateiauswahl [Lernblatt](pdf/Lernblatt.pdf) und [Worksheet](pdf/Worksheet.pdf) in getrennten Durchläufen geöffnet. Beide im Originalformat mit blauer Tinte gespeichert. [Deutsch](pdf/Mond-Blau.pdf) mit 181 und [Englisch](pdf/Moon-Blue.pdf) mit 155 Masken. Je sieben grafische Elemente an den ursprünglichen Positionen. Keine verbleibenden Computertext-Ausgaben. [Neues Papier](pdf/Moon-A4.pdf) übernimmt 155 Masken plus Seitenzahl. Die App wies konkret auf Seite 1 und den Wegfall von Bildern und Linien hin. Bestätigung vor dem Speichern.
- Auf dem finalen Release außerdem die englische Datenschutzerklärung über „My profile“ geöffnet. Mit der synthetisch ausgefüllten Mathematikvorlage eine [Rechnung](pdf/Rechnung.pdf) als [persönliche PDF](pdf/Rechnung-Ausgabe.pdf) gespeichert. Alle sieben Zeichen als Masken, kein Computertext. Beim anschließenden Öffnen des Lernblatts erschien der Hinweis auf fehlende Buchstaben mit „0 von 8 Buchstaben erkannt“ und „Schriftprobe ergänzen“. Nach Home und erzwungenem Prozessende die App neu geöffnet, dasselbe Profil mit der allgemeinen Vorlage ergänzt und direkt ohne erneute Auswahl die Vorschau des Lernblatts erhalten. „Der Mond“ erschien in der Dokumentliste.
- Weitere Durchläufe während desselben RC-Auftrags vor der letzten Änderung an der Schaltersemantik. OCR-Fehler zu „Ich schreibe“ korrigiert, Wortformen übernommen, keine Einzelbuchstaben freigegeben, weitere Zeile ausgeschlossen. Probe gelöscht. Extern geteilte PDF geöffnet, gedreht, Hintergrund und `am force-stop`, danach aus dem Launcher wieder in die Einrichtung. [Allgemeine Vorlage](pdf/Vorlage.pdf) über den Systemdialog gespeichert, extern mit PyMuPDF [ein a eingetragen](pdf/Einzelprobe.pdf), wieder importiert. „1 von 8 Buchstaben erkannt“, „Schriftprobe ergänzen“, ausgefülltes Blatt übernommen. [Vorschau und Speicherung](pdf/Weiter.pdf) ohne erneute Auswahl, 38 Masken. Die ursprüngliche Freigabe wurde bei der Wiederaufnahme durch die private Kopie ersetzt.
- Eine Android-Freigabe ohne Leserecht zeigte die erneute Auswahl an, danach Vorschau und vorhandenes Profil „Ready“. Zwei Freigaben (24 Seiten und Mond) mit etwa 290 ms Abstand öffneten nacheinander, beide Dokumente standen in der Historie. Kein Versprechen einer unbegrenzten Warteschlange. Teilen öffnete das Android-Menü mit genau einer PDF. Kein Versand. Profil gelöscht und bisheriges Dokument mit Hinweis auf erforderliche Schrift geöffnet, danach einzeln gelöscht. Diese Löschprüfung erfolgte beim ersten Update im selben Auftrag.
- Nach Neumischen Überlauf auf Seite 1 bei 100 %, gesperrte Ausgabe trotz bestätigter Originalseiten. „Stelle anzeigen“ sprang zur [Markierung](reports/Markierung.png). Nach Verkleinerung ließ sich [die Ausgabe](pdf/Angepasst.pdf) speichern. Seiten 2, 4 und 5 der Ebenen-Eingabe blieben pixelgleich. Der Vergleich prüft das gerenderte Bild mit demselben PyMuPDF-Renderer.

## PDF-Messungen und Grenzen

Die [neue Eingabe](../../android/app/src/androidTest/assets/rc-layout.pdf) enthält zwei Spalten, ein Arbeitsblatt mit Hochstellung, Funktion und sechs Tabellenlinien. Der Android-Test prüft die Lesereihenfolge und die 12-pt-Hochstellung bei y = 109 pt. [Original](pdf/rc-layout-original.pdf) mit 92 und 29 Masken. [Gemischte Seiten](pdf/rc-layers-original.pdf) mit 65 und vier Masken auf den konvertierten Seiten. Medienrahmen, Beschnitt, Drehung, Grafiken, Reihenfolge und unveränderte Seiten verglichen. Bei bewusst auf 72 % skalierter Handschrift betrug die größte gemessene Grundlinienabweichung bei Buchstaben 0,123 pt. Symbolmittelpunkte weichen stärker ab. Eine Handschrift hat andere Konturen als die Eingabeschrift. Auf A4 und Letter je zwei Papiere mit 8 oder 35 mm Rand, acht Ausgaben insgesamt. Die Datei [comparison.csv](pdf/comparison.csv) und sechs Vergleichsexporte belegen sichtbare Unterschiede in beiden Modi bei gleichem Ausgangstext. Gleicher Seed nach Neuladen und erneutem Export im Test stabil.

Die Suiten prüfen unter anderem reine Mathematik, gemischte Aufgaben, Funktionsnamen, ausgelassene Seiten, fehlende Symbole, getrennte und verbundene Zeichen, geschätztes ä und q sowie Vorrang echter Zeichen. Nach der Mathe-Ergänzung bleiben die bisherigen a-Varianten erhalten. Die Heuristik für Wörter ist begrenzt. Komplexe Formelsätze und Tabellen im Originalformat kontrollieren. Wortformen allein reichen für ein Textprofil nicht.

Leere, beschädigte, geschützte, zu große und reine Bilddateien, knapper Speicher, Abbruch, Neuöffnung, Migration und referenzierte Revisionen sind über Fixtures oder injizierte Fehler geprüft. Der Zielschreibfehler wurde über einen versagenden Ausgabestrom simuliert. Ein externer Speicheranbieter kann bei einem Fehler eine unvollständige Kopie zurücklassen. Die App kann eine externe Datei nicht atomar ersetzen. Private Zwischenprodukte werden bei Abbruch und beim Start bereinigt. Geteilte Exportkopien und wartende Importe laufen beim nächsten Start nach 24 Stunden ab. Kein real vollgeschriebenes Gerät. Keine Garantie für beliebige Drittanbieter oder Bildscans als getippte Eingabe.

### 24 Seiten mit wiederverwendetem Bild

[Quelle](../../android/app/src/androidTest/assets/pages24.pdf), 18.734 Byte, Bild 900 × 600, enge Tabelle. Je eine Einzelmessung unter Testlast. Start direkt vor dem Import bei bereits geladenem Profil. Vorschau bis zur ersten mit Hintergrund in doppelter Auflösung gezeichneten Bitmap inklusive Import. Export bis zum Schließen der privaten Datei nach erneuter Aufbereitung. Compose-Aufbau und Android-Dateidialog sind ausgenommen.

| Gerät | Import | Bis Vorschau | Export | Ausgabe |
| --- | ---: | ---: | ---: | --- |
| [API 37](reports/timings-avd.txt) | 4,990 s | 7,003 s | 1,532 s | [319.502 Byte](pdf/pages24-output.pdf) |
| [Galaxy A51](reports/timings-a51.txt) | 18,546 s | 29,060 s | 3,526 s | [318.842 Byte](pdf/pages24-a51.pdf) |

Im Test gab es Fortschrittsmeldungen sowie erfolgreiche Abbrüche beim Import und auf Exportseite 3. Die knapp 29 Sekunden auf dem A51 sind spürbar. Kein gemessener ANR. Keine Hochrechnung auf andere Geräte.

Für die nativen Bibliotheken bestätigt die Bundle-Konfiguration PAGE_ALIGNMENT_16K. Die sechs 64-Bit-ELFs haben mindestens 16.384 Byte PT_LOAD-Ausrichtung. Zwei 32-Bit-ML-Kit-Dateien haben 4.096 Byte. Die universelle APK bestand zipalign -c -P 16 -v 4. Der verwendete Emulator hatte 4-KB-Seiten. Keine Laufzeitmessung mit einem 16-KB-Kernel.
