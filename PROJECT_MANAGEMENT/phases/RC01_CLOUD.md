# RC01_CLOUD

[Vollständiger Auftrag](../01_MASTER_ROADMAP.md) · [Task Board](../04_TASK_BOARD.md)

## RC01-001 · Abnahme · RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

P0 · BLOCKED · Teststatus: Live-V3-Vergleich, lokale Kauf- und Signaturprüfungen, Updateprobe mit zwei optimierten APKs und PDF-Vergleich.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: V03-041 und Play-/Backend-Abnahme

Abnahme: Abnahme · RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: reports/RC01_UPDATE.md
- Offen: Play-Einrichtung, Upload-Signatur, Serverabnahme und vollständige Testkäufe fehlen.
- Nächster Schritt: Play-Eintrag, Upload-Zertifikat und Testprodukte einrichten. Serverseitige Migrationen und Funktionsstand vor der Verteilung abgleichen. Danach Kaufprüfung und Upgrade über den Testtrack, anschließend Pilot mit Einwilligung.

## RC01-002 · Release-Build

P0 · TESTING · Teststatus: Lokaler R8-Build, bundletool validate, APK aus AAB, Neuinstallation im Flugmodus und DE/EN-Beispiel-PDFs. Siehe Einzelbefunde.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Release-Build: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: reports/RC01_PROBELAUF.md
- Offen: Testcode 6, Testsignatur, 4-KiB-Laufzeit, keine echte Cloud- oder Play-Prüfung.
- Nächster Schritt: Nach Freigabe am echten Cloud-Kandidaten nachprüfen.

## RC01-003 · R8

P0 · TESTING · Teststatus: Lokaler R8-Build, bundletool validate, APK aus AAB, Neuinstallation im Flugmodus und DE/EN-Beispiel-PDFs. Siehe Einzelbefunde.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: R8: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: reports/RC01_PROBELAUF.md
- Offen: Testcode 6, Testsignatur, 4-KiB-Laufzeit, keine echte Cloud- oder Play-Prüfung.
- Nächster Schritt: Nach Freigabe am echten Cloud-Kandidaten nachprüfen.

## RC01-004 · ProGuard-Regeln

P0 · TESTING · Teststatus: Lokaler R8-Build, bundletool validate, APK aus AAB, Neuinstallation im Flugmodus und DE/EN-Beispiel-PDFs. Siehe Einzelbefunde.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: ProGuard-Regeln: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: reports/RC01_PROBELAUF.md
- Offen: Testcode 6, Testsignatur, 4-KiB-Laufzeit, keine echte Cloud- oder Play-Prüfung.
- Nächster Schritt: Nach Freigabe am echten Cloud-Kandidaten nachprüfen.

## RC01-005 · Release-Manifest

P0 · TESTING · Teststatus: Lokaler R8-Build, bundletool validate, APK aus AAB, Neuinstallation im Flugmodus und DE/EN-Beispiel-PDFs. Siehe Einzelbefunde.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Release-Manifest: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: reports/RC01_PROBELAUF.md
- Offen: Testcode 6, Testsignatur, 4-KiB-Laufzeit, keine echte Cloud- oder Play-Prüfung.
- Nächster Schritt: Nach Freigabe am echten Cloud-Kandidaten nachprüfen.

## RC01-006 · Berechtigungen

P0 · TESTING · Teststatus: Lokaler R8-Build, bundletool validate, APK aus AAB, Neuinstallation im Flugmodus und DE/EN-Beispiel-PDFs. Siehe Einzelbefunde.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Berechtigungen: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: reports/RC01_PROBELAUF.md
- Offen: Testcode 6, Testsignatur, 4-KiB-Laufzeit, keine echte Cloud- oder Play-Prüfung.
- Nächster Schritt: Nach Freigabe am echten Cloud-Kandidaten nachprüfen.

## RC01-007 · Signierungsvoraussetzungen

P0 · NEEDS_USER · Teststatus: 27 synthetische Prüfungen und Vergleich des Testzertifikats beider APKs.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: RELEASE-006

