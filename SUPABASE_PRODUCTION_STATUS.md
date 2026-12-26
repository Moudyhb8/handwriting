# HANDWRITING · Supabase-Betriebsstand am 26.12.2026

**Backend veröffentlicht, funktionale Abnahme offen.** Projekt `rxdujzuesgdrbpaaztwu`, Region und Verträge für die Datenschutzerklärung noch zu bestätigen. Bereitstellung über die angemeldete CLI. Grundlage sind Katalogabfragen, Management-API, CLI-Status und Quellprüfung. Kein Aufruf der produktiven Funktionen oder des Modells, keine Testidentität, keine Nutzerdaten gelöscht, kein Android-Build.

## Datenbank

Vor dem Push enthielt das öffentliche Schema nur die bestehende Funktion `rls_auto_enable`. Der erste und der unmittelbar vor dem Push wiederholte Dry Run nannten genau `20261216010000_accounts.sql` und `20261226010000_luna.sql`. Die noch offene Luna-Migration wurde vor ihrer ersten Anwendung um Verbrauchs- und Kostenkontrolle erweitert. Beide Dateien wurden tatsächlich angewendet. `migration list --linked` meldete beide Zeitstempel lokal und remote identisch. Der abschließende Dry Run meldete `upToDate:true` und eine leere Migrationsliste.

| Tabelle | Zugriff und Lebensdauer |
|---|---|
| profiles, account_settings | Sechs Policies für SELECT, INSERT und UPDATE der eigenen Zeile mit auth.uid(). Nutzer können Anzeigename bzw. Sprache ändern. Fremdschlüssel mit Löschkaskade am Auth-Konto. |
| ai_usage | Versuchszähler pro Konto. Nur serverseitige Änderung. Löschung mit Konto. |
| ai_runs | Vorgänge mit Konto, Aktionsart, Fingerabdruck, Status, Tokenzahlen und reserviertem Betrag. Index auf Eigentümer sowie Wiederholung und aktive Reservierungen. Löschung mit Konto. |
| ai_reports | Höchstens eine Kategorie pro Vorgang. Serverseitige Eigentümerprüfung und Löschkaskade am Vorgang. |
| ai_budget | Eine administrative Konfigurationszeile für Ausgaben und Parallelität. Der Dienst liest die Regeln. |
| ai_daily_cost | UTC-Tagesaggregate ohne Benutzer-ID. Bleiben für Budgetgrenzen nach Kontolöschung erhalten. |

Der Remote-Katalog bestätigt RLS für alle sieben Tabellen und keine anonymen SELECT-Rechte. Die drei RPCs reserve_ai, finish_ai und flag_ai sind für die Dienstrolle ausführbar. Authentifizierte App-Nutzer haben kein Ausführungsrecht. Es existiert keine vom Client beschreibbare Berechtigung für Käufe oder Abonnements.

## Edge Functions und Auth

| Funktion | Tatsächlicher Status | Prüfung im Handler |
|---|---|---|
| ai-solve | ACTIVE, Version 1, verify_jwt=true | GET /auth/v1/user, bestätigtes nicht anonymes Konto, Schema- und Mengenprüfung, atomare Reservierung vor Aufruf. Die Meldeaktion benötigt keinen Modellaufruf. |
| delete-account | ACTIVE, Version 1, verify_jwt=true | Ermittelt Ziel-ID ausschließlich aus dem geprüften Bearer-Token über Auth. Administrativer Löschaufruf mit Zeitlimit. |

Die CLI-Secret-Liste enthält den benutzerdefinierten Namen **OPENAI_API_KEY**. Vorhandensein geprüft. Inhalt, Gültigkeit und Rotation wurden nicht geprüft. Die Funktionen verwenden zusätzlich die Supabase-Laufzeitvariablen SUPABASE_URL und SUPABASE_SERVICE_ROLE_KEY. Das Android-Build erhält nur Projekt-URL und Publishable Key.

