# Änderungen

## 29. Dezember 2026

- Dauerhaften Arbeitsstand mit exakter Auftragskopie, Aufgabenkarten und automatisch erzeugter Übergabe eingerichtet.
- Schrifteinrichtung um eine gezielte Ergänzungsvorlage erweitert. Die Auswahl beschränkt Vorschau und PDF auf dieselben benötigten Zeichen. Bestehende Seitenmarkierungen bleiben lesbar.
- Rücknavigation in Registrierung und Passwortwiederherstellung korrigiert.
- Visuellen Gast-Audit und Referenzinventur begonnen. [Audit](reports/INITIAL_PRODUCT_AUDIT.md) · [Referenzen](research/REFERENCE_AUDIT.md)
- Notizenimport korrigiert. Zwei Striche eines Gleichheitszeichens bleiben zusammen. Duplikate belegen keine zusätzlichen Variantenplätze.
- Papierhelligkeit, blasse und farbige Stifte, harte Schatten und leicht gedrehte Karos werden lokal berücksichtigt. Die Texterkennung nutzt dasselbe bereinigte Bild.
- Unscharfe Ausschnitte erhalten einen Hinweis. Vorschläge aus PDF und OCR müssen vor der unveränderten Übernahme bestätigt werden. Ein Zuschnitt verwirft den ursprünglichen Zeilenvorschlag.
- Gezielte Ergänzungen für Mathematik und Text folgen in den Profildetails und in der Vorlage derselben Reihenfolge.
- Die Übergabe erfasst Änderungen durch die Statusaktualisierung selbst. Drei isolierte [Wiederanlauftests](test-results/sync.txt) prüfen die Fortschrittsdateien.
- Perspektivkorrektur für ein einzelnes großes Blatt auf dunkler Fläche und lokale Warnungen bei kleinen, zu schwachen oder angeschnittenen Proben ergänzt.
- Versetzte i-Punkte werden bei eindeutiger Nachbarschaft mit dem Stamm ausgeschnitten. Bereits bestätigte Buchstabenverbindungen stehen auch beim lokalen Formvergleich zur Verfügung.
- Große seitliche Zeichnungen neben mehreren Zeilen erscheinen separat. Die automatische Auswahl für die lokale Einzelprüfung und für Luna lässt erkannte Skizzen aus.
- Der lokale Formvergleich nutzt zwei Rasterauflösungen, berücksichtigt nur brauchbare Proben und weist widersprüchlich beschriftete Tintenmuster zurück.
- Isolierte Punkte aus 2 × 2 Pixeln bleiben beim Ausdünnen im PDF-Renderer erhalten.
- Portable Strichprofile erhalten einzelne Stiftkontakte zusätzlich zu einem gezeichneten Pfad. Die Zielstärke verschiedener Masken wurde auf einer Renderkopie überprüft.
- V4-Variantenwahl, Scanreste und offene Null korrigiert. Strukturformeln und Tabellenergebnis im Lösungsblatt repariert. [Vergleich](reports/V04_VERGLEICH.md)
- V4.4 · Lokaler SQLite-Katalog und CSV für 100 Seiten. Keine kommerziell freigegebenen Referenzen.
- V5 · Bilder, Kamera, Teilen, manuelle Korrektur, OCR, drei Antwortmodi und Matrixsatz. [Bericht](reports/V05_EINGABE.md)
- V6 · Dokumentenliste, Suche, Sortierung, Kopien mit eigener Ebene und optionales Beispiel vor der Einrichtung. [Bericht](reports/V06_STUDIO.md)
- V7 · Zwölf Mailvorlagen, isolierte Datenbank- und Funktionsprüfungen, zwei Android-Auth-Tests. [Nachweise](reports/V07_BACKEND.md)
- V8 · Konfigurierbare Tarifhypothesen mit Szenariorechnung und Quellen. [Bericht](reports/V08_MONETARISIERUNG.md)
- V9 · Datenschutz- und Löschentwürfe DE/EN, technische Bestandsaufnahme und aktualisierte Hinweise zur Bildauswahl und ML Kit. [Bericht](reports/V09_DATENSCHUTZ.md)
- V10 · Punkt-vor-Strich bei drei Operanden ergänzt. Dieselben 100 Blätter auf Android erneut geprüft. Fehler im Netzwerk-Manifest korrigiert und Startseite an Querformat und große Schrift angepasst. [Bericht](reports/V10_QUALITAET.md)
- V11 · Lokale Produktseiten, Marktvergleich, Suchbegriffe, 30-Tage-Plan, 14 Store-Aufnahmen und DE/EN-Vorlagen. [Übersicht](reports/V11_STORE.md)
- V3/V5/V7/V8 · Sprachprüfung und Tokenzählung, Statistik und 2×2-Systeme, Schutz vor doppelter Abrechnung und lokale Play-Zuordnung ergänzt. Keine produktive Ausführung.
- V4 · [PDF-InkList](test-results/skeleton.md) bewahrt jetzt einzelne Stiftkontakte in Buchstaben. Test mit eigenem Vorlagenblatt und Prüfung des bisherigen Vektorimports bestanden.
- V6 · Kopie der Scanlösung in blauer Tinte auf Karos exportiert, Android-Teilen geöffnet und gespeicherte Fassung nach Prozessende bestätigt. [Belege](reports/V06_STUDIO.md)
- V6/V10 · Kontraste auf der Startseite erhöht, Profil-Initialen für die Sprachausgabe beschriftet und die Zeit bis zur Vorschau gemessen.
- V6 · Eigene Korrektur einer lokalen Teilaufgabe als Kopie. Lade- und Fehlerzustände der Vorschau getrennt, lokales Neuladen ergänzt und Auftragsstart gegen mehrfaches Tippen abgesichert.

