# V7 · Auth, Versand und Backend

**Nachtrag vom 30.12.2026** · [Produktionsmigration und neue Nachweise](V07_DEPLOYMENT.md). Die Prüfung mit echten parallelen PostgreSQL-Verbindungen und die Zeitabläufe über vier, fünfzehn und fünfundachtzig Sekunden wurden inzwischen lokal ausgeführt. Die Aussagen zu diesen noch fehlenden Prüfungen im historischen Bericht beziehen sich auf den 29.12.

Lokaler Prüflauf vom 29.12.2026 auf `ai_mode`. [Protokoll](../test-results/backend-v07.txt). Der [frühere Produktionsbericht](../../SUPABASE_PRODUCTION_STATUS.md) dokumentiert zwei angewandte Migrationen und zwei Funktionen im Projekt rxdujzuesgdrbpaaztwu. In diesem Lauf blieb das Projekt unberührt. Der aktuelle Stand bei Supabase ist ungeprüft. Keine E-Mail, Modellanfrage, Buchung, Migration oder Bereitstellung im Produktivsystem. Die in diesem Bericht beschriebenen Funktionsänderungen liegen nur im Arbeitsbaum.

## V7.1 · Konten

Im Android-Quelltext verwenden Registrierung und Wiederherstellung getrennte PKCE-Routen. `AuthRepository` bindet die offene Anforderung an das Gerät, verwirft ungeeignete Rückleitungen und prüft beim Wiederherstellen und Aktualisieren die Identität. `SessionVault` verwendet AndroidKeyStore und AES-GCM. Die Rückmeldung zur Linkanforderung bleibt allgemein. Der Wiederherstellungszustand reicht in der App nicht für eine Cloud-Aufgabe. Die Abmeldung löscht lokal auch bei nicht bestätigter Serverabmeldung. Nach bestätigter Kontolöschung bleiben lokale Dokumente erhalten. Anonyme lokale Dokumentarbeit ist vorgesehen. Der [historische Test](../../supabase/README.md) beschreibt den bisherigen Mailpit-Durchlauf. Für die aktuelle Release-Abnahme sind ein getrenntes Auth-Testprojekt, Testpostfächer und ein Gerät erforderlich.

Offene Abnahme des vollständigen Ablaufs in beiden Sprachen

