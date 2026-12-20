# HANDWRITING · Android RC 1 · 20.12.2026

**Upload gesperrt.** Kein vorgesehener Upload-Schlüssel und kein bestätigter Play-Eintrag lagen vor. Der nächste Schritt ist, Paket, bisherige Versionscodes und das vorgesehene Upload-Zertifikat beim Kontoinhaber abzugleichen. Die lokale Vorversion hatte Code 1. Keine Veröffentlichung, kein externer Upload.

[Auslieferungsdatei](HANDWRITING-1.0.0-2-unsigned.aab) · [Prüfergebnisse](reports/rc-check.txt) · [Geräteprotokoll](TESTS.md) · [Play Console](play/Console.md) · [Pilot](../../PILOT.md)

| Merkmal | Wert |
| --- | --- |
| Variante | release mit R8 und Ressourcenverkleinerung, HW_OCR=true, HW_AUTH=false |
| Paket | com.handscript.app |
| Version | 1.0.0 (2), minSdk 26, compileSdk und targetSdk 36 |
| AAB | C:\handwriting\release\rc1\HANDWRITING-1.0.0-2-unsigned.aab |
| Bytes | 30388279 |
| SHA-256 | `0b643a5830792ef359591daf4da3e61e26d9dfce5000bf2a568f17a3e40cc40c` |
| Signatur | unsigniert. Nur abgeleitete Test-APKs tragen die lokale Debug-Signatur |

## Reproduzieren

PowerShell ab Repository. Temurin 21, installiertes Android-SDK mit Plattform 36 und Build Tools 36.0.0, Wrapper 8.11.1, AGP 8.9.2. Für den Offline-Lauf müssen die Gradle-Abhängigkeiten bereits lokal vorliegen. Die AAB-Datei entsteht unter `android/app/build/outputs/bundle/release/app-release.aab`. Protokoll und Mapping im Übergabeordner gehören ausschließlich zum angegebenen Hash. Das AAB bleibt gemäß .gitignore lokal. Die Berichte und das Mapping sind keine Store-Assets.

```powershell
Set-Location C:\handwriting\android
.\gradlew.bat testReleaseUnitTest testDebugUnitTest assembleDebug assembleDebugAndroidTest lintRelease lintDebug bundleRelease --offline -PHW_OCR=true -PHW_AUTH=false --continue --max-workers=3
Set-Location ..
$bundle = (Resolve-Path .\release\rc1\HANDWRITING-1.0.0-2-unsigned.aab).Path
$bt = Join-Path $env:TEMP 'hw-rc-2012\bt.jar'
java -jar $bt validate --bundle=$bundle
java -jar $bt dump manifest --bundle=$bundle
java -jar $bt dump config --bundle=$bundle
python verification/check_rc.py
python verification/check.py --device-log release/rc1/reports/android-avd.txt
git diff --check
```

