# HANDWRITING · Ergebnis der zweiten Roadmap-Fortsetzung

30. Dezember 2026 · Branch `ai_mode`, Ausgangscommit `570713d` · [Aufgabentabelle](../test-results/continuation/aufgaben.csv) · [Task Board](../04_TASK_BOARD.md) · [Persönliche Entscheidungen](../MOUDY_TODO.md)

**Die interne Android-Vorschau ist auf zwei Emulatoren installiert und geprüft. Ein Play-Release ist noch nicht möglich.** Das AAB ist unsigniert. Das für die APK verwendete Testzertifikat belegt keine Uploadberechtigung. Der produktive Serverstand weicht vom geprüften lokalen Code ab.

[APK](../../release/cloud-preview/HANDWRITING-Preview.apk) · [AAB](../../release/cloud-preview/HANDWRITING-Preview.aab) · [Testpaket als ZIP](../../release/HANDWRITING-Preview-1.0.0-8.zip) · [Prüfsumme ZIP](../../release/HANDWRITING-Preview-1.0.0-8.zip.sha256) · [Installation](../../release/cloud-preview/INSTALLATION.md) · [Galerie](../screenshots/FULL_APP_AUDIT/index.html) · [Technische Abnahme](../../release/cloud-preview/TESTBERICHT.md)

## Fortschritt der bestehenden Roadmap

| Stand | VERIFIED | TESTING | BLOCKED | NEEDS_USER | Gesamt |
|---|---:|---:|---:|---:|---:|
| Beginn | 370 | 274 | 14 | 13 | 671 |
| Nachweisstand | 462 | 182 | 14 | 13 | 671 |

92 zusätzliche Karten haben einen konkreten Nachweis. Die [Ausgangsliste](../verification/continuation/baseline.json) und der [Einzelabgleich aller 274 Karten](../test-results/continuation/aufgaben.csv) halten Umsetzung, Abnahme, Beleg, Grenze und nächste Aktion fest. Die CSV ist eine Momentaufnahme der [bestehenden Aufgaben](../tasks.json). Die Zahlen messen abgenommene Kriterien. Sie geben weder Restaufwand noch Freigabewahrscheinlichkeit an. Die technischen RC-Karten beziehen sich ausdrücklich auf das erzeugte lokale Artefakt. Eine vollständige RC1-Abnahme bleibt blockiert.

| Gruppe | Ursprünglich in Prüfung | Neu verifiziert | Weiter in Prüfung |
|---|---:|---:|---:|
| Audit und Produkt | 3 | 2 | 1 |
| V3 · Sprache | 32 | 4 | 28 |
| V4 · Handschrift | 23 | 5 | 18 |
| V5 · Eingaben und Fächer | 25 | 11 | 14 |
| V6 · Bedienung | 8 | 3 | 5 |
| V7 · Server und Zugang | 10 | 2 | 8 |
| V8 · Zahlungsabläufe | 37 | 15 | 22 |
| V9 · Datenschutz | 41 | 15 | 26 |
| V10 · Qualität | 14 | 2 | 12 |
| V11 · Store | 17 | 9 | 8 |
| RC1 · Paket | 24 | 19 | 5 |
| RC2 · Pilot | 20 | 0 | 20 |
| Play | 20 | 5 | 15 |

## Was sich am Ergebnis geändert hat

- **[Schriftvergleich ansehen](../comparisons/continuation/Schriftvergleich.pdf)** · Die Vergleichsseiten zeigen zehn n, e, 2, Z und 0, Wörter, Sätze, Zahlen, Zeiten, Tabellen und Formeln. Die Formensuche berücksichtigt Schrägstellung, Kantenverlauf, Varianten und bestätigte Wortteile. Das e ist offener, aber schmaler und mit weniger sichtbaren Grundformen vertreten. Das geschätzte Z hat einen Querstrich. Verbindungen, wiederkehrende Formen und eine persönliche 2, die an eine 6 erinnert, bleiben auffällig. [Geometrie und Grenzen](V04_FORTSETZUNG.md).
- **Erkennung** · Beim bekannten Material 24 statt 23 richtige eindeutige Treffer. Einschließlich Auswahllisten 66 statt 53 von 86. Ohne passende Referenzklasse sieben statt acht Fehlvorschläge. Auf H096 gingen eindeutige Treffer von sieben auf vier zurück, während die richtige Option in 29 statt neun Fällen verfügbar war. Auf der zuvor zurückgehaltenen Seite H024 gab es nur einen eindeutig richtigen Vorschlag und insgesamt 16 richtige Angebote unter 46 Ausschnitten. Die Dateien sind getrennt. Unabhängige Schreibende und reale Einrichtungszeiten sind nicht belegt. H024 darf künftig nicht erneut als unbekannte Probe ausgewiesen werden.
- **[Kompakte persönliche Lösung](../comparisons/continuation/v35/compact.pdf)** · Dieselbe gespeicherte V3-Antwort, dasselbe Profil aus Test 01 mit Revision 2 und gleichem Seed. 18 statt 23 Zeilen bei gleicher Schriftgröße, Formel vor der Einsetzung, vier Tabellenzeilen und Ergebnisse erhalten. [Direkter Vergleich](../comparisons/continuation/v35/Vergleich.pdf). Kürzung im lokalen Satz belegt keine Senkung der API-Kosten.
- **[Neue Fachfälle DE und EN](V03_V05_FORTSETZUNG.md)** · Der lokale Solver bearbeitet eng definierte Aufgaben, darunter lineare Systeme, bestimmte Integrale affiner Funktionen, Steigung quadratischer Funktionen, kleine Matrizen und Vektoren. Pro Sprache 13 von 14 gelöst und unabhängig geprüft, fehlendes Diagramm bewusst offen. Freie Texte und beliebige Formeln sind damit nicht allgemein gelöst. Sechs Ausgabemodi in beiden Sprachen zusammen wurden mit simulierten Antworten geprüft.
- **[Bedienung](V06_VOLLSTAENDIG.md)** · Kürzerer Start, Beispiele im Auswahldialog, bereinigte Profilaktion und mehr Kontrolle beim Notizimport. Gastzugang, 1 + 7 Profilzeichen, Freigabe mit und ohne Leserecht, gespeicherte Dateien, OCR, Kamera, Platzwarnung, Stil, Dokumente, Prozessneustart und Fokus mit TalkBack geprüft. AUDIT-003 ist belegt. AUDIT-002 bleibt wegen fehlender vollständiger Konto- und Dienstpfade offen.

