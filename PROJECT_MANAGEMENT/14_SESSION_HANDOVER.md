# Übergabe

2026-12-31T17:11:10+01:00 · ai_mode · 97548a0a09

V07-049 in [dieser Phase](phases/V07_BACKEND_AUTH.md). Kontogetrennte iOS-Bibliotheken und Schriftübernahme auf ein zweites Gerät lokal verifiziert. Prüfung durch Apple steht aus.

Zuletzt abgeschlossen wurde V06-064. Der letzte verifizierte Schritt war V06-064.

## Prüfstand

Schriftübernahme zwischen zwei Swift-Sitzungen mit lokalem Supabase, Zugriffstrennung und Löschkaskaden bestanden. 47 portable Swift-Tests und zwölf Paketprüfungen direkt aus dem Quellarchiv bestanden. Die frühere Testannahme zum Änderungsdatum wurde korrigiert und erneut geprüft. Xcode und Apple-Geräte bleiben offen.

- [Apple 16](reports/V07_APPLE_16.md) · [Quellpaket](../release/ios-16/HANDWRITING-iOS-16.zip) · [App Review Notes](../ios/APP_REVIEW.md) · [Server](test-results/Apple_16/server.txt) · [Lieferprüfung](test-results/Apple_16/delivery.txt). Keine produktive Änderung.
- [Kontopflicht 15](reports/V07_KONTOPFLICHT_15.md) · [Android](../release/accounts-15/INSTALLATION.md) · [Apple-Quellen](../release/ios-15/HANDWRITING-iOS-Konten-15.zip) · [Swift mit lokalem Supabase](test-results/Accounts_15/swift-lifecycle.txt) · [Website](../HANDWRITING-Website-15.zip). [Lieferprüfung](test-results/Accounts_15/delivery.txt). 58 Instrumentierungstests bestanden. 19 vorhandene Laboridentitäten erhalten, Umgebung beendet.
- [Konten 14](reports/V07_SUPABASE_14.md) · [Android-APK](../release/accounts-14/INSTALLATION.md) · [iOS-Quellpaket](../release/ios-14/HANDWRITING-iOS-Konten-14.zip) · [Servertest](test-results/Accounts_14/server-lifecycle.txt) · [Swift mit lokalem Supabase](test-results/Accounts_14/swift-lifecycle.txt). Keine Produktivänderung.
- [V06-064](reports/IOS_GITHUB_13.md) · [Paket](../release/ios-github-13/Handwriting-GitHub.zip) · [10 lokale Tests](test-results/Apple_13/GitHub-Lokal.txt) und actionlint bestanden. Nichts hochgeladen.
- [iPhone und iPad](reports/IOS_13.md) · [Projekt](../release/ios-13/HANDWRITING-iOS-13.zip) · [21 Swift-Tests](test-results/Apple_13/Swift.txt) bestanden. 653 Zeichen ohne Überlauf im Geometrietest. Abnahme mit Xcode ausstehend.
- [Website](marketing/site/index.html) · [Paket](../HANDWRITING-Website.zip) · [Prüfung](marketing/site/README.md) · V11-058 lokal verifiziert. Je 24 Layouts in Projekt und ZIP, Textdemo, PNG, PDF-Vergleich und Touch-Emulation bestanden. Keine Veröffentlichung.
- [Stiftstärke 13](reports/V04_STIFT_13.md) · [Vergleich](../release/writing-13/Vergleich.pdf) · [App](../release/writing-13/INSTALLATION.md) · [Prüfung](test-results/Schrift_13/Pruefung.txt)
- 567 JVM-Tests und 36 statische Datenschutzprüfungen bestanden. 97 Android-Tests bestanden, 14 übersprungen. Update auf 1.0.2 und Beispielansicht auf dem Galaxy A51 bestätigt.

[Konten 10](reports/V07_KONTEN.md) · [Labor und APK](../release/accounts-10/INSTALLATION.md) · [Gerät](test-results/accounts/device.txt) · [Galerie DE/EN](screenshots/ACCOUNTS/index.html) · [Fachblätter](reports/V05_FACHBLAETTER.md) · [Kontrollseiten](reports/V04_KONTROLLSEITEN.md)

## Historische Referenz der Vorschau 8

[Build](test-results/continuation/acceptance-final.txt) · [Android](test-results/continuation/android-final.txt) · [JVM Debug](test-results/continuation/debug-tests.txt) · [JVM Release](test-results/continuation/release-tests.txt) · [Backend](test-results/continuation/v10-transport.txt) · [Optimierter Testlauf](reports/CONTINUATION_02.md) · [Galerie](screenshots/FULL_APP_AUDIT/index.html)

[Prüfbericht](reports/V10_FORTSETZUNG.md) · [PDF-Vergleich](comparisons/continuation/Schriftvergleich.pdf) · [Play-Vorlagen](reports/V11_VORSCHAU_8.md) · [Release-Abgleich](release/PLAY_ABGLEICH.md)

[Testversion](../release/cloud-preview/INSTALLATION.md) · [274 Einzelbewertungen](test-results/continuation/aufgaben.csv) · [Betreiberaufgaben](MOUDY_TODO.md)

## Offene Punkte

- Apple 16 benötigt zusätzlich die zehnte, lokal geprüfte Migration und einen erreichbaren Prüfzugang. Die Trennung der Gerätedaten gilt nur für die Apple-Fassung. Bewertung der verpflichtenden Anmeldung nach [5.1.1(v)](https://developer.apple.com/app-store/review/guidelines/#data-collection-and-storage) offen.
- [Supabase-Abgleich](test-results/Accounts_14/server-config.json) · Passwortminimum sechs, secure_password_change aus, /email fehlt. Betreiber- und Hostingfreigaben, Apple-Abnahme sowie Zustellung außerhalb des Labors ausstehend.
- Sieben frühere Migrationen waren beim letzten Abgleich offen. Bei Apple 16 kommt eine weitere hinzu. ai-solve und delete-account produktiv weiterhin Version 1. Keine produktive Änderung.
- Externe SMTP-Zustellung, manueller Browserweg, 16-KiB-Laufzeit, Play-Konfiguration, echte Testkäufe, Betreiberfreigaben, Signierung und Pilot fehlen.
- Niedrige Erkennungsabdeckung. Keine zusätzlichen API-Aufrufe oder Kosten. Auth02 und die eigenen Laborcontainer sind gestoppt.
- Siehe MOUDY_TODO.md für Play-Konto, Zertifikat, Testprodukte, Anbieter- und Rechtsangaben, Mail, Pilotgruppe sowie Freigaben. Keine neue Modellfreigabe.

Früherer Einzelversuch abgeschlossen. Keine neuen Modellkosten. Rechnerischer Rest nach SQL-Kostenansatz 0.098402 USD. Keine weitere Anfrage freigegeben. [Kosten und Freigaben](11_COST_ANALYSIS.md) · [Externe Voraussetzungen](10_EXTERNAL_REQUIREMENTS.md)

248 Einträge in git status --short. Details in modified_files. [Dateiliste und Commit](PROJECT_STATE.json).

## Nächster Schritt

Build 16 auf iPhone und iPad mit der freigegebenen Kontoumgebung abnehmen. Prüfzugang mit synthetischer Schrift und Datenschutzangaben vor der Apple-Einreichung prüfen.

```powershell
Get-Content PROJECT_MANAGEMENT/reports/V07_APPLE_16.md -Encoding utf8
```
