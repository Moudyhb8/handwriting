# V07_BACKEND_AUTH

[Vollständiger Auftrag](../01_MASTER_ROADMAP.md) · [Task Board](../04_TASK_BOARD.md)

## V07-001 · Abnahme · V7 – REGISTRIERUNG, SMTP UND BACKEND

P0 · TESTING · Teststatus: 192 Deno-Tests, sieben Löschfälle, vier Wellen mit 16 PostgreSQL-Verbindungen, zwölf Mailvorlagen.

Ziel: V7 – REGISTRIERUNG, SMTP UND BACKEND

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Abnahme · V7 – REGISTRIERUNG, SMTP UND BACKEND: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7 – REGISTRIERUNG, SMTP UND BACKEND“ prüfen.

- Nachweis: reports/V07_DEPLOYMENT.md
- Offen: Lesender Abgleich am 30.12. ergab zwei aktive v1-Funktionen und sieben ausstehende Migrationen. Absender und Freigabe offen.
- Nächster Schritt: Freigaben des Deploymentplans prüfen und zuerst isolierte Probe ausführen.

## V07-002 · Abnahme · V7.1 AUTHENTIFIZIERUNG

P0 · VERIFIED · Teststatus: Android DE und EN mit lokaler Auth, Mailpit und Postgres. Wiederaufnahme, Passwortwechsel, Reset und Entfernen anderer Sitzungen geprüft.

Ziel: V7.1 AUTHENTIFIZIERUNG

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Abnahme · V7.1 AUTHENTIFIZIERUNG: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.1 AUTHENTIFIZIERUNG“ prüfen.

- Nachweis: reports/V07_KONTEN.md
- Offen: Produktive Zustellung und Bereitstellung separat unter V07-017 und V07-028.
- Nächster Schritt: Bei Änderungen Geräteprüfung am Testserver wiederholen.

## V07-003 · Registrierung per E-Mail

P0 · VERIFIED · Teststatus: AuthTest auf API 37 mit AndroidKeyStore und Mock-Antworten.

Ziel: V7.1 AUTHENTIFIZIERUNG

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Registrierung per E-Mail: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.1 AUTHENTIFIZIERUNG“ prüfen.

- Nachweis: reports/V07_BACKEND.md
- Offen: Lokaler Codepfad. Echte Mail und Anbieter offen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V07-004 · Anmeldung

P0 · VERIFIED · Teststatus: AuthTest auf API 37 mit AndroidKeyStore und Mock-Antworten.

Ziel: V7.1 AUTHENTIFIZIERUNG

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Anmeldung: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.1 AUTHENTIFIZIERUNG“ prüfen.

- Nachweis: reports/V07_BACKEND.md
- Offen: Lokaler Codepfad. Echte Mail und Anbieter offen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V07-005 · E-Mail-Bestätigung

P0 · VERIFIED · Teststatus: AuthTest auf API 37 mit AndroidKeyStore und Mock-Antworten.

Ziel: V7.1 AUTHENTIFIZIERUNG

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: E-Mail-Bestätigung: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.1 AUTHENTIFIZIERUNG“ prüfen.

- Nachweis: reports/V07_BACKEND.md
- Offen: Lokaler Codepfad. Echte Mail und Anbieter offen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V07-006 · Passwort vergessen

P0 · VERIFIED · Teststatus: AuthTest auf API 37 mit AndroidKeyStore und Mock-Antworten.

Ziel: V7.1 AUTHENTIFIZIERUNG

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Passwort vergessen: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.1 AUTHENTIFIZIERUNG“ prüfen.

- Nachweis: reports/V07_BACKEND.md
- Offen: Lokaler Codepfad. Echte Mail und Anbieter offen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V07-007 · Passwort zurücksetzen

P0 · VERIFIED · Teststatus: AuthTest auf API 37 mit AndroidKeyStore und Mock-Antworten.

Ziel: V7.1 AUTHENTIFIZIERUNG

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Passwort zurücksetzen: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.1 AUTHENTIFIZIERUNG“ prüfen.

- Nachweis: reports/V07_BACKEND.md
- Offen: Lokaler Codepfad. Echte Mail und Anbieter offen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V07-008 · Sitzungswiederherstellung

P0 · VERIFIED · Teststatus: AuthTest auf API 37 mit AndroidKeyStore und Mock-Antworten.

Ziel: V7.1 AUTHENTIFIZIERUNG

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Sitzungswiederherstellung: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.1 AUTHENTIFIZIERUNG“ prüfen.

- Nachweis: reports/V07_BACKEND.md
- Offen: Lokaler Codepfad. Echte Mail und Anbieter offen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V07-009 · Sichere Sitzungsspeicherung

P0 · VERIFIED · Teststatus: AuthTest auf API 37 mit AndroidKeyStore und Mock-Antworten.

Ziel: V7.1 AUTHENTIFIZIERUNG

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Sichere Sitzungsspeicherung: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.1 AUTHENTIFIZIERUNG“ prüfen.

- Nachweis: reports/V07_BACKEND.md
- Offen: Lokaler Codepfad. Echte Mail und Anbieter offen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V07-010 · Abmeldung