Abnahme: Signierungsvoraussetzungen: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: reports/RC01_SIGNIERUNG.md
- Offen: Zuordnung zum Play-Eintrag und der Upload-Schlüssel sind offen.
- Nächster Schritt: Upload-Zertifikat aus dem bestätigten Play-Eintrag mit lokaler Signierkonfiguration abgleichen.

## RC01-008 · AAB-Validierung

P0 · TESTING · Teststatus: Lokaler R8-Build, bundletool validate, APK aus AAB, Neuinstallation im Flugmodus und DE/EN-Beispiel-PDFs. Siehe Einzelbefunde.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: AAB-Validierung: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: reports/RC01_PROBELAUF.md
- Offen: Testcode 6, Testsignatur, 4-KiB-Laufzeit, keine echte Cloud- oder Play-Prüfung.
- Nächster Schritt: Nach Freigabe am echten Cloud-Kandidaten nachprüfen.

## RC01-009 · APK-Validierung

P0 · TESTING · Teststatus: Lokaler R8-Build, bundletool validate, APK aus AAB, Neuinstallation im Flugmodus und DE/EN-Beispiel-PDFs. Siehe Einzelbefunde.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: APK-Validierung: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: reports/RC01_PROBELAUF.md
- Offen: Testcode 6, Testsignatur, 4-KiB-Laufzeit, keine echte Cloud- oder Play-Prüfung.
- Nächster Schritt: Nach Freigabe am echten Cloud-Kandidaten nachprüfen.

## RC01-010 · Versionsnummer

P0 · TESTING · Teststatus: Lokaler R8-Build, bundletool validate, APK aus AAB, Neuinstallation im Flugmodus und DE/EN-Beispiel-PDFs. Siehe Einzelbefunde.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Versionsnummer: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: reports/RC01_PROBELAUF.md
- Offen: Testcode 6, Testsignatur, 4-KiB-Laufzeit, keine echte Cloud- oder Play-Prüfung.
- Nächster Schritt: Nach Freigabe am echten Cloud-Kandidaten nachprüfen.

## RC01-011 · Versionscode

P0 · TESTING · Teststatus: Lokaler R8-Build, bundletool validate, APK aus AAB, Neuinstallation im Flugmodus und DE/EN-Beispiel-PDFs. Siehe Einzelbefunde.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Versionscode: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: reports/RC01_PROBELAUF.md
- Offen: Testcode 6, Testsignatur, 4-KiB-Laufzeit, keine echte Cloud- oder Play-Prüfung.
- Nächster Schritt: Nach Freigabe am echten Cloud-Kandidaten nachprüfen.

## RC01-012 · Ziel-API

P0 · TESTING · Teststatus: Lokaler R8-Build, bundletool validate, APK aus AAB, Neuinstallation im Flugmodus und DE/EN-Beispiel-PDFs. Siehe Einzelbefunde.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Ziel-API: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: reports/RC01_PROBELAUF.md
- Offen: Testcode 6, Testsignatur, 4-KiB-Laufzeit, keine echte Cloud- oder Play-Prüfung.
- Nächster Schritt: Nach Freigabe am echten Cloud-Kandidaten nachprüfen.

## RC01-013 · Native Bibliotheken

P0 · TESTING · Teststatus: Lokaler R8-Build, bundletool validate, APK aus AAB, Neuinstallation im Flugmodus und DE/EN-Beispiel-PDFs. Siehe Einzelbefunde.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Native Bibliotheken: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: reports/RC01_PROBELAUF.md
- Offen: Testcode 6, Testsignatur, 4-KiB-Laufzeit, keine echte Cloud- oder Play-Prüfung.
- Nächster Schritt: Nach Freigabe am echten Cloud-Kandidaten nachprüfen.

## RC01-014 · 16-KB-Kompatibilität, soweit relevant

P0 · TESTING · Teststatus: Lokaler R8-Build, bundletool validate, APK aus AAB, Neuinstallation im Flugmodus und DE/EN-Beispiel-PDFs. Siehe Einzelbefunde.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: 16-KB-Kompatibilität, soweit relevant: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: reports/RC01_PROBELAUF.md
- Offen: Testcode 6, Testsignatur, 4-KiB-Laufzeit, keine echte Cloud- oder Play-Prüfung.
- Nächster Schritt: Nach Freigabe am echten Cloud-Kandidaten nachprüfen.

