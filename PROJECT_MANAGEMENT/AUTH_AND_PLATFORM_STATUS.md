# Anmeldung, Geräte und Quellen · 01.01.2027

Nur lokale Entwicklung. Eine erfolgreiche Anmeldung im Labor ist keine Bestätigung der Zustellung an echte Postfächer. Die Bereitstellung eines echten Prüfkontos und alle Providerprüfungen stehen aus.

|Ziel|Nachweis in diesem Lauf|Offen|
|---|---|---|
|Android|Auth02 mit GoTrue, PKCE, PostgREST, getrennte lokale Bibliotheken, Testblatt und Dialog|Geräteabnahme, Produktivsignatur, Google und Apple|
|Android-Tablet|Auth02 bei 1600 × 1200, 240 dpi, zweispaltige Startseite, Registrierung, Frage, Vorschlag und Rücknahme|getrennte Tablet-Abnahme einschließlich Mehrfenster|
|iPhone|Swift 6.0.3 im Swift-5-Modus, [50 portable Tests](test-results/Flow17/swift9.txt)|Apple-SDK, SwiftUI-Typprüfung und Hardware|
|iPad|Swift-Kern unter Linux, Rückübertragung von Schrift und Dokument an Android|iPadOS, Stift, Fenster, Wiederaufnahme und Dateiauswahl|
|E-Mail|GoTrue 2.197.0 und Mailpit, PKCE DE und EN|echte SMTP-Domain und externe Zustellung|
|Google|optionaler Android Credential Manager|echter Client, Zertifikat, Apple-Plattform und Providerverknüpfung|
|Apple|Konzept für native Anmeldung und Web-Rücksprung|Implementierung, Team, Services ID, Schlüsselrotation und Test|
|Konto|Abmeldung der getesteten Sitzung, getrenntes Konto, administrative Löschkaskade|Produktionszeitplan für Dateibereinigung, Webweg und alle Sitzungen|

## Entscheidungen nach Prüfung der Originalquellen am 01.01.2027

- [Apple App Review, 4.8, 5.1.1 und 5.1.2](https://developer.apple.com/app-store/review/guidelines/) begründet die Prüfung einer gleichwertigen datensparsamen Anmeldeoption, den Kontozweck Gerätewechsel und die gesonderte Zustimmung vor externer KI-Verarbeitung. Die Bewertung durch App Review bleibt offen.
- [Apple Kontolöschung](https://developer.apple.com/help/app-review/guideline-reference/5-1-1-account-deletion) und [Google Play Kontolöschung](https://support.google.com/googleplay/android-developer/answer/13327111) führen zu einem Löschweg im Konto und einem öffentlichen unabhängigen Webweg. Bei Apple die Provider-Widerrufsmöglichkeit einplanen. [Google Play KI-Inhalte](https://support.google.com/googleplay/android-developer/answer/13985936) verlangt eine erreichbare Meldemöglichkeit in der App. Den vorhandenen Meldeweg erhalten.
- [Supabase Google](https://supabase.com/docs/guides/auth/social-sign-in/auth-google) und [Supabase Apple](https://supabase.com/docs/guides/auth/social-sign-in/auth-apple) führen zur Wahl nativer Anmeldungen auf den jeweiligen Plattformen, für Apple im Web zur Rotation des Client Secret spätestens alle sechs Monate. [Identitäten verknüpfen](https://supabase.com/docs/guides/auth/auth-identity-linking) ist eine eigene Kontoaktion. Die App darf keine Bestände über die E-Mail-Adresse vereinigen.
- [Passwortverfahren](https://supabase.com/docs/guides/auth/passwords) und [mobile Rücksprünge](https://supabase.com/docs/guides/auth/native-mobile-deep-linking) begründen den Test des PKCE-Austauschs auf dem auslösenden Gerät. [SMTP](https://supabase.com/docs/guides/auth/auth-smtp) führt zu einer separaten Zustellprüfung mit eigener Domain vor dem Release.
- [Supabase RLS](https://supabase.com/docs/guides/database/postgres/row-level-security) und [Storage-Zugriff](https://supabase.com/docs/guides/storage/security/access-control) begründen die Sperre direkter Tabellenzugriffe und die Forderung nach einem privaten Bucket mit Eigentümerprüfung. [TUS](https://supabase.com/docs/guides/storage/uploads/resumable-uploads) für fortsetzbare Übertragungen großer Dateien vorsehen. [Postgres Changes](https://supabase.com/docs/guides/realtime/postgres-changes) ersetzt keinen Abruf nach verpassten Ereignissen. Der erste Stand lädt die Liste erneut mit einem pro Konto vergebenen Änderungsstand. Realtime und Fortsetzen ab Byteposition bleiben offen.
- Modell und Aufbewahrung sind in [AI_COSTS.md](AI_COSTS.md) getrennt dokumentiert.

- [Storage-Eigentümer](https://supabase.com/docs/guides/storage/security/ownership) und [Objekte löschen](https://supabase.com/docs/guides/storage/management/delete-objects) am 01.01.2027 geprüft. Aufträge zum Entfernen von Objekten gehen über die Storage-API. Die SQL-Kaskade entfernt allein die Kontozuordnung. Der private Bucket verweigert direkten Clientzugriff. Vor jeder Freigabe den vollständigen Ablauf mit den Richtlinien des Zielprojekts wiederholen.

## E-Mail-Texte für alle Plattformen

Am 01.01.2027 mit den [Supabase-Originalangaben zu E-Mail-Vorlagen](https://supabase.com/docs/guides/auth/auth-email-templates) abgeglichen. Der [Generator](../supabase/templates/render.py) benutzt für Bestätigung und Wiederherstellung nur den von Supabase erzeugten Platzhalter ConfirmationURL. Die App muss den Rücksprung auf dem Gerät abschließen, das die Anforderung begonnen hat. Der Text setzt kein bestimmtes Betriebssystem voraus. In den Texten zur Begrüßung ist der alte Hinweis auf ein Arbeiten ohne Konto entfernt.

[Deutsch](../supabase/templates/de/) und [Englisch](../supabase/templates/en/) enthalten jeweils Bestätigung, Wiederherstellung, Begrüßung und Passwortänderung. Bei fehlender oder unbekannter Sprachpräferenz ist die [zweisprachige Variante](../supabase/templates/de-en/) der vorgesehene Standard. Die reine Textfassung dient als Alternative für ein Mail-System mit text/plain-Unterstützung. Die Dateien werden nicht automatisch durch das lokale Labor eingespielt. Wenn kein externer Dienst die Sprache auswählt, muss die zweisprachige Fassung verwendet werden. Keine zusätzliche Willkommensnachricht über einen externen Dienst eingerichtet.

[Prüfergebnis](test-results/Flow17/mail.txt) von `python -B supabase/templates/render.py --check`. Die Prüfung liest die tatsächlich vorliegenden HTML-, Betreff- und Textdateien. Es gibt je Fassung genau eine Aktion bei den beiden Link-Mails und keine bei den Hinweisen. Kein Nachweis der Zustellung, des tatsächlichen MIME-Aufbaus oder einer Live-Konfiguration.
