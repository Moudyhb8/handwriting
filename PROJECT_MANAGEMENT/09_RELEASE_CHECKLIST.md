# Release-Checkliste für die Cloud-Version

## Konten 10 · 30.12.2026

- [x] [Lokaler Kontodurchlauf](reports/V07_KONTEN.md) mit echtem Testpostfach, Bestätigung und Passwortverwaltung in DE und EN. Getrennte Testsignatur, Paket com.handscript.app.authpreview und Versionscode 10.
- [ ] Vor öffentlicher Verteilung [sieben ausstehende Migrationen und Funktionsstände](reports/V07_DEPLOYMENT.md) nach Freigabe prüfen, echtes SMTP und Rückleitung auf dem Zielgerät abnehmen.
- [ ] Betreibertexte, Weiterleitungsadressen, [Prüfzugang](release/PRUEFZUGANG.md), Meldestelle, rechtliche Angaben, Pilot, Play-Produktentscheidung und Signierung bestätigen. Die [44 Laboraufnahmen](screenshots/ACCOUNTS/index.html) dienen der Entwicklung. Für Play das tatsächliche Release aufnehmen.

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
## Stand vor dem Cloud-Kandidaten

- [x] [Lokale Nachweise zu Build, Manifest, UI und PDF](reports/V10_QUALITAET.md), [DE/EN-Store-Entwürfe](reports/V11_STORE.md), [Paketprüfer](release/preflight/README.md) und [Pilotplan](release/pilot/PILOT.md) vorhanden.
- [ ] Warnungen aus Lint und Bibliotheken einschließlich nativer 16-KiB-Prüfung am optimierten Build bewerten.
- [ ] Im freigegebenen isolierten Ziel Migrationen für Konten, KI-Kontingente, Play-Zuordnung und Auftragskennungen abgleichen. RLS, konkurrierende Datenbankverbindungen, Auth-Mailzustellung und Abbruchfälle prüfen. Die Android-Version mit Idempotency-Key benötigt den passenden Handler und die Migration vor der Verteilung.
- [ ] Abgenommene Modelle, Limits und tatsächliche Preise belegen. Die technische Kaufzuordnung im Test aktiviert keinen Tarif.
- [ ] Die in der Zielvariante tatsächlich sichtbaren Funktionen und Texte freigeben. Telefon- und Tablet-Aufnahmen mit finalen Testdaten, Grafiken und Website ggf. neu erstellen. Rechtstexte und Betreiberkontakt eintragen.
- [ ] Erst nach den offenen Freigaben echten RC1 einschließlich Mapping, Inventar, Signatur- und Bundle-Prüfung erzeugen. Danach Nutzerpilot und RC2 separat dokumentieren.
- [35 Einzelpunkte für Google Play](release/PLAY_ABGLEICH.md) mit Zuständigkeiten und noch fehlenden Angaben.

## Technische Vorprüfung vom 29.12.2026

- [x] [Unsigniertes Testbundle mit R8 und Mapping](reports/RC01_PROBELAUF.md), bundletool validate, Test-APK aus diesem AAB, Signaturprüfung und zipalign. Nur lokaler Versionscode 6.
- [x] Frische Installation in Handwriting01 Nutzer 10, Kaltstart, Sprachwechsel, DE/EN-Beispiel speichern und in PyMuPDF öffnen. Die persönlichen Vergleichsblätter und 100 Aufgaben wurden separat im Debug-Build geprüft.
- [ ] Freien Versionscode bestätigen, nach finalen Backend- und Produktentscheidungen neu bauen und alle Paketprüfungen einschließlich Update, Profilimport, 16-KiB-Laufzeit und echter Cloud-Abnahme wiederholen.

- [x] [Eine echte V3-Lösung und Kostenvergleich](../Ergebnis_V3/Testbericht_V3.md) im begrenzten Test. Testfunktion entfernt.
- [x] [Update von 6 auf 7 mit Profil, Dokument und PDF-Vergleich](reports/RC01_UPDATE.md) unter gleichem Testzertifikat. TalkBack-Fokus bis zur Dateiauswahl geprüft.
- [x] [Kaufverifikation mit simulierten Antworten](reports/V08_PUBLISHER.md), [Signaturprüfer](reports/RC01_SIGNIERUNG.md) und [Pilotformular](reports/RC02_FORMULAR.md) lokal geprüft.
- [ ] Play-Testzugang, Produktkonfiguration und Upload-Zertifikat bestätigen, echte Kaufverläufe und Pilot mit Einwilligung nachholen. Sprachausgabe und vollständige Navigation auf einem physischen Gerät prüfen.

## Preview 8 vom 30.12.2026

- [x] [Bundle-Prüfung mit Mapping, Testsignatur und Prüfsummen](test-results/continuation/cloud-preview.txt). [Neuinstallation](test-results/continuation/fresh.txt) offline und [Update](test-results/continuation/updated.txt) in getrennten Testumgebungen.
- [x] [Ressourcen des finalen APK](test-results/continuation/check_apk-privacy.txt) und [Musterprüfung](test-results/continuation/audit-privacy.txt). [Alle 59 ursprünglichen Lint-Hinweise](test-results/continuation/v10-lint.tsv) bewertet.
- [ ] Ausstehende [sieben Migrationen und Produktionsfunktionen](reports/V07_DEPLOYMENT.md), [Testprodukte](reports/V08_PRODUKTE.md), Zielgruppe und Betreiberfreigaben vor Verteilung prüfen. [Persönliche Entscheidungen](MOUDY_TODO.md).

- [x] [Installationsanleitung und Beispiele](../release/cloud-preview/INSTALLATION.md), [Galerie](screenshots/FULL_APP_AUDIT/index.html), [R8-Regeln](test-results/continuation/proguard.txt) und [SHA-256-Verzeichnis](../release/cloud-preview/SHA256SUMS.txt) geprüft.
- [ ] Die Vorlage für [Pilot und Einwilligung](../release/cloud-preview/Pilot/START.md) nur nach Freigabe verwenden. Keine Teilnehmerdaten erhoben.
