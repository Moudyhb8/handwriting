# Prüfergebnis der Auth Preview 9

30.12.2026 · Android (API-Level 37) auf dem separaten Emulator Auth02 · lokales Supabase, Mailpit und Deno. Die Vorschau war als eigenes Paket installierbar. Der Client wurde auch über die eigens aus dem Ausgangsstand gebaute Version 8 installiert.

| Prüfung | Beobachtung |
|---|---|
| Konto in DE und EN | Registrierung, Bestätigung aus Mailpit, Login, Logout, Reset, Profil, Adresswechsel mit zwei Bestätigungen, Passwortänderung und Löschung bestanden. |
| Gast mit PDF | Die echte Android-Dateiauswahl funktionierte in beiden Sprachen. Dieselbe Seite erschien nach der Bestätigung. Kein Versand bei Abbruch. |
| Unterbrechungen | Offline und Wiederverbindung, wiederholte Links, erneuter Versand mit PKCE, Prozessende und widerrufene Sitzung bestanden. Beim Update und Geräteneustart blieben Sitzung, zwei Dokumente und Schriftprofil erhalten. |
| Nutzerwechsel | Kein Zugriff auf fremde Serverprofile. Die lokale Gerätesammlung ist im selben Android-Profil auch nach dem Wechsel sichtbar. |
| Kostenpflichtige Dienste | Lokaler KI-Ersatz, fingierte Play-Berechtigungen und isolierte Google-Adaptertests. Keine externe Anmeldung, Modellanfrage oder Zahlung. |
| Paket | Debug-Signatur, ID, Version 9, Backup- und Klartextverbot, drei Callback-Pfade, Archiv und lokales Ziel geprüft. Die zusätzliche Release-Prüfung galt einer gesonderten unsignierten APK und einem AAB. |

[Alle zwölf Fälle und Regressionstests](../../PROJECT_MANAGEMENT/AUTH_NIGHT_SHIFT/TEST_RESULTS.md) · [Paketprüfung](../../PROJECT_MANAGEMENT/AUTH_NIGHT_SHIFT/test-results/preview.txt) · [Labor-Neustart](../../PROJECT_MANAGEMENT/AUTH_NIGHT_SHIFT/test-results/restart.txt) · [Grenzen](KNOWN_LIMITATIONS.md)
