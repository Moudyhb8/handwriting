# Labor 02 · Backend-Abnahme

30.12.2026 · ai_mode ab 570713d mit lokalem Änderungsstand, separate Arbeitskopie C:\hw-auth02. Keine aktive Supabase-Instanz des Projekts beim Start. Der vorhandene inaktive Edge-Container und fremde Docker-Projekte blieben unangetastet.

## Aufbau und Korrekturen

- Der erste Versuch mit Supabase CLI 2.122.1 und einer eigenen Bridge veröffentlichte die noch leere Datenbank unter Docker Desktop entgegen der Netzvorgabe auf allen Host-Adressen. Die Instanz wurde noch vor der Anlage der Testkonten gestoppt. Die nachfolgenden Prüfungen verwendeten offizielle Supabase-Images mit expliziter Loopback-Bindung. Eigene Netze trennen PostgreSQL, GoTrue und PostgREST von den Host-Ports für Mailpit und nginx. Die Docker-Protokollierung ist für die Labordienste deaktiviert.
- Die auf diesem Rechner zuerst erzeugte nginx-Instanz übernimmt die unpassende Kong-Statusprobe aus dem Image und kann daher als unhealthy erscheinen. Die interne HTTP-Probe auf /auth/v1/health und der vollständige Ablauf bestanden. Der Launcher überschreibt die Probe beim nächsten Neuaufbau. Kein Neustart während der Geräteprüfung. Die neue Probe wurde direkt im Container mit Exitcode 0 getestet. Das spätere [Stoppen und erneute Starten der fünf Container](../test-results/restart.txt) mit anschließender Erreichbarkeitsprüfung bestand. Eine Neuinstallation mit der geänderten Probe und der Neustart der gesamten Docker-Engine wurden nicht separat abgenommen.
- Eine normale erneute Bestätigung ohne erneute PKCE-Challenge lieferte bei GoTrue v2.197.0 eine implizite Sitzung im Fragment. Der Test verwarf die Antwort. Die Wiederholung mit neuer S256-Challenge über /resend lieferte nur den benötigten Code. Kein Fragment oder Code wurde in den Bericht übernommen.
- Die erste Bestätigung einer Adressänderung führte zur App zurück und ließ die alte Adresse wirksam. Erst der zweite Link ermöglichte den PKCE-Austausch. Für neu hinzugekommene optionale Sicherheitsmails und Fehlerfälle lief ein kurzlebiger zweiter GoTrue-Prozess am selben Laborbestand. Seine ausschließlich eigenen Testidentitäten wurden anschließend entfernt.

## Prüfungen