E-Mail-Anbieter und Registrierung sind aktiviert, automatische Bestätigung ist aus. Die Vorlagen für Registrierung und Wiederherstellung verwenden ConfirmationURL. Die Management-API bestätigt die beiden Release-Redirects `com.handscript.app.auth://callback/confirm` und `com.handscript.app.auth://callback/reset`. Debug-Adressen sind im Produktivprojekt nicht freigegeben. Die vorhandene Site URL lautet `http://localhost:3000`. Der veröffentlichte JWKS nennt ES256. Der Client verwendet den Nutzer-JWT im Authorization-Header und den Publishable Key im apikey-Header. Der bestehende Client enthält PKCE, Wiederherstellung der Sitzung, lokale Abmeldung und Kontolöschung. [Supabase-Header](https://supabase.com/docs/guides/functions/auth-headers) · [Redirects](https://supabase.com/docs/guides/auth/redirect-urls)

**Mailzustellung für öffentliche Nutzer offen.** In der Auth-Konfiguration fehlt ein eigener SMTP-Host. Vor Öffnung für beliebige Nutzer im [SMTP-Dashboard](https://supabase.com/dashboard/project/rxdujzuesgdrbpaaztwu/auth/smtp) einen autorisierten Mailanbieter mit Host, Port, Zugang und verifiziertem Absender hinterlegen. Unter [URL Configuration](https://supabase.com/dashboard/project/rxdujzuesgdrbpaaztwu/auth/url-configuration) eine eigene HTTPS-Site als Fallback angeben, sobald deren Adresse feststeht. Danach Registrierung und Reset mit Release-Deep-Links auf einem Gerät abnehmen. [Grenzen des Supabase-Maildienstes](https://supabase.com/docs/guides/auth/auth-smtp)

## Modell, Verbrauch und Kosten

GPT-6 Luna (`gpt-6-luna`) unterstützt laut [Modellkarte](https://developers.openai.com/api/docs/models/gpt-6-luna) Text- und Bildeingaben, Responses und strukturierte Ausgaben. PDF-Eingaben sind für Modelle mit Bildverarbeitung dokumentiert. Hier zerlegt Android die PDF lokal. Es sendet nach Freigabe den ausgewählten Text und bei Bedarf JPEG-Seiten oder Schriftproben. Die Tintenformen und die PDF-Ausgabe werden auf dem Gerät erzeugt. DE/EN, Handschriftzuordnung und neue mathematische Aufgaben sind Anwendungsfälle. Deren Qualität und Modellzugriff im OpenAI-Projekt sind noch praktisch zu prüfen. [Dateieingaben](https://developers.openai.com/api/docs/guides/pdf-files)

Standardpreise je Million Tokens laut Modellkarte am 26.12.2026: 0,10 USD Eingabe und 0,50 USD Ausgabe. Beispielrechnung für eine Aufgabe mit 4.000 Eingabe- und 1.500 Ausgabetokens ergibt 0,00115 USD. Eine Probenanalyse mit angenommenen 12.000 Eingabe- und 600 Ausgabetokens ergibt 0,00150 USD. Annahmen einschließlich tokenisierter Bilder, keine Messwerte. Bilddetails, Reasoning-Tokens und Tarife beeinflussen tatsächliche Kosten.

- Maximal 32 MiB lokale Eingabedatei, sechs PDF-Seiten, 32.000 Textzeichen insgesamt, 32 Schriftausschnitte. Der Server akzeptiert maximal 4.500.000 Byte, validiert JPEG-Abmessungen und Anfrageform. Ausgabe maximal 12.000 Tokens für Aufgaben und 3.500 für Schriftproben.
- Der Budgetdatensatz wurde nach der Migration ausgelesen. **1 USD pro UTC-Tag, 5 USD pro UTC-Kalendermonat, zwei aktive Reservierungen global, eine pro Konto.** Konservative Startwerte für den Pilotbetrieb. Je Konto höchstens 20 Versuche pro 24-Stunden-Fenster und fünf Sekunden Abstand.
- Jede genehmigte Modellanfrage reserviert unter Transaktionssperre 400.000 Mikro-USD (0,40 USD). Dieselbe Nutzlast desselben Kontos wird zehn Minuten lang gesperrt. Kein automatischer HTTP-Wiederholungsversuch. Der Fingerabdruck dient zur Erkennung gleicher Anfragen. Veränderte Daten oder ein späterer ausdrücklicher Versuch können erneut Kosten auslösen.
- Wenn der Provider Verbrauch meldet, wird die Reserve einmalig mit einem konservativen Betrag verrechnet. Die Berechnung berücksichtigt Aufschläge für langen Kontext, Cache und Region. Sie ist eine Obergrenzenschätzung für diesen Modellstand. Fehlende Verbrauchsdaten oder ein Abbruch lassen die volle Reserve im Tagesbudget. Ein verwaister Vorgang belegt 15 Minuten lang einen Parallelplatz. Die tatsächliche Abrechnung des Anbieters ist separat abzugleichen. Providerseitige Nachverarbeitung nach einem Timeout und Ausgaben anderer Anwendungen liegen außerhalb des Zählers.
- Im [SQL-Editor](https://supabase.com/dashboard/project/rxdujzuesgdrbpaaztwu/sql/new) kann der Betreiber neue Reservierungen sofort mit `update public.ai_budget set enabled=false where singleton` sperren. Bereits an OpenAI gesendete Aufträge können fortlaufen. Tages- und Monatslimit in Mikro-USD sowie parallel_limit können in derselben Zeile geändert werden. Vor Preis- oder Modellwechsel die Reserve neu bestimmen.

## Änderungen und Abnahme

Geändert wurden die noch offene Luna-Migration, beide handler.ts, supabase/README.md, HANDWRITING_FORTSCHRITT.md und dieser Bericht. Unter release/play-1.0.0-6 sind RELEASE.md, play/Console.md und je Sprache full-description.txt, Privacy.md, privacy.html und Data-Safety.md aktualisiert. Die gleichlautenden Android-Datenschutzhinweise liegen unter android/app/src/main/assets/luna-{de,en}.txt. Die CLI verwaltet die lokale Projektverknüpfung. Bestehende Änderungen anderer Arbeiten blieben erhalten.

Die Codeprüfung folgt dem Android-Schalter HW_LUNA, RemoteAiSolver und AuthRepository sowie LunaFlow, StudioModel, SolutionSheet und PaperPainter. Aufgaben und Proben haben getrennte Freigaben. Der Renderer verwendet lokale Profilformen für Vorschau und Export. Lokale Rechenprüfungen prüfen ausgewählte KI-Ergebnisse. Eine funktionale Abnahme in beiden Sprachen, Moderation, Missbrauchsprüfungen, Konto-Löschkaskaden mit Testkonten und Prüfung im zweiten PDF-Viewer stehen aus.

Vor Play-Freigabe benötigt der Betreiber Support-E-Mail, Anschrift, öffentliche Datenschutz- und externe Kontolöschseite, Anbieterfristen, Zielgruppenentscheidung, SDK-/Data-Safety-Prüfung, aktuelle Screenshots, Release-Abnahme und Upload-Signatur. Den bereits im Chat offengelegten Schlüssel beim Anbieter widerrufen, falls er noch gültig ist, und das Supabase-Secret auf einen Ersatzschlüssel setzen. Ob das vorhandene Secret bereits rotiert wurde, ist offen. Moderation der Meldungen und Zuständigkeit festlegen. Die aktuelle Variante verkauft keine Kontingente. Vor digitalen In-App-Verkäufen Play Billing und serverseitige Kaufprüfung planen. [Play-Unterlagen](release/play-1.0.0-6/play/README.md) · [KI-Ausgaben](https://support.google.com/googleplay/android-developer/answer/13985936) · [Kontolöschung](https://support.google.com/googleplay/android-developer/answer/13327111) · [Data Safety](https://support.google.com/googleplay/android-developer/answer/10787469) · [Zahlungen](https://support.google.com/googleplay/android-developer/answer/9858738)
