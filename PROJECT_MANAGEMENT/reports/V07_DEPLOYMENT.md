# V7 · Produktionsmigration und Abnahme

30.12.2026 · Vorbereitungsstand im Branch `ai_mode`. Die zentrale, ausschließlich lesende Prüfung bestätigt zwei [aktive Funktionen](../test-results/accounts/functions.json) auf Version 1 und [zwei eingespielte sowie sieben ausstehende Migrationen](../test-results/accounts/migrations.json). Kein Versand, keine produktive Änderung und keine Bereitstellung. Die Befehle für spätere Änderungen sind ein Ablaufplan. Ergänzende historische Nachweise enthalten der [frühere Betriebsbericht](../../SUPABASE_PRODUCTION_STATUS.md) und die [V3-Einzelabnahme](../../Ergebnis_V3/Testbericht_V3.md). Einstellungen, Logs und Fristen des produktiven Mailversands sind weiterhin separat zu bestätigen.

## Was bereits läuft und was sich ändert

| Bereich | Letzter Nachweis | Geplanter Stand |
|---|---|---|
| Projekt | `rxdujzuesgdrbpaaztwu`, Migrationen `20261216010000_accounts.sql` und `20261226010000_luna.sql` am 26.12. angewandt | Identität und Migrationshistorie vor jedem Schritt erneut lesen. Beide Dateien bleiben unverändert. |
| `ai-solve` | Am 30.12. weiterhin Version 1 ACTIVE | Nächste freigegebene Revision, voraussichtlich 2 bei unverändertem Bestand. Besitzer aus Auth, bestätigte Sitzung, aktuelle Validierung, Antwortmodi, optionaler Wiederholungsschutz, fehlertoleranter Abschluss. Nur bei explizit aktiviertem Plan zusätzlich Seitenkontingent. |
| `delete-account` | Version 1 | Nächste freigegebene Revision, voraussichtlich 2. Begrenzt Auth-JSON auf 64 KiB, verwirft ungeeignete IDs und anonyme Konten. Ein angenommenes, unbestätigtes 202 zählt nicht als Löschung. |
| `ai-solve-v3-test` | Getrennter Endpunkt nach genau einem Aufruf entfernt | Bleibt entfernt. Weder Testdatei noch Testkopf, Einmalmarker oder festes Konto in den Produktionspfad übernehmen. |
| `play-verify`, `play-rtdn` | Kein aktiver Dienst belegt | Getrennter späterer Rollout nach [Produktabnahme](V08_PRODUKTE.md). Solange keine Play-Konfiguration existiert, keine Veröffentlichung dieser Funktionen und keine Tarifaktivierung. |

Der [temporäre V3-Zugang](../verification/v03/gate.ts) ließ während fünf Minuten genau ein Testkonto und einen geprüften Inhalt zu. Eine deutsche Hausaufgabenseite, maximal 200.000 Byte eingehend und 220.000 Byte an das Modell. Die Vorprüfung lieferte absichtlich HTTP 418. Der Wiederholungsheader war dort untersagt. Das zehnminütige SQL-Fenster und die lokale Einmalsperre begrenzten Wiederholungen. Im regulären Pfad gilt kein solches Freigabefenster. Er akzeptiert bis zu 4.500.000 Byte, sechs Seiten, DE/EN, Handschrift und Meldungen. Bei `Idempotency-Key` verwendet der Handler die kontogebundene Reservierung und verhindert auch späte Wiederholungen für die Lebensdauer des Vorgangs. Eine neue, ausdrücklich ausgelöste Anfrage kann kostenpflichtig sein. Die Testantwort bestätigt weder die produktive Revision noch den regulären Headerpfad.

## Lokale Nachweise

Die im Zielprojekt noch ausstehende Benachrichtigungsmigration 20261230020000 wurde im Arbeitsbaum korrigiert, nachdem die Bereinigung unter bestimmten Bedingungen eine aktive Reservierung entfernt hatte. [Regression und 16 parallele Bereinigungen](V08_RTDN.md). Die neue Fassung wurde in frischen isolierten Datenbanken getestet. Im bestätigten Projekt ist diese Migration weiterhin ausstehend.

Der aktuellste [lokale Durchlauf](../test-results/accounts/server.txt) prüfte die neun vorhandenen Migrationen, 192 Deno-Fälle, zehn Löschszenarien, sechs Datenbankprüfungen einschließlich der Kontositzungen und die Nebenläufigkeit. [Kontenabnahme](V07_KONTEN.md).