P0 · VERIFIED · Teststatus: Sechs Android-Auth-Fälle, Modell-Auftragskennung auf Android, 168 Deno-Tests und PGlite.

Ziel: V7.1 AUTHENTIFIZIERUNG

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Abmeldung: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.1 AUTHENTIFIZIERUNG“ prüfen.

- Nachweis: reports/V07_BACKEND.md
- Offen: Simulierte Transporte und SQL auf einer Verbindung. Mail und Live-Lasttest offen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V07-011 · Kontolöschung

P0 · VERIFIED · Teststatus: AuthTest auf API 37 mit AndroidKeyStore und Mock-Antworten.

Ziel: V7.1 AUTHENTIFIZIERUNG

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Kontolöschung: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.1 AUTHENTIFIZIERUNG“ prüfen.

- Nachweis: reports/V07_BACKEND.md
- Offen: Lokaler Codepfad. Echte Mail und Anbieter offen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V07-012 · Fehlerhafte Anmeldungen

P0 · VERIFIED · Teststatus: Sechs Android-Auth-Fälle, Modell-Auftragskennung auf Android, 168 Deno-Tests und PGlite.

Ziel: V7.1 AUTHENTIFIZIERUNG

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Fehlerhafte Anmeldungen: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.1 AUTHENTIFIZIERUNG“ prüfen.

- Nachweis: reports/V07_BACKEND.md
- Offen: Simulierte Transporte und SQL auf einer Verbindung. Mail und Live-Lasttest offen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V07-013 · Abgelaufene Links

P0 · VERIFIED · Teststatus: Sechs Android-Auth-Fälle, Modell-Auftragskennung auf Android, 168 Deno-Tests und PGlite.

Ziel: V7.1 AUTHENTIFIZIERUNG

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Abgelaufene Links: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.1 AUTHENTIFIZIERUNG“ prüfen.

- Nachweis: reports/V07_BACKEND.md
- Offen: Simulierte Transporte und SQL auf einer Verbindung. Mail und Live-Lasttest offen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V07-014 · Ungültige Sitzungen

P0 · VERIFIED · Teststatus: Sechs Android-Auth-Fälle, Modell-Auftragskennung auf Android, 168 Deno-Tests und PGlite.

Ziel: V7.1 AUTHENTIFIZIERUNG

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Ungültige Sitzungen: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.1 AUTHENTIFIZIERUNG“ prüfen.

- Nachweis: reports/V07_BACKEND.md
- Offen: Simulierte Transporte und SQL auf einer Verbindung. Mail und Live-Lasttest offen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V07-015 · Bereits registrierte E-Mail

P0 · VERIFIED · Teststatus: Sechs Android-Auth-Fälle, Modell-Auftragskennung auf Android, 168 Deno-Tests und PGlite.

Ziel: V7.1 AUTHENTIFIZIERUNG

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Bereits registrierte E-Mail: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.1 AUTHENTIFIZIERUNG“ prüfen.

- Nachweis: reports/V07_BACKEND.md
- Offen: Simulierte Transporte und SQL auf einer Verbindung. Mail und Live-Lasttest offen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V07-016 · Android Deep Links

P0 · VERIFIED · Teststatus: AuthTest auf API 37 mit AndroidKeyStore und Mock-Antworten.

Ziel: V7.1 AUTHENTIFIZIERUNG

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Android Deep Links: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.1 AUTHENTIFIZIERUNG“ prüfen.

- Nachweis: reports/V07_BACKEND.md
- Offen: Lokaler Codepfad. Echte Mail und Anbieter offen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V07-017 · Abnahme · V7.2 SMTP

P0 · TESTING · Teststatus: Alle zwölf Vorlagen geprüft, SMTP-Optionen und Supabase-Stundenlimits anhand offizieller Dokumentation verglichen.

Ziel: V7.2 SMTP

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Abnahme · V7.2 SMTP: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.2 SMTP“ prüfen.

- Nachweis: reports/V07_DEPLOYMENT.md
- Offen: Eigener SMTP-Host und bestätigter Absender fehlen.
- Nächster Schritt: Nach Domainfreigabe den Testdienst konfigurieren und die Zustellung prüfen.

## V07-018 · Zustellbarkeit

P0 · TESTING · Teststatus: Sechs Aktionsmails der App in DE und EN mit Betreff, Links und beiden Textformaten geprüft. Vier Sicherheitsmitteilungen auf separatem lokalen Auth-Dienst. Ausgefallenes SMTP geprüft.

Ziel: V7.2 SMTP

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Zustellbarkeit: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.2 SMTP“ prüfen.

- Nachweis: reports/V07_KONTEN.md
- Offen: Zustellbarkeit an externe Postfächer und Absenderdomain offen.
- Nächster Schritt: Mit verifiziertem Absender und erlaubten Testadressen extern messen.

## V07-019 · Kosten

P0 · VERIFIED · Teststatus: Anbieterunterlagen und 12 lokale Vorlagen einschließlich zweisprachiger Fassung geprüft.

Ziel: V7.2 SMTP

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Kosten: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.2 SMTP“ prüfen.

