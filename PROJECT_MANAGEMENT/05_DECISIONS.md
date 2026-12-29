# Entscheidungen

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
