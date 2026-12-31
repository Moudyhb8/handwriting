# HANDWRITING · Android-Konten 15

[APK](HANDWRITING-Konten-15.apk) · [Prüfsummen](SHA256SUMS.txt) · [Paketprüfung](../../PROJECT_MANAGEMENT/test-results/Accounts_15/android-apk.txt) · [Kontotests](../../PROJECT_MANAGEMENT/test-results/Accounts_15/android.txt)

**Lokaler Test auf dem vorbereiteten Windows-PC.** Diese debug-signierte Vorschau nutzt Supabase Auth, die PostgreSQL-Datenbank und den Mailpit-Posteingang auf diesem Rechner. Luna und die Google-Anmeldung sind deaktiviert. Verwende ausschließlich erfundene Testdaten. Das Paket gehört weder in den Play Store noch auf ein privates Telefon.

Die App hat dieselbe Kennung wie die Kontenvorschau 14. Das Startskript verlangt deshalb einen temporären Lauf von Auth02 mit schreibgeschütztem Ausgangsbestand. Nach dem Schließen des Emulators verschwinden die Änderungen am Gerät. Testkonten auf dem lokalen Server bleiben bestehen, bis du sie löschst.

## Was die Anmeldung schützt

Der erste App-Start und jeder neue Prozess benötigen eine erfolgreiche Verbindung zum Kontodienst. Ohne bestätigte Sitzung bleiben das Studio, Dokumente, Schriftproben, Beispiel, Vorlagen, Import und PDF-Export gesperrt. Passwort-Hilfe, Registrierung und Datenschutzhinweise bleiben erreichbar. Eine Freigabe aus einer anderen App vor der Anmeldung wird verworfen. Teile die Datei nach dem Anmelden erneut.

Bei vorübergehendem Netzausfall kannst du mit einer bereits geprüften Sitzung höchstens bis zum Ablauf des aktuellen Zugangs weiterarbeiten. Melde dich anschließend erneut an oder wiederhole die Verbindungsprüfung. Ein laufender Export wird bei Verlust der Berechtigung unterbrochen. Am externen Ziel können Teile einer bereits begonnenen Kopie zurückbleiben. Bereits extern gespeicherte Dateien oder versandte Kopien bleiben außerhalb der App.

Die lokale Bibliothek ist an das Android-Benutzerprofil gebunden. Auch ein anderes bestätigtes Konto in demselben Android-Profil kann nach der Anmeldung dieselben Dateien sehen. Bei geteilten Geräten getrennte Android-Benutzer verwenden. Zum Schutz der vorhandenen Testinstallation läuft Auth02 hier nur temporär.

## 1. Dienste starten

Docker Desktop öffnen. Benötigt werden die fünf vorbereiteten Laborcontainer, das Android SDK, die lokale Deno-Installation und das Labor unter C:\hw-auth02. Die App verwendet TLS zu localhost auf Port 56343. Das eingebettete öffentliche Testzertifikat gilt bis 29.01.2027 um 00:54 UTC. Nach Ablauf müssen Zertifikat und Test-APK zusammen erneuert werden. Der private Schlüssel bleibt im Labor.

~~~powershell
Set-Location C:\handwriting
$preview = '.\release\accounts-15\preview.ps1'
& $preview start
~~~

## 2. Temporären Emulator öffnen

Im zweiten PowerShell-Fenster den freien Port 5592 ausschließlich für Auth02 verwenden. Einen bereits laufenden Test einer anderen Person zuerst abschließen lassen.

~~~powershell
$env:ANDROID_AVD_HOME = 'C:\hw-auth02\avd'
& "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe" -avd Auth02 -port 5592 -read-only -no-snapshot -gpu software -no-audio
~~~

Flugmodus aktiv lassen, WLAN ausschalten und den Android-Start abwarten. Im ersten Fenster das Paket installieren und die lokale Verbindung einrichten.

~~~powershell
& $preview check
& $preview connect
~~~

## 3. Konto erstellen und verwalten

1. Über **Online-Konto → Konto erstellen** eine eigene synthetische Adresse unter example.com und ein einmaliges Testpasswort eingeben. Erst mit bestätigtem Konto sind Bibliothek, Vorlagen, Beispiel, Umwandlung und PDF-Ausgabe verfügbar.
2. Im Browser **des Emulators** [Mailpit](http://127.0.0.1:56324/) öffnen und die neueste passende Nachricht auswählen. Den Bestätigungslink an die Test-App übergeben. Er gehört zum selben Testgerät. Die automatisierten Tests verwendeten die echte lokale Mail und übergaben die Weiterleitung direkt an die App. Der Browserdialog ist separat zu prüfen.
3. Unter **Mein Profil → Online-Konto → Kontoeinstellungen** lassen sich Name, Sprache der E-Mails, Passwort und E-Mail-Adresse ändern sowie andere Sitzungen abmelden. Beim Adresswechsel beide Nachrichten bestätigen. Für einen Reset auf dem Anmeldebildschirm **Passwort vergessen** wählen. Nach dem Speichern des neuen Passworts endet die Wiederherstellung. Melde dich anschließend erneut an.
4. Am Ende das eigene Testkonto über **Kontoeinstellungen → Konto löschen** mit erneuter Anmeldung entfernen. Keine vorhandenen fremden Konten oder Dokumente ändern. Lokale Dateien bleiben innerhalb desselben Android-Benutzers auch bei Kontowechsel sichtbar.
5. Wenn keine weitere Laborprüfung mehr läuft, im ersten Fenster die Dienste stoppen und das temporäre Emulatorfenster schließen.

~~~powershell
& $preview stop
~~~

## Für einen Neubau

Das [Gradle-Startskript](accounts15.gradle) lädt den öffentlichen Vertrauensanker und die zugehörigen lokalen Manifestregeln ausschließlich im Debug-Build. Aus dem Projektstamm in PowerShell ausführen.

~~~powershell
$env:AUTH02_HOME = 'C:\hw-auth02'
Set-Location android
.\gradlew.bat --offline --max-workers=2 -I ../release/accounts-15/accounts15.gradle -PHW_AUTH=true -PHW_LUNA=false -PHW_GOOGLE=false -PSUPABASE_URL=https://localhost:56343 -PSUPABASE_ANON_KEY=sb_publishable_loopback -PSUPABASE_PUBLISHABLE_KEY=sb_publishable_loopback :app:assembleDebug :app:assembleDebugAndroidTest
~~~

Beide Schlüsselwerte im Befehl sind öffentliche Platzhalter für die lokale Testbrücke. Die neue APK liegt unter app/build/accounts15/outputs/apk/debug. Signatur, Hash und Endpunkt vor der Verwendung erneut prüfen. Das Instrumentierungspaket gehört ausschließlich zur automatisierten Prüfung.