## RC01-015 · Supabase-Konfiguration

P0 · TESTING · Teststatus: Lokaler R8-Build, bundletool validate, APK aus AAB, Neuinstallation im Flugmodus und DE/EN-Beispiel-PDFs. Siehe Einzelbefunde.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Supabase-Konfiguration: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: reports/RC01_PROBELAUF.md
- Offen: Testcode 6, Testsignatur, 4-KiB-Laufzeit, keine echte Cloud- oder Play-Prüfung.
- Nächster Schritt: Nach Freigabe am echten Cloud-Kandidaten nachprüfen.

## RC01-016 · KI-Funktionen

P0 · TESTING · Teststatus: Eine echte V3-Antwort und erneuter Android-Satz aus derselben Antwort.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Isolierter Serverstand

Abnahme: KI-Funktionen: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: ../Ergebnis_V3/Testbericht_V3.md
- Offen: Einzelversuch abgeschlossen, Produktionsfunktion weiter v1. Keine produktive Cloud-Abnahme.
- Nächster Schritt: Serverstand mit Migrationen, Kostenlimit und beiden Aktionen im freigegebenen Ziel abnehmen.

## RC01-017 · Authentifizierung

P0 · BLOCKED · Teststatus: Offline-Tests der Serveraktionen und simulierte Authentifizierung.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Isolierter Serverstand

Abnahme: Authentifizierung: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: reports/V07_BACKEND.md
- Offen: Isolierter Release-Endpunkt und Testzugang fehlen.
- Nächster Schritt: Zuerst Serverversion und Limits prüfen. Danach reale Anmelde- und Modellabläufe im Testprojekt.

## RC01-018 · Billing

P0 · BLOCKED · Teststatus: Lokale Verifikation und simulierte Benachrichtigungen geprüft.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: RELEASE-021

Abnahme: Billing: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: reports/V08_RTDN.md
- Offen: Kein produktiver Kaufpfad, Testtrack und Produkte offen.
- Nächster Schritt: Nach Tarifentscheidung Kauf, Wiederherstellung und Entzug im Testtrack prüfen.

## RC01-019 · Datenschutz

P0 · NEEDS_USER · Teststatus: Lokaler Datenfluss und Entwürfe geprüft.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: RELEASE-013

Abnahme: Datenschutz: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: reports/V09_DATENSCHUTZ.md
- Offen: Bestätigte Kontaktdaten, Fristen und öffentliche URLs fehlen.
- Nächster Schritt: Betreiber bestätigt Datenfluss und Kontakt. Abschließend am finalen Paket prüfen.

## RC01-020 · Deutsch und Englisch

P0 · TESTING · Teststatus: Lokaler R8-Build, bundletool validate, APK aus AAB, Neuinstallation im Flugmodus und DE/EN-Beispiel-PDFs. Siehe Einzelbefunde.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Deutsch und Englisch: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: reports/RC01_PROBELAUF.md
- Offen: Testcode 6, Testsignatur, 4-KiB-Laufzeit, keine echte Cloud- oder Play-Prüfung.
- Nächster Schritt: Nach Freigabe am echten Cloud-Kandidaten nachprüfen.

## RC01-021 · Installierbarer Test-APK

P0 · TESTING · Teststatus: Lokaler R8-Build, bundletool validate, APK aus AAB, Neuinstallation im Flugmodus und DE/EN-Beispiel-PDFs. Siehe Einzelbefunde.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Installierbarer Test-APK: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: reports/RC01_PROBELAUF.md
- Offen: Testcode 6, Testsignatur, 4-KiB-Laufzeit, keine echte Cloud- oder Play-Prüfung.
- Nächster Schritt: Nach Freigabe am echten Cloud-Kandidaten nachprüfen.

## RC01-022 · Release-AAB

