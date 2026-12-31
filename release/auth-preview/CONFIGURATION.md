# Konfiguration und Neubau der Testversion

Die APK nutzt ausschließlich `https://localhost:56343` für das Online-Konto und die lokalen Funktionen. Die TLS-Vertrauensregel gilt für localhost und wird nur über [preview.gradle](../../PROJECT_MANAGEMENT/AUTH_NIGHT_SHIFT/scripts/preview.gradle) dem ausdrücklich ausgewählten Debug-Build hinzugefügt. Der eingebettete öffentliche Platzhalter hat keine Cloud-Berechtigung. Die [Brücke](../../PROJECT_MANAGEMENT/AUTH_NIGHT_SHIFT/scripts/bridge.py) erlaubt nur benannte Auth-Pfade und die beiden lokalen Edge-Endpunkte. Die KI-Antwort ist simuliert. Deno darf nur die beiden lokalen Adressen erreichen.

| Komponente | Einstellung |
|---|---|
| Android | Paket com.handscript.app.authpreview, Version 9, mindestens API 26, Testgerät Auth02, Port 5592 |
| Auth, REST und Weblinks | 127.0.0.1 Port 56321 |
| Mailpit | 127.0.0.1 Port 56324, nur synthetische Nachrichten |
| Lokaler Edge-Server | 127.0.0.1 Port 56331 |
| TLS für Android | localhost Port 56343, eigener Zertifikatssatz im privaten Laborordner |
| Callback | com.handscript.app.authpreview.auth://callback/confirm sowie /reset und /email |
| Google und Play | Google fehlt ohne registrierte Clients. Keine echten Käufe. |

Das temporäre Zertifikat ist ab Erstellung 30 Tage gültig. Der private Schlüssel bleibt außerhalb des Projekts. Bei Ablauf, Verlust oder Rechnerwechsel **Zertifikat und APK zusammen erneuern**. Den privaten Schlüssel weder kopieren noch ins Release legen. Die TLS-Konfiguration der Test-APK ist absichtlich an diesen Prüfstand gebunden.

## Erstellen in einer separaten Kopie

Für diese Vorschau liegt die integrierte Arbeitskopie unter C:\hw-auth02. Für einen neuen Rechner zuerst das [Labor](../../PROJECT_MANAGEMENT/AUTH_NIGHT_SHIFT/TEST_ACCOUNTS.md) mit seinem eigenen Arbeitsordner einrichten. Für ein neues Zertifikat einen neuen privaten Pfad als AUTH02_HOME benutzen. Einen vorhandenen Schlüssel überschreibt das Skript nicht. Das Android-SDK und die Gradle-Abhängigkeiten müssen verfügbar sein.

~~~powershell
Set-Location C:\hw-auth02
$env:AUTH02_HOME = 'C:\hw-auth02'
$env:HW_AUTH02_LAB = 'C:\hw-auth02\lab'
$scripts = 'PROJECT_MANAGEMENT\AUTH_NIGHT_SHIFT\scripts'
if (-not (Test-Path "$env:AUTH02_HOME\mobile\temporary.key")) { python -B "$scripts\bridge.py" prepare }
$manifest = Get-Content -Raw -Encoding UTF8 android\app\src\network\AndroidManifest.xml
[IO.File]::WriteAllText("$env:AUTH02_HOME\mobile\AndroidManifest.xml", $manifest.Replace('<application>','<application android:networkSecurityConfig="@xml/auth02">'))
Set-Location android
.\gradlew.bat assembleDebug assembleDebugAndroidTest --offline --max-workers=2 -I ..\PROJECT_MANAGEMENT\AUTH_NIGHT_SHIFT\scripts\preview.gradle -PHW_AUTH=true -PHW_LUNA=true -PSUPABASE_URL=https://localhost:56343 -PSUPABASE_ANON_KEY=sb_publishable_loopback
~~~

Die neue Ausgabe liegt in `android/app/build/outputs/apk/debug/app-debug.apk`. Vor einer lokalen Weitergabe Signatur, Manifest, Zieladresse und Hash wie in [verify_preview.py](../../PROJECT_MANAGEMENT/AUTH_NIGHT_SHIFT/scripts/verify_preview.py) erneut prüfen. Keine alte Vorschau überschreiben. Für die automatisierten Mailtests wird statt des normalen Brückenmodus `serve` einmalig `test` verwendet. Nur dieser Modus stellt den Zugriff auf passende synthetische Mails für die Instrumentierung bereit. Vor manuellem Betrieb wieder beenden.

[Serverbetrieb und Neustart](../../PROJECT_MANAGEMENT/AUTH_NIGHT_SHIFT/TEST_ACCOUNTS.md) · [Produktionsschritte](../../PROJECT_MANAGEMENT/AUTH_NIGHT_SHIFT/PRODUCTION_DEPLOYMENT.md)
