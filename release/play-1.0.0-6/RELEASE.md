# HANDWRITING · 1.0.0 (6) · Luna

Stand 26.12.2026 · Implementiert, noch nicht getestet. Vorbereitung für eine spätere Freigabe. Kein AAB für Version 6. Die Prüfergebnisse, Bilder, Hashes und Signieranweisungen mit festem Eingabehash aus [Version 5](../play-1.0.0-5/RELEASE.md) betreffen ausschließlich die Offline-Ausgabe.

## Quellstand und Konfiguration

| Merkmal | Vorgesehene Variante |
|---|---|
| Paket | `com.handscript.app`, unverändert. Version 1.0.0, Code 6 folgt lokal auf 5. Play-Belegung einschließlich Entwürfen offen. |
| SDK | min 26, compile und target 36. Aktuell mindestens API 36 für neue Telefon-Apps und Updates laut [Google Play](https://support.google.com/googleplay/android-developer/answer/11926878?hl=en-en). Zum Upload erneut prüfen. |
| Schalter | `-PHW_LUNA=true` aktiviert Netzwerkmanifest, Konto und gebündelte OCR. Ohne den Schalter ist Luna aus. `HW_AUTH` allein aktiviert keine Luna-Funktionen. |
| Client | Nur HTTPS-Origin `SUPABASE_URL` und öffentlicher `SUPABASE_ANON_KEY` aus lokaler Gradle-Konfiguration. Niemals Provider- oder Admin-Schlüssel einbetten. Ohne Konfiguration zeigt der Cloud-Einstieg einen Hinweis. |
| Manifestquellen | INTERNET, ACCESS_NETWORK_STATE, keine Klartextverbindungen, Backup deaktiviert. Netzwerk-Overlay entfernt Kamera, Werbe-ID und Billing. PDF-Auswahl per Android-Dateidialog, PDF-Empfang per SEND, Callback für Bestätigung und Reset. Keine pauschale Dateiberechtigung im App-Manifest. Die endgültigen Rechte aller SDKs sind ungeprüft. |
| Sprachen | Deutsch und Englisch gemeinsam. App-Sprache als Rückfall für die Sprache der Lösung. |

## Freigabecheckliste

- [x] Projekt verknüpft, beide Migrationen angewendet und beide Funktionen mit JWT-Prüfung veröffentlicht. Remote-Konfiguration und ausstehende Abnahme siehe [Backendstatus](../../SUPABASE_PRODUCTION_STATUS.md).
- [ ] SMTP und Betreiberangaben ergänzen. Rotation des offengelegten OpenAI-Schlüssels bestätigen. Modellzugang, Löschung und Plattformprotokolle mit dem Betreiber abnehmen.
- [ ] Alte Supabase-Testdatei für den früheren API-Vertrag ersetzen. Negative Fälle für fehlendes Secret, abgelaufene und fremde Konten, fehlende Migration, Größen, parallele Quoten, ungültige Zuordnungen, unleserliche Formeln, Prompt-Injection, schädliche und täuschende Inhalte, Verweigerung, Zeitüberschreitung und Meldungen abdecken. Moderationsverantwortliche und Bearbeitungsfristen benennen. Ohne diese Abnahme keine Freigabe.
- [ ] Debug und Release mit Luna prüfen. Unit- und Android-Tests, Release-Lint, R8 und zusammengeführtes Manifest prüfen. DE/EN, Erstinstallation, Update mit Dokumenten aus 5, Offline-Nutzung ohne Konto, lokale OCR, Registrierung, Sitzungswechsel, Kontolöschung, Wiederholen mit erneuter Freigabe und Abbruch vor und nach Versand prüfen.
- [ ] Beide Cloud-Abläufe auf einem Gerät abnehmen. Netzwerkdaten gegen Freigabe einschließlich abgewählter Seiten und Bilder vergleichen. Ergebnisse unabhängig nachrechnen. Ungelöste Aufgaben, Seitennummern, Tabellenumbrüche, Formeln und Einheiten sowie das KI-Kennzeichen in exportierten PDFs in einem zweiten Viewer prüfen. Profil-Neuanlage, Ergänzung, Korrektur, Fehler, Neuöffnung und Pilot mit freigegebener echter Handschrift stehen aus.
- [ ] [Play-Console-Checkliste](play/Console.md) und [Store-Unterlagen](play/README.md) abschließen. Betreiber, öffentliche URLs, SDK-Prüfung, Zielgruppe, IARC, Review-Zugang, Sprachen und neue Bilder fehlen.
- [ ] Verfügbarkeit des Codes prüfen, endgültiges Release-AAB mit vorgesehenem Upload-Schlüssel signieren, Zertifikat mit Play abgleichen, SHA-256 und bundletool-Validierung dokumentieren. Aus diesem Bundle installieren, Manifest, native 16-KB-Kompatibilität, Geräte und Regression prüfen. Keine alte Testsignatur oder einen alten Ausgabepfad übernehmen.
- [ ] Je nach Kontotyp erforderlichen geschlossenen Test und Produktionszugang klären. Der spätere Upload liegt beim Inhaber.
