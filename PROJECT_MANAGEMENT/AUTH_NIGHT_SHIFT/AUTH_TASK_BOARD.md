# Aufgaben und Abnahme

Stand 30.12.2026. „Lokal“ bezeichnet ausschließlich den getrennten Prüfstand. [Roadmap](AUTH_ROADMAP.md) · [Morgenbericht](MORNING_REPORT.md)

| Arbeit | Stand | Beleg und Restarbeit |
|---|---|---|
| A1 · Ausgangsstand und Eingriffsbereich | ✅ Lokal geprüft | [Umfang und Dateien](AGENT_SCOPE.md) |
| A2 · Lokale Auth-Dienste, Mailpit und Android | ✅ Lokal geprüft | [Aufbau](reports/lab.md), [Wiederanlauf](test-results/restart.txt). Gestoppt, mit lokalem Datenbestand fortsetzbar. |
| A3 · Konto, Sitzungen, Einstellungen und Löschung | ✅ Lokal geprüft | [Tests 01 bis 05, 07, 09, 10 und 12](TEST_RESULTS.md), [Datenbank](DATABASE_SETUP.md) |
| A3 · Optionaler Google-Zugang | 🔵 Antworten simuliert | [Neun Adaptertests](test-results/google-login.txt). Echte Client- und Signaturzuordnung sowie Anbieterprüfung offen. |
| A4 · Gast und Rückkehr zur Datei | ✅ Lokal geprüft | [Test 08](TEST_RESULTS.md) über die Android-Dateiauswahl in beiden Sprachen. Keine automatische Übertragung. |
| A4 · Benutzertrennung | 🟡 Teilweise geprüft | [Test 06](TEST_RESULTS.md). Server und Sitzung getrennt. Dieselbe lokale Gerätesammlung im selben Android-Profil. |
| A4 · KI und Play | 🔵 Antworten und Berechtigungen simuliert | [Test 11](TEST_RESULTS.md). Echte Autorisierung und Kontingentprüfung im Labor. |
| A5 · Mail, Screenshots und Paket | ✅ Lokal geprüft | [Mailvorlagen](email-templates/README.md), [Galerie](screenshots/index.html), [Paket](../../release/auth-preview/AUTH_TEST_RESULTS.md) |
| A6 · Integration | ✅ Lokal geprüft | [38 Dateien und zwei eigene Ausgabeordner](INTEGRATION_HANDOVER.md) |
| A7 · Externe Abnahme | ⏳ Freigaben fehlen | [Betreiberentscheidungen](MOUDY_TODO.md), [Reihenfolge](PRODUCTION_DEPLOYMENT.md). Für SMTP, HTTPS-Rückkehr, Google, Hosting, Löschweg und Play liegen keine Produktivnachweise vor. |

## Zuordnung zur Hauptroadmap

- [V07](../phases/V07_BACKEND_AUTH.md) · Für die bereits einzeln geprüften Punkte V07-003 bis 016, 024 bis 027, 029 bis 031 und 045 liegen neue lokale Nachweise vor. Bei 029 gilt die Abnahme für den Server. Der Anbietervergleich aktualisiert 019 bis 021. Der Prüfstand ersetzt weder den Versand an externe Empfänger noch den produktiven Migrationsablauf.
- V09-032 und V09-042 erhalten zusätzliche Belege aus [Geräteprüfung](test-results/device.txt), [Sicherheitsprüfung](SECURITY_REVIEW.md) und [Backend](test-results/lab-accounts.txt). V09-025 bleibt bis zu einer erreichbaren und betreuten [Löschseite](reports/deletion/README.md) offen.
- [Zentrales Board](../04_TASK_BOARD.md) · V07-001, 002, 017, 018, 022, 023 und 028 bleiben in TESTING. RC01-017 bleibt BLOCKED bis zur Abnahme der vorgesehenen Release-Konfiguration. Keine Änderung der zentralen Statuswerte durch diesen Auftrag.