- Nachweis: reports/V07_BACKEND.md
- Offen: Kein Versand oder DNS-Eintrag.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V07-020 · Einrichtung

P0 · VERIFIED · Teststatus: Anbieterunterlagen und 12 lokale Vorlagen einschließlich zweisprachiger Fassung geprüft.

Ziel: V7.2 SMTP

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Einrichtung: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.2 SMTP“ prüfen.

- Nachweis: reports/V07_BACKEND.md
- Offen: Kein Versand oder DNS-Eintrag.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V07-021 · Versandlimits

P0 · VERIFIED · Teststatus: Anbieterunterlagen und 12 lokale Vorlagen einschließlich zweisprachiger Fassung geprüft.

Ziel: V7.2 SMTP

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Versandlimits: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.2 SMTP“ prüfen.

- Nachweis: reports/V07_BACKEND.md
- Offen: Kein Versand oder DNS-Eintrag.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V07-022 · Datenschutz

P0 · TESTING · Teststatus: Resend-Auftragsverarbeitung, SES-Datenschutz, Empfänger, Linkinhalte und Tracking im SMTP-Vergleich berücksichtigt.

Ziel: V7.2 SMTP

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Datenschutz: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.2 SMTP“ prüfen.

- Nachweis: reports/V07_DEPLOYMENT.md
- Offen: Region, Vertrag, Speicherfristen und Löschwege des tatsächlichen Versenders offen.
- Nächster Schritt: Gewählten Dienst und Vertragsbedingungen freigeben, Tracking und Löschwege prüfen.

## V07-023 · Domainverifizierung

P0 · TESTING · Teststatus: Verifizierungswege und DNS-Prüfpunkte zweier SMTP-Anbieter dokumentiert.

Ziel: V7.2 SMTP

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Domainverifizierung: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.2 SMTP“ prüfen.

- Nachweis: reports/V07_DEPLOYMENT.md
- Offen: Keine bestätigte Absenderdomain oder DNS-Freigabe.
- Nächster Schritt: Zugewiesene Werte übernehmen und Absenderstatus mit Testnachricht kontrollieren.

## V07-024 · Registrierung

P0 · VERIFIED · Teststatus: Anbieterunterlagen und 12 lokale Vorlagen einschließlich zweisprachiger Fassung geprüft.

Ziel: V7.2 SMTP

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Registrierung: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.2 SMTP“ prüfen.

- Nachweis: reports/V07_BACKEND.md
- Offen: Kein Versand oder DNS-Eintrag.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V07-025 · E-Mail-Bestätigung

P0 · VERIFIED · Teststatus: Anbieterunterlagen und 12 lokale Vorlagen einschließlich zweisprachiger Fassung geprüft.

Ziel: V7.2 SMTP

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: E-Mail-Bestätigung: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.2 SMTP“ prüfen.

- Nachweis: reports/V07_BACKEND.md
- Offen: Kein Versand oder DNS-Eintrag.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V07-026 · Passwort zurücksetzen

P0 · VERIFIED · Teststatus: Anbieterunterlagen und 12 lokale Vorlagen einschließlich zweisprachiger Fassung geprüft.

Ziel: V7.2 SMTP

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Passwort zurücksetzen: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.2 SMTP“ prüfen.

- Nachweis: reports/V07_BACKEND.md
- Offen: Kein Versand oder DNS-Eintrag.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V07-027 · Sicherheitsrelevante Benachrichtigungen

P0 · VERIFIED · Teststatus: Anbieterunterlagen und 12 lokale Vorlagen einschließlich zweisprachiger Fassung geprüft.

Ziel: V7.2 SMTP

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Sicherheitsrelevante Benachrichtigungen: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.2 SMTP“ prüfen.

- Nachweis: reports/V07_BACKEND.md
- Offen: Kein Versand oder DNS-Eintrag.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V07-028 · Abnahme · V7.3 BACKEND-STABILITÄT

P0 · TESTING · Teststatus: Laufzeitgrenzen, Abrechnung, parallele Zugriffe, RLS, Löschen und Anwendungsprotokolle lokal geprüft.

Ziel: V7.3 BACKEND-STABILITÄT

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Abnahme · V7.3 BACKEND-STABILITÄT: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.3 BACKEND-STABILITÄT“ prüfen.

- Nachweis: reports/V07_DEPLOYMENT.md
- Offen: Betriebsprotokolle, tatsächliches Gateway und regulärer Release-Pfad noch offen.
- Nächster Schritt: Isolierten Bestand nach V07_DEPLOYMENT.md abnehmen.

## V07-029 · Sichere Benutzertrennung

P0 · VERIFIED · Teststatus: Deno-Prüfung mit lokalem Transport und PGlite-Test der beiden Migrationen.

Ziel: V7.3 BACKEND-STABILITÄT

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Sichere Benutzertrennung: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.3 BACKEND-STABILITÄT“ prüfen.

- Nachweis: reports/V07_BACKEND.md
- Offen: Lokale Simulation. Reale Infrastruktur nicht betroffen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V07-030 · Row Level Security

P0 · VERIFIED · Teststatus: Deno-Prüfung mit lokalem Transport und PGlite-Test der beiden Migrationen.

