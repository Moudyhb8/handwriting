# HANDWRITING · Supabase

**Kontenstand vom 31.12.2026.** Projekt rxdujzuesgdrbpaaztwu. Der [frühere Produktionsstatus](../SUPABASE_PRODUCTION_STATUS.md) dokumentiert die ersten beiden Migrationen. Der [Abgleich vom 30.12.](../PROJECT_MANAGEMENT/reports/V07_KONTEN.md) führt sieben weitere Migrationen und den neuen Löschhandler als ausstehend. Die vollständige Kontenprüfung unten gilt für das lokale Labor mit allen neun Migrationen. Die Anweisungen vom 16.12. weiter unten sind historisch.

## Schriften im Konto auf iPhone und iPad

Die [zehnte Migration](migrations/20261231010000_ink_library.sql) ergänzt den lokalen Stand für [Apple 16](../PROJECT_MANAGEMENT/reports/V07_APPLE_16.md). Sie ist nicht produktiv ausgerollt. Auf einer frischen Datenbank wurden alle zehn Migrationen der Reihe nach getestet. Vor einer späteren Bereitstellung den tatsächlichen Migrationsstand und den Löschdienst der Zielumgebung prüfen.

Das Schema `hw_ink` bleibt außerhalb der von der Data API veröffentlichten Schemas. Über `public.hw_ink_list`, `hw_ink_save`, `hw_ink_get` und `hw_ink_delete` kann die App die Metadaten eigener Schriftstände abrufen, einen Stand hinzufügen, einen einzelnen Stand laden oder löschen. Die Rechte hängen von einer aktiven, bestätigten Sitzung ab. Die Eigentümer-ID kommt aus Auth. RLS beschränkt Lese-, Schreib- und Löschzugriffe, die Benutzerlöschung entfernt die zugehörigen Stände per Fremdschlüssel. Die App übermittelt nach Bestätigung einen Namen und ein auf Zeichenformen und Einstellungen begrenztes JSON-Profil. Der Dienst speichert die Nutzdaten als Binärdaten. Zugriffsrechte schützen die Zuordnung, die Daten sind für den Betreiber technisch lesbar.

[Integrationstest](tests/ink_vault.py) und [lokaler Nachweis](../PROJECT_MANAGEMENT/test-results/Apple_16/server.txt) verwenden zwei synthetische Konten in einem eigenen, kurzlebigen Prüfstand. Auf dem vorbereiteten Testrechner mit den angegebenen Werkzeugen und freien Laborports im Projektstamm `python -B supabase/tests/ink_vault.py --swift` aufrufen. Der Test sendet keine externe E-Mail.

## Anmeldung und Kontoverwaltung

[Ab Testfassung 15](../PROJECT_MANAGEMENT/reports/V07_KONTOPFLICHT_15.md) benötigen Android und Apple eine bestätigte Sitzung, auch für lokal erzeugte PDFs und Vorlagen. Ohne Supabase-Konfiguration bleibt die App gesperrt. Alte Anleitungen zum Gastzugang gelten nur für frühere Fassungen.