- V8 · [Play-Benachrichtigungen](reports/V08_RTDN.md) im lokalen Test an eine erneute Kaufprüfung gebunden. 175 Backend-Tests bestanden.
- V10 · Speicher vor Fotoübernahme und Zwischendatei geprüft. 39 Android-Tests und beide 254er JVM-Läufe bestanden. [Lint-Auswertung](reports/V10_LINT.md) ergänzt.
- RC1 · Optimierten lokalen Cloud-Prüfbau in einem separaten Ordner erzeugt. R8-Mapping, AAB, APK, Bibliotheken und Testsignatur geprüft. [Messwerte](test-results/cloud-local.txt)

- V10 · Absturz in der gespeicherten Korrektur mit anschließendem Pixelvergleich bestanden. Getrennter Systemneustart mit der optimierten APK auf HWOfflineBoot bestätigt. [Nachweise](reports/V10_QUALITAET.md)

- V3 · Ein echter Test der freigegebenen Schulweg-Aufgabe mit dem vorhandenen Profil. [Android-PDF](../Ergebnis_V3/Hausaufgaben_Loesung_V3.pdf), [V2/V3-Vergleich](../Ergebnis_V3/Vergleich_V2_V3.pdf), [Messung](../Ergebnis_V3/Messung_V3.json). Testfunktion nach Gebrauch entfernt, beide vorhandenen Funktionen v1 unverändert.
- V5 · [Deutsch](comparisons/personal/personal-de-answers.pdf) und [Englisch](comparisons/personal/personal-en-answers.pdf) auf dem Android-Emulator mit der vorhandenen Profilrevision 2 wiederholt. Bytegleiche Eingaben wie bei der synthetischen Kontrolle.

- V4 · [Formvergleich](test-results/recognition.md) mit 23 richtigen Einzelvorschlägen, zwei Kandidaten bei 37 weiteren Ausschnitten und ausdrücklicher Bestätigung. Neue Kontrolle bei komplett fehlender Zeichenklasse.
- V3 · [Android-Neusatz](../Ergebnis_V3/Hausaufgaben_Loesung_V3_Neusatz.pdf) mit Grundformel vor der Rechnung. Kein weiterer Aufruf.
- V8 und RC · [Kaufprüfung](reports/V08_PUBLISHER.md), [Signaturprüfung](reports/RC01_SIGNIERUNG.md) und [Pilotformular](reports/RC02_FORMULAR.md) lokal geprüft. Play-Einrichtung und Teilnehmer stehen aus.

## 29.12.2026 · Technische Abnahme

Das separate, lokal optimierte Paket 7 übernahm Profil und Dokument aus Version 6. Beide im Systemdialog gespeicherten Exporte waren bytegleich. Die TAB-Navigation mit TalkBack erreichte Speichern. [Bericht mit Belegen](reports/RC01_UPDATE.md) · [Aktuelle Testzahlen](reports/V10_QUALITAET.md). Keine produktive Kaufprüfung, Signierung für Play, Verteilung oder Personenstudie.
