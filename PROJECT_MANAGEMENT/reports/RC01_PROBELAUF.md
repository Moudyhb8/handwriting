# Optimiertes Cloud-Testpaket für Android

**Lokaler Probelauf am 29.12.2026. Keine Upload-Freigabe.** Die Paketkennung ist `com.handscript.app`. Version 1.0.0 verwendet den bisherigen Code 6. Die App hat minSdk 26 und targetSdk 36. Das Bundle ist unsigniert. Die APK wurde ausschließlich mit dem lokalen Android-Testzertifikat signiert. Damit kann sie kein bestehendes Play-Paket mit anderer Signatur aktualisieren.

## Dateien

Alle drei Ausgaben liegen unter `android/app/build/cloud-preflight/` und sind durch die üblichen Gradle-Ausschlüsse vor Git-Übernahme geschützt. Das bisherige Bundle im Standardordner und die archivierten Offline-Releases blieben unverändert. Bei einem Clean können die lokalen Testausgaben entfallen.

| Datei ab diesem Verzeichnis | Byte | SHA-256 |
|---|---:|---|
| `outputs/bundle/release/app-release.aab` | 30.760.625 | `3665085a176ea51e3148e2ab4fb1c9b588b21f28b6cbb63835a5e243b0eba452` |
| `universal-test.apk` | 51.285.654 | `71fe2a3be259a5a8c8c3011610a906e094ae976a4f7277c988688e35830c2ca4` |
| `outputs/mapping/release/mapping.txt` | 52.732.777 | `0f4ecd64d68fd77708af0551c24a15234b18ea540c2c38578a02d73720c6028d` |

## Reproduzieren

Der [Gradle-Zusatz](../release/preflight/cloud.gradle) ändert nur den Ausgabepfad des App-Moduls und ergänzt zwei Prüfaufgaben. Verwendet wurden der lokale öffentliche Client-Zugang aus den Gradle-Einstellungen, Android Build Tools 36.0.0 und das im Gradle-Plugin enthaltene bundletool 1.17.2. Dessen Bibliotheksversion konnte aapt2 zunächst nicht extrahieren. Das Skript übergibt jetzt den lokalen Pfad ausdrücklich. Zum Wiederholen vom Projektstamm in PowerShell mit vorhandenen Abhängigkeiten ausführen.

```powershell
Push-Location android
try {
    .\gradlew.bat --offline --console=plain -PHW_LUNA=true -I ../PROJECT_MANAGEMENT/release/preflight/cloud.gradle :app:cloudUniversal
    if ($LASTEXITCODE -ne 0) { throw 'Build failed' }
} finally {
    Pop-Location
}
python -B PROJECT_MANAGEMENT/release/preflight/cloud_report.py
```

[Build und bundletool validate](../test-results/gradle-cloud-minified.txt) · [Paketprüfung](../release/preflight/cloud_report.py) · [Protokoll](../test-results/cloud-local.txt)

## Befunde

- R8 und Ressourcenverkleinerung aktiv. Das lokale Mapping ist bytegleich mit dem eingebetteten Mapping. WorksheetImages und RemoteAiSolver sind erfasst. Die vorhandenen ProGuard-Regeln für Serialisierung wurden im optimierten Build angewendet. Die Datenübertragung mit realen Konten und Modellantworten ist offen.
- Ein DEX und alle zwölf nativen Bibliotheken sind zwischen Bundle und APK identisch. Für alle vier Architekturen sind unter anderem die OCR-Bibliotheken vorhanden. apksigner verify und zipalign mit 16-KiB-Prüfung bestanden. Die ELF-Prüfung verlangt für 64 Bit mindestens 16 KiB, für 32 Bit mindestens 4 KiB. Der Emulator läuft mit 4-KiB-Seiten. Ein Lauf auf einem echten 16-KiB-System fehlt.
- Das Paket enthält den vorgesehenen öffentlichen Supabase-Ursprung. Es ist nicht debuggable. Das Manifest enthält Internet, Netzwerkstatus und die eigene AndroidX-Empfängerberechtigung. Es hat keine Kauf- oder allgemeine Speicherberechtigung.
- Die zwei EST-Klassen zu den drei [TLS-Warnungen](V10_LINT.md) stehen als entfernte Klassen in R8 usage.txt. Sie fehlen im Mapping dieses Builds. Dies ist eine Prüfung des vorliegenden Pakets. Bei einer Abhängigkeitsänderung erneut prüfen.