P0 · TESTING · Teststatus: Lokaler R8-Build, bundletool validate, APK aus AAB, Neuinstallation im Flugmodus und DE/EN-Beispiel-PDFs. Siehe Einzelbefunde.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Release-AAB: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: reports/RC01_PROBELAUF.md
- Offen: Testcode 6, Testsignatur, 4-KiB-Laufzeit, keine echte Cloud- oder Play-Prüfung.
- Nächster Schritt: Nach Freigabe am echten Cloud-Kandidaten nachprüfen.

## RC01-023 · R8-Mapping

P0 · TESTING · Teststatus: Lokaler R8-Build, bundletool validate, APK aus AAB, Neuinstallation im Flugmodus und DE/EN-Beispiel-PDFs. Siehe Einzelbefunde.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: R8-Mapping: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: reports/RC01_PROBELAUF.md
- Offen: Testcode 6, Testsignatur, 4-KiB-Laufzeit, keine echte Cloud- oder Play-Prüfung.
- Nächster Schritt: Nach Freigabe am echten Cloud-Kandidaten nachprüfen.

## RC01-024 · Prüfsummen

P0 · TESTING · Teststatus: Lokaler R8-Build, bundletool validate, APK aus AAB, Neuinstallation im Flugmodus und DE/EN-Beispiel-PDFs. Siehe Einzelbefunde.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Prüfsummen: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: reports/RC01_PROBELAUF.md
- Offen: Testcode 6, Testsignatur, 4-KiB-Laufzeit, keine echte Cloud- oder Play-Prüfung.
- Nächster Schritt: Nach Freigabe am echten Cloud-Kandidaten nachprüfen.

## RC01-025 · Testbericht

P0 · TESTING · Teststatus: Lokaler R8-Build, bundletool validate, APK aus AAB, Neuinstallation im Flugmodus und DE/EN-Beispiel-PDFs. Siehe Einzelbefunde.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Testbericht: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: reports/RC01_PROBELAUF.md
- Offen: Testcode 6, Testsignatur, 4-KiB-Laufzeit, keine echte Cloud- oder Play-Prüfung.
- Nächster Schritt: Nach Freigabe am echten Cloud-Kandidaten nachprüfen.

## RC01-026 · Bekannten Problemen

P0 · TESTING · Teststatus: Lokaler R8-Build, bundletool validate, APK aus AAB, Neuinstallation im Flugmodus und DE/EN-Beispiel-PDFs. Siehe Einzelbefunde.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Bekannten Problemen: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: reports/RC01_PROBELAUF.md
- Offen: Testcode 6, Testsignatur, 4-KiB-Laufzeit, keine echte Cloud- oder Play-Prüfung.
- Nächster Schritt: Nach Freigabe am echten Cloud-Kandidaten nachprüfen.

## RC01-027 · Screenshot-Galerie

P0 · TESTING · Teststatus: 12 synthetische Tests des Paketprüfers.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Screenshot-Galerie: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: release/preflight/README.md
- Offen: Kein reales Cloud-Paket. Vorprüfung der Werkzeuge.
- Nächster Schritt: Nur nach Erfüllung der Freigabekriterien am echten Kandidaten prüfen.

## RC01-028 · Installationsanleitung

P0 · TESTING · Teststatus: 12 synthetische Tests des Paketprüfers.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Installationsanleitung: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: release/preflight/README.md
- Offen: Kein reales Cloud-Paket. Vorprüfung der Werkzeuge.
- Nächster Schritt: Nur nach Erfüllung der Freigabekriterien am echten Kandidaten prüfen.

## RC01-029 · Pilotplan

P0 · VERIFIED · Teststatus: Neun Tests der Auswertung, zehn Aufgaben und zehn Kriterien je Sprache.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Pilotplan: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: release/pilot/PILOT.md
- Offen: Keine Teilnehmer. In das spätere Paket aufnehmen.
- Nächster Schritt: Bei Änderungen am betroffenen Ablauf wiederholen.

## RC01-030 · Google-Play-Checkliste

P0 · TESTING · Teststatus: 12 synthetische Tests des Paketprüfers.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Google-Play-Checkliste: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: release/preflight/README.md
- Offen: Kein reales Cloud-Paket. Vorprüfung der Werkzeuge.
- Nächster Schritt: Nur nach Erfüllung der Freigabekriterien am echten Kandidaten prüfen.
