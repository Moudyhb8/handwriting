# Offene Probleme

### Konten 10

- Externe Zustellung, Rückleitung in der endgültigen App und die geänderten Serverfunktionen sind noch offen. [Produktionsstand](reports/V07_DEPLOYMENT.md).
- H025 lieferte einen falschen Einzelvorschlag. Die längeren Listen haben auf den ersten beiden Seiten fünf zusätzliche Treffer und zehn zusätzliche Listen ohne Treffer. [Auswertung](reports/V04_KONTROLLSEITEN.md).
- Für die [neuen Fachfälle](reports/V05_FACHBLAETTER.md) gelten feste Satzmuster. Allgemeine Bildinterpretation und freie Fachantworten bleiben offen.
- [53 Lint-Hinweise](reports/V10_LINT.md), davon drei in einer Bibliothek. Der reguläre Build ist noch kein abgenommenes Play-Paket.

| Priorität | Beobachtung | Nächster Nachweis |
|---|---|---|
| P1 | Eine echte V3-Antwort liegt für ein Blatt vor. Die Produktionsfunktion hat noch den alten Stand. | Server und Migrationen vor Verteilung abgleichen. [Bericht](../Ergebnis_V3/Testbericht_V3.md) |
| P1 | Wenn die passende Form im Profil fehlt, sind falsche Vorschläge möglich. | Auswahl bestätigen und zusätzliche unabhängige Proben im Pilot prüfen. [Gegenprobe](test-results/recognition.md) |
| P1 | Echte Schrift mit wenigen brauchbaren Zeichen wurde in dieser Sitzung nicht mit einem Menschen bewertet. | Pilot mit Einwilligung und anonymen Bewertungsbögen. [Pilot](../PILOT.md) |
| P2 | Bei 320 dp Breite und 140 % Systemschrift stehen weitere Funktionen unterhalb der sichtbaren Startseite. | Scrollbarkeit und Erreichbarkeit mit TalkBack und großer Schrift auf einem kleinen physischen Gerät prüfen. [Bild](screenshots/15-Start-Klein-Schrift140-DE.png) |
| P1 | Auch bei vollständig sichtbaren Buchstaben verwechselt die lokale OCR etwa L und C. | Vorschläge vor der Profilübernahme bestätigen, Zuverlässigkeit an echten Proben ermitteln. [Beispiele](test-results/deskew.md) |
| P2 | Hartes Seitenlicht kann einzelne Buchstaben blasser erscheinen lassen. | Kamerafotos mit farbiger Tinte und wechselnden Lichtquellen als Kontrollmaterial einbeziehen. [Vergleich](test-results/scan-contrast.md) |
| P2 | Die erste Form der Zwei kann wie eine Sechs wirken. | Wiedererkennung mit unabhängigen Schreibenden und Vergleich der bestätigten Varianten prüfen. [Vergleich](reports/V04_VERGLEICH.md) |

## Zusatz vom 30.12.2026

Auf der abschließenden getrennten Kontrollseite H024 gab es unter 46 Ausschnitten nur einen eindeutigen Vorschlag. Bei 16 Ausschnitten war die richtige Option enthalten. Die manuelle Prüfung bleibt wichtig. [Messwerte](reports/V04_FORTSETZUNG.md). Supabase meldete beim lesenden Abgleich zwei produktive Funktionen auf Version 1 und fünf ausstehende Migrationen. [Plan und Rückfall](reports/V07_DEPLOYMENT.md).

### Befunde aus der installierten Vorschau 8

Die [Erkennungsprüfung](reports/V04_FORTSETZUNG.md) erzielte auf H024 einen eindeutigen Vorschlag bei 46 Ausschnitten. Die [Bedienprüfung](reports/V06_VOLLSTAENDIG.md) dokumentiert einen OCR-Lesefehler, enge Wortgrenzen, Abstände und den Verlust der Spalten beim Neusatz. Ohne Sensor stürzte die externe Android-Kamera ab. Akustische TalkBack-Prüfung, echtes Kamerabild, 16-KiB-Laufzeit und erneute Lastmessung bleiben offen. [Restpunkte des Release](../release/cloud-preview/EINSCHRAENKUNGEN.md).