## Installation und Sichtprüfung

Die Paketkennung war auf dem Testemulator vor der Installation nicht registriert. Die universelle APK wurde nur für Nutzer 10 von Handwriting01 mit Android API 37 im Flugmodus installiert. Kein bestehendes Paket wurde ersetzt. Die erste Aktivität startete kalt in 1.060 ms laut Activity Manager. Die Oberfläche folgte zuerst der englischen Gerätesprache. Aus dem Beispiel wurde ohne Anmeldung über den Android-Dateidialog ein PDF gespeichert. Anschließend wurden Einrichtung und lokaler Aufgabenmodus geöffnet. Die App wurde im Profil auf Deutsch umgestellt und das Beispiel aus der leeren Bibliothek erneut gespeichert.

[Erststart](../test-results/optimized/01-welcome.png) · [Englische Vorschau](../test-results/optimized/02-example.png) · [Home](../test-results/optimized/03-home.png) · [Schrifteinrichtung](../test-results/optimized/04-setup.png) · [Offline-Auswahl](../test-results/optimized/05-offline.png) · [Startseite DE](../test-results/optimized/06-start.png) · [Deutsche Vorschau](../test-results/optimized/07-beispiel.png)

[Englisches PDF](../test-results/optimized/HW6-preflight-EN-Handwriting.pdf) und [deutsches PDF](../test-results/optimized/HW6-preflight-DE-Handwriting.pdf) mit PyMuPDF unabhängig geöffnet. Beide Seiten zeigen zwei Zeilen auf linierten Blättern. Die Beispieltinte hat teils sehr enge Buchstaben wie bei „moon“ und „See“. Die App verwendet hier absichtlich die mitgelieferte Demo. Die persönlichen Formen sind im [getrennten Android-Vergleich](V04_VERGLEICH.md) zu sehen. Die vollständige lokale Testserie mit der Einzeldokumentkorrektur lief im [Debug-Build](V10_QUALITAET.md).

Ein echter RC1 braucht die [Freigaben](../10_EXTERNAL_REQUIREMENTS.md), ein abgestimmtes Backend, einen geprüften Versionscode, Play-Signierung, einen echten Updateversuch und eine Wiederholung der Matrix am finalen Stand. Cloud-Antworten, Abrechnung, Nutzerpilot und Datenauskunft bleiben offen. Kein Deployment, keine kostenpflichtige Anfrage und kein Upload.

## Start nach vollständigem Android-Neustart

Für diesen Test lief eine zweite isolierte Instanz HWOfflineBoot, Android API 37 x86_64, ohne Snapshot und ohne persönliche Konten. Nach dem frischen Start wurde der Flugmodus eingeschaltet, WLAN deaktiviert und die getestete Universal-APK installiert. Der gespeicherte lokale Anzeigename lautete BootCheck. Nach `adb reboot` prüfte das Skript die geänderte Kernel-Boot-ID, den aktiven Flugmodus und erneut deaktiviertes WLAN. Der Start über MainActivity dauerte danach laut Activity Manager 1.615 ms. Die Begrüßung zeigte wieder BootCheck und die Einrichtung war erreichbar. Anschließend wurde ausschließlich diese zweite Instanz beendet.

[Vor dem Neustart](../test-results/optimized/08-before-boot.png) · [Nach dem Neustart](../test-results/optimized/09-after-boot.png) · [Protokoll](../test-results/optimized/reboot.txt)

Hier wurde der lokale Anzeigename geprüft. Der Erhalt des Schriftprofils und der korrigierten Dokumentkopie nach einem Absturz wurde mit der Debug-App im separaten Testnutzer von Handwriting01 geprüft.
