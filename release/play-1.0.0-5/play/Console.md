# Play Console · Offline-Build 1.0.0 (5)

Stand 24.12.2026. Nur lokale Vorbereitung. Play-Konto, reservierter Paketname, bisherige Versionscodes und Zertifikate waren nicht einsehbar. Vor einem späteren Upload die offiziellen Regeln erneut abgleichen.

## Vor dem Upload

1. Im richtigen Entwicklerkonto App und Paket `com.handscript.app` prüfen. Bei bestehendem Eintrag unter App-Integrität den SHA-256-Fingerabdruck des Upload-Zertifikats ablesen. Das App-Signaturzertifikat kann davon abweichen. Bei einer Ersteinrichtung die Schlüsselzuordnung und Play App Signing klären. [Signierung und Play App Signing](https://developer.android.com/studio/publish/app-signing)
2. Im App Bundle Explorer die höchste je verwendete Nummer über alle Tracks einschließlich Entwürfen prüfen. Code 5 folgt auf den lokalen Code 4. Ist 5 schon vergeben oder gibt es höhere Codes, vor der Signierung einen höheren freien Code wählen und neu bauen und prüfen. [Versionsregeln](https://developer.android.com/studio/publish/versioning)
3. Für neue Telefon-Apps und Updates verlangt Google seit 31.08.2026 [mindestens API 36](https://support.google.com/googleplay/android-developer/answer/11926878?hl=en-en). Das Bundle hat targetSdk 36 und minSdk 26. Für die verwendeten nativen Bibliotheken wurde die [16-KB-Kompatibilität](https://developer.android.com/guide/practices/page-sizes) statisch am AAB und an der Test-APK geprüft. Der Emulator hatte 4-KB-Seiten.
4. Signierten Build gemäß [Release-Anleitung](../RELEASE.md) erzeugen. Das AAB für die interne Spur wählt der Kontoinhaber selbst. Die lokale Test-APK bleibt außerhalb des Stores.

## Vor Freigabe und breiterer Verteilung

- [Store-Eintrag](https://support.google.com/googleplay/android-developer/answer/9859152?hl=en) mit beiden Sprachen anlegen. Fehlend sind der bestätigte rechtliche Betreiber samt Anschrift, eine erreichbare Support-E-Mail, der Datenschutzkontakt sowie die tatsächlich veröffentlichte Datenschutz-URL. Die Support-Adresse ist Pflicht. Entwicklerkonto, Länder, Preismodell, Händlerstatus und erforderliche Kontaktangaben im Konto prüfen.
- [Datenschutzhinweise](https://support.google.com/googleplay/android-developer/answer/10144311?hl=en) in beiden Sprachen vervollständigen. Die HTML-Entwürfe erst nach Ersetzen der Platzhalter öffentlich über HTTPS ohne Anmeldung oder Geosperre zugänglich machen. Der Inhalt muss für Besucher schreibgeschützt sein. Kein PDF als Datenschutzlink. [Datensicherheit](Data-Safety.md) über alle aktiven Versionen und das tatsächliche Verhalten der SDKs abschließen.
- [App-Inhalte](https://support.google.com/googleplay/android-developer/answer/9859455?hl=en) ausfüllen. Keine Werbung, keine öffentliche Plattform, keine Online-Registrierung, keine Abos und keine Zahlungsfunktion. Zugang ohne Konto. Zielgruppe tatsächlich festlegen, IARC-Fragen beantworten und bei Einbeziehung von Kindern die Familienvorgaben prüfen. Keine Altersfreigabe voraussetzen.
- Bei persönlichen Konten, die nach dem 13.11.2023 erstellt wurden, vor dem Antrag auf Produktionszugang [mindestens 12 Teilnehmer über 14 zusammenhängende Tage im geschlossenen Test](https://support.google.com/googleplay/android-developer/answer/14151465?hl=en) halten. Kontotyp und Freigabestatus sind hier unbekannt. Der geplante Pilot mit echten Handschriften ist separat offen.
- Prüfbericht der Console, App-Zugriff, SDK-Warnungen und Pre-Launch-Bericht kontrollieren. Die App hat einen eng begrenzten lokalen Rechenmodus. Es gibt keinen Chat, generativen Allzweck-Löser oder Versand der Aufgaben an eine externe KI.

## App-Zugriff für die Prüfung

Alle Funktionen laufen lokal ohne Konto. Unter „Mein Profil“ lässt sich die App-Sprache ändern. „Ohne Anmeldung starten“ → „Handschrift einrichten“ → „Vorlage verwenden“. Eine extern ausgefüllte Vorlage als PDF importieren und das Profil speichern. Danach „Getippte PDF wählen“ für eine PDF mit auswählbarem Text oder „Hausaufgaben lösen“ für ein nummeriertes Matheblatt. Für den Test können die synthetischen Dateien [Demo](../../rc2/pilot/Moderation/Demo.pdf), [Park](../pdf/ParkDE.pdf) und [Übung](../pdf/Uebung.pdf) bereitgestellt werden. Keine privaten Schriftprofile beilegen.

All features are available without signing in. You can change the app language in My profile. Choose Start without signing in, Set up handwriting, Use a template, then Import completed template. Save the profile. Use Choose typed PDF for a document with selectable text or Solve homework for a numbered maths worksheet. No credentials or device PIN are required.
