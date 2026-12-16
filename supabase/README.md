# HANDWRITING · lokaler Kontotest

**Stand** Android-Client und verschlüsselte Sitzungen wurden auf einem Test-AVD mit einem OkHttp-Interceptor geprüft. Für die SQL-Regeln lief PostgreSQL in PGlite. Die Funktion wurde mit einem simulierten HTTP-Transport geprüft. Die lokale Supabase-CLI fehlt auf dem Entwicklungsrechner und der Docker-Daemon war gestoppt. Es gab keinen echten Mailversand, keinen Test mit einem Supabase-Server und keine Veröffentlichung.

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

Getestet mit Node 24. Der SQL-Test erstellt eine flüchtige PostgreSQL-Datenbank mit den Rollen `anon`, `authenticated` und einer Nachbildung von `auth.uid()`. Er führt die echte Migration aus. Der zweite Test prüft den produktiven Handler mit sieben lokalen HTTP-Szenarien. Die Deno-Laufzeit und eine echte JWT-Prüfung gehören zur noch offenen Abnahme.

Sitzungen und ausstehende Linkschlüssel liegen in einem AES-GCM-Datensatz mit Schlüssel aus dem AndroidKeyStore. Beim Start entfällt die alte unverschlüsselte Debug-Sitzung, die Neuanmeldung ist einmalig nötig. Bei Abmeldung wird der lokale Datensatz entfernt. Eine ausgebliebene Bestätigung des Servers wird gesondert angezeigt. Lokale Dateien verbleiben auf dem Gerät.
