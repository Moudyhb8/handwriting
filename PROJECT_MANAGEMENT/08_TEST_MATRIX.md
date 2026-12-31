# Testmatrix

## 31.12.2026 · V07-049 · Apple-Schriftbibliothek

[Server und Kontentrennung](test-results/Apple_16/server.txt) · [Swift](test-results/Apple_16/swift-core.txt) · [Pakettests](test-results/Apple_16/ios-ci.txt) · [Lieferprüfung](test-results/Apple_16/delivery.txt). Zwei unabhängige Swift-Sitzungen, getrennte Konten, Adresswechsel, Zugriffssperren, paralleles Speichern und Löschkaskaden lokal bestätigt. 47 Swift-Tests und zwölf Paketprüfungen bestanden. 59 Tests pro Apple-Simulator vorgesehen, echte Apple-Geräte und App Review offen.

## 31.12.2026 · V07-048 · Zugang und PDF-Ausgabe

[Android](test-results/Accounts_15/android.txt) · [Test-APK](test-results/Accounts_15/android-apk.txt) · [Swift](test-results/Accounts_15/swift-core.txt) · [Swift mit lokalem Supabase](test-results/Accounts_15/swift-lifecycle.txt) · [Quellpaket](test-results/Accounts_15/ios-ci.txt) · [Web und Play](test-results/Accounts_15/website-checks.txt).

581 JVM-Tests, 58 Instrumentierungstests und 36 Datenschutzprüfungen bestanden. Auf Auth02 wurden Kaltstart, Anmeldung, Bestätigung, Reset mit neuer Anmeldung, Kontolöschung, gesperrte Dateiübergaben, Vorlagen und die Ausgabe einer Beispiel-PDF geprüft. Ein aufbewahrter Exportdialog blieb nach einer erneuten Anmeldung ungültig. Die vier Navigationstests liefen mit je einem eigenen bestätigten Testkonto. 37 portable Swift-Tests und elf Prüfungen des entpackten Apple-Pakets bestanden. Apple-Geräteprüfung und externe Abnahme offen.

## 31.12.2026 · V07-047 · Auth und Konten

[Server](test-results/Accounts_14/server-lifecycle.txt) · [Android](test-results/Accounts_14/android.txt) · [APK mit lokalem Supabase](test-results/Accounts_14/android-apk.txt) · [Swift](test-results/Accounts_14/swift-core.txt) · [Echter Kontolauf in Swift](test-results/Accounts_14/swift-lifecycle.txt) · [Apple-Paket](test-results/Accounts_14/ios-ci.txt). 31 portable XCTest-Fälle, elf lokale Paketprüfungen, 579 JVM-Tests, 28 Geräteprüfungen und sechs Android-Abläufe mit lokalem Supabase bestanden. Apple-SDK und externer Betrieb offen.

## V06-064 · Lokale Prüfung des iOS-Workflows

[Zehn lokale Prüfungen](test-results/Apple_13/GitHub-Lokal.txt) und actionlint 1.7.12 bestanden. 60 Archivdateien abgeglichen. Shell-Abläufe mit Ersatzbefehlen geprüft. [Apple-Lauf weiterhin offen](reports/IOS_GITHUB_13.md).

## Apple · Version 13

[21 portable Swift-Tests](test-results/Apple_13/Swift.txt) bestanden. [Schriftvergleich über 653 Zeichen](reports/IOS_13.md) mit lokaler Vorverarbeitung. Die sieben weiteren Unit-Tests und zwei UI-Tests benötigen Xcode. Abnahme auf iPhone und iPad offen.

## Stiftstärke 13

[Stiftprüfung](reports/V04_STIFT_13.md) mit 653 Zeichen, zwei Originalseiten und einem Blatt im Neusatz. [Auswertung der Exporte](test-results/Schrift_13/Breite.txt) und [Vergleich](../release/writing-13/Vergleich.pdf).

## Schriftbild 12

