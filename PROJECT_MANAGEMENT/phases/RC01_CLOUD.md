# RC01_CLOUD

[Vollständiger Auftrag](../01_MASTER_ROADMAP.md) · [Task Board](../04_TASK_BOARD.md)

## RC01-001 · Abnahme · RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

P0 · BLOCKED · Teststatus: Optimierte Vorschau 8 aus AAB lokal installiert und als Update mit Dokumenten geprüft. 118 Aufnahmen, drei neue Release-Exporte und geprüfte SHA-256-Listen.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: V03-041 und Play-/Backend-Abnahme

Abnahme: Abnahme · RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: reports/CONTINUATION_02.md
- Offen: Serverabnahme und SMTP, Play-Konfiguration, Testkäufe, 16-KiB-Laufzeit und Upload-Signatur fehlen.
- Nächster Schritt: Betreiberentscheidungen mit MOUDY_TODO abgleichen. Nur freigegebene Betriebs- und Paketprüfungen durchführen.

## RC01-002 · Release-Build

P0 · VERIFIED · Teststatus: Optimierter Release mit OCR, HW_LUNA und eigener Preview-Konfiguration gebaut.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Release-Build: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: test-results/continuation/preview-final.txt
- Offen: Separater lokaler Kandidat.
- Nächster Schritt: Finale Play-Konfiguration erneut bauen.

## RC01-003 · R8

P0 · VERIFIED · Teststatus: R8-Durchlauf samt Zuordnung und Prüfung auf entfernte EST-Klassen.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: R8: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: test-results/continuation/cloud-preview.txt
- Offen: Gilt für den geprüften Paketstand.
- Nächster Schritt: Zuordnung pro späterem Build aufbewahren.

## RC01-004 · ProGuard-Regeln

P0 · VERIFIED · Teststatus: 47 von 47 App-Serializern mit unverändertem Namen im Mapping. Die optimierte App importiert Vorlagen, Notizen, PDF und Bilder und öffnet gespeicherte Dokumente nach dem Update.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: ProGuard-Regeln: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: test-results/continuation/proguard.txt
- Offen: Laufzeitprüfung der Regeln auf den abgedeckten lokalen Wegen.
- Nächster Schritt: Bei Änderungen an Reflexion oder Serialisierung wiederholen.

## RC01-005 · Release-Manifest

P0 · VERIFIED · Teststatus: Paket, Zielfassung, Backupressourcen, Dienst, Provider und Netzwerk am kompilierten Manifest kontrolliert.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Release-Manifest: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: test-results/continuation/check_apk-privacy.txt
- Offen: Keine Betriebsfreigabe.
- Nächster Schritt: Vor der Auslieferung das signierte Paket erneut auslesen.

## RC01-006 · Berechtigungen

P0 · VERIFIED · Teststatus: Internet, Netzwerkstatus und interne Empfängerberechtigung. Kein pauschales Speicher-, Kamera- oder Kaufrecht.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Berechtigungen: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: test-results/continuation/cloud-preview.txt
- Offen: Ändert sich bei Aktivierung des Play-Clients.
- Nächster Schritt: Bei Billing-Einbindung erneut auslesen.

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

P0 · VERIFIED · Teststatus: Unsigniertes AAB mit bundletool validiert, Zuordnung und Inhalt mit Universal-APK abgeglichen.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: AAB-Validierung: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: test-results/continuation/cloud-preview.txt
- Offen: Upload-Signatur separat offen.
- Nächster Schritt: Nach Signierung erneut validieren.

## RC01-009 · APK-Validierung

P0 · VERIFIED · Teststatus: Testsignatur und zipalign -P 16 sowie DEX und native Inhalte geprüft.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: APK-Validierung: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: test-results/continuation/cloud-preview.txt
- Offen: Keine Play-Signatur.
- Nächster Schritt: Auf dem späteren Play-Paket wiederholen.

## RC01-010 · Versionsnummer

P0 · VERIFIED · Teststatus: Manifest und Ausgaben der Vorschau tragen 1.0.0.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Versionsnummer: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: test-results/continuation/cloud-preview.txt
- Offen: Name der Vorschau.
- Nächster Schritt: Mit der endgültigen Play-Version abgleichen.

## RC01-011 · Versionscode

P0 · TESTING · Teststatus: Isolierter Code 8 nach 7, reguläres Gradle weiterhin 6.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Versionscode: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: test-results/continuation/cloud-preview.txt
- Offen: Freier Code in Play unbestätigt.
- Nächster Schritt: Nach Console-Zugang Code abgleichen und setzen.

## RC01-012 · Ziel-API

P0 · VERIFIED · Teststatus: Ziel-API 36 und Minimum 26 im tatsächlichen Build geprüft.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Ziel-API: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: test-results/continuation/cloud-preview.txt
- Offen: Play-Regeln zum späteren Upload erneut prüfen.
- Nächster Schritt: Vor Veröffentlichung abgleichen.

## RC01-013 · Native Bibliotheken

P0 · VERIFIED · Teststatus: Je drei native Bibliotheken für vier Architekturen im Paket und in der APK verglichen.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Native Bibliotheken: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: test-results/continuation/cloud-preview.txt
- Offen: Keine Ausführung auf jeder ABI.
- Nächster Schritt: Auf physischen ARM-Geräten wiederholen.

## RC01-014 · 16-KB-Kompatibilität, soweit relevant

P0 · TESTING · Teststatus: Statisch im Kontenbuild ZIP-Ausrichtung und alle zwölf nativen Bibliotheken geprüft. Nur Laufzeit mit 4096 Byte vorhanden.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: 16-KB-Kompatibilität, soweit relevant: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: test-results/continuation/cloud-preview.txt
- Offen: Kein 16-KiB-System im installierten SDK. Die Play-Ausgabe ist separat zu prüfen.
- Nächster Schritt: Auf geeignetem 16-KiB-System installieren, OCR und PDF prüfen.

