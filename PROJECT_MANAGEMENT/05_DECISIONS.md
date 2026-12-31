# Entscheidungen

## 31.12.2026 · Private Schriftbibliothek für Apple

[V07-049](reports/V07_APPLE_16.md) · Die Kontopflicht bleibt. Ab iOS-Build 16 trennt die App die Gerätedaten pro Nutzer. Nur auf ausdrücklichen Wunsch erhält Supabase eine Kopie des gewählten Schriftprofils für weitere Geräte. Alte Daten erfordern eine bewusste Zuordnung und lokale Geräteauthentifizierung. Der Android-Stand 15 bleibt erhalten. Die Beurteilung der Anmeldepflicht liegt bei Apple.

## 31.12.2026 · Kontopflicht ab Stand 15

[V07-048](reports/V07_KONTOPFLICHT_15.md) · Der neue Auftrag ersetzt den Gastzugang aus V7.1 und Stand 14. Erst ein bestätigtes Supabase-Konto öffnet die App und alle PDF-Funktionen. Beim Kaltstart ist eine positive Serverantwort erforderlich. Eine laufende Sitzung kann bei Netzausfall höchstens bis zum Ablauf des geprüften Tokens weiterarbeiten. Auf dem Gerät vorhandene Schriften und Dokumente bleiben erhalten und nach Anmeldung auch bei einem Kontowechsel zugänglich.

## 31.12.2026 · Supabase-Konten auf beiden Plattformen

[V07-047](reports/V07_SUPABASE_14.md) · Anmeldung bleibt freiwillig. Supabase Auth übernimmt bcrypt und Salt. Neue Passwörter benötigen in beiden Apps mindestens acht Unicode-Codepunkte und dürfen 72 UTF-8-Bytes nicht überschreiten. Lokale Dokumente und Schriften werden keinem Online-Konto zugeordnet. Apple nutzt ausschließlich E-Mail mit Passwort. Der Cloud-Abgleich bleibt lesend.

## 31.12.2026 · V06-064

Nur lokal vorbereiten. Der [Workflow](../.github/workflows/ios.yml) startet ausschließlich manuell. Das separate Quellpaket verwendet die archivierte Offline-Version 13 und enthält keine parallelen Kontoänderungen. Weder Quellcode noch App oder Ergebnisse ohne neue Freigabe übertragen.

## 31.12.2026 · V06-063

Die Apple-Fassung übernimmt die lokale Android-Version 13. SwiftUI unterstützt iPhone und iPad, PDFKit und Vision übernehmen die Arbeit auf dem Gerät. Die Bibliothek bleibt getrennt. Für die Abnahme sind ein echter Apple-Build und der [Vergleich der PDF-Ausgaben](reports/IOS_13.md) erforderlich.

## 31.12.2026 · V11-058

Die [Website](marketing/site/index.html) läuft lokal. Die interaktive Textprobe nutzt die mitgelieferte Schrift Caveat. So bleiben persönliche Schriftprofile und Dokumente außerhalb des Browsers. Für die Beurteilung der App-Ausgabe steht ein separater Vergleich mit zwei echten PDFs aus dem Testbestand bereit. Das [Paket](../HANDWRITING-Website.zip) enthält nur die benötigten Materialien und die Entwürfe der Hilfeseiten. Die Veröffentlichung bleibt gemäß V11.4 ausgesetzt.

## Bisherige Entscheidungen

| Entscheidung | Grund | Überprüfung |
|---|---|---|
| Bestehende Workbook-Seitencodes und Zellenkoordinaten beibehalten | Eine ergänzende Probe lässt sich auch nach einem externen PDF-Export dem richtigen Zeichen zuordnen. | Android-Roundtrip mit n und Q, einschließlich leerer Nachbarfelder. |
| Bestehende Schriftproben ergänzen, vollständige Vorlage weiterhin anbieten | Ein Nutzer mit vorhandenen Formen muss bekannte Zeichen nicht erneut schreiben. | Maximal 24 priorisierte Lücken pro Ergänzung. Text und Mathematik haben eigene Prioritäten. |
| Registrierung und Wiederherstellung führen mit Zurück zur Anmeldung | Nutzer können zwischen den Einstiegen wechseln, während ihre eingegebene Adresse erhalten bleibt. | Beide Wege auf dem Emulator geöffnet und zurückgekehrt. |
| Lokaler Cloud-Debug-Build mit isolierten Daten | Der Gastablauf lässt sich ohne Verbrauch oder Änderung eines Produktivkontos prüfen. | Eigener Android-Nutzer, synthetische PDF und Schriftprobe. |
| Nur die private Arbeitskopie einer gerenderten Notiz korrigieren | Die PDF und vorhandene Vektorproben bleiben unverändert. OCR und Zuschnitt sollen dieselben Konturen sehen. | [Papier und Schatten](test-results/scan-contrast.md) · [Drehung](test-results/deskew.md) |
| OCR-Vorschläge vor dem Lernen bestätigen lassen | Selbst klare Schrift kann falsch gelesen werden. | [Korrektur und erneuter Export](test-results/ocr-review.md) |
| Statusdateien einzeln per Dateiaustausch aktualisieren | Ein unterbrochener Austausch darf keinen halben JSON-Text hinterlassen. Nach einem Abbruch führt ein erneuter Abgleich die Ansichten zusammen. | [Wiederaufnahme](test-results/sync.txt) |
| Vor dem Größenvergleich nach widersprüchlich zugeordneten Mustern suchen | Das gleiche Bild konnte als a und b mit unterschiedlichen Breiten im Profil liegen. | [Android-Gegenprobe und Referenzvergleich](test-results/recognition.md) |

## 29.12.2026 · Einmalige V3-Abnahme

Ausdrückliche Freigabe zur separaten, kontobeschränkten Testfunktion und deren anschließender Entfernung. [Schutzprüfung](verification/v03/gate.ts) mit bestätigter Konto- und Nutzlastbindung, fünf Minuten Gültigkeit und bestehendem zehnminütigem Dublettenschutz. Die temporäre Funktion verwendete den bestehenden reserve_ai-Pfad. Keine neue RPC-Migration oder Änderung der ursprünglichen Funktionen. Nach dem Abruf per CLI zurück auf den vorherigen Stand geprüft. Keine Freigabe für eine weitere kostenpflichtige Anfrage. Der Nutzer bestätigte außerdem, dass Play-Eintrag, Kaufprodukte, Zertifikatszuordnung und Pilotgruppe noch ausstehen.