## Betrieb und Schutz der Daten

- [Serverplan](V07_DEPLOYMENT.md) · Der lesende Abgleich fand zwei produktive Dienste auf Version 1 und fünf ausstehende Migrationen. Geprüft wurden lokale Auth- und Fehlerpfade, Mailvorlagen, Eingabelimits, Reservierung, Wiederholungen und parallele Buchungen. PostgreSQL 17.11 lief getrennt vom Netz. Vier Runden mit je 16 parallelen Vorgängen. Die bisherige temporäre V3-Testfunktion bleibt entfernt.
- [Play-Produkte](V08_PRODUKTE.md) · Lokale Prüfungen von Kaufstatus, Zuordnung, Bestätigung, Widerruf, Kontingent und Berechtigungen. Tarifgrenzen und Preise sind Annahmen. Keine tatsächliche Play-Kaufabnahme.
- [Datenflussgrafik](../release/privacy/datenfluss.png) · [Datenarten und Löschwege](../release/privacy/DATENFLUSS.md) · [Defensive Prüfungen](V09_DATENSCHUTZ.md). Unter anderem wurden Dateifreigaben, der Abbruch beim Kopieren, private Temporärdateien und die Bindung der Sitzung an ihren Ursprung abgesichert. 26 von 52 V9-Karten sind belegt. Anbieterfristen, öffentliche Lösch- und Supportwege, Moderationsbetrieb und die rechtliche Prüfung sind offen.
- [Store und Landingpage](V11_VORSCHAU_8.md) · [Telefon und Tablet](../marketing/tablet-v8/README.md) · [Pilotunterlagen](../../release/cloud-preview/Pilot/START.md). Der Pilot umfasst aktuell null Personen. Die separaten Formular- und Auswertungstests verwenden synthetische Daten.

## Prüfstand und Reproduktion

[280 Debug-Tests](../test-results/continuation/debug-tests.txt), [271 Release-Tests](../test-results/continuation/release-tests.txt), [50 Android-Tests](../test-results/continuation/android-final.txt) und [100 PDF-Eingaben](../test-results/continuation/corpus-final.txt) bestanden. Die drei [Zeitüberschreitungen](../test-results/continuation/android-timeouts.txt) unter Last bleiben dokumentiert. [Lint](V10_LINT.md) meldet null Fehler und 52 Warnungen. [207 Transportfälle](V10_FORTSETZUNG.md) und die 192 Fälle des Backend-Laufs überschneiden sich. Die Zahlen werden nicht addiert. Eine [zusätzliche Messung](../test-results/continuation/touch.csv) erfasst 251 sichtbare Bedienflächen in 27 Ansichten. Die instrumentierten Tests und die Bedienproben der optimierten APK sind getrennte Nachweise.

Im Android-Verzeichnis erzeugt der folgende Befehl eine separate Testkonfiguration. Er benötigt die vorhandene lokale Gradle-Konfiguration. Der Standard-Versionscode 6 bleibt dabei unverändert.

```powershell
.\gradlew.bat --offline --console=plain -PHW_LUNA=true -PHW_PREVIEW=true -I ../PROJECT_MANAGEMENT/release/preflight/cloud.gradle :app:cloudUniversal
```

Die lokalen Prüfungen im Projektstamm vergleichen Artefakte und verifizieren die fertige Lieferung. [R8-Regeln](../test-results/continuation/proguard.txt) und [Paketbericht](../test-results/continuation/cloud-preview.txt) dokumentieren die Zuordnung. Das Archiv schließt das interne Mapping aus. Das Mapping bleibt lokal im Ordner release/cloud-preview/internal. Die persönlichen Vergleichsblätter bleiben separat auf dem Entwicklungsrechner.

```powershell
python -B PROJECT_MANAGEMENT/release/preflight/cloud_report.py --preview
python -B PROJECT_MANAGEMENT/verification/continuation/package_preview.py --verify
python -B PROJECT_MANAGEMENT/verification/continuation/v35_review.py
```

Es gab in dieser Fortsetzung keine neue Modellanfrage, keine zusätzliche Modellgebühr, keinen echten Kauf, keine produktive Bereitstellung, keinen Play-Upload und keinen Git-Push. Ohne externe Freigabe bleibt als nächste technische Vertiefung die Zuordnung auf zusätzlichen, getrennt beschrifteten Schriftseiten. Für die spätere Betriebsfreigabe gelten die [persönlichen Entscheidungen](../MOUDY_TODO.md) und die [Release-Checkliste](../09_RELEASE_CHECKLIST.md).
