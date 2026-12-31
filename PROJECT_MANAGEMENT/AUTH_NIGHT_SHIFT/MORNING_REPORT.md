# HANDWRITING · Morgenbericht zu Konten und Anmeldung

**Apple 16 · [Schriften im Konto](../reports/V07_APPLE_16.md)**

Die Apple-Fassung trennt lokale Daten pro Konto und unterstützt die bestätigte Sicherung einer Schrift für ein zweites Gerät. [Serverprüfung](../test-results/Apple_16/server.txt) mit zwei synthetischen Konten und zwei unabhängigen Swift-Sitzungen bestanden. Die neue Migration ist ausschließlich lokal getestet.

**Nachtrag vom 31.12.2026 · [Kontopflicht ab Testfassung 15](../reports/V07_KONTOPFLICHT_15.md)**

Die [neue Android-Vorschau](../../release/accounts-15/INSTALLATION.md) und der [Apple-Quellcode](../../ios/README.md) setzen eine bestätigte Anmeldung voraus. Die folgenden Ergebnisse und Aufnahmen zum Gastzugang gehören zur früheren Vorschau 9. [Nachweise für Stand 15](../test-results/Accounts_15/)

30. Dezember 2026 · Nachtschicht 02

**Die E-Mail-Anmeldung ist im lokalen Prüfstand einsatzbereit.** Auf Android funktionierten Registrierung, Bestätigung, erneute Anmeldung, Passwortwechsel, Rücksetzung, Adresswechsel und Kontolöschung auf Deutsch und Englisch. Die installierbare Vorschau arbeitet mit einer eigenen lokalen Supabase-Instanz. Die neuen Funktionen wurden nicht produktiv ausgerollt.

[APK öffnen](../../release/auth-preview/HANDWRITING-Auth-Preview.apk) · [So startest du den Test](../../release/auth-preview/INSTALLATION.md) · [48 Screenshots](screenshots/index.html) · [Mailbeispiele](email-templates/index.html) · [Deine Entscheidungen](MOUDY_TODO.md)

**Wichtig bei geteilten Geräten.** Die App trennt Serverkonten und Sitzungen. Wer dasselbe Android-Benutzerprofil verwendet, sieht weiterhin dieselben lokalen Dokumente und Handschriften. Das gilt auch nach dem Abmelden oder Löschen eines Online-Kontos. Es gibt keine automatische Cloud-Übernahme. Für getrennte lokale Sammlungen derzeit getrennte Android-Benutzer verwenden.

## Stand auf einen Blick

Der Status gilt jeweils für den beschriebenen Testumfang. ✅ Vollständig verifiziert · 🟡 Implementiert, teilweise verifiziert · 🔵 Lokal simuliert · 🔴 Technischer Fehler · ⏳ Externe Voraussetzung fehlt

| Bereich | Status | Was der Test belegt |
|---|---|---|
| E-Mail und Passwort, Konto und Einstellungen | ✅ | Echter lokaler Auth-Dienst, Mailpit und Android in DE und EN |
| Passwort vergessen, Reset und Adresswechsel | ✅ | Alte Anmeldedaten abgewiesen, bei Adresswechsel beide Postfächer bestätigt |
| Gast und PDF | ✅ | Android-Dateiauswahl, Registrierung, Rückkehr zur selben PDF, Abbruch ohne Versand |
| Sitzung, Prozessende und Update | ✅ | Widerruf, Neustart und Update der Labor-App von 8 auf 9 mit Datenübernahme |
| Serverrechte und Löschen in der App | ✅ | Fremdzugriff abgewiesen, neue Anmeldung verlangt, zugehörige Serverdaten entfernt |
| Trennung lokaler Daten beim Kontowechsel | 🟡 | Keine Zuweisung zum fremden Konto. Gemeinsame Bibliothek im Android-Profil |
| Google-Anmeldung | 🔵 | Echter SDK-Build, neun Tests mit simulierten Antworten. In der APK ausgeblendet |
| KI und Play | 🔵 | Lokale Zugangs- und Verbrauchsprüfung, Modellantwort und Kaufzustände simuliert |
| Öffentliche Zustellung, externe Löschung und Cloud-Betrieb | ⏳ | Anbieter, Freigaben, Konfiguration und externe Abnahme offen |

Im geprüften lokalen Umfang ist kein ungelöster reproduzierbarer Testfehler bekannt. Fehlversuche und ihre Korrekturen stehen im [Testbericht](TEST_RESULTS.md).

## Was in der App funktioniert

**1. Was wurde umgesetzt?** Einstieg, Anmelde- und Registrierungsformulare, Statusmeldungen, Mailrückkehr, Profil und Kontoeinstellungen wurden in Studio ergänzt. Das Konto verwaltet Anzeigename und bevorzugte Mail-Sprache. Hinzu kommen zwei neue lokale SQL-Migrationen, eine strengere Prüfung vor Löschung und eine eigene Testumgebung.

