# HANDWRITING · Ergebnisse vom 29. Dezember 2026

## Schrift und PDF-Ausgabe

| Öffnen | Herkunft und Aussage |
|---|---|
| [Aktuelle Lösung in der persönlichen Schrift](../Ergebnis_V3/Hausaufgaben_Loesung_V3_Neusatz.pdf) | Ein echter V3-Aufruf, erneuter Android-Satz aus derselben Antwort. [Bericht](../Ergebnis_V3/Testbericht_V3.md) · [Kosten](../Ergebnis_V3/Kostenanalyse.md) |
| [Vergleich V2 und V3 nach Korrektur](../Ergebnis_V3/Vergleich_V2_V3_Neusatz.pdf) | Beide Seiten bei gleicher Vergrößerung. Die [Erstfassung](../Ergebnis_V3/Vergleich_V2_V3.pdf) bleibt zum Vergleich erhalten. |
| [Mathematik DE](comparisons/personal/personal-de-answers.pdf) und [EN](comparisons/personal/personal-en-answers.pdf) | Lokaler Solver und Android-Export mit dem gespeicherten persönlichen Profil. Teilweise angenäherte Zeichen. |
| [Vergleich der persönlichen Schrift](comparisons/Vergleich-V4.pdf) | Android-Renderer, dieselbe Notizprobe, 86 manuell zugeordnete Formen und derselbe Seed. Je zehn n, Zweien und Nullen. [Auswertung](reports/V04_VERGLEICH.md) |
| [Erkennung](test-results/recognition.md) | 23 richtige Einzelvorschläge bei 86 bekannten Ausschnitten, zuvor 11. Weitere 37 Formen mit Auswahl, 26 ohne Vorschlag. Bei fehlender Referenzklasse acht falsche Einzelvorschläge im separaten Test. Bestätigung bleibt erforderlich. |
| [Kariertes Lösungsblatt](comparisons/v5/Rechenblatt-kariert.pdf) | Im Android-Speicherdialog gesicherte Lösung der beiden Bildaufgaben. Das synthetische Gastprofil dient der Ablaufprüfung. |
| [Gleichungen und Statistik auf Deutsch](comparisons/v5/structured-de-answers.pdf) und [Englisch](comparisons/v5/structured-en-answers.pdf) | Zwei Android-Testexporte des lokalen Solvers. [Vergleich der Strichstärken](comparisons/v5/Stiftvergleich.pdf) |
| [Korrigierte Kopie](screenshots/94-Korrektur-Kopie-DE.png) und [Original](screenshots/95-Korrektur-Original-DE.png) | Nur eine Aufgabe wurde bearbeitet. In der gespeicherten Kopie ergibt 48 − 16 den Wert 32. Das ursprüngliche Blatt behält 48 − 17 und 31. |
| [Demo DE](test-results/optimized/HW6-preflight-DE-Handwriting.pdf) und [Demo EN](test-results/optimized/HW6-preflight-EN-Handwriting.pdf) | Mitgelieferte Beispielschrift aus der optimierten Test-APK. Über die Oberfläche im Flugmodus gespeichert und extern gerendert. |

## Entwicklung und Qualität

[Android-Galerie](screenshots/index.html) · [Geräte und Schriftgrößen](test-results/device-grid/index.html) · [Store-Aufnahmen](marketing/screens/index.html) · [Lokale Produktseite](marketing/site/index.html)

- [Eingabe und Erkennung](reports/V04_EINGABE.md), [Fotoblätter und Mathematik](reports/V05_EINGABE.md), [Dokumente und Korrekturen](reports/V06_STUDIO.md).
- [Offline-Tests und Messwerte](reports/V10_QUALITAET.md), [Release-Lint](reports/V10_LINT.md), [optimiertes Prüfpaket einschließlich SHA-256](reports/RC01_PROBELAUF.md).
- [Sprachqualität und Promptumfang](reports/V03_SPRACHE.md), [Backend](reports/V07_BACKEND.md), [Abos](reports/V08_MONETARISIERUNG.md), [Kaufmeldungen](reports/V08_RTDN.md), [Datenschutz](reports/V09_DATENSCHUTZ.md).
- [Play-Abgleich](release/PLAY_ABGLEICH.md), [Store-Vorbereitung](reports/V11_STORE.md), [Pilotplan](release/pilot/PILOT.md), [externe Entscheidungen](10_EXTERNAL_REQUIREMENTS.md).

- [Update und TalkBack](reports/RC01_UPDATE.md), [Abgleich des Signaturschlüssels](reports/RC01_SIGNIERUNG.md), [Google-Play-Kaufprüfung](reports/V08_PUBLISHER.md) und [lokales Pilotformular](release/pilot/formular.html).

## Was noch fehlt

Die temporäre V3-Testfunktion wurde entfernt. Die produktive Funktion ai-solve blieb auf Version 1. Für den aktuellen Android-Client müssen Serverversion, Migrationen und Kostenlimits vor einer Verteilung abgestimmt und abgenommen werden. Käufe sind im Release deaktiviert. Es fehlen eingerichtete Play-Produkte und Testkäufe, die Freigabe des Upload-Zertifikats, die Betreiberangaben und der Nutzerpilot. Code 6 ist lokal archiviert, Code 7 ausschließlich für den Updateversuch verwendet. Kein Play-Upload.

[Verifizierter Stand](02_CURRENT_STATUS.md) · [Nächster Schritt](03_NEXT_ACTION.md) · [Übergabe](14_SESSION_HANDOVER.md)