Ziel: V7.3 BACKEND-STABILITÄT

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Row Level Security: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.3 BACKEND-STABILITÄT“ prüfen.

- Nachweis: reports/V07_BACKEND.md
- Offen: Lokale Simulation. Reale Infrastruktur nicht betroffen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V07-031 · Serverseitige Berechtigungen

P0 · VERIFIED · Teststatus: Deno-Prüfung mit lokalem Transport und PGlite-Test der beiden Migrationen.

Ziel: V7.3 BACKEND-STABILITÄT

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Serverseitige Berechtigungen: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.3 BACKEND-STABILITÄT“ prüfen.

- Nachweis: reports/V07_BACKEND.md
- Offen: Lokale Simulation. Reale Infrastruktur nicht betroffen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V07-032 · Anfragevalidierung

P0 · VERIFIED · Teststatus: Deno-Prüfung mit lokalem Transport und PGlite-Test der beiden Migrationen.

Ziel: V7.3 BACKEND-STABILITÄT

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Anfragevalidierung: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.3 BACKEND-STABILITÄT“ prüfen.

- Nachweis: reports/V07_BACKEND.md
- Offen: Lokale Simulation. Reale Infrastruktur nicht betroffen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V07-033 · Dateigrößenlimits

P0 · VERIFIED · Teststatus: Deno-Prüfung mit lokalem Transport und PGlite-Test der beiden Migrationen.

Ziel: V7.3 BACKEND-STABILITÄT

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Dateigrößenlimits: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.3 BACKEND-STABILITÄT“ prüfen.

- Nachweis: reports/V07_BACKEND.md
- Offen: Lokale Simulation. Reale Infrastruktur nicht betroffen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V07-034 · Seitenlimits

P0 · VERIFIED · Teststatus: Deno-Prüfung mit lokalem Transport und PGlite-Test der beiden Migrationen.

Ziel: V7.3 BACKEND-STABILITÄT

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Seitenlimits: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.3 BACKEND-STABILITÄT“ prüfen.

- Nachweis: reports/V07_BACKEND.md
- Offen: Lokale Simulation. Reale Infrastruktur nicht betroffen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V07-035 · Nutzungskontingente

P0 · VERIFIED · Teststatus: Deno-Prüfung mit lokalem Transport und PGlite-Test der beiden Migrationen.

Ziel: V7.3 BACKEND-STABILITÄT

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Nutzungskontingente: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.3 BACKEND-STABILITÄT“ prüfen.

- Nachweis: reports/V07_BACKEND.md
- Offen: Lokale Simulation. Reale Infrastruktur nicht betroffen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V07-036 · Rate Limits

P0 · VERIFIED · Teststatus: Deno-Prüfung mit lokalem Transport und PGlite-Test der beiden Migrationen.

Ziel: V7.3 BACKEND-STABILITÄT

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Rate Limits: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.3 BACKEND-STABILITÄT“ prüfen.

- Nachweis: reports/V07_BACKEND.md
- Offen: Lokale Simulation. Reale Infrastruktur nicht betroffen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V07-037 · Parallelitätslimits

P0 · VERIFIED · Teststatus: PostgreSQL 17.11, vier Wellen mit je 16 wartenden echten Verbindungen. Zwei globale Slots, ein Auftrag je Konto, jeweils nur eine Buchung bei Wiederholung.

Ziel: V7.3 BACKEND-STABILITÄT

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Parallelitätslimits: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.3 BACKEND-STABILITÄT“ prüfen.

- Nachweis: reports/V07_DEPLOYMENT.md
- Offen: Lastverhalten des Cloud-Projekts ist nicht gemessen.
- Nächster Schritt: Bei einer Änderung der SQL-Sperren concurrent_v7.py erneut ausführen.

## V07-038 · Kostenreservierungen

P0 · VERIFIED · Teststatus: Deno-Prüfung mit lokalem Transport und PGlite-Test der beiden Migrationen.

Ziel: V7.3 BACKEND-STABILITÄT

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Kostenreservierungen: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.3 BACKEND-STABILITÄT“ prüfen.

- Nachweis: reports/V07_BACKEND.md
- Offen: Lokale Simulation. Reale Infrastruktur nicht betroffen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V07-039 · Verbrauchserfassung

P0 · VERIFIED · Teststatus: Deno-Prüfung mit lokalem Transport und PGlite-Test der beiden Migrationen.

Ziel: V7.3 BACKEND-STABILITÄT

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Verbrauchserfassung: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.3 BACKEND-STABILITÄT“ prüfen.

- Nachweis: reports/V07_BACKEND.md
- Offen: Lokale Simulation. Reale Infrastruktur nicht betroffen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V07-040 · Wiederholte Anfragen

P0 · VERIFIED · Teststatus: Deno-Prüfung mit lokalem Transport und PGlite-Test der beiden Migrationen.

Ziel: V7.3 BACKEND-STABILITÄT

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Wiederholte Anfragen: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.3 BACKEND-STABILITÄT“ prüfen.

- Nachweis: reports/V07_BACKEND.md
- Offen: Lokale Simulation. Reale Infrastruktur nicht betroffen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V07-041 · Idempotenz

