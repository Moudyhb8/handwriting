# Grenzen der Testversion

- **Rechnergebunden.** Internet allein genügt für diese APK nicht. Für die Kontofunktionen müssen das lokale Labor, die Portweiterleitungen und das zum Build passende temporäre TLS-Zertifikat verfügbar sein. Die Dienste und Auth02 sind nach der Abnahme gestoppt. [Startanleitung](INSTALLATION.md)
- **Nur synthetische Daten.** Das Paket ist debuggable. Das lokale Postfach ist für Prozesse auf dem Testrechner erreichbar. Die Konten im Labor sind Testfälle ohne verteilte Passwörter. Zur manuellen Prüfung eine eigene synthetische Identität anlegen.
- **Gerätebibliothek.** Dokumente und Schriften bleiben unter demselben Android-Benutzer für jeden lokalen App-Nutzer sichtbar, auch nach Logout oder Kontolöschung. Auf gemeinsam genutzten Geräten getrennte Android-Benutzer verwenden. Es gibt keine automatische Cloud-Sicherung.
- **Bestätigungen.** Die automatischen Tests lasen den Inhalt über Mailpit und übergaben die echte Weiterleitung an Android. Der genaue Dialog im Browser, externe Mailanbieter, andere Geräte und ein externer Passwortmanager sind nicht abgenommen. Ein Link benötigt die passende Anfrage auf dem ursprünglichen Gerät.
- **Freigaben.** Für Google fehlen registrierte Clients für das Zielpaket und dessen Signatur. Die Schaltfläche ist ausgeblendet. KI-Antworten und Play-Rechte sind simuliert. Kontolöschung beendet kein Play-Abo. Externer Löschweg, Support, Datenschutz und Nutzungsbedingungen sind Entwürfe. Keine öffentliche Bereitstellung oder Play-Freigabe.

[Sicherheitsprüfung](../../PROJECT_MANAGEMENT/AUTH_NIGHT_SHIFT/SECURITY_REVIEW.md) · [Produktionsvoraussetzungen](../../PROJECT_MANAGEMENT/AUTH_NIGHT_SHIFT/PRODUCTION_DEPLOYMENT.md)