1. Registrierung, Mehrfachregistrierung derselben Adresse und Anmeldung mit falschem Passwort. Auf neutrale Rückmeldungen prüfen.
2. Nur den letzten Link auf demselben Gerät öffnen. Abgelaufenen, bereits benutzten und falschen Callback ablehnen. Nach Prozessende und Refresh Besitzer prüfen.
3. Wiederherstellung anfordern, Passwort neu setzen und Passwortänderungsnachricht prüfen. Lokale Daten nach Abmeldung und Kontolöschung kontrollieren.
4. Nur die beiden Release-Rückleitungen `com.handscript.app.auth://callback/confirm` und `com.handscript.app.auth://callback/reset` für die Produktion zulassen. Debug-Routen auf die Testumgebung beschränken. Die bisher dokumentierte localhost-Fallbackadresse benötigt eine eigene HTTPS-Seite. Intent-Zustellung und PKCE auf einem Release-Gerät abnehmen. [PKCE](https://supabase.com/docs/guides/auth/sessions/pkce-flow) und [Redirects](https://supabase.com/docs/guides/auth/redirect-urls).

[Google-Anmeldung](https://supabase.com/docs/guides/auth/social-sign-in/auth-google) bleibt optional. Sie könnte die Mailabhängigkeit beim Einstieg reduzieren. Vor Einführung OAuth-Client und Release-Zertifikat zuordnen, Kontozusammenführung, Widerruf, Wiederherstellung und Löschung testen. E-Mail und lokale Nutzung beibehalten.

## V7.2 · Mailversand

Vergleich der abgerufenen offiziellen Angaben. Vor Buchung Preis und Kontingent für Region und gewählten Tarif erneut prüfen. Hier wurde keine Zustellrate gemessen.

| Option | Kosten und Grenzen | Einrichtung und Datenschutz |
|---|---|---|
| Resend Free für einen kleinen Pilot | 0 USD innerhalb von 100 E-Mails je UTC-Tag und 3.000 im Monat, inklusive anrechenbarer eingehender Nachrichten. [Kontingente](https://resend.com/docs/knowledge-base/account-quotas-and-limits) und [Tarife](https://resend.com/pricing) | [SMTP](https://resend.com/docs/send-with-smtp) über `smtp.resend.com`, Port 587 mit STARTTLS, Benutzer `resend`, eigener beschränkter Versandzugang. [Domain](https://resend.com/docs/dashboard/domains/introduction) verifizieren. Tarifseite nennt 30 Tage Datenaufbewahrung. Inhalt, Regionen und Löschwege im [DPA](https://resend.com/legal/dpa) und tatsächlichen Konto prüfen. |
| Amazon SES für höheren Bedarf | [Essentials](https://aws.amazon.com/ses/pricing/) nennt im ersten Volumenbereich 0,16 USD pro 1.000 E-Mails. Bei 10.000 wären es 1,60 USD vor Zusatzkosten und Steuern. [Sandbox](https://docs.aws.amazon.com/ses/latest/dg/request-production-access.html) mit 200 Nachrichten pro 24 h, einer pro Sekunde und beschränkten Empfängern. | [Identität](https://docs.aws.amazon.com/ses/latest/dg/creating-identities.html) in gewählter Region prüfen, regionale [SMTP-Verbindung](https://docs.aws.amazon.com/ses/latest/dg/smtp-connect.html) und gesonderte Zugangsdaten einrichten. Produktionsfreigabe beantragen. [Datenzugriff, Verschlüsselung](https://docs.aws.amazon.com/ses/latest/dg/data-protection.html), Protokollierung und Fristen je Konfiguration abnehmen. |

Die Begrenzung bei [Supabase Auth](https://supabase.com/docs/guides/auth/auth-smtp) wirkt zusätzlich. Beim Aktivieren im Dashboard nennt Supabase 30 Nachrichten je Stunde. Bei Einrichtung per Management API bleibt die Grenze zunächst bei zwei je Stunde, bis sie ausdrücklich geändert wird. Rate und Fehlermeldungen vor Öffnung im tatsächlichen Projekt prüfen.

### Bereitstellung durch den Betreiber

1. Anbieter, Tarif, Region und zugelassenen Empfängerkreis wählen. Verantwortliche, Auftragsverarbeitung, Unterauftragnehmer, Übermittlungen, Aufbewahrung und Löschwege freigeben. Der Dienst verarbeitet Empfänger, Zustellmetadaten und den Nachrichteninhalt einschließlich temporärer Bestätigungslinks. Supportpostfach und eigene HTTPS-Fallbackadresse benennen.
2. Eigene Absender-Subdomain und überwachte Rückläuferadresse bereitstellen. Anbieterwerte für Domainnachweis, DKIM und SPF am vorgesehenen DNS-Namen setzen, vorhandene Einträge berücksichtigen. DMARC-Ausrichtung und Absender prüfen. Klick- und Öffnungstracking abschalten. Bounces und Beschwerden überwachen.
3. Absendername HANDWRITING, verifizierte Absenderadresse, SMTP-Host, Port, Benutzer und nur für den Versand berechtigtes Passwort in der geschützten Supabase-SMTP-Konfiguration hinterlegen. Keine Zugangsdaten in App, Tickets, Git oder Testnachweisen.
4. Die [Vorlagen](../../supabase/templates) enthalten Betreff und HTML in `de`, `en` und `de-en`. Android überträgt bislang keine verlässliche Sprachpräferenz für Auth-Mails. Daher zunächst die zweisprachigen Varianten mit jeweils einem Link verwenden. Im [Template-Editor](https://supabase.com/docs/guides/auth/auth-email-templates) `confirmation` für Confirm signup, `recovery` für Reset password und `password_changed` für die aktivierte Passwortänderungswarnung setzen. `welcome` ist ein optionaler separater Text nach bestätigter Registrierung. Derzeit gibt es dafür keinen Versandtrigger. Bei Registrierung genügt die Bestätigungsmail.
5. In der Testumgebung Absenderprüfung, Inbox und Spamordner, Mailclient-Linkscanner, Abruf auf demselben Gerät, Ablauf, Rückläufer und Quoten prüfen. Keine echten Verifikationslinks oder Inhalte ins Protokoll aufnehmen.

## V7.3 · Backend

Behoben wurden vier konkrete Fehler. Ein abgebrochener eingehender Stream konnte weiter auf Daten warten. Die Lesevorgänge reagieren jetzt auf das Abbruchsignal. Auth-Antworten mit einer ID im falschen Datentyp werden zurückgewiesen. Unzulässige Verbrauchswerte werden als unbekannt behandelt und lassen die volle Reservierung bestehen. Ein negatives Ergebnis von `finish_ai`, etwa nach einer parallelen Kontolöschung, verhindert die Auslieferung der Lösung. Beide Handler setzen bei Antworten `no-store`. Die Tests prüfen, dass die RPC-Nutzlast keinen Aufgabentext enthält. Eine Kontrolle produktiver Gateway-Logs steht aus.

[PostgreSQL-Test](../../supabase/tests/quota.cjs) mit PGlite 0.6.3 im Speicher und drei synthetischen Konten. Alle sieben Tabellen hatten RLS aktiviert. Anonyme und angemeldete Rollen konnten auf die fünf KI-Tabellen weder lesend noch schreibend zugreifen und keine der drei Dienstfunktionen ausführen. Die Dienstrolle konnte das Budget nicht ändern. Der separate Kontentest prüfte zwei Identitäten, fremde Zeilen, erlaubte Spalten und Löschkaskaden. Die KI-Prüfung bestätigte Besitzerbindung, doppelte Meldung und Abrechnung, Mindestabstand, 20 Versuche pro 24-Stunden-Fenster, Rücksetzung, zwei belegte Slots, einen Slot je Nutzer, abgelaufene Slots, Tages- und Monatslimit sowie Abschaltung. Beim Löschen blieben fremde Daten und das anonyme Tagesaggregat erhalten. Das sind sequenzielle Prüfungen. Ein paralleler Lastlauf mit mehreren Datenbankverbindungen steht aus.

Die bestehende SQL-Formel ergibt für die maximal akzeptierten Tokenzahlen 1.050.000 und 12.000 rechnerisch 298.650 Mikro-USD. Bei 100 und 20 Tokens ergab der Test 44 Mikro-USD. Das sind interne Buchungswerte, keine bestätigten Anbieterpreise. Die Reserve von 400.000 Mikro-USD deckt dieses Rechenmodell mit 101.350 Mikro-USD Abstand ab. Sie kann bei weniger als 0,40 USD Restbudget auch kleine Aufträge sperren. Beibehalten, bis ein belastbarer oberer Kostenwert für Bilder, Kontext und mögliche Gebühren vorliegt. Eine dynamische Reduktion anhand der Textlänge allein wäre bei Bildaufträgen unzureichend. Fehlende Nutzung ließ im Test 400.000 Mikro-USD gebunden. Die identische Anfrage wird zehn Minuten blockiert. Eine dauerhafte Wiederholung identischer Ergebnisse über einen Idempotenzschlüssel gibt es nicht. Der Test prüft die einmalige Abrechnung und den Schutz vor doppelten Aufrufen innerhalb des Fensters.

[Handler-Tests](../../supabase/tests/stability.test.ts) verwenden ausschließlich synthetische Antworten. Geprüft sind 4.500.000 Byte Anfragelimit, JPEG- und Seitenlimits, Zeichenmengen, Rechte, Meldungen, Abbruch, Anbieterfehler, unlesbare Antworten und abgelehnte Abrechnung. Die Zeitüberschreitungsroute wurde über Signalabbruch geprüft. 85 Sekunden Laufzeit, vier Sekunden Abschlussfrist und ein realer Netzausfall wurden nicht abgewartet.

### Wiederholung

Node mit lokal auflösbarem `@electric-sql/pglite@0.6.3`, Python und Deno mit lokalem Abhängigkeitscache verwenden. Keine Netzwerkberechtigungen nötig. Der Quotentest lädt die beiden historischen SQL-Dateien und die Erweiterung für Auftragskennungen nur in einer neuen speicherinternen Datenbank.

```powershell
node supabase/tests/rls.cjs
node supabase/tests/quota.cjs
python supabase/templates/render.py --check
deno run --cached-only --no-lock supabase/tests/delete-account.mjs
deno test --cached-only --no-lock supabase/tests
```

## Aktualisierung des Android-Nachweises

Beide Methoden aus AuthTest liefen in [dieser Testsuite](../test-results/android-v10.txt) auf API 37 mit dem eigenen Testalias im AndroidKeyStore und simulierten Netzwerkantworten. Getestet wurden unter anderem die Bestätigungs- und Rücksetzlinks, ungültige und wiederverwendete Links, Neustart der Repository-Instanz, Sitzungserneuerung sowie abgelehnte und bestätigte Löschung. Die reale Mailzustellung und das produktive Gateway bleiben offen.

## Nachprüfung V07-037 bis V07-042 · Doppelte Aufträge

Der bisherige Schutz über den Fingerabdruck blockiert gleiche Inhalte für zehn Minuten. Nach Ablauf des Fensters konnte eine späte Wiederholung erneut einen Modellaufruf auslösen. Außerdem unterschieden sich die Fingerabdrücke für einen fehlenden und einen ausdrücklich gewählten Standardmodus. Der [Handler](../../supabase/functions/ai-solve/handler.ts) behandelt diese beiden Eingaben jetzt gleich.

Die neue [lokale Migration](../../supabase/migrations/20261229020000_ai_request_id.sql) ergänzt einen optionalen Hash auf dem bestehenden Vorgang. Ein Client kann für `homework` oder `handwriting` den Header `Idempotency-Key` mit einer zufälligen UUID v4 mitschicken. Bei einer Transportwiederholung muss er dieselbe Auftragskennung beibehalten. Eine neue bewusste Beauftragung benötigt eine neue Kennung. Ältere Clients ohne Header benutzen weiterhin `reserve_ai`.

Die Datenbankfunktion `reserve_ai_once` verwendet dieselbe Transaktionssperre wie die vorhandene Reservierung und Abrechnung. Sie prüft die Kennung kontogebunden und verwendet anschließend die bestehenden Quoten, Kosten- und Parallelitätsregeln. Nur angenommene Aufträge belegen eine Kennung. Ein eindeutiger Index schützt zusätzlich vor Doppelbuchungen. Wiederverwendung einer Kennung nach Annahme liefert `409 duplicate_request`, auch bei einem noch laufenden, fehlgeschlagenen oder geänderten Auftrag. Solange der Vorgang gespeichert ist, entstehen dadurch keine neuen Reservierungen. Es wird keine frühere Antwort gespeichert oder erneut ausgeliefert. Die Löschkaskade entfernt den Hash zusammen mit dem Vorgang. Der Schutz ist an dasselbe Konto und dieselbe Kennung gebunden.

Lokale Wiederholung am 29.12.2026

| Prüfung | Beobachtung |
|---|---|
| [Deno](../../supabase/tests/idempotency.test.ts) mit simulierten Netzwerkantworten | 168 Tests im gesamten Backend-Lauf bestanden, darunter drei neue Tests. Zwölf Wiederholungen während eines laufenden Modellaufrufs und eine nach Abschluss ergaben genau einen Modellaufruf und eine Abrechnung. Ungültige Kennungen wurden vor der Reservierung zurückgewiesen. |
| [PGlite](../../supabase/tests/quota.cjs) mit derselben Kennung | 16 eingereihte Anforderungen führten zu einem Versuch und einer Reservierung. Zweite Abrechnung abgewiesen. Abgeschlossener und unklarer Vorgang blieben nach simulierten 48 Stunden geschützt. Verschiedene Konten konnten dieselbe Kennung verwenden. |
| PGlite mit verschiedenen Kennungen | 36 eingereihte Anforderungen dreier Konten ergaben zwei offene Vorgänge verschiedener Konten mit zusammen 800.000 Mikro-USD Reserve. Vier Abschlussversuche verbuchten die beiden erfolgreichen Abschlüsse einmalig mit zusammen 88 Mikro-USD für die Testwerte. |

PGlite serialisiert die SQL-Aufrufe auf einer Verbindung. Ein Paralleltest mit mehreren PostgreSQL-Verbindungen bleibt offen. Der lokale Docker-Dienst war nicht erreichbar. Es gab keinen Live- oder Lasttest gegen das verknüpfte Projekt und keine Kosten. Das ältere [Testprotokoll](../test-results/backend-v07.txt) dokumentiert den ersten Lauf vor der Erweiterung.

Bei einer späteren Freigabe zuerst die neue Migration im isolierten Ziel prüfen, dann den passenden Handler und anschließend den Client mit Auftragskennung. Ein fehlender neuer RPC führt bei Anfragen mit Kennung zum Abbruch. Es gibt keinen automatischen zweiten Versuch über den alten Aufruf. Zahlungsanbindung und bisherige SQL-Migrationen blieben unverändert.
## Android-Ergänzung

Der [Client](../../android/app/src/main/java/com/handscript/app/ai/remote/RemoteAiSolver.kt) setzt für jeden bestätigten Modellauftrag eine neue UUID. Der unveränderte Request behält diese Kennung bei einer Wiederholung auf Transportebene. Meldungen erhalten keine Reservierungskennung. Die App startet bei Ablehnung einer Dublette keine zweite automatische Anfrage und zeigt die Ursache auf Deutsch oder Englisch. Eine bewusst neu freigegebene Aufgabe hat eine neue Kennung und kann erneut Kosten auslösen. Keine automatische Speicherung von Modellantworten.

Die zwei JVM-Fälle für Modellaktionen und Meldungen sowie [sechs Auth-Tests auf Android](../test-results/android-qa.txt) bestanden. Dazu gehören die simulierte vorhandene E-Mail-Adresse, Ablauf nach 3601 Sekunden vor jedem Austausch, abgelehnte Anmeldung und Sitzung sowie lokales Abmelden mit und ohne Serverbestätigung. Ausschließlich das Testkonto im simulierten Transport und der Testalias im AndroidKeyStore wurden verwendet.
