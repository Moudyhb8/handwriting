# HANDWRITING · Auth Preview 9

**Nur für lokale Tests mit synthetischen Daten.** Das Paket `com.handscript.app.authpreview` kann neben der bisherigen Testversion und der Haupt-App installiert werden. Es nutzt das lokale Labor auf diesem Rechner. Auf einem Gerät ohne dessen USB- bzw. Emulator-Verbindung funktionieren nur die lokalen Teile. Die Vorschau ist mit dem Debug-Zertifikat signiert und enthält keine produktiven Zugänge.

## Auf dem vorbereiteten Windows-Rechner

1. Docker Desktop starten. Die fünf eigenen Container mit Präfix `hw-auth02-`, die Arbeitskopie `C:\hw-auth02` und das zugehörige lokale TLS-Schlüsselpaar müssen vorhanden sein. Das Prüfsummenverzeichnis liegt direkt neben der APK.
2. Im Projektstamm in PowerShell die folgenden Befehle ausführen. Die erste Zeile startet die lokalen Dienste. Ist das eigene virtuelle Gerät schon aktiv, wird die Vorschau dort direkt installiert bzw. aktualisiert.

~~~powershell
Set-Location C:\handwriting
$preview = '.\PROJECT_MANAGEMENT\AUTH_NIGHT_SHIFT\scripts\preview.ps1'
& $preview start
~~~

3. Falls das Gerät aus ist, den vorbereiteten Auth02-Emulator in einem zweiten PowerShell-Fenster starten. Bei schon laufendem Auth02 zuerst dessen Fenster verwenden. Der Port 5592 gehört ausschließlich diesem Testgerät.

~~~powershell
$env:ANDROID_AVD_HOME = 'C:\hw-auth02\avd'
& "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe" -avd Auth02 -port 5592 -no-snapshot -gpu software -no-audio
~~~

4. Nach dem Android-Start im ersten Fenster `& $preview connect` ausführen. Das Skript prüft AVD-Namen und APK-Prüfsumme, verbindet das Labor, installiert mit Datenerhalt und öffnet die App. Falls gerade ein Kopfloslauf ohne Fenster aktiv ist, diesen zuerst abschließen.
5. Über **Online-Konto → Konto erstellen** eine neue synthetische Adresse unter example.com und ein eigenes zufälliges Testpasswort wählen. Keine echten Unterlagen oder Zugangsdaten verwenden. Mailpit ist ein lokaler Posteingang. Er verschickt keine Nachrichten nach außen.
6. Im Browser **des Testgeräts** [den lokalen Posteingang](http://127.0.0.1:56324/) aufrufen. Dort die neueste passende Mail öffnen und den Knopf betätigen. Der Browser muss App-Links öffnen dürfen. Der normale E-Mail-App-Knopf kennt Mailpit nicht. Die Android-Abnahme hat die Mail automatisiert gelesen und die tatsächliche Weiterleitung an die App übergeben. Die Browseroberfläche und die Rückfrage des Betriebssystems können abweichen. Bei einer geänderten E-Mail-Adresse beide Postfächer bestätigen.
7. Zum Beenden im ersten Fenster `& $preview stop` verwenden. Das Skript stoppt nur die zugehörigen Dienste und erhält den Datenbankbestand. Den eigenen Emulator danach über sein Fenster schließen.

[Konfiguration und Neubau](CONFIGURATION.md) · [Prüfergebnisse](AUTH_TEST_RESULTS.md) · [Einschränkungen](KNOWN_LIMITATIONS.md) · [Galerie](../../PROJECT_MANAGEMENT/AUTH_NIGHT_SHIFT/screenshots/index.html)
