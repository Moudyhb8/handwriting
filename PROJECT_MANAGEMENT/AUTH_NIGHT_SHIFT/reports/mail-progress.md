# Versand und Löschseite
30.12.2026 · ai_mode · Getrennte Bearbeitung in AUTH_NIGHT_SHIFT. Bestehende Vorlagen, Datenschutzentwürfe und historische SMTP-Angaben gesichtet. Kein Versand nach außen.

- Supabase CLI 2.122.1 zeigte per rein lesendem Vergleich die Freigabe von /confirm und /reset, nicht von /email. Bestätigung aktiv, Site URL lokal. SMTP-Host im Vergleich nicht verwaltet. [Beleg](../test-results/mail-settings.json).
- 14 lokalisierte HTML- und Textfassungen mit Betreff, 5 automatisch lokalisierte Paare. [Galerie](../email-templates/index.html) lokal in Edge geprüft. GoTrue liefert Bestätigung, Reset, Adresswechsel und zwei Sicherheitsbenachrichtigungen in DE und EN an Mailpit. [Zehn geprüfte Nachrichten](../test-results/mailpit-templates.txt) mit passendem Betreff, HTML und Textteil. Alle Aktionslinks wurden vor der Darstellung durch lokale Anker ersetzt.
- [Löschseite](deletion/site/index.html) lokal erstellt und ohne Versand in Edge in beiden Sprachen geprüft. Veröffentlichung braucht Freigabe, Postfach, Datenschutzhinweise und bestätigte Fristen.
- [SMTP-Vorbereitung](../SMTP_SETUP.md) und [Betreiberliste](../MOUDY_TODO.md) erstellt. Die beiden Zusatzvorlagen für Willkommen und Löschung benötigen einen eigenen Versandablauf. Keine öffentliche Zustellung oder Freigabe.
