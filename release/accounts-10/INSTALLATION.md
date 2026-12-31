# HANDWRITING · Konten 10

[APK](HANDWRITING-Konten-10.apk) · [SHA-256](SHA256SUMS.txt) · [Galerie DE/EN](../../PROJECT_MANAGEMENT/screenshots/ACCOUNTS/index.html) · [Gerätelauf](../../PROJECT_MANAGEMENT/reports/V07_KONTEN.md)

Testsignierte Android-Vorschau für den vorbereiteten Auth02-Emulator. Die Kennung ist com.handscript.app.authpreview, Versionscode 10. Das Paket aktualisiert die vorherige Kontenvorschau 9 auf demselben Testgerät. Die normale App und die Vorschau 8 haben eigene Kennungen. Diese APK enthält die Laboradresse und den zugehörigen öffentlichen Vertrauensanker. Für Konten auf einem privaten Handy oder einen Play-Upload ist sie ungeeignet.

## Lokal öffnen

Docker Desktop, Android SDK und das vorhandene Auth02-Labor auf diesem Windows-PC werden benötigt. Der Code liegt im Hauptprojekt. Unter C:\hw-auth02 werden das virtuelle Gerät, das vorhandene TLS-Paar und die lokalen Testdienste verwendet. Die passende Deno-Installation muss lokal vorhanden sein.

1. In PowerShell im Projektordner die Dienste starten. Bei schon laufendem Auth02 verbindet das Skript das isolierte Gerät und aktualisiert die App.

~~~powershell
Set-Location C:\handwriting
$labor = '.\release\accounts-10\Labor.ps1'
& $labor start
~~~

2. Ist das Gerät aus, in einem zweiten PowerShell-Fenster starten.

~~~powershell
$env:ANDROID_AVD_HOME = 'C:\hw-auth02\avd'
& "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe" -avd Auth02 -port 5592 -no-snapshot -gpu software -no-audio
~~~

3. Auf dem Testgerät Flugmodus aktiv lassen und WLAN ausschalten. Nach dem Start im ersten Fenster das Gerät mit dem lokalen Dienst verbinden.

~~~powershell
& $labor connect
~~~

4. **Online-Konto** öffnen und mit einer erfundenen Adresse unter example.com sowie einem nur hierfür erzeugten Passwort registrieren. Die App wartet auf die Bestätigung. Im Browser desselben Emulators [Mailpit](http://127.0.0.1:56324/) öffnen und die neueste passende Nachricht auswählen. Den Link in der Test-App öffnen. Auch beim Zurücksetzen und beim Wechsel der Adresse das lokale Postfach nutzen. Für den Wechsel beide Adressen bestätigen.

5. Unter **Mein Konto** die Kontoeinstellungen öffnen. Zum Beenden im ersten Fenster die lokalen Testdienste stoppen und das Emulatorfenster schließen.

~~~powershell
& $labor stop
~~~

Der manuelle Start verwendet die normale Laborbrücke. Nur die automatisierten Tests setzen die zusätzliche, lokale Testroute für Mailpit ein. Diese Tests erfassen die echte Weiterleitung und öffnen sie per Android-Intent. Der Browserweg und der Empfang bei externen Mailanbietern sind separat zu prüfen. Dokumente, Schriftproben und Passwörter ausschließlich für diesen Versuch anlegen. Die Modellantwort ist simuliert. Dieses Paket verursacht keine OpenAI-Anfragen.
