# RC1 Cloud · Lokale Updateprobe und Bedienung am 29.12.2026

**Ergebnis** – Das lokal optimierte Paket 7 übernahm das eingerichtete Profil und das gespeicherte Dokument aus Paket 6. Die aus der Oberfläche gespeicherten PDFs sind bytegleich. Die Veröffentlichung bleibt gesperrt.

## Geprüfte Pakete

Paket com.handscript.app, Version 1.0.0, minSdk 26, targetSdk 36. Versionscode 7 gilt ausschließlich im Prüfbau mit HW_REHEARSE_UPDATE. Das normale Projekt und das [archivierte Prüfpaket 6](RC01_PROBELAUF.md) behalten Code 6. Der nächste tatsächlich freie Code muss über Play ermittelt werden.

| Datei unter android/app/build/cloud-update | Byte | SHA-256 |
|---|---:|---|
| outputs/bundle/release/app-release.aab | 30.765.968 | 74b41e9b728ae235de0c1278298806f3b5f5825275f4fcffe62bf52db1a839d2 |
| universal-test.apk | 51.285.654 | b9b4810a246237eea9a9ff492c3e4b4934bd4d08feb38d2eed6393de8caf471e |
| outputs/mapping/release/mapping.txt | 52.768.084 | 3ec267f7d82bb720cbec4c7514323ab191916111479b8d9d3d3745893a2ca7d7 |

[Gradle-Protokoll](../test-results/gradle-cloud-update.txt) · [Paketprüfung](../test-results/cloud-update.txt) · [Bedingungen für den Upload-Schlüssel](RC01_SIGNIERUNG.md)

Das Bundle ist unsigniert. Die aus diesem Bundle erzeugte universelle APK trägt dasselbe Testzertifikat wie die Test-APK 6. Nach Korrektur des Parsers für Windows-Zeilenenden wurde der Vergleich erneut erfolgreich ausgeführt. bundletool validierte das Bundle. R8-Mapping, ein DEX und die nativen Dateien wurden abgeglichen. Die ELF-Prüfung umfasst zwölf Bibliotheksdateien für vier Architekturen. zipalign mit -P 16 bestand. Ein Lauf auf einem 16-KiB-Gerät bleibt offen. Der Wechsel über einen Play-Testtrack, Käufe und produktive KI-Aufrufe waren kein Teil dieses Updateversuchs.

## Durchführung

1. Im isolierten Nutzer 10 von Handwriting01 (emulator-5578, API 37) in der optimierten Version 6 eine synthetische Probe mit [einem erkannten Buchstaben](../test-results/update/01-single.png) um sieben weitere ergänzt. [Bereites Profil](../test-results/update/02-ready.png).
2. „Der Wasserkreislauf“ im Originalformat geöffnet. Die App ordnete 358 von 653 Zeichen der Probe zu. Das Blatt mit zwei Seitengrößen über „PDF speichern“ im Android-Dateidialog gesichert. [Vorschau](../test-results/update/03-preview-before.png) · [Start](../test-results/update/04-home-before.png) · [PDF 6](../test-results/update/HW6-Update-HANDWRITING.pdf).
3. Installierte APK per SHA-256 geprüft, mit `adb install -r --user 10` auf Paket 7 aktualisiert und den neuen APK-Hash geprüft. [Start nach Update](../test-results/update/05-home-after.png) zeigt das gespeicherte Profil und Dokument. Direkt wieder geöffnet und exportiert. [Vorschau](../test-results/update/06-preview-after.png) · [PDF 7](../test-results/update/HW7-Update-HANDWRITING.pdf).
4. [Vergleich](../test-results/update/result.txt) mit PyMuPDF bei 144 dpi. Auf beiden Seiten sind alle Pixel identisch, ebenso die Vorschau außerhalb der Status- und Gestenbereiche. Beide Exporte haben SHA-256 `16061c08b9c74353d1396d2f1f9978a5c8ead9fe1b0e7add4c49c191399a1ffb`.

## Bedienung mit TalkBack

Bei aktiver Berührungserkundung wanderte der sichtbare Fokus auf der deutschen Vorschauseite über sechs Stationen bis [„PDF speichern“](../test-results/update/talkback-step-5.png). Eingabe öffnete den Systemdialog DocumentsUI. Die Einstellungen im Testnutzer wurden wiederhergestellt. [Messprotokoll](../test-results/update/talkback.txt). Die Sprachausgabe, Gesten auf einem physischen Gerät und weitere Bildschirme in beiden Sprachen sind noch zu prüfen.

## Lokalen Prüfbau wiederholen

Im Ordner android ausführen, anschließend im Projektstamm den Prüfbericht erzeugen.

```powershell
.\gradlew.bat --offline --console=plain -PHW_LUNA=true -PHW_REHEARSE_UPDATE=true -I ../PROJECT_MANAGEMENT/release/preflight/cloud.gradle :app:cloudUniversal
Set-Location ..
python -B PROJECT_MANAGEMENT/release/preflight/cloud_report.py --update
```

Der [V3-Einzelversuch](../../Ergebnis_V3/Testbericht_V3.md) nutzte einen separaten instrumentierten Android-Lauf. Die temporäre Testfunktion ist entfernt. Vor einer Verteilung fehlen unter anderem die Freigabe und Prüfung des passenden Produktionsstandes, der [Kaufprüfung](V08_PUBLISHER.md), der Play-Signierung und des [Nutzerpiloten](RC02_FORMULAR.md).
