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

P1 · TESTING · Teststatus: Gastpfade geprüft. Cloud- und Billingpfade offen.

Ziel: 1. BESTANDSAUFNAHME UND PRODUKT-AUDIT

Komponenten: Android / Compose, Emulator  
Abhängigkeiten: Projektstand und vorhandene Dateien

Abnahme: Alle erreichbaren Screens und Aktionen im Emulator prüfen: mit reproduzierbarem Nachweis gegen die Vorgaben in „1. BESTANDSAUFNAHME UND PRODUKT-AUDIT“ prüfen.

- Nachweis: reports/INITIAL_PRODUCT_AUDIT.md
- Offen: Abnahme ausstehend.
- Nächster Schritt: Vorhandene Umsetzung für „Alle erreichbaren Screens und Aktionen im Emulator prüfen“ prüfen und Ergebnis mit Nachweis festhalten.

## AUDIT-003 · DE/EN, Layout, Offline und Fehlerzustände im Geräteaudit prüfen

P1 · TESTING · Teststatus: DE/EN, hell/dunkel, kleines Display, Tablet, Flugmodus, Importfehler geprüft.

Ziel: 1. BESTANDSAUFNAHME UND PRODUKT-AUDIT

Komponenten: Android / Compose, Emulator  
Abhängigkeiten: Projektstand und vorhandene Dateien

Abnahme: DE/EN, Layout, Offline und Fehlerzustände im Geräteaudit prüfen: mit reproduzierbarem Nachweis gegen die Vorgaben in „1. BESTANDSAUFNAHME UND PRODUKT-AUDIT“ prüfen.

- Nachweis: screenshots/index.html
- Offen: Abnahme ausstehend.
- Nächster Schritt: Vorhandene Umsetzung für „DE/EN, Layout, Offline und Fehlerzustände im Geräteaudit prüfen“ prüfen und Ergebnis mit Nachweis festhalten.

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