P0 · VERIFIED · Teststatus: Sechs Android-Auth-Fälle, Modell-Auftragskennung auf Android, 168 Deno-Tests und PGlite.

Ziel: V7.3 BACKEND-STABILITÄT

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Idempotenz: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.3 BACKEND-STABILITÄT“ prüfen.

- Nachweis: reports/V07_BACKEND.md
- Offen: Simulierte Transporte und SQL auf einer Verbindung. Mail und Live-Lasttest offen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V07-042 · Abgebrochene KI-Aufträge

P0 · VERIFIED · Teststatus: Deno-Prüfung mit lokalem Transport und PGlite-Test der beiden Migrationen.

Ziel: V7.3 BACKEND-STABILITÄT

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Abgebrochene KI-Aufträge: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.3 BACKEND-STABILITÄT“ prüfen.

- Nachweis: reports/V07_BACKEND.md
- Offen: Lokale Simulation. Reale Infrastruktur nicht betroffen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V07-043 · Fehlerhafte Modellantworten

P0 · VERIFIED · Teststatus: Deno-Prüfung mit lokalem Transport und PGlite-Test der beiden Migrationen.

Ziel: V7.3 BACKEND-STABILITÄT

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Fehlerhafte Modellantworten: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.3 BACKEND-STABILITÄT“ prüfen.

- Nachweis: reports/V07_BACKEND.md
- Offen: Lokale Simulation. Reale Infrastruktur nicht betroffen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V07-044 · Zeitüberschreitungen

P0 · VERIFIED · Teststatus: Echte Wartezeiten 4014, 15012 und 85013 ms. Drei HTTP-504-Antworten, gestoppte Streams und keine doppelte Abrechnung.

Ziel: V7.3 BACKEND-STABILITÄT

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Zeitüberschreitungen: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.3 BACKEND-STABILITÄT“ prüfen.

- Nachweis: reports/V07_DEPLOYMENT.md
- Offen: Simulierte Gegenstellen, keine Messung der Produktionslatenz.
- Nächster Schritt: Nach Änderungen an Fristen deadlines_v7.ts wiederholen.

## V07-045 · Konsistente Kontolöschung

P0 · VERIFIED · Teststatus: Deno-Prüfung mit lokalem Transport und PGlite-Test der beiden Migrationen.

Ziel: V7.3 BACKEND-STABILITÄT

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Konsistente Kontolöschung: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.3 BACKEND-STABILITÄT“ prüfen.

- Nachweis: reports/V07_BACKEND.md
- Offen: Lokale Simulation. Reale Infrastruktur nicht betroffen.
- Nächster Schritt: Vor Release unter realen Bedingungen nachprüfen.

## V07-046 · Datenschutzfreundliche Protokollierung

P0 · TESTING · Teststatus: Fehler in Auth, Reservierung, Modell, Abrechnung und Löschdienst erzeugten keine Konsolenausgabe und keine privaten Fehlerdetails.

Ziel: V7.3 BACKEND-STABILITÄT

Komponenten: supabase, AuthRepository  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Datenschutzfreundliche Protokollierung: mit reproduzierbarem Nachweis gegen die Vorgaben in „V7.3 BACKEND-STABILITÄT“ prüfen.

- Nachweis: reports/V07_DEPLOYMENT.md
- Offen: Infrastrukturprotokolle, Exportziele und Fristen des Anbieters sind offen.
- Nächster Schritt: Freigegebene synthetische Marker in den tatsächlichen Gateway- und Anbieterprotokollen kontrollieren.

## V07-047 · Supabase-Konten für Android, iPhone und iPad

P0 · TESTING · Teststatus: Android-APK mit sechs echten lokalen Kontoläufen in DE/EN, 28 weiteren Geräteprüfungen, 579 JVM-Tests. Swift mit 31 portablen Tests und vollständigem Kontolauf am lokalen Supabase. Getrennte Salts, RLS und Löschkaskaden geprüft.

Ziel: E-Mail-Konto mit Bestätigung und Selbstverwaltung, Löschung und Gastzugang bis Stand 14. Ab Fassung 15 gilt V07-048. Serverseitige Passwortspeicherung und Store-Vorgaben prüfen.

Komponenten: android, ios, supabase  
Abhängigkeiten: V07-002, V06-063

Abnahme: Konto anlegen und bestätigen, Daten und Anmeldedaten ändern, Sitzungen beenden und Konto löschen. Auth-Dienst, Geräte und Store-Angaben getrennt prüfen. Historisch bis 16. Ab 17 gelten V07-050 und V07-051 mit verpflichtender Online-Prüfung und Synchronisierung.

- Nachweis: reports/V07_SUPABASE_14.md
- Offen: Apple-Abnahme mit Xcode, externe Zustellung, öffentliche Löschseite und Serverfreigabe offen. Cloud-Passwortminimum sechs, Schutz älterer Sitzungen aus und Rückweg für Adresswechsel fehlt.
- Nächster Schritt: Apple-Projekt mit Xcode prüfen. Auf freigegebenem Staging Serverrichtlinien und Rückwege abgleichen, SMTP und öffentliche Löschung abnehmen.

