# HANDWRITING · Android RC2 · 20.12.2026

**Lokal gebaut und geprüft. Upload ausstehend.** Das AAB ist unsigniert. Es lag kein zugeordneter Upload-Schlüssel vor. Der nächste Schritt ist der Abgleich von Paket, höchstem Play-Versionscode und Upload-Zertifikat im richtigen Entwicklerkonto. Keine Veröffentlichung und kein Zugriff auf die Console.

[AAB](HANDWRITING-1.0.0-3-unsigned.aab) · [Test-APK](pilot/HANDWRITING-RC2-test.apk) · [Pilot-ZIP](HANDWRITING-RC2-Pilot.zip) · [Testprotokoll](TESTS.md) · [Play-Unterlagen](play/README.md) · [Console](play/Console.md) · [Pilotplan](../../PILOT.md) · [Prüfsummen](SHA256SUMS.txt)

| Merkmal | Wert |
|---|---|
| Repository | `android_moudy` auf `ac03d3fdddbbce9e57441bc3856df2ba2b5c47ec` plus lokale Android-Änderungen einschließlich Marketingstand. [Diff gegen HEAD und Dateihashes](reports/android-source.zip) |
| Paket | `com.handscript.app`, versionName 1.0.0, versionCode 3, minSdk 26, compileSdk und targetSdk 36 |
| Konfiguration | Release mit R8 und Ressourcenverkleinerung, `HW_OCR=true`, `HW_AUTH=false`, gebündelte lateinische Texterkennung |
| Lokales AAB | `C:\handwriting\release\rc2\HANDWRITING-1.0.0-3-unsigned.aab` · 30.390.760 Bytes |
| SHA-256 AAB | `02bfddb8c98711d1c20770023a41946707248ab0d8b4adfa6535e93a8cf8d392` |
| SHA-256 Universal-APK | `d55657d7708bd811ccb12c0008d272d08ca9fd69743850f5eb8c6e239b280596` |
| SHA-256 Pilot-ZIP | `31d9bc3d28b73144137cde6fc7653dd5ace38cff01c2678834537e705e33ed2b` |

Die drei Binärartefakte liegen lokal und werden von Git ignoriert. Das Pilot-ZIP enthält die Test-APK, ein leeres Messblatt, die Kurzanleitung in START.md, den Store-Ausschnitt, ein getipptes Lernblatt und getrennte synthetische Proben. Das ZIP enthält weder das AAB noch Schlüssel. Die Installation der APK ist für ein separates Testgerät vorgesehen. Der Testschlüssel passt nicht ohne Weiteres zu einer Play-Installation.

## Code und Konfiguration

