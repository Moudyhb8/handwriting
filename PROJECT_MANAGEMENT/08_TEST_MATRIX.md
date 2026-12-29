# Testmatrix

## Aktuelle Wiederholung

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