## V07-048 · Bestätigtes Konto für die gesamte App und alle PDFs

P0 · TESTING · Teststatus: Android mit lokaler Authentifizierung und geregeltem PDF-Export. 581 JVM-Tests, 58 Instrumentierungstests und 36 Datenschutzprüfungen bestanden. Swift mit 37 portablen Tests und vollständigem Kontolauf am lokalen Supabase. Elf Prüfungen des Apple-Pakets sowie Website und Store-Texte in zwei Sprachen bestanden.

Ziel: Nur nach erfolgreicher Authentifizierung Studio, Bibliothek, Vorlagen, Beispiel, PDF-Erzeugung und Ausgabe zugänglich machen.

Komponenten: android, ios, Supabase Auth  
Abhängigkeiten: V07-047

Abnahme: Vor Anmeldung, mit offener Bestätigung, bei Rücksetzung und nach Abmeldung dürfen weder das Studio noch PDF-Exporte verfügbar sein. Angemeldete Nutzer können weiterarbeiten.

- Nachweis: reports/V07_KONTOPFLICHT_15.md
- Offen: Xcode und iOS-Geräteprüfung offen. Apple 5.1.1(v) bei lokalen Hauptfunktionen berücksichtigen. Keine öffentliche Löschseite oder produktive Bereitstellung.
- Nächster Schritt: Kontopflicht in Xcode auf iPhone und iPad prüfen. Vor Store-Abgabe die kontoabhängigen Funktionen nach Apple 5.1.1(v), den Prüfzugang und den externen Löschweg abnehmen.

## V07-049 · Persönliche Schriftbibliothek für iPhone und iPad

P0 · TESTING · Teststatus: Lokale Supabase-Prüfung mit zwei Konten, zwei Swift-Sitzungen, Isolation, Adresswechsel, Konkurrenz und Löschkaskaden bestanden. 47 Swift-Tests und zwölf Paketprüfungen bestanden.

Ziel: Gerätewechsel mit privaten, ausdrücklich gesicherten Schriftprofilen ermöglichen und die iOS-Bibliothek pro Konto trennen.

Komponenten: ios, Supabase Auth, PostgREST  
Abhängigkeiten: V07-048

Abnahme: Konto A kann eigene Schriftstände sichern, auf einem zweiten Gerät wiederherstellen und löschen. Konto B hat keinen Zugriff. Kein automatischer Upload. Alte Daten werden nur nach Zustimmung übernommen. Historisch bis 16. Ab 17 gelten V07-050 und V07-051 mit verpflichtender Online-Prüfung und Synchronisierung.

- Nachweis: reports/V07_APPLE_16.md
- Offen: Xcode, Geräteauthentifizierung, TLS in der Zielumgebung, Bereitstellung und Entscheidung von Apple offen.
- Nächster Schritt: Build 16 auf iPhone und iPad mit der freigegebenen Kontoumgebung abnehmen. Prüfzugang mit synthetischer Schrift und Datenschutzangaben vor der Apple-Einreichung prüfen.

## V07-050 · Onlinepflicht, Wiederanmeldung und Zugangssperre auf Android, iOS und iPadOS

P0 · IN_PROGRESS · Teststatus: Auth02 schreibgeschützt im Flugmodus. Fünf UI-Tests, zwei App-Reisen DE und EN mit Registrierung, Mailpit, PKCE, Profilabgleich, simulierter Netzsperre und erneuter Freigabe sowie ein PDF-Test bestanden. Das Start-Intent wurde beim Rücksprung zu stark verändert. Die Korrektur ist auf dem Emulator bestätigt.

Ziel: Onlinepflicht, Wiederanmeldung und Zugangssperre auf Android, iOS und iPadOS

Komponenten: Android, iOS, iPadOS, Supabase<br>
Abhängigkeiten: V07-049

Abnahme: PRODUCT_FLOW.md · Abschnitte 1–3, 4a, 13

- Nachweis: [Emulator](../test-results/Flow17/device5.txt) · [12 E-Mail-Vorlagen](../test-results/Flow17/mail.txt)
- Offen: Google, Apple, Identitätsverknüpfung und echte Postfächer offen.
- Nächster Schritt: In AuthRepository.kt und AccountService.swift die Providerpfade mit isolierten Anbieterantworten ergänzen.

## V07-051 · Privater Kontospeicher, revisionssichere Dokumente und Schriftwechsel

P0 · IN_PROGRESS · Teststatus: Android-Dokumente nach HTTP 409 vergleichen und als unabhängige Kopie sichern. Zwei Anmeldungen, zwei Neustarts, 19 und 24 mm Rand in den beiden Fassungen. Die Swift-Kernprüfung bestätigt die unabhängige Aufgaben-ID.

Ziel: Privater Kontospeicher, revisionssichere Dokumente und Schriftwechsel

Komponenten: Android, iOS, iPadOS, Supabase<br>
Abhängigkeiten: V07-050

Abnahme: PRODUCT_FLOW.md · Abschnitte 4a, 7, 14

