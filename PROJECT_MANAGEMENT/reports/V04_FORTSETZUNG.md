# V4 · Erkennung und Schriftbild am 30.12.2026

**Einzelne sichere Vorschläge bleiben selten.** Beim vertrauten Material stieg die Zahl eindeutiger richtiger Vorschläge von 23 auf 24. Bei der separaten Probe hilft die Auswahl wesentlich häufiger, aber die Zahl eindeutiger Vorschläge sinkt. Die App verlangt weiter eine Bestätigung.

## Zuordnung aus Wörtern

Der alte Abstand verglich geglättete Flächen und Proportionen. Ein schräger Ansatz oder eine versetzte Schleife kann eine große Fläche verändern. Wenn die passende Klasse ganz fehlt, kann der nächste Kandidat trotzdem der beste sein. [NoteMatch](../../android/app/src/main/java/com/handscript/app/document/sample/NoteMatch.kt) vergleicht jetzt zusätzlich ein nur für den Vergleich nach Neigung korrigiertes Raster und Kantenrichtungen in neun Zonen. Mehrere ähnliche Varianten derselben Beschriftung stützen einen Vorschlag. Die rückwärts geprüfte Verwechslungsgefahr bleibt bestehen. [NoteReview](../../android/app/src/main/java/com/handscript/app/presentation/studio/NoteReview.kt) zeigt bei Mehrdeutigkeit zwei oder drei Möglichkeiten ohne Vorauswahl.

[WordEvidence](../../android/app/src/main/java/com/handscript/app/document/sample/WordEvidence.kt) verwendet die tatsächlichen Leerstellen im bestätigten Wort. Wenn etwa die Mitte verbunden ist, können die äußeren Buchstaben trotzdem nutzbar sein. Ein bekannter Treffer verankert die Aufteilung. Eine Buchstabenposition muss in allen möglichen Aufteilungen übereinstimmen. Unsichere Teile bleiben zusammen. Wortpositionen bleiben auch hinter übersprungenen Verbindungen erhalten. Die Umsetzung nutzt die lokalen OCR- oder PDF-Zeilen, manuell bestätigten Wörter und die bereits vorhandenen Wortvorschläge der Cloud. Luna bekommt weiterhin nur die ausgewählten Ausschnitte. Der Server darf wiederkehrende Formen über die Auswahl hinweg vergleichen. Die vollständige Zeile wird nicht neu übertragen. Als ungeeignet zurückgegebene Bilder werden in der Vorschau übersprungen und im Speicherschritt erneut abgefangen. Keine automatische Speicherung, kein Modellaufruf in dieser Prüfung.

Der [Android-Test](../../android/app/src/androidTest/java/com/handscript/app/IndependentNotesTest.kt) prüft eine feste Verbindung mit Positionssprung und die Ablehnung mehrdeutiger Ausrichtungen. Er verwendet für den Formvergleich zwei zusätzliche Seiten aus derselben Quellensammlung. Der [ausführbare Prüfer](../verification/continuation/measure.py) und die [manuell gesetzten Grenzen](../verification/continuation/split.tsv) verwenden lokale Originale. Die Kontrollproben werden im App-Cache des Testnutzers nur für den Lauf vorgehalten.

## Messwerte

| Auswertung | Eindeutig richtig / falsch | Keine eindeutige Empfehlung | Richtige Option inkl. einzeln | Ohne Auswahl |
|---|---:|---:|---:|---:|
| [86 bekannte Ausschnitte vorher](../comparisons/continuation/baseline/review-counts.txt) | 23 / 0 | 63 | 53 | 26 |
| [Dieselben nachher](../comparisons/continuation/revised/review-counts.txt) | 24 / 0 | 62 | 66 | 5 |
| [H096 vorher](../comparisons/continuation/baseline/metrics.json) | 7 / 0 | 51 | 9 | 49 |
| [H096 nachher](../comparisons/continuation/revised/metrics.json) | 4 / 0 | 54 | 29 | 24 |
| [H024 nach Festlegung der Regeln](../comparisons/continuation/heldout/metrics.json) | 1 / 0 | 45 | 16 | 18 |

Bei den 86 Ausschnitten bleibt jeweils die untersuchte Form einschließlich identischer Masken außen vor. Es handelt sich dennoch um Entwicklungsdaten derselben Probe. Im Teilversuch ohne jegliche Referenz für das gesuchte Zeichen blieben sieben falsche Vorschläge gegenüber vorher acht. Die neue Messung zählt unter „pairs“ sämtliche 57 Mehrfachauswahlen, davon 35 mit drei Auswahlmöglichkeiten.

Für den getrennten Versuch besteht das Referenzprofil ausschließlich aus H023. H096 diente dem Vorher-Nachher-Vergleich und war während der Anpassung einsehbar. H024 wurde anschließend bei feststehenden Regeln geprüft. Alle drei Dateien sind unterschiedliche Originalseiten desselben Repositoriums. Der Android-Test schließt gleiche Referenzraster aus. Eine unabhängige Person oder reale Dauer einer Einrichtung ist damit nicht belegt.

