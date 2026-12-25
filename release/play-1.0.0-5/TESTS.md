# Prüfbericht · Handwriting 1.0.0 (5)

24.12.2026 · [Release](RELEASE.md) · [Prüfsummen](SHA256SUMS.txt) · [Play-Unterlagen](play/README.md)

Geprüft wurde der Arbeitsbaum auf `ai_mode` bei `0c06f02`. Der Commit bildet den Sprachstand ab. Die [Quellprüfung](reports/i18n-audit.txt) erfasst die Übersetzungspaare im App-Code. AAB und APK sind lokale, von Git ignorierte Ausgaben im Release-Ordner. Die Android-Bedienabläufe liefen in der aus diesem Bundle erzeugten [Test-APK](HANDWRITING-1.0.0-5-test.apk).

## Build und automatisierte Prüfungen

```powershell
Set-Location C:\handwriting\android
.\gradlew.bat :app:testDebugUnitTest --rerun :app:assembleDebug :app:assembleDebugAndroidTest :app:testReleaseUnitTest --rerun :app:bundleRelease :app:lintRelease -PHW_OCR=true -PHW_AUTH=false --max-workers=3 --continue --offline --console=plain
```

| Prüfung | Ergebnis | Nachweis |
|---|---|---|
| Offline-Build mit OCR und R8 | Erfolgreich | [Build](reports/build.txt), [R8-Zuordnung](reports/mapping.zip) |
| Unit-Tests, Debug | 190, keine Auslassung oder Fehler | [JUnit-XML](reports/testDebugUnitTest.zip) |
| Unit-Tests, Release | Dieselben 190, keine Auslassung oder Fehler | [JUnit-XML](reports/testReleaseUnitTest.zip) |
| Release-Lint | 0 Fehler, 42 Warnungen | [Bericht](reports/lint-release.txt) |
| AndroidJUnitRunner | 36 gemeldet, 0 Fehler | [Standardlauf](reports/android.txt) |
| Zusätzliche Android-Läufe | HomeworkTest 2/2, PersonalExportTest 1/1 und ScanTest 2/2 | [Aufgaben](reports/android-homework.txt), [Profil](reports/android-profile.txt), [Scan](reports/android-table.txt) |
| Bundle, APK und Ressourcen | bundletool 1.18.3, Prüfsummen, 16-KB-Ausrichtung, Store-Maße, beide Sprachen im Bundle | [bundletool](reports/bundletool.txt), [Konfiguration](reports/config.txt), [Installation](reports/installed.txt) |
| Signierung | JDK meldet unsigniertes AAB. Kein produktiver Signierlauf | [JDK](reports/unsigned.txt), [Skript](Sign-Upload.ps1) |

`LanguageTest` prüft die Vorrangregel App-Sprache vor Gerätesprache, den englischen Fallback, die Übernahme der Blatt-Sprache und den Wechsel gespeicherter Hinweise ohne Änderung des Arbeitsblatts. Im Code liegen 341 Übersetzungspaare. Drei Paare sind absichtlich gleich: `Original`, `Layout` und `PDF`. Gemischte deutsche und englische UI-Sätze wurden nicht gefunden.

## Tatsächlich ausgeliefertes Paket und lokaler Installationstest

Aus dem Release-Bundle unverändert übernommen. [Zusammengeführtes Manifest](reports/merged-manifest.xml) und [Manifest im Bundle](reports/manifest.xml) stimmen bei Paket, Version, SDKs und Berechtigungen überein. `android:localeConfig` verweist auf Deutsch und Englisch. Sprachsplits sind im Bundle deaktiviert. Nur die app-eigene Berechtigung für interne Receiver ist angefordert.

```powershell
Set-Location C:\handwriting\release\play-1.0.0-5
python .\check.py
python .\check_pdf.py
```

Die [installierte APK](reports/installed.txt) hat denselben SHA-256 wie die lokale Universal-APK. Flugmodus an, WLAN aus, API 37, x86_64. Systemseitengröße 4096 Byte, daher nur statische 16-KB-Prüfung. Kein physisches Gerät über ADB.

Nach dem Update von Code 4 auf 5 blieb der [Zeitstempel der Erstinstallation](reports/update.txt) unverändert. Der anschließende Sprachwechsel und die Erststarts mit geleerten App-Daten prüfen die Release-APK getrennt davon.

## Sprachen in der Release-App

Beim ersten Start gilt die Android-App-Sprache, sonst die erste Gerätesprache. Deutsch bleibt Deutsch. Jede andere Sprache führt zu Englisch.

