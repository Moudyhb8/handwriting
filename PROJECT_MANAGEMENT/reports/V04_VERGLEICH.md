# Android-Vergleich der Handschriftsynthese

Auf Handwriting01 (API 37, Nutzer 10, Flugmodus) verwendete NoteRecognitionTest.renderComparison vor und nach den Änderungen die vorhandene zweitseitige Notizprobe, dieselben 86 manuellen Zuordnungen und Seed 81427. Die Profile wurden je Lauf aus diesen Ausschnitten neu aufgebaut. Es handelt sich um den App-Renderer im Instrumentierungstest mit neuen Testtexten und einer lokalen strukturierten Musterlösung. Die 86 Ausschnitte wurden nicht automatisch erkannt. Es gab keine Cloud-Anfrage.

[Direktvergleich in gleichem Maßstab](../comparisons/Vergleich-V4.pdf) · [Schriftblatt](../comparisons/v4/comparison-forms.pdf) · [Rechenblatt](../comparisons/v4/comparison-math.pdf) · [Kennzahlen](../comparisons/metrics.json)

| Zehn Wiederholungen | Vorher verwendete Proben | Jetzt verwendete Proben | Verschiedene Punktfolgen danach |
|---|---:|---:|---:|
| n | 1 | 4 | 10 |
| 2 | 2 | 2 | 10 |
| 0 | 3 | 2 | 10 |

Alle drei Reihen haben eine nominelle Stiftstärke von 11 Einheiten pro 100 Einheiten Versalhöhe. Die Layout-Grundlinie innerhalb jeder Reihe hat eine Spannweite von 0 pt. Das misst die Anker vor der leichten rhythmischen Verschiebung. Die Anzahl unterschiedlicher Punktfolgen misst keine wahrgenommene Ähnlichkeit. Nur die Ausgangsformen sind echte Proben.

Bei einzeln stehenden Buchstaben war jede Variante außer einer einzigen Wortanfangsform ausgeschlossen. Die Wahl verwendet hier wieder alle verfügbaren Formen. Bei drei Alternativen ist das frühere starre ABC-Muster aufgelöst. Die Konturvariation wurde begrenzt. Isolierte Scanreste verursachten Punkte unter den Zeichen. Das Entfernen kleiner Inseln in der Renderkopie spart i, j, Umlaute und Satzzeichen aus. Eine oben offene Null entfällt nur bei vorhandener geschlossener Alternative.

Die zweite Seite zeigte im ersten Lauf eine als Text gedruckte Wurzel sowie ein fehlendes Tabellenergebnis. Der Ausdruck erhält jetzt eine eigene Zeile. Die Tabelle zeigt 19:30, 20:00 und 20:15 sowie die Gesamtdauer 45 Minuten. Die Werte 30 + 15 = 45, 1/4 + 2/4 = 3/4 und √49 = 7 wurden nachgerechnet. Die Formelzeichen folgen der Stiftstärke des Profils.

Beim erneuten Laden des Dokumentinhalts prüft der Test identische Punktfolgen und Grundlinien. Beide PDF-Seiten wurden in PyMuPDF gerendert und betrachtet. Bei 144 dpi beträgt die mittlere Abweichung im Bereich der Tinte gegenüber der Android-Vorschau 2,86 und 4,45 von 255 Graustufen. Die unterschiedliche Rundung der Papierhöhe ergibt eine Pixelzeile am unteren Rand. Das Schriftblatt enthält 224 gesetzte Formen aus Proben und 14 Annäherungen. Die Rechenseite enthält 101 und 15, jeweils ohne strukturelle Formelelemente. Die erste Form der Zwei kann wie eine Sechs wirken. Bei eng verbundenen Buchstaben ist die Lesbarkeit weiterhin unterschiedlich. Die persönliche Wiedererkennbarkeit muss unabhängig bewertet werden.

Die Testdaten werden im isolierten Cache wie im [Referenztest](../test-results/recognition.md) bereitgestellt. Mit demselben Instrumentierungsargument die Methode renderComparison ausführen. Die fünf comparison-Dateien lokal sichern, temporäre Dateien entfernen und python PROJECT_MANAGEMENT/comparisons/compare.py ausführen. Die unmodifizierten Android-Seiten bleiben in den jeweiligen Vergleichsordnern.
## Kontrollmessung der Buchstabenhöhen

[heights.py](../comparisons/heights.py) misst die Pixel im tatsächlich exportierten Schriftblatt bei sechs Pixeln pro Punkt. Die zugehörigen Platzierungen aus comparison.tsv legen Schriftzeichen, horizontale Grenzen und Grundlinie fest. Pro Zeichen werden die äußeren neun Prozent der Breite ausgespart, um Berührungen zum Nachbarn zu reduzieren. Nur echte, zugeordnete Formen gehen in die [Messwerte](../comparisons/v4/heights.csv) ein. Wiederholungen derselben Probe zählen als Platzierungen, nicht als unabhängige Personen.

Bei 20 pt Versalhöhe liegen 92 Kleinbuchstaben ohne Ober- oder Unterlänge im Median 12,58 pt über der Grundlinie. 19 Zeichen mit Oberlänge erreichen 20,17 pt und 51 Ziffern 19,67 pt. Sieben Zeichen mit Unterlänge ragen im Median 5,0 pt unter die Linie. Die Messung belegt die Größenhierarchie auf diesem Blatt. Sie ist kein allgemeines Gütesiegel für Wortverbindungen oder andere Handschriften.

## Lösungssymbole und synthetische Ersatzformen

Im [Vergleich](../comparisons/v5/Stiftvergleich.pdf) hatten x und y bei einem rein synthetischen Testprofil 6 Einheiten Strichbreite, die anderen Ersatzformen nur 2,4. SolutionSymbols.kt liest jetzt vorrangig den Median der aufbereiteten echten Mittellinien und gleicht nur stark abweichende erzeugte Formen an. Ohne Messung oder brauchbare Vorgabe gilt eine gemeinsame Breite von 5,6. Vorhandene echte Formen werden weder ersetzt noch umgeschrieben. Zwei neue Fälle in EstimateTest kontrollieren das Verhalten und die unveränderten Proben. Das Profil des V4-Schriftblatts ist von diesem separaten synthetischen V5-Vergleich zu unterscheiden.
