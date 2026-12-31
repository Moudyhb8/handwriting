# Änderungen

## 31.12.2026 · Apple 16

[V07-049](reports/V07_APPLE_16.md) · „Schriften im Konto“ für iPhone und iPad, privater Supabase-Speicher, Einzel- und Kontolöschung sowie kontogetrennte lokale Bibliotheken umgesetzt. Übernahme aus der alten gemeinsamen Bibliothek mit Bestätigung und Geräteentsperrung. Datenschutzmanifest, Release-Prüfung, synthetisches [Testprofil](../ios/HandwritingTests/Fixtures/Review-16.json) und [App Review Notes](../ios/APP_REVIEW.md) ergänzt. Keine produktive Bereitstellung.

## 31.12.2026 · Kontopflicht 15

[V07-048](reports/V07_KONTOPFLICHT_15.md) · Android und iOS starten gesperrt. Die App prüft die Sitzung vor dem Zugriff auf die Bibliothek, beim Import und beim Erstellen, Speichern oder Teilen einer PDF. Website, Hilfe und Store-Texte in DE und EN beschreiben die Kontopflicht. Frühere Pakete bleiben unverändert.

## 31.12.2026 · Konten 14

[V07-047](reports/V07_SUPABASE_14.md) · SwiftUI-Konto, Keychain, E-Mail-Bestätigung mit PKCE und Löschablauf ergänzt. Android-Validierung, Bildschirmaufnahmeschutz und Datenschutz für optionale Konten angepasst. [APK](../release/accounts-14/INSTALLATION.md) und [Apple-Quellen](../release/ios-14/HANDWRITING-iOS-Konten-14.zip) separat bereitgestellt.

## 31.12.2026 · V06-064

[Manueller iOS-Workflow](reports/IOS_GITHUB_13.md) mit Paketprüfung und Windows-Galerie lokal vorbereitet. Das separate [GitHub-Quellpaket](../release/ios-github-13/Handwriting-GitHub.zip) verwendet die Offline-Version 13. Keine Übertragung.

## 31.12.2026 · iPhone und iPad

[Die lokale App für Apple](../ios/README.md) ist als [Xcode-Projekt](../release/ios-13/HANDWRITING-iOS-13.zip) vorhanden. 21 portable Swift-Tests bestanden. [Prüfbericht](reports/IOS_13.md) mit Schriftvergleich und offener Geräteabnahme.

## 31.12.2026 · Stiftstärke 13

[Version 13](../release/writing-13/INSTALLATION.md) zeichnet breitere Schriftzüge feiner. Die Änderung erfolgt beim Zeichnen und erhält die Zeichenpositionen. [Vorher und nachher](../release/writing-13/Vergleich.pdf) · [Prüfung](reports/V04_STIFT_13.md).

## 31.12.2026 · Schriftbild 12

[Version 12](../release/writing-12/INSTALLATION.md) richtet ergänzte Buchstaben, Punkte und Unterlängen im Verhältnis zur Schreiblinie aus. Die Tinte bestimmt die Abstände. [Vergleich](../release/writing-12/Vergleich.pdf) und [Prüfung](reports/V04_SCHRIFTBILD_12.md).

## 31.12.2026 · Kundenansicht 11

[Bedienung](reports/V06_KUNDENANSICHT.md) mit einem passenden Einstieg je Schriftprofil, direktem Vorlagenimport nach erfolgreichem Speichern und weniger gleichzeitig sichtbaren Einstellungen. Die [Testinstallation](../release/ui-11/INSTALLATION.md) verwendet eine eigene App-Kennung. Konto- und Freigabeansichten bleiben im Hauptprojekt. Keine Online-Schaltung.

### Ergänzung nach Geräteabnahme

[Konten 10](reports/V07_KONTEN.md) mit neuer Testsignaturprüfung, 78 bestandenen Android-Ausführungen und 100 lokalen PDF-Exporten. Stilansicht und Kontolink bei 420 dpi korrigiert. Die [Aufräumfunktion für Play-Meldungen](reports/V08_RTDN.md) schützt laufende Prüfungen. Änderung nur in der ausstehenden lokalen Migration. Das Labor ist nach dem letzten erneuten Start und Abgleich abgeschaltet.

## 30.12.2026 · Konten im Hauptprojekt und Folgeschritte