- Nachweis: [Android](../test-results/Flow17/device21.txt) · [Tablet](../test-results/Flow17/device22.txt) · [Swift](../test-results/Flow17/swift9.txt) · [Private Dateien](../test-results/Flow17/storage5.txt)
- Offen: Übernahme von Altbeständen, Originalebenen, Wiederaufnahme ab Byteposition sowie parallele Profiländerung offen. Für Apple fehlt der native Konflikttest nach Prozessende.
- Nächster Schritt: In AccountReplica.publish(profile) einen konkurrierenden Wechsel der aktiven Schrift sicher behandeln. Erneut nach Prozessende prüfen.

## V07-052 · Einführung, zwei Hauptaktionen und Schriftfreigabe

P0 · IN_PROGRESS · Teststatus: Android-App mit leerer und ausgefüllter synthetischer Vorlage über den PDF-Import. Speicherung in der Prüfansicht und Zeichentransfer zum Swift-Client bestätigt. Die Systemdateiauswahl bleibt offen.

Ziel: Einführung, zwei Hauptaktionen und Schriftfreigabe

Komponenten: Android, iOS, iPadOS, Supabase<br>
Abhängigkeiten: V07-051

Abnahme: PRODUCT_FLOW.md · Abschnitte 4–7

- Nachweis: [Leer](../test-results/Flow17/phone-de-blank.png) · [Ausgefüllt](../test-results/Flow17/phone-de-filled.png) · [Prüfung](../test-results/Flow17/device28.txt)
- Offen: Keine persönliche Handschriftenbewertung, kein vollständiger Weg über den Systemdialog, Mitschriften und unsichere Formen noch nicht komplett abgenommen.
- Nächster Schritt: In PreviewJourneyTest.kt die Dateiauswahl und eine unvollständige Probe abnehmen. Danach denselben Versuch auf einem Apple-Simulator vorbereiten.

## V07-053 · Arbeitsblatt bis zur PDF und verlustarme Umwandlung

P0 · IN_PROGRESS · Teststatus: Zwei echte A4-Exporte aus dem Android-Renderer im zweiten PDF-Leser verglichen. Buchstabenwahl und Stiftverlauf hängen bei Lösungen jetzt vom Abschnitt ab. 72 dpi unterscheiden sich nur in Zeilen 242 bis 311, 144 dpi in 485 bis 623. a), Endergebnis, c) und Fußzeile pixelgleich. Acht Android-PDFs aus einer per Vorlage bestätigten Schrift für beide Modi geprüft. Getippte Umwandlung ohne zusätzlichen Modellauftrag oder Profiländerung. Vier weitere Prüfungen mit fünfseitigen und 24-seitigen PDF-Dateien einschließlich Speicherstichproben bestanden.

Ziel: Arbeitsblatt bis zur PDF und verlustarme Umwandlung

Komponenten: Android, iOS, iPadOS, Supabase<br>
Abhängigkeiten: V07-052

Abnahme: PRODUCT_FLOW.md · Abschnitte 8, 9, 11

- Nachweis: [Pixelvergleich](../test-results/Flow17/pdf-comparison.txt) · [Vorher](../test-results/Flow17/Vorher.pdf) · [Nachher](../test-results/Flow17/Dreisatz.pdf) · [Zwei Wege](../test-results/Flow17/pages.txt) · [Fünf und 24 Seiten](../test-results/Flow17/measurements.txt)
- Offen: Fremdschrift-Transkription, PDF-Quellschichten im Konto, Messung bis zur ersten sichtbaren Seite, Spitzenlast und Zeitkorrektur fehlen.
- Nächster Schritt: In StudioModel.prepareInput den Scanpfad vom Lösungspfad getrennt implementieren.

## V07-054 · Korrekturdialog, Verbrauch und Versionswechsel

P0 · IN_PROGRESS · Teststatus: Apple-Dialog mit Auswahl, Zustimmung, Vorschau, Übernahme und Rücknahme in SwiftUI implementiert. 50 portable Swift-Tests einschließlich Seitenauswahl und Einzeländerung bestanden. SwiftUI nur syntaktisch geprüft. Android-Abgleich jetzt mit Farbwahl, Papier, Zeichenabstand und vollständiger Test-PDF. Testbrücke nach einem Verbindungsfehler beim Upload korrigiert.

Ziel: Korrekturdialog, Verbrauch und Versionswechsel

Komponenten: Android, iOS, iPadOS, Supabase<br>
Abhängigkeiten: V07-053

Abnahme: PRODUCT_FLOW.md · Abschnitte 10, 12

- Nachweis: [Swift](../test-results/Flow17/swift8.txt) · [DE und EN](../test-results/Flow17/device19.txt)
- Offen: Apple-Oberfläche nur syntaktisch geprüft. Querabhängigkeiten, Dialogkontext und Quotenansicht offen.
- Nächster Schritt: In ExerciseReply.kt ein strukturiertes, bestätigungspflichtiges Änderungspaket für a) und c) samt Tests einführen.

## V07-055 · Vier Geräteklassen, Store-Vorbereitung und Gesamtabnahme