| Kennzahl | H096 vorher | H096 nachher | H024 |
|---|---:|---:|---:|
| Testausschnitte | 58 | 58 | 46 |
| Precision bei Einzelvorschlägen | 7/7 | 4/4 | 1/1 |
| Recall unter im Profil bekannten Zeichen | 7/53 | 4/53 | 1/39 |
| Top 1 der Rangliste vor Prüfung | 34/58 | 34/58 | 14/46 |
| Top 3 vor Prüfung | 39/58 | 38/58 | 21/46 |
| Anteil ohne eindeutigen Vorschlag | 87,9 % | 93,1 % | 97,8 % |
| Anteil falscher Einzelvorschläge | 0 % | 0 % | 0 % |
| Manuell zu prüfende Ausschnitte | 58 | 58 | 46 |
| Zeichen ohne passenden Tipp | 49 | 29 | 30 |
| Abdeckung unterschiedlicher Testbeschriftungen | 15/20 | 15/20 | 12/16 |
| Technische Profilbildung ohne Import | 26,2 ms | 32,0 ms | 41,0 ms |

Top 1 und Top 3 zählen den internen Rang, bevor schwache oder widersprüchliche Zuordnungen ausgesondert werden. Der Quotient 1/1 ist für die allgemeine Trefferquote unbrauchbar. Eine kleinere Anzahl einzutippender Zeichen ist ein Vorteil der Auswahl. Die Zahl der Bestätigungen fällt auf dieser Einzelzeichenstrecke nicht. Die Zeitwerte messen das Anlegen des Profils aus vorbeschrifteten Ausschnitten einschließlich Aufbau des Vergleichs. Sie enthalten keine Nutzerzeit. Vollständige Transkription, automatische Segmentierung unbeschrifteter Seiten, englische Cloud-Ausgaben und ein Personenvergleich bleiben separate Fragen.

## Sichtprüfung und Geometrie

[Zweiseitiger Vergleich mit identischem Maßstab](../comparisons/continuation/Schriftvergleich.pdf) · [Android-Schriftseite](../comparisons/continuation/revised/comparison-forms.pdf) · [Android-Mathematik](../comparisons/continuation/revised/comparison-math.pdf) · [Messwerte](../comparisons/continuation/geometry.csv) · [Auswertung](../verification/continuation/geometry.py)

Gleiche 86 persönliche Ausschnitte, vor dem Satz manuell beschriftet, Seed 81427 und 20 pt Versalhöhe. Die Android-Ausgabe zeigt zehn n, e, 2, Z und 0 sowie Sätze, Wortwiederholungen, Uhrzeiten und Zahlenfolgen. Die Vorschau und der erneut geladene Inhalt verwenden dieselben Punktfolgen. Die Anker jeder Reihe sind auf einer Grundlinie. Alle Reihen hatten eine nominelle Stiftdicke von 11 Einheiten. Die PDF-Raster wurden unabhängig mit PyMuPDF gelesen. Auf dem zweiten Blatt bleiben Bruch, Wurzel, drei Uhrzeiten und 45 Minuten in der Tabelle vollständig.

- Fünf e-Masken boten unterschiedlich gut erhaltene Innenräume. OpticalInk bevorzugt jetzt bei mehreren echten Varianten solche mit ausreichend freier Innenfläche. Die kleinen e sind klarer. Der Nachteil sind nur zwei verwendete Grundformen und ein schmaleres e. Breite zu Höhe beträgt 0,56 gegenüber 0,83 zuvor und 0,86 in der Originalprobe. Der normierte Strichdurchmesser näherte sich von 0,144 auf 0,133 an die Probe mit 0,126 an.
- Die Probe enthält kein großes Z. Die Schätzung in HandTraces hält die Enden der Horizontalen beim Glätten fest und zeichnet einen Querstrich. Die beiden echten Zweien blieben unverändert. Eine sieht durch ihre Schleife gelegentlich wie eine 6 aus. Reale Nullvarianten haben weiterhin Vorrang vor offenen Formen.
- Das kleine n zeigt vier persönliche Grundformen und zehn verschiedene Punktfolgen. Die unterschiedliche Länge der Ansätze stammt aus der Probe. An den echten n wurde kein pauschaler Einstiegsstrich ergänzt. Das neue geschätzte n hat einen zusammenhängenden Bogen. Mehrfachfolgen zeigen weiterhin wiederkehrende Grundformen. Die natürliche Wirkung der Übergänge ist mit neuen Schreibenden zu bewerten.

Der gemessene Winkel beschreibt die Verteilung der Tinte relativ zur Senkrechten. Er hängt von der Zeichenform ab und ist keine unabhängige Messung des Stiftwinkels. Die [Quellgruppen](../comparisons/continuation/references.csv) wurden für alle 100 Einträge nachgemessen bzw. aus den vorhandenen Einzelmessungen aggregiert. Zehn Stilseiten haben zehn verschiedene Repository-URLs. Die Tabelle enthält normierte Randanteile, Zeilenabstände und Linienhinweise. Die deutsche Gruppe hat etwa 65 px medianen Bandabstand, die englische 69 px. Tabellenblätter haben median 13 horizontale Linienkandidaten. Auch Papierlinien zählen mit. Abstände und Layout sind deskriptiv. Keine Übernahme in die App und keine kommerzielle Freigabe. Die Zahl tatsächlich verschiedener Schreibender bleibt unbekannt.
