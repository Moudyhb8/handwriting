# Prüfbericht · Handwriting 1.0.0 (4)

24.12.2026 · [Release](RELEASE.md) · [Prüfsummen](SHA256SUMS.txt) · [Play-Unterlagen](play/README.md)

Geprüft wurde der Arbeitsbaum auf `ai_mode` bei `11d1bea` mit den vorhandenen lokalen Änderungen einschließlich des Rechenmodus, der angepassten Startseite, des Datenschutztexts und der Scan-Korrektur. Der Commit allein bildet den Build nicht ab. Die [Quellprüfsummen](reports/sources.sha256) erfassen App-Quellen und Gradle-Dateien des Prüfstands. AAB und APK sind lokale, von Git ignorierte Ausgaben im Release-Ordner.

## Build und automatisierte Prüfungen

```powershell
Set-Location C:\handwriting\android
.\gradlew.bat :app:testDebugUnitTest --rerun :app:assembleDebug :app:assembleDebugAndroidTest :app:testReleaseUnitTest --rerun :app:bundleRelease :app:lintRelease -PHW_OCR=true -PHW_AUTH=false --max-workers=3 --continue --offline --console=plain
```

| Prüfung | Ergebnis | Nachweis |
|---|---|---|
| Offline-Build mit OCR und R8 | Erfolgreich, 152 Gradle-Aufgaben einschließlich Release-Lint und Bundle | [Build](reports/build.txt), [R8-Zuordnung](reports/mapping.zip) |
| Unit-Tests, Debug | 184, keine Auslassung oder Fehler | [JUnit-XML](reports/testDebugUnitTest.zip) |
| Unit-Tests, Release | Dieselben 184, keine Auslassung oder Fehler | [JUnit-XML](reports/testReleaseUnitTest.zip) |
| Release-Lint | 0 Fehler, 40 Warnungen | [Bericht](reports/lint-release.txt) |
| AndroidJUnitRunner | 36 gemeldet, 0 Fehler, davon drei Tests mit zusätzlichen Eingaben separat aktiviert | [Standardlauf](reports/android.txt) |
| Zusätzliche Android-Läufe | HomeworkTest 2/2, PersonalExportTest 1/1 und ScanTest 2/2. Überlappungen mit dem Standardlauf | [Aufgaben](reports/android-homework.txt), [Profil](reports/android-profile.txt), [Scan](reports/android-table.txt) |
| Bundle, APK und Ressourcen | bundletool 1.18.3 validiert, Prüfsummen, 64-Bit-ELF-Ausrichtung, Assets, R8-Zuordnung und Store-Maße geprüft | [bundletool](reports/bundletool.txt), [Prüfprotokoll](reports/verification.txt), [Konfiguration](reports/config.txt) |
| Signierung | JDK meldet unsigniertes AAB. PowerShell-Syntax und Abweisung des bekannten Testzertifikats geprüft. Kein produktiver Signierlauf | [JDK](reports/unsigned.txt), [Skript](Sign-Upload.ps1) |

Die Android-Instrumentierung verwendet die Debug-Variante mit OCR und gleichem Offline-Manifest. Die unten aufgeführten Bedienabläufe liefen in der aus dem Release-Bundle erzeugten APK. Für die opt-in-Tests wurden das [Prüfskript](../../test_files/Hausaufgaben/pruefen.py), das private Testprofil und die zweite Eingabe aus KI5 sowie `pdf/Scan4.pdf` im privaten Testcache der Debug-App verwendet. Die Runner-Argumente waren `worksheet=yes`, `personal=yes trace=yes reuse=yes example=extra` und `releaseTable=yes`. Der neue Test erwartet die vollständige Tabelle einschließlich 1 und 6.

Von den 40 Warnungen betreffen 27 KTX-Vorschläge, 6 ungenutzte Ressourcen, 2 Speicherabfragen, eine einen veralteten SDK-Vergleich und eine ein Attribut. Drei Hinweise auf `TrustAllX509TrustManager` betreffen die transitive Bouncy-Castle-Bibliothek. Das Offline-Manifest hat keine Internetberechtigung. Diese Hinweise vor einem Netzwerk-Release erneut prüfen.

## Tatsächlich ausgeliefertes Paket und lokaler Installationstest

Aus `android/app/build/outputs/bundle/release/app-release.aab` unverändert kopiert. [Zusammengeführtes Manifest](reports/merged-manifest.xml) und [Manifest im Bundle](reports/manifest.xml) stimmen bei Paket, Version, SDKs und Berechtigungen überein. Nur die app-eigene Berechtigung für interne Receiver ist angefordert. Kein INTERNET, Netzwerkstatus, Kamera, Billing, Konto-Rücksprung oder Debug-Modus. Der PDF-Dienst ist isoliert und privat. ML Kit Latin ist gebündelt. Die Prüfung umfasst auch das Fehlen eingebetteter Test-PDFs und des privaten Profils.