**2. Wie kann ich mich anmelden?** Im Labor mit bestätigter E-Mail-Adresse und Passwort. Lokale Funktionen bleiben als Gast nutzbar. Anmeldung nach einer PDF-Auswahl führt zur Vorschau derselben Datei. Eine Übertragung erfordert eine eigene Entscheidung.

**3. Funktioniert die Registrierung?** Ja, lokal über das normale Formular. Vor Bestätigung war keine reguläre Anmeldung möglich. In der Datenbank entstanden je Testidentität genau ein Profil und eine Einstellungszeile.

**4. Funktioniert die Bestätigung?** Ja, mit echten lokalen Mails. Die Automatisierung las den Posteingang, folgte dem echten Prüf-Link und übergab die Weiterleitung an Android. Auch Wiederholung, Kaltstart sowie ungültige und abgelaufene Links wurden geprüft. Der Browserdialog eines externen Mailprogramms und die Öffnung auf einem fremden Gerät bleiben offen.

**5. Funktioniert „Passwort vergessen“?** Ja. Der lokale Dienst lieferte die Nachricht in der passenden Sprache. Die App offenbart dabei keinen frei abfragbaren Kontostatus.

**6. Lässt sich ein neues Passwort setzen?** Ja. Der Rückweg öffnete die eingeschränkte Wiederherstellung. Das alte Passwort wurde anschließend abgewiesen, das neue akzeptiert.

**7. Funktioniert Google?** Die Integration mit Credential Manager ist vorbereitet und separat kompiliert. Neun Tests mit Ersatzantworten bestanden. Es gab keine echte Google-Anmeldung. Ohne registrierte Clients bleibt die Schaltfläche aus. [Konfiguration und Fingerabdrücke](GOOGLE_LOGIN_SETUP.md)

**8. Funktionieren Sitzungen?** Ja, lokal. Geprüft wurden verschlüsselte Speicherung mit Android Keystore, Wiederherstellung nach Prozessende, Gerätestart und App-Update, konkurrierende Erneuerungen, Offlinebetrieb und Widerruf. Beim Offline-Logout bleibt die Bestätigung des serverseitigen Widerrufs offen. [Sicherheitsprüfung](SECURITY_REVIEW.md)

**9. Funktioniert die Löschung?** In der App ja. Falsche oder zu alte Anmeldungen wurden abgewiesen. Neun Prüfungen fanden nach dem Löschen des vorgesehenen Serverkontos keine zugehörigen Restzeilen. Anmeldung und Sitzungserneuerung scheiterten danach erwartungsgemäß. Lokale Dateien bleiben erhalten. Ein Play-Abo ist getrennt zu kündigen. Die [externe Löschseite](reports/deletion/site/index.html) ist ein unveröffentlichter Entwurf ohne aktiven Versand.

## Tests und Korrekturen

**10. Wie viele Konten gab es?** Zwölf definierte synthetische Konten je vollständigem Serverlauf. ACCOUNT_10 wurde absichtlich gelöscht. Elf Testidentitäten waren beim Abschalten noch vorhanden. Kurzlebige Android- und Fehlerfälle wurden zusätzlich angelegt und bereinigt. Es gibt keine Liste wiederverwendbarer Passwörter. [Alle zwölf Rollen](TEST_ACCOUNTS.md)

**11. Was wurde ausgeführt?** Alle zwölf verlangten Szenarien auf dem eigenen Android-Emulator Auth02 und im lokalen Backend. Ergänzend liefen Geräte-, Server-, Datenbank-, Paket- und Browserprüfungen. [Ausgangszustände, Schritte, Soll, Ist und Nachweise](TEST_RESULTS.md)

**12. Was hat bestanden?** Zehn der zwölf Abläufe sind lokal vollständig belegt. Bei 06 bleibt die gemeinsame Gerätebibliothek zu beachten. Bei 11 war der externe Modellanbieter simuliert. Die folgenden Prüfungen überschneiden sich und werden nicht zu einer Gesamtzahl addiert.

| Prüfgruppe | Ergebnis |
|---|---|
| [Android](test-results/device.txt) | 48 bestandene Ausführungen in der dokumentierten Auswahl ohne Wiederholungen, zusätzlich Drehung in beiden Sprachen |
| [Debug](test-results/debug-jvm.txt), [Release](test-results/release-audit.txt), [Google](test-results/google-login.txt) | 280 und 271 JVM-Tests sowie neun Google-Adaptertests mit Ersatzantworten bestanden |
| [Deno](test-results/lab-deno.txt) und [Datenbank](reports/lab.md) | 192 Tests, zehn gesonderte Löschfälle, drei Zeitgrenzen, PostgreSQL-Paralleltest und sechs PGlite-Suiten bestanden |
| [E-Mail](test-results/mailpit-templates.txt) und [Web](test-results/mail-browser.txt) | Zehn echte Labormails aus fünf Anlässen. 14 Vorschauen und zwei Sprachen der Löschseite im Browser geprüft. Willkommen und Löschbestätigung benötigen einen eigenen Versandablauf |
| [Paket](test-results/preview.txt) und [Wiederanlauf](test-results/restart.txt) | Signatur und Paket geprüft, Dienste neu gestartet und erneut verbunden. Kein Treffer der geprüften Geheimnismuster in der Logcat-Stichprobe |