| Ausgangslage | Erwartete Oberfläche | Nachweis |
|---|---|---|
| Gerät `de-DE`, keine App-Sprache | Deutsch | [Erststart](screens/Erststart-DE.png), [Text](reports/Erststart-DE.txt) |
| Gerät `en-US`, keine App-Sprache | Englisch | [Erststart](screens/Erststart-EN.png), [Text](reports/Erststart-EN.txt) |
| Gerät `fr-FR`, keine App-Sprache | Englisch | [Erststart](screens/Erststart-FR.png), [Text](reports/Erststart-FR.txt) |
| Gerät `fr-FR`, App-Sprache Deutsch | Deutsch | [Erststart](screens/Erststart-FR-AppDE.png), [Text](reports/Erststart-FR-AppDE.txt) |
| Gerät `de-DE`, App-Sprache Englisch | Englisch | [Erststart](screens/Erststart-DE-AppEN.png), [Text](reports/Erststart-DE-AppEN.txt) |

Unter „Mein Profil“ stehen Gerätesprache, Deutsch und Englisch. Nach dem Wechsel von Englisch auf Deutsch blieben Profil „Demo“, der Dokumenttitel „A day in the park“ und die englische Seite erhalten. [Start nach Wechsel](screens/Lang-DE-Home.png), [englische Seite in deutscher Oberfläche](screens/Lang-DE-DocEN.png), [Spracheinstellung](screens/Lang-DE-Profil.png). Der Rückweg nach Englisch behielt „Lösungen“ und „Solutions“ in der Liste. [Start](screens/Lang-EN-Home.png), [Profil](screens/Lang-EN-Profil.png).

Store-Aufnahmen in beiden Sprachen: [Start DE](play/de/02-Start.png) · [Start EN](play/en/02-Home.png) · [Einrichtung DE](play/de/03-Profil.png) · [Einrichtung EN](play/en/03-Profile.png) · [Stil DE](play/de/04-Stil.png) · [Stil EN](play/en/04-Style.png) · [Sprache DE](play/de/06-Sprache.png) · [Sprache EN](play/en/06-Language.png).

## Deutscher und englischer Release-Lauf

Beide Läufe begannen mit geleerten App-Daten in der jeweiligen Gerätesprache. Vorlage importieren, Profil speichern, getippte PDF umwandeln, Hausaufgaben lösen und PDF speichern liefen in derselben Release-APK.

**Schrifteinrichtung.** Deutsch speichert das Profil als „Meine Schrift“ und zeigt „Handschrift bereit“. [Probe DE](screens/Erststart-DE-Probe.png). Englisch speichert „My writing“ und zeigt „Handwriting ready“. [Probe EN](screens/Erststart-EN-Probe.png). Die Vorlagen heißen `Handwriting-Komplett.pdf` und `Handwriting-Complete.pdf`. [Blatt DE](pdf/Handwriting-Komplett.pdf) mit „Meine Schrift“ und „Schreibe mit dunkler Tinte“. [Blatt EN](pdf/Handwriting-Complete.pdf) mit „My handwriting“ und „Use dark ink“. Die Einrichtungsseiten: [Vorlagen DE](screens/Vorlagen-de.png), [Vorlagen EN](screens/Vorlagen-EN-now.png), [Handschrift DE](reports/Hand-DE.txt), [Handschrift EN](reports/Hand-EN-now.txt), [Stil DE](screens/Stil-DE.png), [Stil EN](reports/Stil-EN.txt).

**PDF-Umwandlung.** Die App übersetzt den Blattinhalt nicht. [ParkDE](pdf/ParkDE.pdf) bleibt „Ein Tag im Park“ in der [deutschen Vorschau](screens/PDF-DE-now.png) und im [Export](pdf/Erststart-DE-Park-Ausgabe.pdf) mit 154 Zeichenmasken. [ParkEN](pdf/ParkEN.pdf) bleibt „A day in the park“ in der [englischen Vorschau](screens/PDF-EN-now.png) und im [Export](pdf/ParkEN-Erststart-Ausgabe.pdf) mit 157 Zeichenmasken. Dieselbe englische Seite blieb nach dem Wechsel auf Deutsch englisch. [Lang-DE-DocEN](screens/Lang-DE-DocEN.png). Store: [Ergebnis DE](play/de/01-Ergebnis.png) · [Result EN](play/en/01-Result.png).

**Hausaufgabenmodus.** Neue Lösungen folgen der erkannten Blatt-Sprache. Die Oberfläche folgt der App-Sprache.