```powershell
Set-Location C:\handwriting\release\play-1.0.0-4
$bt = "$env:TEMP\hw-rc-2012\bt.jar"
java -jar $bt validate --bundle=HANDWRITING-1.0.0-4-unsigned.aab
java -jar $bt build-apks --bundle=HANDWRITING-1.0.0-4-unsigned.aab --output="$env:TEMP\hw-play4-universal.apks" --mode=universal --overwrite
python .\check.py
python .\check_pdf.py
```

Aus dem APKS-Archiv wurde `universal.apk` entnommen. bundletool verwendete ausschließlich für diese APK das lokale Android-Testzertifikat. [apksigner](reports/test-apk.txt) bestätigt die Signatur, [zipalign](reports/zipalign.txt) die Ausrichtung mit `-c -P 16 -v 4`. Die 64-Bit-Bibliotheken für arm64-v8a und x86_64 haben mindestens 16.384 Byte Segmentausrichtung. Der [installierte APK-Hash](reports/installed.txt) stimmt mit der lokalen Universal-APK überein. Die spätere Signatur mit dem Upload-Schlüssel und die von Play generierten Split-APKs sind ungeprüft.

**Testumgebung.** Temporärer Medium_Phone, API 37, x86_64, Flugmodus an, WLAN aus. Kein physisches Gerät über ADB verfügbar. Systemseitengröße 4096 Byte, daher nur statische 16-KB-Prüfung. Das einzige lokal installierte Emulatorimage wurde als schreibgeschützte Sitzung gestartet. Keine persönlichen App-Daten auf vorhandenen Geräten verändert.

1. [RC2-Test-APK](../rc2/pilot/HANDWRITING-RC2-test.apk) mit Code 3 installiert. Die ausgefüllte [synthetische Vorlage](../rc2/pilot/Moderation/Demo.pdf) als „Meine Schrift“ gespeichert und „Der Mond“ umgewandelt. [Bestand](screens/RC2-Bestand.png) und [Vorschau](screens/RC2-Vorschau.png) gesichert.
2. Prozess beendet und mit `adb -s emulator-5560 install -r` auf die gebaute Universal-APK aktualisiert. Der [Zeitstempel der Erstinstallation](reports/update.txt) blieb unverändert. [Profil und Dokument](screens/Update.png) waren vorhanden. „Der Mond“ ließ sich [wieder öffnen](screens/Update-Vorschau.png), einschließlich Grafik und Handschrift. Dieser Test prüft die Migration der lokal testsignierten Installationen.
3. Nur den hier angelegten Testbestand im AVD entfernt. [Neuinstallation](reports/fresh.txt) im Flugmodus. [Erststart](screens/Erststart.png) ohne Anmeldung, Vorlage als „Demo“ importiert, [englische PDF](pdf/ParkEN.pdf) gewählt und [Vorschau](screens/ParkEN.png) geprüft. Das System-Teilen einer [deutschen PDF](pdf/ParkDE.pdf) führte zur normalen Umwandlung. Papier auf kariert, Tinte auf Blau, Vorschau, Speichern im Android-Dateidialog und [Teilen-Menü](screens/Teilen.png) geprüft. Kein Versand.
4. Über „Hausaufgaben lösen“ die drei folgenden neuen Blätter gewählt. In den öffentlichen Aufnahmen sind ausschließlich synthetische Beispiele zu sehen. Für den zusätzlichen Grenztest wurde das vorhandene [JSON-Profil](screens/Profilimport.png) als „Notizen 18.075“ importiert. Die interne Prüfung ersetzt keinen Pilot mit echten Teilnehmern.

## Ergebnisse aus der Release-App

Alle vier Ausgaben wurden mit „PDF speichern“ im Systemdialog gespeichert, unverändert aus dem Emulator kopiert und im Android-PDF-Viewer von Google Docs sowie mit PyMuPDF geöffnet. [Messprotokoll und SHA-256](reports/pdf.txt). Das [Prüfskript](check_pdf.py) benötigt PyMuPDF, hier 1.26.7. Es prüft Geometrie, Masken und die unabhängigen Rechenwerte. Die sichtbaren Zeichen und Hinweise wurden zusätzlich im gerenderten Blatt gelesen.