Verlorenen Bestätigungslink erneut anfordern, unterbrochene Bestätigung sicher fortsetzen, befristete Passwortwiederherstellung und Abmeldung anderer Geräte. Bedienflächen, Bildmarke, zweisprachige Hilfe und Datenschutztexte aktualisiert. [Lokale Testversion 10](reports/V07_KONTEN.md).

[Schmale Proben](reports/V04_KONTROLLSEITEN.md) im Vergleichsraster korrigiert, manuelle Wahl erweitert. [Vier weitere lokale Aufgabenformen](reports/V05_FACHBLAETTER.md) und Nummerierung bei Kurzantworten ergänzt. Späten Speichermangel und angehaltene Verbindungen simuliert. Keine Änderung der Produktionsumgebung.

### 30.12.2026 · V07-002 im Hauptprojekt

[Lokale Kontoprüfung](reports/V07_KONTEN.md) umfasst die direkte Neuanforderung von Bestätigungen, die Fortsetzung der Prüfung nach Verbindungsabbruch und das Beenden anderer Sitzungen. Beide Sprachläufe bestanden. Zwei zusätzliche Kontomigrationen ergeben jetzt sieben ausstehende Serveränderungen. Produktionssystem unverändert.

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

## 30.12.2026 · Fortsetzung 02

Start auf ai_mode, Commit 570713d, sauberer Arbeitsbaum. Gegenüber dem letzten Status wurden die 586 Pfade bereits übernommen. 370 von 671 Karten verifiziert, 274 in Prüfung. Der erste neue Schritt ist die getrennte Prüfung der Handschrift. Keine Modellaufrufe und keine produktiven Änderungen vorgesehen.

### V4 und Android · Messung

NoteMatch und WordEvidence ergänzen die Zuordnung mit normalisierten Kanten, Varianten und bestätigten Wortpositionen. Die UI bietet höchstens drei Optionen. Der bisherige Vergleich stieg von 23 auf 24 richtige eindeutige Treffer, die Kontrollseite H096 von 9 auf 29 richtige Optionen, aber von 7 auf 4 Einzelvorschläge. [Ausgangswerte](comparisons/continuation/baseline/metrics.json) und [Wiederholung](comparisons/continuation/revised/metrics.json). Der Code für e und Z ist in OpticalInk, HandTraces und HandEstimate geändert. [50 Android-Tests](test-results/continuation/android-audit.txt) bestanden. V3 und V5 aus dem Android-Cache geprüft, kein KI-Aufruf.

### V3 bis V9 · Einzelbelege

[Vergleich mit fünf Zeichenreihen](reports/V04_FORTSETZUNG.md) und [kompakte V3-Lösung mit 18 Zeilen](reports/V03_V05_FORTSETZUNG.md). [Migration ohne Produktivänderungen](reports/V07_DEPLOYMENT.md), [Testprodukte](reports/V08_PRODUKTE.md), [Datenflüsse](release/privacy/DATENFLUSS.md). Keine Produktionsänderung, kein Kauf und keine Modellgebühr.

### Preview 8 · Paket und Datenschutz

Finales Testpaket erfolgreich erzeugt und installiert. [Paketprüfung](test-results/continuation/cloud-preview.txt), [Bericht zur Qualität](reports/V10_FORTSETZUNG.md) und [Produktabgleich](reports/V11_VORSCHAU_8.md). Der echte Dateidialog lieferte eine zweiseitige PDF. Drei Zeitüberschreitungen während hoher Last, 50/50 Android-Fälle in der Wiederholung.

### RC01-024 · Geprüfte lokale Übergabe

[118 Aufnahmen](screenshots/FULL_APP_AUDIT/index.html), [Bedienprüfung](reports/V06_VOLLSTAENDIG.md), [Testpaket](../release/cloud-preview/TESTBERICHT.md) und [274 Einzelbewertungen](test-results/continuation/aufgaben.csv). 161 lokale und 160 archivierte Dateien mit SHA-256 abgeglichen. Der isolierte Smartphone-Test mit deutschem und englischem Export prüft das R8-Paket. Die virtuelle Kamera lieferte eine fast leere Aufnahme mit korrektem Warnhinweis. 462 von 671 Karten verifiziert. [RC01-001](reports/CONTINUATION_02.md) bleibt blockiert.

### V06-054 · Berührungsflächen

[Nachmessung](test-results/continuation/touch.csv) in 27 deutschen und englischen Ansichten. Die Beispielziele erreichten nach dem Scrollen 48 dp. Die Gesamtprüfung bleibt wegen einzelner Rasterabweichungen und unvollständiger Abdeckung offen.