P0 · IN_PROGRESS · Teststatus: Identische Test-APKs auf den beiden Auth02-Bildschirmgrößen installiert und per SHA-256 verglichen. Je 16 Tests bestanden. 298 Android-Debug- und 289 Release-Unit-Tests, 195 Deno-Tests, 12 lokale Apple-Buildprüfungen, 9 Pilotauswertungen und 3 Tests des Projektboards bestanden. Unsigniertes Android-Bundle. Lint 0 Fehler und 43 Warnungen.

Ziel: Vier Geräteklassen, Store-Vorbereitung und Gesamtabnahme

Komponenten: Android, iOS, iPadOS, Supabase<br>
Abhängigkeiten: V07-054

Abnahme: PRODUCT_FLOW.md · Abschnitte 15–18

- Nachweis: [Telefon](../test-results/Flow17/device19.txt) · [Tablet](../test-results/Flow17/device18.txt) · [Prüfsummen](../../release/flow-17/SHA256SUMS.txt)
- Offen: Keine realen Geräte, kein Xcode, kein Pilot, keine Store-Freigabe. Frühere 42 Geräte- und 100 PDF-Prüfungen nicht vollständig wiederholt.
- Nächster Schritt: In ios/Scripts/test-apple.sh auf einem Mac beide Simulatorfamilien testen. Danach native Provider und Dateien-Dialog prüfen.

## V07-056 · Lokales Prüfpaket 17 und kontrollierte Testreise

P0 · VERIFIED · Teststatus: Zwei Auth02-Ansichten mit identischen Prüfsummen, 48 Instrumentierungsprüfungen, 71 Apple-Quelldateien und PDF-Vergleich bestanden.

Ziel: APK-Paar, Quellarchiv, Test-PDFs und reproduzierbare lokale Belege hinterlegen.

Komponenten: Android, iOS, iPadOS, Supabase<br>
Abhängigkeiten: V07-050 bis V07-055 im dokumentierten Teilumfang

Abnahme: Verifizierte Debug-APK, Test-APK, unveröffentlichte Apple-Quellen und Belege für das Labor.

- Nachweis: [Paket](../../release/flow-17/ANLEITUNG.md) · [Abnahme](../reports/PRODUCT_FLOW_ABNAHME.md)
- Offen: Ausschließlich lokales Prüfpaket. Keine Freigabe auf Hardware oder für Stores.
- Nächster Schritt: Bei weiteren Änderungen die betroffenen Prüfungen neu ausführen und die Paketprüfsummen abgleichen.

## V07-057 · Eine aktuelle Installation auf dem Galaxy A51

P0 · VERIFIED · Teststatus: Galaxy A51 mit Version 17 gestartet. Prüfsumme, Erstinstallation und einzelner Starteintrag bestätigt. 593 Unit-Tests und isolierter Updateversuch bestanden.

Ziel: Version 13 unter derselben Kennung aktualisieren und die getrennte Debug-App unter Erhalt ihrer Daten entfernen.

Komponenten: Android, Gradle, Paketverwaltung<br>
Abhängigkeiten: V07-056, ausdrücklicher Installationsauftrag

Abnahme: PRODUCT_FLOW.md · Updatepfad und ausdrücklicher Geräteauftrag. Aktualisierung ohne Zurücksetzen, Prüfsummenvergleich, Start und genau ein installiertes Paket mit Startsymbol für den Hauptnutzer.

- Nachweis: [Geräteprotokoll](../reports/V07_PHONE_17.md)
- Offen: Auf dem gesperrten Telefon keine Prüfung persönlicher Inhalte. Kontobindung der Altbestände und produktiver Serverbetrieb sind offen.
- Nächster Schritt: Für die spätere Übernahme den berechtigten Gerätenutzer bestätigen und beide Bibliotheken getrennt berücksichtigen.

## V07-058 · Design 18 für den ersten Einstieg und die eigene Handschrift

P0 · VERIFIED · Teststatus: 593 Android-Unit-Tests, 16 UI-Tests, 2 lokale Kontodurchläufe, 51 Swift- und 12 Skriptprüfungen erfolgreich. 27 Ansichten und 54 Galeriekombinationen geprüft. Galaxy A51 mit Version 18 gestartet.

Ziel: App-Vergleich, Skills, Schätzmethoden und adaptive Bedienung von Einstieg, Startseite und Schrifteinrichtung.

Komponenten: Android, iOS, iPadOS, Produktmarketing<br>
Abhängigkeiten: V07-057, neuer Designauftrag

Abnahme: PRODUCT_FLOW.md · Zwei PDF-Wege bleiben erreichbar. Große Schrifteinrichtung bis zur fertigen Probe. Prüfbilder ohne persönliche Daten, Kontrast, Bedienung und Grenzen der Schätzungen dokumentiert.

- Nachweis: [Designbericht](../reports/DESIGN18.md) · [Galerie](../test-results/Design18/index.html) · [Marktvergleich](../reports/DESIGN18_MARKT.md)
- Offen: Echte Nutzung und Produktionskonto ungemessen. Native Apple-Ausführung in Xcode offen.
- Nächster Schritt: Native Apple-Prüfung und freiwilliger Bedienversuch gemäß Marktbericht.