**Umwandlung.** [Ausgabe mit Tabelle](pdf/Park-Ausgabe.pdf) · [Vorschau](play/de/01-Ergebnis.png) · [zweiter Viewer](screens/Viewer-Park-Ausgabe.png). Alle 154 sichtbaren Zeichen haben je eine Maske. Zwölf Zellen und neun Rahmenlinien liegen an den ursprünglichen Positionen. 10:10 Tor Start, 10:30 See Skizze und 11:00 Eiche Pause stimmen mit der Eingabe überein.

**Neues nummeriertes Übungsblatt.** [Eingabe](pdf/Uebung.pdf) · [Vorschau](play/de/05-Uebung.png) · [Ausgabe](pdf/Uebung-Ausgabe.pdf) · [Viewer](screens/Viewer-Uebung-Ausgabe.png). Die synthetischen Testdateien und die [Referenz](pdf/reference.json) wurden außerhalb der App mit [fixtures.py](fixtures.py) erstellt. Die App erhielt nur die PDFs. Alle fünf Ergebnisse stimmen. Bruchstriche, Wurzel, Hochzahl, Euro und die Tabelle sind sichtbar. Das [englische Blatt](pdf/Practice.pdf) wurde zusätzlich in der [englischen Vorschau](play/en/05-Exercises.png) geprüft.

| Aufgabe | Unabhängige Kontrolle | Im Lösungsblatt |
|---|---|---|
| 1a | 4 × 7 − 6 = 22 | x = 7 |
| 1b | 2/3 + 1/6 = 4/6 + 1/6 | 5/6 |
| 2 | Sechsmal 4 Euro | 24 Euro |
| 3 | √36 + 5² = 6 + 25 | 31 |
| 4 | 4x + 2 für 1, 2, 4 | 6, 10, 18 |

**Scan ohne Textebene.** [Eingabe](pdf/Scan4.pdf) · [Hinweis](screens/Scan-Pruefung.png) · [Ausgabe](pdf/Scan-Ausgabe.pdf) · [Viewer](screens/Viewer-Scan-Ausgabe.png). Bei 1b war der erste Bruch verdeckt. Die Vorschau nennt Seite 1 und Aufgabe 1b. Im Export steht „Original prüfen auf Seite 1“. Die vier übrigen Ergebnisse sind korrekt. Im ersten Versuch fehlte die erste Wertespalte. Nach der [Korrektur](reports/scan-regression.md) stimmen die zehn Zeichenmasken der beiden Tabellen zellenweise überein. Das [OCR-Protokoll](reports/table-result.txt) enthält die vollständige Kopfzeile.

**Zwei Seiten mit unlösbaren Teilaufgaben.** [Eingabe](pdf/Grenzen.pdf) · [Hinweise](screens/Grenzen.png) · [interne Ausgabe](pdf/Grenzen-Ausgabe.pdf) · [Viewer](screens/Viewer-Grenzen-Ausgabe.png). Fehlendes Diagramm auf Seite 1 bei 1b und nicht ganzzahlige Lösung für 2x + 1 = 6 auf Seite 2 bei Aufgabe 4 blieben ausdrücklich offen. Die vier übrigen Ergebnisse 63 ÷ 9 = 7, 12 + 30 = 42, 18 × 3 = 54 und 81 − 7 = 74 sind korrekt. Die Vorschau nennt 112 von 136 Zeichen aus dem Profil und weist auf Ergänzungen hin. Diese Aufnahmen und die Ausgabe sind privat und fehlen im Store-Archiv.

## Entscheidung zum Umfang

Der Modus bleibt für klar nummerierte einfache Übungen aktiv. Die [Startseite](play/de/02-Start.png) benennt den Umfang vor der Wahl. Der Rechenteil deckt jeweils eine Grundoperation mit ganzzahligem Ergebnis, lineare Gleichungen der Form ax + b = c mit ganzzahliger Lösung, Addition und Subtraktion zweier einfacher Brüche, exakte Quadratwurzeln auch mit addierten oder subtrahierten Quadraten und Kuben sowie lineare Wertetabellen mit x-Zeile ab. Für einzelne deutsche und englische Preis-, Weg- und Geschwindigkeitsfragen kombiniert er einen lokalen Naive-Bayes-Klassifikator mit Prüfungen der Zahlen und Einheiten. Keine generative KI und keine externe KI-API.

Mehrdeutige Fragen, falsche OCR-Ziffern, komplexe Anordnungen und fehlende Aufgabennummern können zu Fehlern oder Auslassungen führen. Ein formal nachgerechnetes Ergebnis bestätigt die Erkennung der Aufgabe nicht. Die Tests belegen die beschriebenen Beispiele. Ein allgemeines Modell für beliebige Schulaufgaben fehlt und ist kein Bestandteil dieser Version.