[Messung](reports/V04_SCHRIFTBILD_12.md) mit 59 Buchstaben, sechs Paaren mit und ohne Umlaut, zwölf Startwerten für beide Satzarten, älteren Schätzungen und zwei PDF-Seiten. [Vorher und nachher](../release/writing-12/Vergleich.pdf).

## Kundenansicht 11

[Bedienprüfung](reports/V06_KUNDENANSICHT.md) mit separater Android-Installation, Gastweg, Systemdateidialogen, Profil, Rechenblatt, PDF und großem Text. [Rundgang](screenshots/UI_11/index.html) und [Beispielausgabe](../release/ui-11/Beispiel-Ausgabe.pdf). [Ergebnis](test-results/UI_11/Pruefung.txt) mit 555 JVM-Tests, 96 bestandenen und 14 übersprungenen Android-Tests, 13 bestandenen Wiederholungen mit großer Schrift und 36 statischen Datenschutzprüfungen.

**Kontenserie** Im [Paketabgleich](test-results/accounts/verified.txt) wurden 78 bestandene Android-Ausführungen erfasst. Eine davon umfasste [100 lokale Ein- und Ausgaben](test-results/accounts/corpus.csv). Die [fünf PostgreSQL-Gruppen](test-results/accounts/sql.txt) liefen jeweils mit 16 parallelen Vorgängen.

## Konten 10

- [Android und lokale Dienste](reports/V07_KONTEN.md) mit Registrierung, Link, Passwort, Identität, Löschung, Mehrfachbetätigung, Gast, Kaltstart und Netzabbruch. [Protokoll mit Wiederholungen](test-results/accounts/device.txt).
- [JVM und Release-Lint](test-results/accounts/results.json), [Permissions und Datenschutz](test-results/accounts/privacy.txt), [lokale Webansichten](test-results/accounts/browser.txt), [Messung der Bedienflächen](test-results/accounts/account-touch.csv).
- [Vergleich von Schriftvorschlägen](reports/V04_KONTROLLSEITEN.md) und [je neun Aufgaben in DE und EN](reports/V05_FACHBLAETTER.md). Persönlicher Schreibpilot, echte Modellantworten und externer Mailweg bleiben getrennt.

## 30.12.2026 · Vorschau 8

[Verbindlicher Prüfüberblick](reports/CONTINUATION_02.md) · [Einzelbelege](test-results/continuation/aufgaben.csv) · [Geräte und Benutzerführung](reports/V06_VOLLSTAENDIG.md) · [Tests der APK](../release/cloud-preview/TESTBERICHT.md). 280 Debug, 271 Release, 50 Android nach Wiederholung, 100 PDF-Eingaben. Die Backend-Läufe mit 192 und 207 Fällen überschneiden sich.

## Frühere Wiederholung

- [262 JVM-Tests im Debug-Build, 255 im Release und 42 Android-Fälle](reports/V10_QUALITAET.md), [100 PDF-Eingaben](test-results/corpus-final.txt), [183 Backend-Tests](test-results/deno-verified.txt) und [2 zusätzliche Funktionstests](test-results/v3-gate.txt).
- [V3-Einzelversuch](reports/V03_ABNAHME.md), [persönliche Rechenblätter](reports/V05_EINGABE.md), [APK-Update und TalkBack-Fokus](reports/RC01_UPDATE.md). Die Ergebnisse der früheren Läufe bleiben als Verlauf aufgeführt. Die gemeinsam genutzten Protokolldateien zeigen den jeweils letzten Lauf.

## Frühere Testläufe und fortgeschriebene Einzelprüfungen