| Blatt | App-Sprache | Lösung | Nachweis |
|---|---|---|---|
| [Uebung.pdf](pdf/Uebung.pdf) | Deutsch | „Lösungen“, „Gemeinsamer Nenner“, „Ergebnis 24 Euro“ | [Vorschau](screens/Erststart-DE-Uebung.png), [Export](pdf/Uebung-Ausgabe.pdf), 191 Masken |
| [Practice.pdf](pdf/Practice.pdf) | Englisch | „Solutions“, „Common denominator“, „Result 24 euros“ | [Vorschau](screens/Erststart-EN-Practice.png), [Export](pdf/Practice-Erststart-Ausgabe.pdf), 189 Masken |
| Practice.pdf | Deutsch | Englische Lösung, deutsche Knöpfe | [Vorschau](screens/Practice-AppDE-now.png) |
| Uebung.pdf | Englisch | Deutsche Lösung, englische Knöpfe | [Vorschau](screens/Uebung-AppEN-now.png) |
| [Neutral.pdf](pdf/Neutral.pdf) | Deutsch | „Lösungen“, „Gemeinsamer Nenner 6“ | [Vorschau](screens/Neutral-DE-now.png) |
| Neutral.pdf | Englisch | „Solutions“, „Common denominator 6“ | [Vorschau](screens/Neutral-EN-now.png), [Text](reports/Neutral-EN-now.txt) |

Die unabhängigen Rechenwerte bleiben  x = 7, 5/6, 24 Euro, 31 und die Wertetabelle 6, 10, 18. Store: [Übung DE](play/de/05-Uebung.png) · [Exercises EN](play/en/05-Exercises.png).

**Export.** „PDF speichern“ und „Save PDF“ öffneten den Systemdialog. Die Dateien `hausaufgaben_loesung.pdf` und `homework_solutions.pdf` wurden unverändert übernommen. Die Vorlagenexporte behielten die lokalisierten Dateinamen.

**Fehler.** Scan4.pdf im Modus für getippte PDFs zeigte „Getippte PDF benötigt“ bzw. „Typed PDF required“. [Dialog DE](screens/Fehler-DE-now.png), [Dialog EN](screens/Fehler-EN-now.png).

## Store-Texte

Titel, Kurzbeschreibung, Volltext und Versionshinweise nennen den Sprachwechsel, die unveränderte PDF-Sprache und die Blatt-Sprache der Lösungen. [Deutsch](play/README.md) und [Englisch](play/README.md) liegen mit sechs RGB-Aufnahmen je 1080 × 1920 vor. Die Datenschutzentwürfe bleiben bei Version 1.0.0 (5) und den markierten Anbieterlücken.

Im finalen Release-Build fehlten keine Übersetzungen und es standen keine gemischten UI-Texte. Das AAB blieb deshalb unverändert. SHA-256 `d1b0e6708523315205729c09676140f105de84b299870694ccacd9c2fdd5fbb6`.

Am selben Tag wurde die installierte Test-APK mit Hash `e96a7170ec50f8a4d91d7f4c957be0dd1a86f7464931fcdf157fb96b5a575cd5` erneut durchlaufen. Deutsch: Neutral.pdf erzeugte „Lösungen“ und „Gemeinsamer Nenner 6“. [Live DE](screens/Live-DE-Neutral.png). Englisch: Practice.pdf und Neutral.pdf erzeugten „Solutions“ sowie „Common denominator“. [Live Practice](screens/Live-EN-Homework.png), [Live Neutral](screens/Live-EN-Neutral.png). Die Rechenwerte blieben x = 7, 5/6, 42 und auf Practice zusätzlich 24 euros sowie 31.

Die Ausgaben von `check.py` und `check_pdf.py` stehen in [verification.txt](reports/verification.txt). Die Dateiliste mit SHA-256 steht in [SHA256SUMS.txt](SHA256SUMS.txt). `check_pdf.py` prüft für Neutral Englisch sowohl den früheren Lauf `Neutral-en.txt` als auch den Nachlauf `Neutral-EN-now.txt`.

## Entscheidung zum Umfang

Der lokale Rechenmodus bleibt für klar nummerierte einfache Übungen aktiv. Die Startseite nennt den Umfang vor der Wahl. Mehrdeutige Fragen, falsche OCR-Ziffern und fehlende Aufgabennummern können zu Fehlern oder Auslassungen führen. Die Tests belegen die beschriebenen Beispiele in beiden App-Sprachen.