- [Supabase Auth](https://supabase.com/docs/guides/auth/password-security) verwaltet die Passwörter mit bcrypt und zufälligem Salt. Die Clients senden das unveränderte Passwort über HTTPS an Auth. Eigene Tabellen enthalten weder Passwörter noch Passwort-Hashes. Profile und Einstellungen werden aus den freigegebenen Metadaten abgeleitet. Benutzer-Metadaten dürfen keine Tarif- oder Administratorrechte begründen.
- Eine [RLS-Regel](https://supabase.com/docs/guides/database/postgres/row-level-security) begrenzt den Zugriff auf die eigene Zeile. Zusätzlich muss die [Sitzung](https://supabase.com/docs/guides/auth/sessions) noch existieren. Die App ruft zur Kontolöschung nach erneuter Anmeldung `POST /functions/v1/delete-account` auf. Die Funktion bezieht die ID aus Auth und prüft sie gegen die serverseitige Sitzung mit aktuellem Anmeldenachweis. Erst danach löscht sie über die dienstinterne Admin-Schnittstelle. Die App erhält ausschließlich einen öffentlichen Projektschlüssel.
- Der [lesende Konfigurationsvergleich](../PROJECT_MANAGEMENT/test-results/Accounts_14/server-config.json) zeigt sechs Zeichen als Passwortminimum im verknüpften Projekt. E-Mail-Bestätigung und Bestätigung in beiden Postfächern bei Adressänderung sind aktiv. `secure_password_change` ist aus. Unter den geprüften Release-Pfaden fehlt die Freigabe für `/email`. Das ist kein Zustell- oder Anmeldetest im produktiven Projekt.
- Vor externer Abnahme die serverseitige Mindestlänge an die Passwortvergabe der Clients anpassen. In der Testumgebung zuerst die erneute Bestätigung für ältere Sitzungen und die gesonderte Pflicht zum aktuellen Passwort beim regulären Wechsel prüfen. Ein Reset über einen bestätigten Wiederherstellungslink muss ohne bisheriges Passwort möglich bleiben. Die Einstellung `secure_password_change` allein weist die zweite Pflicht nicht nach. [Konfiguration der erneuten Bestätigung](https://supabase.com/docs/guides/local-development/cli/config#authemailsecure_password_change) · [Vorgehen für die Bereitstellung](../PROJECT_MANAGEMENT/AUTH_NIGHT_SHIFT/PRODUCTION_DEPLOYMENT.md)

## Wiederholbarer Kontotest ohne Cloud

Auf dem vorbereiteten Rechner mit dem [isolierten Auth02-Labor](../PROJECT_MANAGEMENT/AUTH_NIGHT_SHIFT/TEST_ACCOUNTS.md) GoTrue, lokale Datenbank, Mailpit und Deno starten. Bei bereits laufendem Labor genügen diese Befehle im Projektstamm.

~~~powershell
$env:HW_AUTH02_LAB = 'C:\hw-auth02\lab'
python -B supabase/tests/account_lifecycle.py
~~~

Der Test erzeugt zwei neue Zufallsadressen und legt beide Konten mit demselben flüchtigen Zufallspasswort an. PostgreSQL gibt nur Wahrheitswerte zu bcrypt-Format, unterschiedlichen Salts und Zugriffsrechten aus. Die PKCE-Bestätigungen erfolgen über das lokale Postfach. Der Test wechselt Profil, Sprache und Passwort, widerruft andere Sitzungen und prüft eine Rücksetzung. Ein temporärer GoTrue-Dienst auf dem Loopback-Port 56328 prüft dabei strengere Passwortwechselregeln. Der Test räumt ausschließlich seine beiden Identitäten auf. [Kontolauf](../PROJECT_MANAGEMENT/test-results/Accounts_14/server-lifecycle.txt) · [Serverregressionen](../PROJECT_MANAGEMENT/test-results/Accounts_14/server-regressions.txt)

Separat kann eine bereits autorisierte Supabase CLI mit `python -B supabase/tests/account_policy.py --cli PFAD_ZUR_CLI` die ausgewählten Einstellungen des verknüpften Projekts lesen. Dieser optionale Vergleich verwendet ausschließlich `config diff` mit temporären lokalen Vergleichswerten. Fehlende Angaben bleiben unbekannt. Die beiden Skripte geben keine Zugangsdaten, Hashes, Bestätigungslinks oder Postfachinhalte aus.

## Vertrag für POST /functions/v1/ai-solve

- `homework` mit `language` de/en und `pages`. Ein bis sechs aufsteigende Originalseitennummern 1–6, `text` bis 16.000 Zeichen je Seite und 32.000 gesamt, optional `image` als Base64-JPEG mit höchstens 1.200.000 Zeichen und maximal 1.600 Pixel Kantenlänge. Ohne Text ist ein Bild Pflicht. Antwort ist ein SolutionDocument mit maximal 60 Aufgaben, 12 Schritten je Aufgabe und Tabellen bis 20 × 10. Nummer und Teil werden für die bestehende Anzeige zu einer Kennung kombiniert, Einheit und Ergebnis zu einem Ergebnistext.
- `handwriting` mit `language` und `crops`. Bis zu 32 eindeutige `id` von 1 bis 32 und `image` als JPEG mit maximal 640 Pixeln und 120.000 Base64-Zeichen. Die Antwort muss jede ID genau einmal mit Label, Unsicherheit und Verwendbarkeit enthalten. Keine Profilvektoren oder Dateipfade.
- `report` mit `runId` und `category` aus harm, offensive, privacy, misleading oder other. Nur für eigene Vorgänge. Ein Eintrag je Vorgang, wiederholte Übermittlung behält die erste Kategorie. Keine Modellanfrage, kein Modellschlüssel erforderlich. Prüfer arbeiten mit eingeschränktem Zugriff auf `ai_reports`. [Ablauf](../release/play-1.0.0-6/play/Console.md).
- 4.500.000 Byte pro Request. `reserve_ai` begrenzt beide Modellaktionen zusammen auf 20 Versuche je Konto in einem 24-Stunden-Fenster ab erstem Versuch mit mindestens 5 Sekunden Abstand. Reservierungen zählen auch bei Providerfehlern. Speicherung der Nutzungs-, Vorgangs- und Meldemetadaten bis zur endgültigen Kontolöschung, keine weitere automatische Löschfrist eingerichtet. Aufbewahrungsregeln vor Betrieb festlegen.
- Nur Modellaktionen verwenden die Responses API mit `gpt-6-luna` und strikten Schemata. Ausgang maximal 12.000 bzw. 3.500 Modell-Tokens, 64.000 Zeichen im Modelltext und 48.000 Zeichen normalisiert. Struktur, Seiten, Feldlängen und Zuordnung werden nochmals geprüft. Modellfehler führen zu keinem stillen Wechsel auf ein anderes Modell. Technische und fachliche Abnahme offen. `tests/ai-solve.mjs` gehört zum früheren Handlervertrag und wurde nicht ausgeführt.

# HANDWRITING · lokaler Kontotest

**Abnahme vom 16.12.2026** Lokale Supabase Auth, Mailpit, PostgREST, RLS und Android-Sitzung nach Prozessneustart wurden mit synthetischen Konten geprüft. Der produktive Löschhandler lief mit Deno 2.9.9 gegen den lokalen Auth-Server. Die Edge Runtime unter Docker Desktop blieb beim Start hängen. Die Prüfung dieses Gateways und der zugehörigen Laufzeit steht aus. Keine externen E-Mails und keine Veröffentlichung.

## Build und Einstieg

Das Personensymbol und „Loslegen“ führen zum lokalen Profil. „Online-Konto“ öffnet den optionalen Dialog. Ohne Konfiguration bleibt der lokale Einstieg nutzbar. Es gibt keine automatische Übertragung von Dokumenten, Fotos, lokalen Namen oder Schriftprofilen. Der Online-Dialog sendet E-Mail und Passwort an Auth. Die vorbereiteten Tabellen sind für eine spätere explizite Kontoeinstellung vorgesehen. Die App schreibt momentan keine Tabellenzeilen. Die lokale Namenseingabe bleibt unabhängig.

Das Standard-Release entfernt Netzwerk, Kamera und Billing. Nur bei `-PHW_AUTH=true` verwendet Gradle für Release das Manifest `android/app/src/network/AndroidManifest.xml`. Kamera und Billing bleiben entfernt. Der AI-Solver bleibt im Mock-Modus. Der Debug-Build behält seine bestehenden Entwicklungsrechte. Ohne aktivierten Schalter werden beide Supabase-Felder leer gebaut.

Für einen Test die folgenden beiden Eigenschaften lokal in der benutzerspezifischen Gradle-Konfiguration hinterlegen. Die Werte unten sind absichtlich ungültige Platzhalter. Als URL ist ein HTTPS-Ursprung ohne Pfad erforderlich. Nur einen [öffentlichen Publishable Key oder Legacy-Anon-Key](https://supabase.com/docs/guides/getting-started/api-keys) eintragen. Schlüssel im APK sind auslesbar. Admin-Schlüssel dürfen ausschließlich in der serverseitigen Laufzeit liegen.

```properties
SUPABASE_URL=https://auth.invalid
SUPABASE_ANON_KEY=sb_publishable_synthetic
```

```powershell
Set-Location C:\handwriting\android
.\gradlew.bat assembleDebug processReleaseManifest -PHW_AUTH=true
Select-String -Path app\build\intermediates\merged_manifests\release\processReleaseManifest\AndroidManifest.xml -Pattern 'uses-permission'
.\gradlew.bat connectedDebugAndroidTest '-Pandroid.testInstrumentationRunnerArguments.class=com.handscript.app.AuthTest' --offline
```

Der Instrumentierungstest verwendet ausschließlich einen eigenen Testschlüssel im AndroidKeyStore und einen lokalen HTTP-Interceptor. Er braucht keine öffentliche Konfiguration. Für einen Offline-Release nach dem Manifesttest `.\gradlew.bat bundleRelease --offline` ohne Auth-Schalter ausführen.

## Lokalen Supabase-Stack vorbereiten

Die folgenden Schritte sind für eine neue, entbehrliche Umgebung mit Docker und [installierter Supabase CLI](https://supabase.com/docs/guides/local-development/cli/getting-started) vorgesehen. Kein Projekt verknüpfen. Die CLI erstellt ihre eigene lokale Konfiguration.

```powershell
$work = Join-Path $env:TEMP ("hw-auth-" + [guid]::NewGuid().ToString("N"))
New-Item -ItemType Directory -Path $work
Set-Location $work
supabase init
Copy-Item -Path C:\handwriting\supabase\migrations -Destination .\supabase -Recurse -Force
Copy-Item -Path C:\handwriting\supabase\functions -Destination .\supabase -Recurse -Force
```

Vor dem Start in der von der CLI erzeugten [Konfiguration](https://supabase.com/docs/guides/local-development/cli/config) Auth, Registrierung, E-Mail und Bestätigung aktivieren. Für `auth.email.enable_confirmations` den Wert `true` verwenden. Unter `auth.additional_redirect_urls` diese [Redirect-URLs](https://supabase.com/docs/guides/auth/redirect-urls) exakt erlauben. Keine Wildcards.

- `com.handscript.app.debug.auth://callback/confirm`
- `com.handscript.app.debug.auth://callback/reset`
- `com.handscript.app.auth://callback/confirm`
- `com.handscript.app.auth://callback/reset`

Die Mailvorlagen für Registrierung und Passwortwiederherstellung müssen die von Supabase erzeugte Bestätigungs-URL einschließlich Weiterleitung verwenden, etwa `{{ .ConfirmationURL }}`. Die Verifikation läuft über den Auth-Dienst. Der anschließende [PKCE-Austausch](https://supabase.com/docs/guides/auth/sessions/pkce-flow) erwartet genau einen Code auf der passenden Route. Die App verwendet nur die neueste Anforderung auf demselben Gerät. Der gespeicherte Verifier hat lokal eine Höchstdauer von einer Stunde. Der Dienst kann einen Link früher ablehnen. Der App-Link enthält kein Passwort und die App verwirft Token-Fragmente. Vor einer öffentlichen Freigabe die projektspezifische Domain und verifizierte HTTPS-App-Links prüfen.

```powershell
supabase start
supabase migration up --local
supabase migration list --local
supabase functions serve delete-account
```

Für den Android-Test den lokalen Gateway über einen vom Testgerät erreichbaren HTTPS-Ursprung mit dort vertrauenswürdigem Zertifikat bereitstellen. Auch die URL in der Testmail muss aus dem Emulator erreichbar sein. Host-Loopback ohne Weiterleitung funktioniert dort nicht. Keine Zertifikatsprüfung deaktivieren. Den öffentlichen Client-Key aus dem lokalen Stack verwenden. Die vom Stack bereitgestellten Variablen `SUPABASE_URL` und `SUPABASE_SERVICE_ROLE_KEY` bleiben im Funktionsprozess. Die [Edge Function](https://supabase.com/docs/guides/functions/auth) prüft den Bearer-Token über `GET /auth/v1/user`. Sie ignoriert IDs im Request-Body und ruft die [Admin-Löschung](https://supabase.com/docs/reference/javascript/auth-admin-deleteuser) nur für die bestätigte ID auf. Die App akzeptiert ausschließlich eine erfolgreiche Antwort mit dem booleschen Feld `deleted` gleich `true`.

## Abnahme mit Testidentitäten

1. Zwei synthetische Adressen in der lokalen Mailbox verwenden. Pro Gerät jeweils nur einen Mailvorgang gleichzeitig starten. Anmelden vor der Bestätigung, Bestätigen, erneutes Öffnen des Links und falsche Route testen. Keine echten Adressen verwenden.
2. App neu starten, Session prüfen und nach Ablauf erneuern. Passwort-Reset anfordern, Link in der Testmail auf demselben AVD öffnen, Passwort ändern und mit dem neuen Passwort anmelden. Bei Netzausfall muss der lokale Kern zugänglich bleiben.
3. Jeweils als angemeldete Testidentität eine Zeile in `public.profiles` und `public.account_settings` anlegen. Die ID ist standardmäßig `auth.uid()`. Direkte Lese- und Änderungsversuche für die jeweils andere Identität über die Data API mit deren fremder Zeilen-ID müssen leer bleiben. Fremde Inserts müssen scheitern. Die [RLS-Policies](https://supabase.com/docs/guides/database/postgres/row-level-security) erlauben nur die eigenen Daten. Es gibt keine direkte DELETE-Freigabe.
4. Abmelden, wieder anmelden, Löschdialog abbrechen und mit deaktivierter Funktion einen Fehler prüfen. Erst mit funktionierendem Server die Testidentität löschen. Beide zugehörigen Tabellenzeilen müssen durch die Fremdschlüssel entfallen. Zweites Konto und lokale Dokumente müssen erhalten bleiben.
5. Mit `supabase stop` den entbehrlichen Teststack beenden.

## Reproduzierbare lokale Prüfungen ohne Server

```powershell
Set-Location C:\handwriting
npm.cmd install --prefix "$env:TEMP\hw-night-postgres" --ignore-scripts --no-fund --no-audit @electric-sql/pglite@0.6.3
$env:NODE_PATH="$env:TEMP\hw-night-postgres\node_modules"
node supabase/tests/rls.cjs
node supabase/tests/delete-account.mjs
```

Getestet mit Node 24. Der SQL-Test erstellt eine flüchtige PostgreSQL-Datenbank mit den Rollen `anon`, `authenticated` und einer Nachbildung von `auth.uid()`. Er führt die echte Migration aus. Der zweite Test prüft den produktiven Handler mit sieben lokalen HTTP-Szenarien. Die separate Prüfung mit dem lokalen Auth-Dienst ist im folgenden Abschnitt beschrieben.

Sitzungen und ausstehende Linkschlüssel liegen in einem AES-GCM-Datensatz mit Schlüssel aus dem AndroidKeyStore. Beim Start entfällt die alte unverschlüsselte Debug-Sitzung, die Neuanmeldung ist einmalig nötig. Bei Abmeldung wird der lokale Datensatz entfernt. Eine ausgebliebene Bestätigung des Servers wird gesondert angezeigt. Lokale Dateien verbleiben auf dem Gerät.

## Lokale Integrationstests mit Mailpit und Android

Diese Befehle gelten für einen **eigenen, entbehrlichen Teststack**. Nur auf einem isolierten Testrechner verwenden. Die Skripte prüfen die erwartete Projekt-ID und die lokalen Ports 54321 und 54324. Docker Desktop kann Ports auch auf weiteren Schnittstellen veröffentlichen. Die Testskripte selbst senden Anfragen ausschließlich an Loopback. Keine Hosted-Projekte verbinden. CLI-Ausgaben mit lokal erzeugten Schlüsseln nicht kopieren oder in Logdateien umleiten.

Für die automatisierten Tests den Abschnitt zur lokalen Einrichtung mit folgendem festen Arbeitsverzeichnis ausführen. In einem bereits vorhandenen Abnahmeordner die Initialisierung überspringen, die Dateien mit dem Checkout abgleichen und die Konfiguration überprüfen.

```powershell
$lab = Join-Path $env:TEMP 'hw-sb-220b2f7-lab'
$env:HW_SUPABASE_LAB = $lab
$env:HW_SUPABASE_CLI = "$lab\node_modules\.bin\supabase.cmd"
$env:HW_DENO = "$lab\node_modules\deno\deno.exe"
$env:OPENSSL = "C:\Program Files\Git\usr\bin\openssl.exe"
$env:PYTHONDONTWRITEBYTECODE = '1'
New-Item -ItemType Directory -Path $lab
Set-Location $lab
npm.cmd install --no-fund --no-audit supabase@2.122.1 deno@2.9.9
& $env:HW_SUPABASE_CLI init
Copy-Item -Path C:\handwriting\supabase\migrations,C:\handwriting\supabase\functions -Destination .\supabase -Recurse
```

In `supabase/config.toml` die ID `hw-sb-220b2f7-lab`, die beiden Debug-Redirects und `auth.email.enable_confirmations = true` setzen. Nur in diesem Teststack `auth.rate_limit.email_sent = 50` für die wiederholten Mailtests verwenden. Die CLI wendet die Migration beim ersten Start an. Für den regulären Versuch mit dem Edge Gateway die Funktion wie oben starten. Bei der Abnahme blieben `start` und `functions serve delete-account` beim Einrichten der Edge Runtime stehen. Der Gateway lieferte HTTP 503. Die übrigen Container waren betriebsbereit. Bei Wiederholung mit separatem Deno-Handler kann man den Edge-Container gezielt auslassen.

```powershell
Set-Location $env:HW_SUPABASE_LAB
& $env:HW_SUPABASE_CLI start -x realtime,storage-api,imgproxy,postgres-meta,studio,logflare,vector,supavisor,edge-runtime
Set-Location C:\handwriting
$env:HW_LOCAL_DENO = '1'
python supabase/tests/local_stack.py
```

Ohne `HW_LOCAL_DENO` adressiert der Test den normalen lokalen Gateway. Mit dem Schalter bindet `local_delete.ts` ausschließlich an 127.0.0.1 auf Port 55431. Deno erhält Zugriff auf die lokale Auth-API, den eigenen Port und die Servervariable. Der Test liest die benötigten lokalen Einstellungen im Speicher. Er prüft zwei Registrierungen, verweigerte Anmeldung vor Bestätigung, Mailpit, PKCE, Ablehnung bereits verwendeter Links und Codes, Abmeldung, Erneuerung, Passwort-Reset, Zugriff auf beide Tabellen, Abweisung fremder Änderungen, Löschung trotz fremder ID im Body und beide Kaskaden. Die App hat keinen Zugriff auf die Admin-Abfragen.

### Android mit echter lokaler Auth

Auf einem entbehrlichen Test-AVD mit den oben gesetzten Variablen ausführen. Der Test erzeugt eine auf einen Tag befristete TLS-Konfiguration im temporären Verzeichnis. Das Gradle-Init-Skript bindet das Zertifikat ausschließlich im Debug-Manifest für localhost ein. Die Brücke verwendet den öffentlichen Schlüssel des Teststacks, verarbeitet die Mailpit-Bestätigung und übergibt die tatsächliche Weiterleitung an die App. Keine produktiven Zugangsdaten, keine deaktivierte Zertifikatsprüfung. Der öffentliche Platzhalter im Build hat selbst keine Berechtigung.

```powershell
Set-Location C:\handwriting
python supabase/tests/android_loopback.py prepare
$bridge = Start-Process -FilePath python -ArgumentList 'supabase/tests/android_loopback.py serve' -WindowStyle Hidden -PassThru
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& $adb reverse tcp:55443 tcp:55443
Set-Location android
.\gradlew.bat assembleDebug assembleDebugAndroidTest processReleaseManifest --offline --max-workers=3 -I ../supabase/tests/local_android.gradle -PHW_AUTH=true -PSUPABASE_URL=https://localhost:55443 -PSUPABASE_ANON_KEY=sb_publishable_loopback
& $adb install -r -t app/build/outputs/apk/debug/app-debug.apk
& $adb install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
foreach ($method in 'create','resumeAndDelete') {
    & $adb shell am force-stop com.handscript.app.debug
    & $adb shell am instrument -w -e class "com.handscript.app.LiveAccountTest#$method" com.handscript.app.debug.test/androidx.test.runner.AndroidJUnitRunner
}
Set-Location ..
python supabase/tests/android_loopback.py stop
& $adb reverse --remove tcp:55443
```

Die beiden Methoden müssen nacheinander in getrennten Prozessen laufen. Sie nutzen die echte Activity, das Kontomodell und den Produktionsclient. Der Test verwendet echte gültige Links, einen erneut verwendeten Code und synthetische Rückmeldungen für abgelaufene Links. Der Zeitablauf des gespeicherten Verifiers ist separat im AuthTest mit einer Testuhr geprüft. Ein tatsächliches Abwarten der Ablaufzeit des Mailservers steht aus. Nach Abschluss im Testverzeichnis den eigenen Stack beenden. Im Abnahmelauf wurde nur die eigens erstellte Instanz `hw-sb-220b2f7-lab` ohne Backup verworfen.