| Bereich | Konfiguration | Ergebnis / Beleg |
|---|---|---|
| Kotlin und Compose-Build | HW_LUNA=true, Debug und AndroidTest, Gradle offline | Erfolgreich, 203 JVM-Tests erfolgreich. [Build](test-results/gradle-cloud-debug.txt) |
| PDF-Vorlagen | Normale und gezielt reduzierte Seiten, PDF schreiben und erneut lesen | n / Q wurden wiedererkannt, andere Felder leer. Vollständige Vorlagen ebenfalls geprüft. [Android-Tests](test-results/android-focused.txt) |
| Mathematik | Android-Zeichensatz für Display-Math | Bestanden, gleicher Instrumentierungslauf. |
| Android-Navigation | Gast, DE/EN, Passwort vergessen, Anmeldung, Profil, Vorlage | Bildnachweise und Lücken im [Audit](reports/INITIAL_PRODUCT_AUDIT.md). |
| Altdaten, Update, Cloud-Kauf und Wiederherstellung | Künftiger signierter Cloud-RC | Offen. Der Offline-RC hat einen anderen Funktionsumfang. |
| Neue KI-Antwort im V3-Stil | Isolierter Endpunkt erforderlich | Offen. Die lokalen Handlerprüfungen stehen im [V3-Bericht](../Ergebnis_V3/Testbericht_V3.md). |
| Gleichheitszeichen | Import aus Notizen, erneuter Start und Renderquelle | [Revision 3](test-results/math-profile.md) und Android-Test bestanden. |
| Abdeckung | Dieselbe Revision auf Deutsch und Englisch und separate Mathevorlage | [Sieben empfohlene Ergänzungen](test-results/coverage.md) stimmen überein. |
| Notizqualität | Synthetische Grauverläufe, harte Schatten, Karos und farbige Schrift | [Kontrast](test-results/scan-contrast.md), [Drehung](test-results/deskew.md) und [Farben](test-results/color.md) geprüft. Einzelne OCR-Fehler bleiben. |
| Vorschläge und Export | Unscharfe und scharfe Zeile, Korrektur eines Wortes, Zuschnitt, Profil und Ausgabe | [Schärfe](test-results/sharpness.md) und [Wortformen](test-results/ocr-review.md) auf API 37 geprüft. |
| Fortschritt | python -O PROJECT_MANAGEMENT/test_sync.py | [Drei Tests](test-results/sync.txt) gegen isolierte Git-Verzeichnisse erfolgreich. |
| Notizenimport und PDF | Cloud-Debug, API 37, isolierter Gast | [223 JVM-Tests](test-results/jvm.txt) und [18 ausgewählte Android-Tests](test-results/android-continuation.txt) erfolgreich. [Qualitätsprüfung](test-results/quality.md) und [Perspektive](test-results/perspective.md) am Emulator nachgestellt. |
| Referenzabgleich | Separater Android-Test mit lokal bereitgestellten, manuell beschrifteten Ausschnitten | [86 Prüfungen](test-results/recognition.md). 23 richtige Einzelvorschläge, 37 Auswahlen, 26 ohne Vorschlag. Bei fehlender Referenzklasse acht Fehlvorschläge. |
| V4-Stiftpfade | Vier JVM-Tests und Android-PDF im dreifachen Maßstab | [Punkte, Schleife und getrennte Striche](test-results/skeleton.md) erfolgreich geprüft. |
| Profilvarianten | Isolierte Schleifen, einzelne dünne Form und portabler i-Punkt | [Android-Gewichtstest](test-results/android-weights.txt) und [Grenzfälle](test-results/skeleton.md) erfolgreich. |
| V4-Vergleich | Android API 37 und PyMuPDF, Seed 81427 | [Zwei Kontrollseiten und Kennzahlen](reports/V04_VERGLEICH.md) |
- V4.4 · catalog.py prüfte 100 Referenzen, Datenbankintegrität und verweigerte eine Freigabe ohne Beleg. Siehe research/CATALOG.md.
- V5 · 228 JVM-, 23 Android- und 20 Deno-Tests. Zwei Bilder lokal gelöst und PDF extern geöffnet. [Nachweise](reports/V05_EINGABE.md)
- V6 · 231 JVM- und 25 Android-Tests. „Rechenblatt“ über Android dupliziert, umbenannt, gesucht und geöffnet.
- V7 · 27 lokale Deno-Tests, zwei PGlite-Durchläufe. AuthTest mit Mock-Transport in der [Android-Suite](test-results/android-v10.txt).
- V8 · 14 lokale Rechen- und Zustandsprüfungen, drei reproduzierbare CSV-Dateien. [Protokoll](research/monetization/tests.txt)
- V9 · Nach Änderung der App-Texte erneut alle 24 Prüfungen aus release/privacy/check_privacy.py bestanden. Keine abschließende Rechtsprüfung.
- V10 · 100/100 synthetische Offline-PDFs, je 234 JVM-Tests in Debug und Release, weitere 27 Android-Tests, 128 Deno-Tests, Lint ohne Fehler mit 60 Warnungen. [Details](reports/V10_QUALITAET.md)
- V11 · 20 Browserkonfigurationen bestanden. 34 Aufnahmen erfolgreich gelesen. Pilot-Auswertung mit neun und Paketprüfer mit zwölf synthetischen Fällen getestet. Kein Teilnehmer, kein Cloud-RC.
- [V3](reports/V03_SPRACHE.md) · 31 zusätzliche Tests. Zusammen mit [V7](reports/V07_BACKEND.md) und [V8](reports/V08_MONETARISIERUNG.md) jetzt [168 Deno-Tests](test-results/deno-v11.txt). Android mit sechs Auth-Fällen grün.
- V4/V10 · [33 Android-Prüfungen](test-results/android-qa.txt), je 249 JVM-Fälle, [Höhenmessung](comparisons/v4/heights.csv), wieder 100/100 identische Aufgabenblätter und [neue Lösungen](reports/V05_EINGABE.md).
- V6/V10 · [35 Android-Fälle](test-results/android-qa.txt) inklusive Profilbeschriftung und Kontrast. [Vorschau](test-results/preview-cpu.csv) dreimal pixelgleich beim Öffnen, [Kontrolle der APK](reports/V09_DATENSCHUTZ.md) und 38 Fachfälle als [Prüfkatalog](reports/V05_FACHFAELLE.md).
- V6 · [Korrektur](reports/V06_STUDIO.md) im Emulator bestätigt. Kopie 37/32, Original 37/31. Erneut je 254 JVM-Tests und [37 Android-Tests](test-results/android-qa.txt) bestanden. Die zwei separat wiederholten Dialogtests sind in der Gesamtzahl 37 enthalten.