**13. Was musste korrigiert werden?** Beim erneuten Versand konnte der lokale Auth-Dienst ohne neue PKCE-Anfrage Sitzungsdaten im Linkfragment liefern. Die App verwirft solche Antworten und sendet beim erneuten Anfordern eine neue S256-Challenge. Auch die Bindung an das richtige Konto, der eingeschränkte Reset nach einem Neustart und die Rückkehr zur gewählten Datei erhielten Regressionstests. Bei der Abnahme wurden außerdem blockierte Testaktionen, zu früh erstellte Aufnahmen und ein fehlender Testkatalog in der Arbeitskopie korrigiert.

**14. Was bleibt offen?** Geteilte lokale Bibliothek, reale Google-Anmeldung, externer Mailweg, verifizierte HTTPS-Rückkehr, tatsächliche Betreiberangaben und Freigabe der Rechtstexte. Ein externer Passwortmanager und die komplette Bedienung über ein physisches Gerät sind nicht abgenommen. [Grenzen der Vorschau](../../release/auth-preview/KNOWN_LIMITATIONS.md)

## Betrieb, Dateien und Übergabe

**15. Was wurde ausschließlich lokal geprüft?** Sämtliche neuen Kontoabläufe, Löschfunktion, Mailzustellung, Datenbankänderungen und der installierbare Build. Der Prüfstand ist gestoppt. Er lässt sich auf diesem Rechner neu starten. Es gab keinen kostenpflichtigen Modellaufruf oder Kauf.

**16. Was steht produktiv zur Verfügung?** Für diese Änderungen gibt es keinen Produktivnachweis. Der [frühere Betriebsbericht](../reports/V07_DEPLOYMENT.md) dokumentiert zwei Migrationen und zwei Funktionen in Version 1. Der [lesende Abgleich](test-results/mail-settings.json) bestätigte aktive E-Mail-Bestätigung sowie die Rückwege für Bestätigung und Reset. Der zusätzliche Pfad für den Adresswechsel fehlt, die Site URL zeigt auf localhost. Der aktuelle SMTP-Host war über diesen Vergleich nicht feststellbar. Es wurde nichts produktiv geändert.

**17. Welche Zugänge fehlen?** Die Zuordnung der Android- und Web-Clients für Google, die passende App-Signatur, ein bestätigter SMTP-Dienst mit verifiziertem Absender sowie Berechtigungen für Domain, Hosting und eine getrennte Testumgebung. Bereits vorhandene Zugänge können nach Freigabe genutzt werden. Zugangsdaten ausschließlich in den dafür vorgesehenen geschützten Feldern hinterlegen.

**18. Was musst du persönlich tun?** Für die lokale Vorschau nichts buchen. Für echte Nutzer zuerst Betreiber, Support, Website und Löschweg bestätigen, dann Mailanbieter und Datenverarbeitung entscheiden und den Umfang einer getrennten Serverabnahme genehmigen. Google, Play und KI-Budget haben eigene Entscheidungen. [Kurze Liste mit Klickwegen, Angaben und Kosten](MOUDY_TODO.md)

**19. Wo liegt die APK?** [release/auth-preview/HANDWRITING-Auth-Preview.apk](../../release/auth-preview/HANDWRITING-Auth-Preview.apk) mit der eigenen Paket-ID `com.handscript.app.authpreview`, Code 9, Debug-Signatur und lokalem TLS-Ziel. [Startanleitung](../../release/auth-preview/INSTALLATION.md) · [Prüfsummen](../../release/auth-preview/SHA256SUMS.txt)

**20. Wo sind die Bilder?** [screenshots/index.html](screenshots/index.html) enthält 24 Zustände in zwei Sprachen, davon 38 Android-Aufnahmen und zehn bereinigte Darstellungen aus Mailpit. Die [Vorlagengalerie](email-templates/index.html) ist separat.

**21. Wie kommen die Änderungen ins Hauptprojekt?** Sie sind dort bereits im Arbeitsverzeichnis. 19 geänderte und 19 neue Android- und Supabase-Dateien wurden nach Abgleich mit dem lokalen Startstand übernommen. Frühere Releases und der zentrale Fortschrittsstand blieben erhalten. Kein Commit oder Push. [Integrationshinweise](INTEGRATION_HANDOVER.md)

**22. Welche Roadmap-Punkte sind belegt?** Die Ergebnisse bestätigen lokal V07-003 bis 016, 024 bis 027, 029 bis 031 und 045 sowie V09-032 und 042. Diese Einzelpunkte waren bereits als geprüft geführt. Die Gesamtfreigaben für Auth, SMTP und Backend, die öffentliche Löschseite V09-025 und RC01-017 bleiben offen. [Abgleich mit dem Aufgabenboard](AUTH_TASK_BOARD.md) · [Produktionsplan](PRODUCTION_DEPLOYMENT.md)