Die beiden Python-Prüfungen benötigen PyMuPDF. Der erste Check prüft abgelegte RC-Belege, der zweite zusätzlich Archiv und lokales Build-Verzeichnis. Für den Einzeltest von Installationen lässt sich mit `java -jar $bt build-apks --bundle=$bundle --mode=universal --output="$env:TEMP\hw-local.apks" --overwrite` eine lokal signierte APK erzeugen. Nur in einer entbehrlichen Testinstallation verwenden. [bundletool 1.18.3](https://github.com/google/bundletool/releases/tag/1.18.3) lag temporär unter dem oben genannten Pfad. SHA-256 des JAR `a099cfa1543f55593bc2ed16a70a7c67fe54b1747bb7301f37fdfd6d91028e29`.

## Mit dem vorgesehenen Schlüssel signieren

Erst nach Prüfung der Identität und der Version ausführen. Die beiden Abfragen erwarten Pfad zum externen Keystore und Alias. JDK fragt Passwörter interaktiv ab. Bei bestehendem Eintrag den SHA-256-Zertifikatfingerabdruck mit dem **Upload-Zertifikat** aus App-Integrität vergleichen. Bei neuer App den vom Inhaber freigegebenen Upload-Schlüssel für Play App Signing verwenden. Den Keystore niemals in diese Arbeitskopie legen.

```powershell
Set-Location C:\handwriting\release\rc1
$bundle = (Resolve-Path .\HANDWRITING-1.0.0-2-unsigned.aab).Path
if ((Get-FileHash -LiteralPath $bundle -Algorithm SHA256).Hash -ne '0b643a5830792ef359591daf4da3e61e26d9dfce5000bf2a568f17a3e40cc40c') { throw 'Falsches AAB' }
$bt = Join-Path $env:TEMP 'hw-rc-2012\bt.jar'
$ks = Read-Host 'Vollständiger Pfad zum Upload-Keystore'
$aliasName = Read-Host 'Alias des Upload-Schlüssels'
$signed = Join-Path $env:USERPROFILE 'HANDWRITING-1.0.0-2-upload.aab'
if (Test-Path -LiteralPath $signed) { throw 'Ziel existiert bereits' }
keytool -list -v -keystore $ks -alias $aliasName
if ($LASTEXITCODE) { throw 'Schlüssel prüfen' }
# Hier den Fingerabdruck abgleichen. Nur bei Übereinstimmung fortfahren.
jarsigner -keystore $ks -signedjar $signed $bundle $aliasName
if ($LASTEXITCODE) { throw 'Signieren fehlgeschlagen' }
jarsigner -verify -verbose -certs $signed
if ($LASTEXITCODE) { throw 'Signatur ungültig' }
keytool -printcert -jarfile $signed
if ($LASTEXITCODE) { throw 'Zertifikat fehlt' }
java -jar $bt validate --bundle=$signed
if ($LASTEXITCODE) { throw 'Ungültiges Bundle' }
Get-FileHash -LiteralPath $signed -Algorithm SHA256
```

Prüfausgabe auf vollständig signierte Nutzdateien, unerwartete Signierer, Gültigkeit und Warnungen prüfen. Den ausgegebenen Fingerabdruck nochmals mit dem erwarteten Upload-Zertifikat abgleichen. Das signierte AAB hat einen eigenen Hash. Erst danach die [Console-Schritte](play/Console.md) unter Verantwortung des Inhabers ausführen.

## Offizielle Vorgaben und technische Einordnung

Am 20.12.2026 geprüft. Beim tatsächlichen Upload erneut prüfen.

- [Google Play Target API](https://support.google.com/googleplay/android-developer/answer/11926878?hl=en-en) fordert für neue Smartphone-Apps und Updates seit 31.08.2026 mindestens API 36. [AGP-Kompatibilität](https://developer.android.com/build/releases/about-agp) und [16-KB-Seitengrößen](https://developer.android.com/guide/practices/page-sizes) berücksichtigt. [Bundletool](https://developer.android.com/tools/bundletool), [Kommandozeilen-Build und Signierung](https://developer.android.com/build/building-cmdline) und [Play App Signing](https://developer.android.com/studio/publish/app-signing) beschreiben den Ablauf.
- [Manifest](reports/manifest.xml) und [Bundle-Konfiguration](reports/config.txt) direkt aus dem AAB. Nur die appspezifische AndroidX-Signaturberechtigung. Kein Internet, Netzwerkstatus, Kamera, Billing, Auth-Callback, Debug- oder Testflag. FileProvider intern mit gezielter Lesefreigabe, PDF-Worker isoliert. Der exportierte ProfileInstaller-Empfänger verlangt DUMP. Backups deaktiviert, Dateien, Datenbanken und Einstellungen zusätzlich aus Backup und Gerätetransfer ausgeschlossen. Keine eigene Verschlüsselung des lokalen Archivs. Kein Zugriff des Anbieters auf externe Speicherziele.
- [Laufzeitabhängigkeiten](reports/runtime.txt) enthalten ML Kit Text Recognition 16.0.1, DataTransport, PDFBox Android 2.0.27.0, Bouncy Castle 1.72 und OkHttp 4.12.0. Caveat und die zugehörige OFL-Lizenz liegen gemeinsam unter base/assets/fonts. Keine Billing-, Retrofit- oder HTTP-Logging-Bibliothek im Release. Das alte [Billing](https://developer.android.com/google/play/billing/deprecation-faq) und die alten Kamera-/Editoransichten existieren nur im Debug-Quellensatz. Keine Mock-Solver-Anbindung im Release. Restliche Datenmodelle für Altdokumente und Auth-Bibliotheken können im DEX verbleiben. Kein synthetischer Supabase-Schlüssel, keine Testadresse oder Mock-Ergebnistexte in den geprüften DEX-Dateien. Keine App-Logaufrufe für Proben, PDF-Inhalte oder Zugangsdaten im geprüften Haupt- und OCR-Code. Geräteprotokolle und Mapping privat halten.
- Die drei TLS-Meldungen stammen aus dem transitiven bcpkix-JAR. Kein eigener Trust-All-Manager, keine Umgehung der Hostprüfung und kein Log-Interceptor im App-Code. Der Client verwendet die OkHttp-Standardprüfung. EST und JcaJceUtils aus Bouncy Castle erscheinen nicht im R8-Mapping. Die Offline-App hat keine Internetberechtigung. [PDFBox-Port](https://github.com/TomRoush/PdfBox-Android/releases) bleibt eine Wartungsabhängigkeit. Größen-, Seiten- und Inhaltsgrenzen sowie der isolierte Parser begrenzen die Belastung. Android PdfRenderer läuft im App-Prozess. Die [Apache-Sicherheitshinweise](https://pdfbox.apache.org/security.html) zu CVE-2026-23907 und CVE-2026-33929 betreffen das Beispiel ExtractEmbeddedFiles. Die App verwendet es nicht. Keine Garantie für beliebige beschädigte oder komplexe Dateien.
- [Release-Lint](reports/lint-release.txt) und [Debug-Lint](reports/lint-debug.txt) enthalten je 49 Warnungen. Neben TLS sind es 23 Kotlin-Hilfsfunktionen, 13 Versionshinweise, sechs ungenutzte Ressourcen, zwei Speicherabfragen, ein Versionsordner und localeConfig ab API 33. Kein Lint-Fehler, keine pauschale Unterdrückung. Die konservative Prüfung auf freien Speicher kann früher ablehnen als Android mit freigebbarem Cache.
- Der [Vergleichsbuild](reports/network-comparison.txt) mit HW_AUTH und synthetischer Konfiguration diente der Manifest- und Abhängigkeitsprüfung. Er erhält Internet, Netzwerkstatus und Callback. Für einen späteren Konto-Release sind produktives HTTPS-Projekt, öffentlicher Schlüssel, Redirects, Mailversand, Migrationen, Zugriffsschutz, Löschfunktion am echten Edge Gateway sowie eine Zwei-Konten-Abnahme einschließlich Session, Reset und Löschung erforderlich. Siehe [Supabase](../../supabase/README.md). Kein Livekonto und kein Backend für diesen RC.