Der frühere Gesamtlauf vom 30.12.2026 umfasste 192 erfolgreiche Deno-Tests, sieben getrennte Löschszenarien, zwölf vollständige Mailvorlagen sowie die fünf PGlite-Prüfungen `rls`, `quota`, `play_binding`, `play_publisher` und `play_access`. Alle vier Einstiege bestanden die Typprüfung. Eine zusätzliche vierte Runde mit den endgültigen sieben Migrationen prüfte den [Seitenverbrauch](V08_PRODUKTE.md) unter gleichzeitigen Anfragen.

- [Paralleltest](../../supabase/tests/concurrent_v7.py) mit PostgreSQL 17.11 aus dem bereits vorhandenen Supabase-Image. Der Container hatte kein Netz, keine Host-Verzeichnisse, einen privaten Unix-Socket, ein schreibgeschütztes Dateisystem und eine neue Datenbank im temporären Speicher. Vor jeder Freigabe zeigten die Sperreinträge 16 tatsächlich wartende Datenbanksitzungen. Gleiche Kennung ergab eine Reservierung und 15 Duplikate. Bei 16 Abschlussversuchen wurde einmal mit 44 Mikro-USD abgerechnet. 16 Konten erhielten zwei Slots für unterschiedliche Eigentümer. Die gebundene Summe betrug 800.044 Mikro-USD. Nach Ablauf der Slots verhinderte die Tagesgrenze eine weitere Reservierung. Die alten PGlite-Tests bilden weiterhin eine einzelne Verbindung ab.
- [Zeitgrenzen](../../supabase/tests/deadlines_v7.ts) mit echten Zeitgebern, hängenden lokalen Streams und simuliertem Transport. Abschluss 4.014 ms, Auth bei Löschung 15.012 ms, Modellphase 85.013 ms. Alle drei brachen den Lesevorgang ab und lieferten 504 mit `no-store`. Die Modellphase versuchte genau einen unabhängigen Abschluss, auch nach Ablauf der Hauptfrist. Ohne Abschlussbestätigung gibt es keine Antwort mit einer Lösung. Die volle SQL-Reserve schützt bei fehlenden Nutzungsangaben oder ausbleibender Abrechnung. Die bisherigen 0,40 USD Reserve und Obergrenzen von 1 USD täglich und 5 USD monatlich wurden beibehalten. Es gab keine echten Modellkosten.
- [Zusatzfälle](../../supabase/tests/access_v78.test.ts) prüfen Fehler in Auth, Reservierung, Modelltransport, Abrechnung und Löschdienst. Die abgefangene Anwendungskonsole blieb leer. Fehlerantworten enthielten keine Testdaten. Die Handler schreiben keine Rohdokumente oder Ausnahmeinhalte. [Supabase-Logs](https://supabase.com/docs/guides/observability/logs) und Anbieterprotokolle sind getrennt zu prüfen. Infrastruktur kann Konto-, Netzwerk-, Zeit- und Routenmetadaten halten. Kein Beleg für leere Produktionslogs.
- [Android-Auth](../test-results/android-qa.txt) enthält sechs bestehende Geräteprüfungen mit synthetischen Konten, echtem AndroidKeyStore und simuliertem Netzwerk. Registrierung, Bestätigung, Zurücksetzung, fehlerhafte Anmeldung, Prozesswechsel, Ablauf, Abmeldung und Löschung laufen lokal. Ein tatsächlicher Release-Maildurchlauf, HTTPS-Fallback und aktuelle SMTP-Konfiguration sind offen. [V7-Bestandsbericht](V07_BACKEND.md).

```powershell
Set-Location C:\handwriting
python -B supabase/tests/concurrent_v7.py
deno run --cached-only --no-lock supabase/tests/deadlines_v7.ts
deno run --cached-only --no-lock supabase/tests/delete-account.mjs
deno test --cached-only --no-lock supabase/tests
python -B supabase/templates/render.py --check
node supabase/tests/rls.cjs
node supabase/tests/quota.cjs
node supabase/tests/play_access.cjs
```

Deno benötigt seinen lokalen Cache, Node ein lokal auflösbares `@electric-sql/pglite` 0.6.3. Docker verwendet ausschließlich das vorhandene Image `public.ecr.aws/supabase/postgres:17.11.0.006`. Der Test akzeptiert keine Verbindungsadresse oder Zugangsdaten.

## Schrittfolge nach Freigabe

1. Einen isolierten Testbestand, Release-Verantwortliche, Wartungsfenster, Budget und Datenverarbeitung bestätigen. Die Änderungen als geprüften Stand mit Commit oder Prüfsummen festhalten. Letzte bereitgestellte Funktionsartefakte einschließlich gemeinsamer Module, frühere Schalter und Migrationshistorie sichern. Wiederherstellung in getrennter Datenbank erproben. Bei fehlender Sicherung oder abweichender Versionsfolge stoppen.
2. Zuerst eine getrennte Arbeitskopie mit isoliertem Supabase-Testprojekt und ausschließlich synthetischen Konten verwenden. Keine lokalen Remote-Verknüpfungen überschreiben. Die folgenden reinen Prüfkommandos erst nach Freigabe im jeweils verknüpften Verzeichnis ausführen. Für Produktion muss die lokale Projektkennung exakt passen. Die [CLI](https://supabase.com/docs/reference/cli/supabase-db-push) prüft mit `--dry-run` den Umfang. Keine Schlüssel oder vollständigen Diagnosedumps in Berichten sichern.

```powershell
$ref = 'rxdujzuesgdrbpaaztwu'
if ((Get-Content 'supabase/.temp/project-ref' -Raw).Trim() -ne $ref) { throw 'Falsches Ziel' }
supabase --version
supabase migration list --linked
supabase functions list --project-ref $ref
supabase db push --linked --dry-run
```

3. Die [Migrationstabelle vom 30.12.](../test-results/accounts/migrations.json) enthält für genau die folgenden sieben lokalen Zeitstempel keinen Remote-Eintrag. Der Dry Run vor Freigabe muss dieselbe Reihenfolge bestätigen. Jeder Unterschied erfordert Abgleich vor dem Schreiben. Keine Reparatur der Migrationshistorie, kein Reset und kein erneutes Anwenden der ersten beiden Migrationen.

| Migration | Abhängigkeit und Wirkung |
|---|---|
| `20261229010000_play_binding.sql` | Konten, Produktkatalog leer, Käuferzuordnung und Quelle für die nachfolgenden Play-Schritte |
| `20261229020000_ai_request_id.sql` | Luna, Auftragsfingerabdruck und `reserve_ai_once` für neue Clients |
| `20261229030000_play_verify.sql` | Play-Zuordnung, kontobezogene Prüfgrenze und `play_prepare` |
| `20261230010000_play_access.sql` | Beide vorherigen Bereiche, Auslieferung, Bestätigungssperre und optionale Monatskontingente. Beide Tarifumgebungen starten deaktiviert. |
| `20261230020000_play_notifications.sql` | Play-Zuordnung, befristete Meldungsreservierungen und Deduplikation. Kein automatischer Listener. |
| `20261230030000_account_preferences.sql` | Metadaten und Änderungszeiten für Profile und Kontoeinstellungen. Bestehende Konten ergänzen und vorhandene Zeilen erhalten. |
| `20261230040000_account_sessions.sql` | Prüft die aktuelle Auth-Sitzung und das Alter der Identitätsbestätigung. Vor Aktualisierung von delete-account im getrennten Projekt prüfen. |

Vor der Umschaltung [Datenbanknachweise](../AUTH_NIGHT_SHIFT/DATABASE_SETUP.md) sowie [Freigabe und Rückfall](../AUTH_NIGHT_SHIFT/PRODUCTION_DEPLOYMENT.md) prüfen. Die Löschfunktion verlangt die aktive Sitzung und eine höchstens fünf Minuten alte Bestätigung. Ihre neue Version benötigt die letzte Migration. Die lokale Testumgebung umfasst die neun Dateien. Eine bloße Rücknahme der App setzt die serverseitigen Regeln nicht zurück.

4. Nach separater Freigabe aller ausstehenden Dateien und erfolgreicher Probe wird `supabase db push --linked` im exakt geprüften Ziel verwendet. Danach Migrationsliste und Dry Run erneut ausführen. Im SQL-Editor nur Katalogdaten prüfen. Alle Tabellen unter RLS, keine Schreibrechte der App auf Zähler oder Käufe, nur Dienstrolle für interne RPCs. Die beiden neuen Konfigurationszeilen müssen deaktiviert sein. Vor Freigabe von Modellanfragen verbleibende Budgets und Reservierungen prüfen. Keine Beträge erhöhen.

```sql
select version from supabase_migrations.schema_migrations order by version;
select relname,relrowsecurity from pg_class where relnamespace='public'::regnamespace
  and relkind='r' order by relname;
select p.oid::regprocedure, has_function_privilege('authenticated',p.oid,'execute') app,
       has_function_privilege('service_role',p.oid,'execute') backend
from pg_proc p where p.pronamespace='public'::regnamespace
  and (p.proname like 'play_%' or p.proname in ('reserve_ai','reserve_ai_once','reserve_homework','finish_ai','flag_ai'));
select environment,enabled from public.play_plans;
select enabled,daily_limit,monthly_limit,parallel_limit from public.ai_budget;
```

5. Vor [Funktionsbereitstellung](https://supabase.com/docs/reference/cli/supabase-functions-deploy) serverseitige Konfiguration und Rotation im Secret-Manager bestätigen, ohne Werte auszugeben. Für das Konten-/KI-Paket werden `SUPABASE_URL`, `SUPABASE_SERVICE_ROLE_KEY` und `OPENAI_API_KEY` benötigt. `PLAY_PLAN_ENVIRONMENT` bleibt vor der eigenen Tarifabnahme leer. `verify_jwt` für sämtliche App-Aufrufe aktiviert lassen. Der Handler prüft die Sitzung zusätzlich über Auth gemäß [Supabase-Headerregeln](https://supabase.com/docs/guides/functions/auth-headers). Erst Datenbank, dann jeweils eine Funktion und Versuchsgruppe, anschließend der Client. Keine Sammelbereitstellung und kein Testendpunkt.

```powershell
supabase functions deploy delete-account --project-ref $ref
supabase functions list --project-ref $ref
supabase functions deploy ai-solve --project-ref $ref
supabase functions list --project-ref $ref
```

6. Nach jeder Revision fehlende und ungültige Sitzung, bestätigtes isoliertes Konto, falschen Eigentümer, zu große Eingabe, deaktivierten Dienst und doppelte Anfrage prüfen. Löschung nur eines dafür eingerichteten Wegwerfkontos. Auftragskennungen dürfen nie still auf den alten Aufruf zurückfallen. Nur bei erneuter, bezifferter Kostenfreigabe einen vollständigen Modellaufruf durchführen. Vor dem Öffnen anonyme lokale Nutzung und den älteren Client prüfen. Nur Statuscodes, Zeitfenster, Anzahlen und Versionen dokumentieren. Mit synthetischen Markern kontrollieren, dass Gateway, Protokollweiterleitungen und Berichte keine Nutzlast, E-Mail, Autorisierungsdaten oder Belegpfade enthalten.
7. Bei Fehlern zunächst den Rollout stoppen. Neue KI-Reservierungen über den bereits vorhandenen administrativen Schalter `ai_budget.enabled=false` sperren und laufende Vorgänge abrechnen lassen. Schalter nur nach Freigabe und vorherigem Festhalten des alten Zustands ändern. Die geprüften letzten Funktionsartefakte einzeln neu bereitstellen, Versionen erneut lesen, additive Spalten und Buchungen erhalten. Eine alte Revision ohne Kennungsschutz nur bei gesperrten Aufträgen oder passendem Client einsetzen. Kein Löschen der Auftrags-Hashes und keine Rücksetzung von Aggregaten. Bei fehlerhafter Migration eine geprüfte Vorwärtskorrektur in der isolierten Kopie erproben. Wiederherstellung aus Sicherung nur nach eigener Freigabe und Abgleich aller seitdem erfolgten Buchungen. Bei Play-Störungen neue Verkäufe sperren, bereits ausgelieferte Rechte, laufende Bestätigungen und Rückerstattungen separat abgleichen.

## Mail und Freigabe

Der [SMTP-Vergleich](V07_BACKEND.md) bleibt eine Vorauswahl. [Supabase](https://supabase.com/docs/guides/auth/auth-smtp) unterscheidet beim Einschalten über Dashboard und Management-API unterschiedliche anfängliche Stundenlimits. Eigene Absenderidentität, kontrollierte Subdomain und der tatsächliche Versandtarif sind offen. Bei [Resend](https://resend.com/docs/dashboard/domains/introduction) Transaktionsdomain trennen, Tracking deaktivieren und [Auftragsverarbeitung](https://resend.com/legal/dpa) prüfen. Bei SES die [regionale Identität](https://docs.aws.amazon.com/ses/latest/dg/creating-identities.html) und [Datenprotokollierung](https://docs.aws.amazon.com/ses/latest/dg/data-protection.html) prüfen. [SES-Preise](https://aws.amazon.com/ses/pricing/) unterscheiden Essentials und Einzelabrechnung. Bei Letzterer werden für 1.000 ausgehende Nachrichten 0,10 USD vor Zuschlägen angegeben. Keine Buchungszusage.

Vor dem Pilot DNS-Werte ausschließlich vom gewählten Anbieter übernehmen, SPF, DKIM und DMARC-Ausrichtung sowie Rückläuferdomain prüfen. [Gmail-Absenderhinweise](https://support.google.com/a/answer/81126). Kein Versand personenbezogener Inhalte an Prüfportale. DE/EN-Bestätigung und Passwort-Reset in Testpostfächern prüfen, Zustellzeit, Spam, ungültige Links, Linkscanner, Wiederverwendung und Rückläufer nur aggregiert festhalten. Öffentliche HTTPS-Fallbackseite und exakte Release-Redirects aus dem Bestandsbericht setzen. V07-017/018/022/023 bleiben ohne tatsächlichen Anbieter, verifizierte Domain, Versand und geprüfte Vertrags- und Löschfristen offen.
