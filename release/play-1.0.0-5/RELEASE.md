# Handwriting für Google Play · 1.0.0 (5)

Stand 24.12.2026 · [Prüfbericht](TESTS.md) · [Play-Unterlagen](play/README.md) · [Prüfsummen](SHA256SUMS.txt)

**Upload blockiert.** Das neue [AAB](HANDWRITING-1.0.0-5-unsigned.aab) ist lokal gebaut und mit bundletool validiert. Es fehlt die Signatur mit dem vorgesehenen Upload-Schlüssel. Lokal waren weder eine passende sichere Signierkonfiguration noch ein Referenzzertifikat des Play-Eintrags verfügbar. Es wurde kein Ersatzschlüssel erstellt und nichts hochgeladen.

| Merkmal | Wert |
|---|---|
| Paket | `com.handscript.app` |
| Version | 1.0.0 · versionCode 5 · minSdk 26 · targetSdk und compileSdk 36 |
| AAB | `C:\handwriting\release\play-1.0.0-5\HANDWRITING-1.0.0-5-unsigned.aab` · 30.395.911 Byte |
| SHA-256 vor Signierung | `d1b0e6708523315205729c09676140f105de84b299870694ccacd9c2fdd5fbb6` |
| Lokaler Installationstest | [Universal-APK](HANDWRITING-1.0.0-5-test.apk) · 51.138.070 Byte · ausschließlich mit Testzertifikat signiert |
| SHA-256 Test-APK | `e96a7170ec50f8a4d91d7f4c957be0dd1a86f7464931fcdf157fb96b5a575cd5` |

## Sprachen

Deutsch und Englisch stehen offline im selben Bundle zur Verfügung. Beim Start hat die Android-App-Sprache Vorrang. Ohne Vorgabe gilt die erste Gerätesprache. Nicht unterstützte Sprachen führen zu Englisch. „Mein Profil“ → „App-Sprache“ bietet Gerätesprache, Deutsch und Englisch. Profile und bestehende Dokumente behalten ihre Namen und Inhalte. Neue Lösungsblätter übernehmen die erkannte Sprache des Arbeitsblatts. Fehlen eindeutige Merkmale, gilt die App-Sprache. Warnungen und Bedienelemente folgen der aktuellen App-Sprache.

## Was enthalten ist

Getippte PDFs mit auswählbarem Text im Originalformat oder neu umbrochen in persönliche Handschrift umwandeln. Vorlage, Notizen und kompatible JSON-Profile importieren. Papier, Tintenfarbe und Schriftoptionen ändern. Vorschau, Speichern und Teilen erfolgen auf dem Gerät. Gebündelte lateinische Texterkennung für Notizen und Aufgabenblätter. Kein Onlinekonto, keine Internetberechtigung und kein externer KI-Dienst.

Der lokale Rechenmodus ist enthalten. Er nennt vor der Auswahl die unterstützten Aufgaben und kennzeichnet offene Teilaufgaben. Die getesteten Fälle und Einschränkungen stehen in [TESTS.md](TESTS.md). Allgemeine Schulfragen und beliebige Diagramme kann er nicht lösen.

## Versionscode und Signatur

Code 5 folgt auf den lokal geprüften Build mit Code 4. Im App Bundle Explorer des richtigen [Play-Eintrags](play/Console.md) prüfen, ob 5 frei und höher als die verwendeten Nummern ist. Bei einem Konflikt mit höherer Nummer neu bauen und neu prüfen. Den SHA-256-Fingerabdruck des vorgesehenen **Upload-Zertifikats** unter App-Integrität mit dem lokalen Keystore abgleichen. Bei einem neuen Eintrag zuerst die Zuordnung des Schlüssels festlegen. Das Zertifikat für die Auslieferung durch Play kann ein anderes sein. [Google Play App Signing](https://developer.android.com/studio/publish/app-signing)

Auf der Prüfmaschine mit PowerShell und JDK 21 im Prüfverzeichnis ausführen. Die Passwörter fragt das JDK am Terminal ab. Kein Passwort in die Befehlszeile oder ins Repository eintragen.

```powershell
Set-Location C:\handwriting\release\play-1.0.0-5
.\Sign-Upload.ps1 -Keystore (Read-Host 'Pfad zum Upload-Keystore') -AliasName (Read-Host 'Alias') -UploadSha256 (Read-Host 'SHA-256 des Upload-Zertifikats aus Play Console') -Bundletool "$env:TEMP\hw-rc-2012\bt.jar"
```

Das [Skript](Sign-Upload.ps1) prüft den obigen AAB-Hash und den Fingerabdruck des Schlüsselalias vor dem Signieren. Es führt folgenden Signierbefehl intern aus. Die Variablen werden aus den Eingaben und dem Skriptordner gesetzt.

```powershell
& jarsigner -keystore $Keystore -signedjar $target $source $AliasName
```

Nur nach erfolgreicher Prüfung von Signatur, Zertifikat und bundletool die neu entstandene Datei `HANDWRITING-1.0.0-5-signed.aab` verwenden. Das Skript gibt ihre neue SHA-256 aus. Bei einer Fehlermeldung keine erzeugte Datei hochladen. Der Signiervorgang mit dem echten Schlüssel ist offen. Die ursprüngliche Datei bleibt unverändert. Ist das temporäre Tool nicht mehr vorhanden, den Parameter auf die lokale JAR von [bundletool 1.18.3](https://github.com/google/bundletool/releases/tag/1.18.3) setzen. Geprüfte JAR mit SHA-256 `a099cfa1543f55593bc2ed16a70a7c67fe54b1747bb7301f37fdfd6d91028e29`.

## Vor Veröffentlichung

Betreiber mit Postanschrift, Support-E-Mail, Datenschutzkontakt und öffentlich erreichbare Datenschutz-URL fehlen. Die Datenschutzentwürfe enthalten markierte Lücken. [Datensicherheit](play/Data-Safety.md) für alle aktiven Varianten und SDKs abschließen, [Kontoanforderungen und Store-Checkliste](play/Console.md) prüfen. Der Pilot mit echter Handschrift steht aus. Die Test-APK, internen Berichte und Screenshots außerhalb von `play` sind allein zur lokalen Prüfung bestimmt.