## 30.12.2026 · Erste Wiederholung

[50 Android-Prüfungen](test-results/continuation/android-audit.txt) inklusive sieben Datenschutzfälle und Kontexterkennung. [V4-Vergleich](comparisons/continuation/revised/tests.txt), [V3 aus gespeicherter Antwort](test-results/continuation/v35-replay.txt), [lokale Fachaufgaben](test-results/continuation/v35-subjects.txt). Weitere Abnahme des optimierten Pakets läuft.

## V11-058 · Website am 31.12.2026

[Browserprüfung und Aufnahmen](marketing/site/README.md) · Arbeitskopie und isoliert entpackte ZIP in Edge jeweils 24 Layouts mit DE/EN, hell/dunkel und sechs Breiten. PNG-Export, PDF-Vergleich, Galerie, FAQ, zehn Hilfeseiten und mobile Touch-Emulation bestanden. Alle 36 Archivdateien abgeglichen. Keine externen Seitenanfragen. Keine Prüfung auf physischen Mobilgeräten.

## Optimierte Preview 8

[280 Debug-Tests](test-results/continuation/debug-tests.txt), [271 Release-Tests](test-results/continuation/release-tests.txt), [50 Android-Fälle](test-results/continuation/android-final.txt). Während des Mehrnutzerstarts traten [drei Zeitüberschreitungen](test-results/continuation/android-timeouts.txt) in PositionTest auf. Der vollständige Lauf bestand beim erneuten Versuch ohne geänderte Zeitgrenzen. [100/100 identische PDF-Eingänge im Flugmodus](test-results/continuation/corpus-final.csv) und [separate DE/EN-Fälle](test-results/continuation/android-structured.txt). Der [Export](test-results/continuation/Wasserkreislauf.pdf) der sauberen Installation hat zwei Seiten in ihren ursprünglichen Formaten.