## RC01-015 · Supabase-Konfiguration

P0 · TESTING · Teststatus: Konfigurierter Projektursprung und Live-Inventar abgeglichen.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Supabase-Konfiguration: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: reports/V07_DEPLOYMENT.md
- Offen: Zwei aktive Funktionen v1 und fünf ausstehende Migrationen.
- Nächster Schritt: Nur mit expliziter Freigabe den gestuften Abgleich durchführen.

## RC01-016 · KI-Funktionen

P0 · TESTING · Teststatus: Vorhandene echte Antwort mit aktuellem Renderer gesetzt, weitere Fälle simuliert.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Isolierter Serverstand

Abnahme: KI-Funktionen: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: reports/V03_V05_FORTSETZUNG.md
- Offen: Keine frische Modellabnahme des Releasepfads.
- Nächster Schritt: Nach Freigaben beide echten Aktionen im Kandidaten prüfen.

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

P0 · TESTING · Teststatus: Kontoabläufe, Meldungen, lokale Testmails, Hilfeseiten und Fachaufgaben DE und EN inklusive Android-Export geprüft.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Deutsch und Englisch: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: reports/V07_KONTEN.md
- Offen: Anbieterfehler, echter Mailanbieter und Play-Oberfläche sprachlich nicht abgenommen.
- Nächster Schritt: Live-Zustände beider Sprachen nach Freigabe prüfen.

## RC01-021 · Installierbarer Test-APK

P0 · VERIFIED · Teststatus: APK aus dem geprüften Bundle im Flugmodus frisch installiert. Hash am Gerät verglichen.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Installierbarer Test-APK: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: test-results/continuation/fresh.txt
- Offen: Testzertifikat.
- Nächster Schritt: Verteilung nur nach Freigabe.

## RC01-022 · Release-AAB

P0 · VERIFIED · Teststatus: Unsigniertes Release-AAB der Vorschau erzeugt und validiert, 30.805.022 Byte.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Release-AAB: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: test-results/continuation/cloud-preview.txt
- Offen: Technische Ausgabe. Play-Signatur bleibt offen.
- Nächster Schritt: Endgültiges Bundle mit gewähltem Upload-Zertifikat neu erzeugen.

## RC01-023 · R8-Mapping

P0 · VERIFIED · Teststatus: 53.170.231 Byte R8-Mapping lokal vorhanden, eingebettete Fassung identisch.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: R8-Mapping: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: test-results/continuation/cloud-preview.txt
- Offen: Nur im internen Ordner.
- Nächster Schritt: Zuordnung beim jeweiligen Entwicklerbuild aufbewahren.

## RC01-024 · Prüfsummen

P0 · VERIFIED · Teststatus: 161 lokale Dateien und alle 160 Nutzdateien des ZIP per SHA-256 abgeglichen.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Prüfsummen: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: ../release/cloud-preview/SHA256SUMS.txt
- Offen: Internes Mapping absichtlich nur lokal.
- Nächster Schritt: Beim nächsten Paket neu erzeugen.

## RC01-025 · Testbericht

P0 · VERIFIED · Teststatus: Testbericht mit Paketdaten, Installationsbelegen, PDF-Ausgaben und offenen Voraussetzungen abgeglichen.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Testbericht: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: ../release/cloud-preview/TESTBERICHT.md
- Offen: Gilt nur für Version 8.
- Nächster Schritt: Für den späteren Cloud-Kandidaten aktualisieren.

## RC01-026 · Bekannten Problemen

P0 · VERIFIED · Teststatus: Erkennung, Darstellung, Geräte-, Server- und Freigabegrenzen im Paket dokumentiert.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Bekannten Problemen: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: ../release/cloud-preview/EINSCHRAENKUNGEN.md
- Offen: Offene Fehler bleiben als Prüfkarten bestehen.
- Nächster Schritt: Nach jeder Abnahme nachführen.

## RC01-027 · Screenshot-Galerie

P0 · VERIFIED · Teststatus: Beide lokalen Galerien in Edge offline mit DE und EN, Vergleich, Tastatur und zwei Breiten geprüft.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Screenshot-Galerie: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: test-results/continuation/gallery-check.txt
- Offen: 118 Bilder einschließlich zwei Vergleichen aus 7.
- Nächster Schritt: Nach Änderungen am Paket neu aufnehmen.

## RC01-028 · Installationsanleitung

P0 · VERIFIED · Teststatus: Anleitung mit Hashprüfung, isoliertem Testgerät und reproduzierbaren Beispieldateien, Neuinstallation belegt.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Installationsanleitung: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: ../release/cloud-preview/INSTALLATION.md
- Offen: Keine Installation über privaten Bestandsdaten.
- Nächster Schritt: Nach Signaturwechsel aktualisieren.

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

P0 · VERIFIED · Teststatus: Checkliste mit konkreten Paketnachweisen, Betreiberpunkten und offenen Freigaben abgeglichen.

Ziel: RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE

Komponenten: release/cloud-rc1, Gradle  
Abhängigkeiten: Bestandsaufnahme

Abnahme: Google-Play-Checkliste: mit reproduzierbarem Nachweis gegen die Vorgaben in „RC1 CLOUD – ERSTER VOLLSTÄNDIGER RELEASE CANDIDATE“ prüfen.

- Nachweis: 09_RELEASE_CHECKLIST.md
- Offen: Checkliste ist keine abgeschlossene Play-Abnahme.
- Nächster Schritt: Offene Punkte am echten Kandidaten bestätigen.