| Ausgangslage und Handlung | Erwartung | Ergebnis und Nachweis |
|---|---|---|
| Leerer lokaler Datenbestand, neun Migrationen und zwölf eigene Konten | Pro Konto ein Profil und eine Einstellungszeile | 12 / 12 pro Tabelle. [Serverprotokoll](../test-results/lab-accounts.txt) |
| Deutsche und englische Registrierung mit zufälligem Passwort, jeweils echte SMTP-Zustellung, Mailpit und S256 | Kein Login vor Bestätigung, genau ein gültiger Austausch, falsches altes Passwort nach Reset abgelehnt | Beide Sprachen bestanden einschließlich Reset und zweier Adressbestätigungen. [Konten](../test-results/lab-accounts.txt) |
| Zugriff mit ausgelaufener und abgemeldeter Sitzung, zwei fremde Testidentitäten, Metadaten mit unzulässigen Werten | Kein Zugriff nach Widerruf, keine fremden Daten, kein Tarifrecht aus Metadaten | Bestanden mit tatsächlichem GoTrue und PostgREST. [RLS und Sitzung](../test-results/lab-accounts.txt) |
| Bezugsberechtigungen im Testplan, Gast, aufgebrauchte Seiten und eigener Auftrag | 401 als Gast, 429 bei fehlenden Seiten, Erfolg für berechtigte Testidentität, fremde Meldung blockiert | Bestanden. Modell und Käufe waren simuliert. Kein Netzwerkrecht zum externen Modell. [Serverprotokoll](../test-results/lab-accounts.txt) |
| Eigene Löschung mit abweichender Ziel-ID im Rumpf | Aktuelle Passwortanmeldung nötig, neun kontrollierte Beziehungen aufgelöst, fremde Identität weiterhin verwendbar | Bestanden. Sechs ergänzende Datenbankproben prüften Alter und Methode mit synthetischen Sitzungsangaben. [Konten](../test-results/lab-accounts.txt) |
| Erneute Mail, Passwort- und Adressänderung, Doppelregistrierung, Sperre, abgelaufene Bestätigung und unerreichbarer SMTP-Port | Wartezeit, Sicherheitsmails in DE und EN, sichere Ablehnung und Rücknahme einer unvollständigen Registrierung | Zehn Kontrollen bestanden. Die verkürzte OTP-Gültigkeit von einer Sekunde und der verschlossene SMTP-Port galten ausschließlich dem kurzlebigen Prüfprozess. [Fehlerfälle](../test-results/lab-faults.txt) |
| Neuer und älterer Kontostand im PostgreSQL-Speichertest | Vorhandene Werte erhalten, neue Zeilen vollständig, Rechte und Kaskaden korrekt | Alle sechs Suiten bestanden. play_access las die unveränderte Plan-Datei aus dem Hauptprojekt. [PGlite](../test-results/lab-pglite.txt) |
| 16 parallel wartende Transaktionen je Belastungsprobe | Eine Reservierung pro Schlüssel, kein doppelter Abschluss, Plan- und Budgetgrenzen wirksam | Getrennter Test in PostgreSQL 17.11 ohne Netzwerk bestanden. [Paralleltest](../test-results/lab-postgres.txt) |
| Server-Handler mit simulierten Transportfehlern | Keine falschen Erfolgsmeldungen oder offenen Zeitgrenzen | 192 Deno-Tests, zehn separate Löschszenarien und die Typprüfung bestanden. [Deno](../test-results/lab-deno.txt) und [drei echte Zeitüberschreitungen mit HTTP 504](../test-results/lab-deadlines.txt) |

Die drei Durchläufe der Testmatrix erzeugten je zwölf Rollen mit neuen Adressen. Der letzte schloss nach der Löschung von ACCOUNT_10 mit elf bestehenden Matrixkonten. Zweimal wurde die vorherige Matrix mit Identitätsprüfung bereinigt. Weitere kurzlebige Probe- und App-Konten sind nicht Teil der zwölf Rollen. Vollständige Abnahme des Gerätes, Google und externer Zustellung lässt sich aus dieser Backend-Prüfung nicht ableiten.

## Erneute Ausführung

Der [Betriebsablauf](../TEST_ACCOUNTS.md) enthält Start, Wiederholung, Bereinigung und lokale Datenhaltung. Die [Datenbankdokumentation](../DATABASE_SETUP.md) beschreibt die Reihenfolge der Migrationen und den Rückfall. Die folgenden unabhängigen Befehle setzen den lokalen Deno-Cache und für Node das vorhandene Modul @electric-sql/pglite 0.6.3 voraus.

~~~powershell
deno check --cached-only --no-lock supabase/functions/delete-account/index.ts supabase/functions/ai-solve/index.ts supabase/tests/lab_edge.ts
deno test --cached-only --no-lock supabase/tests
deno run --cached-only --no-lock supabase/tests/delete-account.mjs
deno run --cached-only --no-lock supabase/tests/deadlines_v7.ts
python -B supabase/tests/concurrent_v7.py
foreach ($suite in 'account_sessions','rls','quota','play_binding','play_publisher','play_access') {
    node "supabase/tests/$suite.cjs"
}
~~~