Der vorgefundene Einstieg und die beiden Importwege wurden übernommen. [Editor.kt](../../android/app/src/main/java/com/handscript/app/presentation/studio/Editor.kt) fasst gleichzeitig fehlende und geschätzte Zeichen kompakt zusammen. [Welcome.kt](../../android/app/src/main/java/com/handscript/app/presentation/studio/Welcome.kt) bietet „Namen entfernen“ nur bei gespeichertem Namen an. [Gradle](../../android/app/build.gradle.kts) setzt Code 3 nach lokalem RC1 mit Code 2. Der Anzeigename der Version bleibt 1.0.0. Die Play-Historie ist unbekannt. [Android-Versionierung](https://developer.android.com/studio/publish/versioning) beachten. Bei bereits verwendetem oder höherem Code neu bauen und abnehmen.

Die am 20.12.2026 geprüfte [Ziel-API-Vorgabe](https://support.google.com/googleplay/android-developer/answer/11926878?hl=en-en) nennt für neue Telefon-Apps und Updates seit 31.08.2026 API 36. [16-KB-Kompatibilität](https://developer.android.com/guide/practices/page-sizes) wurde statisch an ELF-Segmenten, Bundle-Konfiguration und APK geprüft. Das Test-AVD hatte 4096 Byte Seitengröße. Eine Laufzeitprüfung auf 16 KB bleibt aus. Bei einem späteren Upload die dann geltenden Vorgaben prüfen.

[Zusammengeführtes Manifest](reports/merged-manifest.xml) und [Manifest aus dem AAB](reports/manifest.xml) enthalten nur die eigene Signaturberechtigung. Kein Internet, Netzwerkstatus, Kamera, Billing oder Auth-Callback. Backup und Klartextverkehr sind deaktiviert. Der PDF-Dienst ist isoliert. Das AAB enthält das OCR-Modell. [Bundle-Konfiguration](reports/config.txt) und [R8-Zuordnung](reports/mapping.zip) gehören ausschließlich zu diesem AAB.

## Build und lokale Validierung

PowerShell aus dem Projektstamm, Temurin 21, Wrapper 8.11.1, AGP 8.9.2, Android SDK 36. Gradle benötigte die lokal vorhandenen Abhängigkeiten. Für ein separates Checkout desselben HEAD zuerst den archivierten Android-Patch in einer sauberen Arbeitskopie anwenden. Im vorliegenden Arbeitsbaum ist er schon enthalten. [Buildprotokoll](reports/build.txt).

```powershell
Set-Location android
.\gradlew.bat testReleaseUnitTest --rerun testDebugUnitTest --rerun assembleDebug assembleDebugAndroidTest lintRelease lintDebug bundleRelease --offline -PHW_OCR=true -PHW_AUTH=false --continue --max-workers=3
Set-Location ..
$bt = Join-Path $env:TEMP 'hw-rc-2012\bt.jar'
$bundle = (Resolve-Path 'android/app/build/outputs/bundle/release/app-release.aab').Path
java -jar $bt validate --bundle=$bundle
java -jar $bt dump manifest --bundle=$bundle
java -jar $bt dump config --bundle=$bundle
java -jar $bt build-apks --bundle=$bundle --mode=universal --output="$env:TEMP\hw-rc2-rebuild.apks"
```

Das Original aus dem Build wurde bytegleich in die Übergabe kopiert. Für die Abnahme diente [bundletool 1.18.3](https://github.com/google/bundletool/releases/tag/1.18.3) mit SHA-256 `a099cfa1543f55593bc2ed16a70a7c67fe54b1747bb7301f37fdfd6d91028e29`. Bei fehlender temporärer Datei dasselbe JAR wieder bereitstellen. [Validierung](reports/bundletool.txt) mit Exitcode 0. Die Datei `universal.apk` aus dem APKS-Archiv wurde als Test-APK abgelegt. [apksigner](reports/test-apk.txt) bestätigt v2 und v3 mit Android-Debugzertifikat. `zipalign -c -P 16 4` war erfolgreich. [jarsigner](reports/unsigned.txt) meldet das AAB als unsigniert.

## Mit dem vorgesehenen Upload-Schlüssel signieren

Im Projekt, der lokalen Gradle-Konfiguration und den verfügbaren Schlüsselverweisen ist kein Upload-Key zugeordnet. Im Android-Profil ist nur der Debug-Keystore erkennbar. Externe Schlüsselbestände sind unbekannt. Bei bestehendem Eintrag zuerst den SHA-256 des **Upload-Zertifikats** unter App-Integrität abgleichen. Bei einer neuen App den vorgesehenen Schlüssel vom Kontoinhaber festlegen lassen. Keine Passwörter in die Kommandozeile, keine Schlüssel in das Repository.

```powershell
$bundle = (Resolve-Path 'release/rc2/HANDWRITING-1.0.0-3-unsigned.aab').Path
$bt = Join-Path $env:TEMP 'hw-rc-2012\bt.jar'
if ((Get-FileHash -LiteralPath $bundle).Hash -ne '02bfddb8c98711d1c20770023a41946707248ab0d8b4adfa6535e93a8cf8d392') { throw 'Falsches AAB' }
if ((Get-FileHash -LiteralPath $bt).Hash -ne 'a099cfa1543f55593bc2ed16a70a7c67fe54b1747bb7301f37fdfd6d91028e29') { throw 'bundletool prüfen' }
$ks = Read-Host 'Pfad zum externen Upload-Keystore'
$aliasName = Read-Host 'Alias des Upload-Schlüssels'
$signed = Join-Path $env:USERPROFILE 'HANDWRITING-1.0.0-3-upload.aab'
if (Test-Path -LiteralPath $signed) { throw 'Zieldatei existiert bereits' }
keytool -list -v -keystore $ks -alias $aliasName
if ($LASTEXITCODE) { throw 'Keystore oder Alias prüfen' }
# Hier anhalten und den SHA-256-Fingerabdruck mit dem vorgesehenen Zertifikat vergleichen.
if ((Read-Host 'Stimmt das Upload-Zertifikat überein? JA eingeben') -cne 'JA') { throw 'Abbruch' }
jarsigner -keystore $ks -signedjar $signed $bundle $aliasName
if ($LASTEXITCODE) { throw 'Signierung fehlgeschlagen' }
jarsigner -verify -verbose -certs $signed
if ($LASTEXITCODE) { throw 'Signatur ungültig' }
keytool -printcert -jarfile $signed
if ($LASTEXITCODE) { throw 'Zertifikat fehlt' }
java -jar $bt validate --bundle=$signed
if ($LASTEXITCODE) { throw 'Bundle ungültig' }
Get-FileHash -LiteralPath $signed -Algorithm SHA256
```

Ausgabe auf vollständig signierte Nutzdateien, Warnungen und den erwarteten Unterzeichner prüfen. Den SHA-256 der signierten Kopie separat dokumentieren. Erst nach dieser Kontrolle die [Console-Schritte](play/Console.md) ausführen. Die Signierung und das Hochladen wurden nicht durchgeführt.
