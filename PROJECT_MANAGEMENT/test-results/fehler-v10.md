# V10.2 · Fehlerszenarien im KI-Backend

29.12.2026 · ai_mode · Deno 2.9.10 unter Windows. [50 automatisierte Fälle](../../supabase/tests/failures_v10.test.ts) rufen den lokalen [Handler](../../supabase/functions/ai-solve/handler.ts) einschließlich der [Schema- und Antwortprüfung](../../supabase/functions/ai-solve/schema.ts) auf. Der injizierte Transport beantwortet die Auth-, Datenbank- und Modellanfragen im Arbeitsspeicher. Verwendet wurden ein künstliches Rechenbeispiel, feste Testkennungen und ein weißes JPEG mit zwei mal zwei Pixeln. Keine Netzwerkberechtigung, Produktionsdaten, Modellkosten oder Änderungen am laufenden Dienst.

## Reproduktion im Repository

```powershell
deno test --cached-only --no-lock supabase/tests/failures_v10.test.ts
deno test --cached-only --no-lock supabase/tests
```

Bei fehlendem PATH-Eintrag den lokal installierten Deno-Programmpfad verwenden. Die Importe müssen im Cache liegen. Der Einzellauf bestand mit 50 von 50 Fällen, zuletzt in 90 ms. Der zusätzliche Lauf aller zu diesem Zeitpunkt erkannten Deno-Tests bestand mit 124 von 124 Fällen in 831 ms. Die 50 Fälle sind darin enthalten. Diese Zeiten messen lokale Testausführung, keine Netz- oder Modelllatenz.

## Beobachtete Ergebnisse

| Fälle | Reiz | Geprüfte Reaktion |
|---|---|---|
| 01–04 | Falsche Methode, fehlende Serverkonfiguration, zu lange Autorisierung oder falscher Medientyp | 405, 503, 401 bzw. 415 vor jedem Transportaufruf |
| 05–10 | Keine Verbindung, abgelaufene Sitzung, Auth-Ausfall, zu große Auth-Antwort, leere Bestätigung, ungültiges UTF-8 | 503, 401, 503, 503, 401 bzw. 400. Keine Reservierung |
| 11–16 | Unbekannte Sprache, falsche Seitenreihenfolge, leere Seite, doppelte oder zu große Ausschnittkennung, abgeschnittenes JPEG | 400 vor Reservierung |
| 17–20 | Meldung mit Anhang, ungültiger Kategorie, falschem Kontobezug oder ausgefallenem Meldespeicher | 400, 400, 403 bzw. 503. Keine Modellanfrage |
| 21–24 | Fehlende Modellkonfiguration, verweigerte Reservierung, falscher Rückgabetyp der Vorgangskennung, zu große RPC-Antwort | 503, 429, 503 bzw. 503. Keine Modellanfrage |
| 25–29 | Provider weist Schlüssel zurück, meldet fehlendes Guthaben, Verbindung bricht ab, Zeitlimit-Signal, Abbruch beim Lesen | 503 für die ersten drei und 504 für die letzten beiden. Abbruch während der Antwort wird deterministisch beim nächsten Lesezugriff ausgelöst |
| 30–37 | Ungültiges JSON, übergroße Antwort, unvollständiges Ergebnis mit gültiger Nutzung, unplausible Token, mehrere Textteile, Ablehnung, gekürzter Modelltext, fehlgeschlagene Abrechnung | 502 bei Ausgabeproblemen, 422 bei Ablehnung und 503 bei fehlgeschlagener Abrechnung. Keine ungeprüfte Ausgabe |
| 38–44 | Unbekannter Sprachcode, als unsicher gesperrter Inhalt, fehlende oder doppelte Aufgabe, fremde Seite, fehlendes oder widersprüchliches Ergebnis | 422 bei gesperrtem Inhalt, sonst 502 |
| 45–50 | Uneinheitliche Tabelle, unausgeglichene Klammern, Richtungssteuerzeichen, zu viele Schritte, fehlende oder abweichende Schriftzuordnung | 502 ohne Rückgabe der Antwort |

Alle Fälle prüfen den Status, die vollständige reduzierte Fehlerantwort, das Verbot der Zwischenspeicherung und die Reihenfolge der Transportaufrufe. Bei erfolgreicher Reservierung folgen genau ein Modellversuch und ein Abrechnungsversuch. Der Test prüft die an die Abrechnung übergebenen Werte. Bei fehlenden oder ungültigen Werten werden keine erfundenen Tokenzahlen geliefert. Beim Ausfall der Abrechnung nach gültiger Lösung geht kein Erfolg an den Client.

## Grenzen der Abnahme

V10-008 ist mit 50 automatisierten Backend-Szenarien belegt. Für V10-029, 031–034, 045 und 053–056 bestehen Nachweise auf Handler-Ebene. Verbindungsfehler, Sitzung, Anbieterstatus, Antwortstrom und Zeitlimit sind simuliert. Insbesondere löst Fall 28 das Abbruchsignal aus, ohne 85 Sekunden zu warten. Die realen Zeitgrenzen, Texte und Wiederholungen in der App sind davon getrennt zu prüfen.

- Fehlendes Anbieterguthaben erscheint als 503 mit allgemeiner Nichtverfügbarkeit des Providers. Verweigerte eigene Kontingente erscheinen als 429. Die Datenbankursachen Tageslimit, Monatslimit oder Parallelität lassen sich über die einheitliche Reservierungsantwort nicht unterscheiden. Die SQL-Berechnung wurde hier nicht ausgeführt.
- Sprachcodes außerhalb Deutsch und Englisch werden abgewiesen. Die fachliche Richtigkeit einer formal gültigen Antwort und die Übereinstimmung von Sprachcode und tatsächlichem Text sind durch die Strukturprüfung nicht bewiesen.
- Die beiden Fälle für Schriftzuordnungen prüfen ausschließlich das Antwortschema. Android-Dateien, unleserliche Originalbilder, OCR, Gerätestart, Betriebssystemberechtigungen, Speicherdruck und echte Abonnementereignisse sind keine Bestandteile dieses Laufs. V10.2 bleibt insgesamt offen.
