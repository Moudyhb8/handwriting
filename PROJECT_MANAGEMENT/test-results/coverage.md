# Profilabdeckung und Ergänzung

Auf Handwriting01 wurde dasselbe Profil mit acht Buchstaben und einem Gleichheitszeichen erst auf Englisch und dann auf Deutsch geöffnet. Beide Ansichten zeigten neun Zeichen. Fließtext ist bereit. Für Mathematik empfiehlt die App ein zusätzliches Plus und die Ziffern 0 bis 5. Alle sieben Vorschläge stehen in der Ergänzungsvorlage. Das vorhandene Gleichheitszeichen fehlt dort wie vorgesehen. Der gespeicherte Profilname „My writing“ blieb beim Sprachwechsel erhalten.

Die Verteilung nutzt die vorhandenen Kriterien von acht Buchstaben beziehungsweise acht Mathezeichen mit mindestens zwei Operatoren. StudioTest prüft auch reine Ziffern, ein leeres Profil und ein reines Matheprofil. Die Reihenfolge ist eine Heuristik für häufige Buchstaben und Grundrechenarten. [Deutsch](../screenshots/35-Abdeckung-DE.png) · [Englisch](../screenshots/34-Coverage-EN.png) · [Vorlage](../screenshots/36-Mathe-Ergaenzung-DE.png)

## Abnahme der Profilzustände

StudioTest.onlyConfirmedInkCountsAndCanSuggestLabels prüft die Übergänge zwischen unklarer Probe, fehlender Form, geschätztem Zeichen und echter Probe. Die ersten drei erhöhen die Zahl echter Zeichen nicht und dürfen keinen lokalen Zuordnungsvorschlag liefern. Nach dem Ergänzen einer echten Form entfallen der frühere Unsicherheitshinweis und die Schätzung für genau dieses Zeichen. Andere Lücken bleiben erhalten. [JVM](jvm.txt)

Der [frühere Importdurchlauf](profile-merge.txt) führte ein vorhandenes a mit sieben extern ausgefüllten Zeichen zusammen. Im jetzigen Lauf prüfte CompactTest den Erhalt der Zellenbelegung bei gezielten und vollständigen Vorlagen erneut. Der [Mathetest](math-profile.md) und die [Korrektur von Wortformen](ocr-review.md) belegen, dass weitere Ergänzungen auf demselben Gastprofil möglich blieben. Die fünf Variantenplätze pro Zeichen beziehungsweise Wortform sind aktuell eine feste Obergrenze. Exakte doppelte Masken und zeitlich versetzte identische Vektorpfade belegen keine weiteren Plätze. Gleiches gilt nicht für tatsächliche Form- oder Druckunterschiede. Der nächste Vergleich der Handschriftsynthese muss die Auswirkung dieser Grenze getrennt bewerten.
