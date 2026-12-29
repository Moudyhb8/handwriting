# Release-Checkliste für die Cloud-Version

- [x] Paket com.handscript.app, minSdk 26, targetSdk 36 und bisheriger versionCode 6 im Gradle-Skript geprüft.
- [x] Lokalen Debug-Build mit Auth, OCR und Luna erzeugt.
- [ ] Freien Versionscode in der Play Console prüfen. 6 gehört bereits zum lokalen Offline-Archiv.
- [ ] Sprach-, Rendering-, Scan-, Offline-, Update- und Datenverlustmatrix am finalen Release wiederholen. Ansichten in beiden Sprachen aufnehmen.
- [ ] KI-Meldungen bis zur Bearbeitung und Kontolöschung bis zur Bestätigung in einem Testprojekt prüfen.
- [ ] Abos einschließlich serverseitiger Berechtigung und Rückerstattungen im Play-Testtrack prüfen.
- [ ] Betreiber, Support, Datenschutz- und Löschseite, Altersgruppe und Data Safety bestätigen.
- [ ] Neue Cloud-Version mit freigegebenem Schlüssel signieren, Bundle validieren, SHA-256 erfassen und APK aus demselben Bundle testen.
- [ ] Pilot abschließen und Veröffentlichung ausdrücklich freigeben lassen.

[Vorhandene Play-Entwürfe](../release/play/README.md) · [Externe Voraussetzungen](10_EXTERNAL_REQUIREMENTS.md)
