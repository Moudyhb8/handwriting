# AUDIT

[Vollständiger Auftrag](../01_MASTER_ROADMAP.md) · [Task Board](../04_TASK_BOARD.md)

## AUDIT-001 · Repository und vorhandene Nachweise inventarisieren

P1 · VERIFIED · Teststatus: Projektdateien, Gradle, Git-Arbeitsbaum, archivierte Releases und Testnachweise inventarisiert.

Ziel: 1. BESTANDSAUFNAHME UND PRODUKT-AUDIT

Komponenten: Android / Compose, Emulator  
Abhängigkeiten: Projektstand und vorhandene Dateien

Abnahme: Repository und vorhandene Nachweise inventarisieren: mit reproduzierbarem Nachweis gegen die Vorgaben in „1. BESTANDSAUFNAHME UND PRODUKT-AUDIT“ prüfen.

- Nachweis: reports/INITIAL_PRODUCT_AUDIT.md
- Offen: Arbeitsstand mit lokalen Änderungen. Alte Releases bleiben getrennt.
- Nächster Schritt: Bei Änderungen am betroffenen Ablauf wiederholen.

## AUDIT-002 · Alle erreichbaren Screens und Aktionen im Emulator prüfen

P1 · VERIFIED · Teststatus: 118 frühere Ansichten, beide Gastpfade und 44 neue Bildschirmaufnahmen. Bestätigtes Konto, frische Meldung und Löschung jetzt im isolierten Android-Ablauf in DE und EN durchlaufen.

Ziel: 1. BESTANDSAUFNAHME UND PRODUKT-AUDIT

Komponenten: Android / Compose, Emulator  
Abhängigkeiten: Projektstand und vorhandene Dateien

Abnahme: Alle erreichbaren Screens und Aktionen im Emulator prüfen: mit reproduzierbarem Nachweis gegen die Vorgaben in „1. BESTANDSAUFNAHME UND PRODUKT-AUDIT“ prüfen.

- Nachweis: reports/V06_VOLLSTAENDIG.md
- Offen: Für die erreichbaren lokalen Zustände. Produktive Anbieter, Play-Kauf und hörbare Bedienung sind getrennt.
- Nächster Schritt: Bei neuem Release die gesamte Navigation erneut aufnehmen.

## AUDIT-003 · DE/EN, Layout, Offline und Fehlerzustände im Geräteaudit prüfen

P1 · VERIFIED · Teststatus: DE und EN, Export, 30 Gerätevarianten, Flugmodus, fehlende Rechte, leeres Bild und gesperrter Export nachgewiesen.

Ziel: 1. BESTANDSAUFNAHME UND PRODUKT-AUDIT

Komponenten: Android / Compose, Emulator  
Abhängigkeiten: Projektstand und vorhandene Dateien

Abnahme: DE/EN, Layout, Offline und Fehlerzustände im Geräteaudit prüfen: mit reproduzierbarem Nachweis gegen die Vorgaben in „1. BESTANDSAUFNAHME UND PRODUKT-AUDIT“ prüfen.

- Nachweis: reports/V06_VOLLSTAENDIG.md
- Offen: Emulatorprüfung auf API 37.
- Nächster Schritt: Bei Änderungen am Ablauf beide Sprachpfade wiederholen.

## AUDIT-004 · Navigierbare Galerie und Bericht für Erstnutzer, Rückkehrer und zahlende Nutzer

P1 · VERIFIED · Teststatus: Lokale Galerie mit Originalbildern. Drei Nutzerperspektiven mit beobachteten Grenzen.

Ziel: 1. BESTANDSAUFNAHME UND PRODUKT-AUDIT

Komponenten: Android / Compose, Emulator  
Abhängigkeiten: Projektstand und vorhandene Dateien

Abnahme: Navigierbare Galerie und Bericht für Erstnutzer, Rückkehrer und zahlende Nutzer: mit reproduzierbarem Nachweis gegen die Vorgaben in „1. BESTANDSAUFNAHME UND PRODUKT-AUDIT“ prüfen.

- Nachweis: screenshots/index.html · reports/INITIAL_PRODUCT_AUDIT.md
- Offen: Keine offenen Punkte für dieses Prüfkriterium.
- Nächster Schritt: Bei Änderung der Grundlage erneut prüfen.

## AUDIT-005 · Getippte Android-PDF mit seitenweiter Schnittmaske im Originalformat umwandeln

P1 · VERIFIED · Teststatus: Seitenweite und echte Schnittmaske getrennt geprüft. Originalfixture auf Android exportiert.

Ziel: Unter Android gedruckte Text-PDF in der eigenen Handschrift speichern

Komponenten: PageLayers.kt, PositionTest.kt  
Abhängigkeiten: Reproduktion mit verification/typed.pdf

Abnahme: Beide Seiten konvertierbar, echte Ausschnittmasken weiterhin geschützt.

- Nachweis: test-results/android-continuation.txt · test-results/Android-Druck-Ausgabe.pdf
- Offen: Keine offenen Punkte für dieses Prüfkriterium.
- Nächster Schritt: Bei Änderung der Grundlage erneut prüfen.
