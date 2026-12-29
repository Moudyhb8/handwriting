# Sprachvergleich

29. Dezember 2026 · [V2 und V3 als PDF](Vergleich_V2_V3.pdf) · [Prüfbericht](Testbericht_V3.md)

## Tatsächliche frühere Modellantwort

### a)

Addiere die Dauer jedes Abschnitts der Reihe nach, beginnend um 07:38 Uhr.

Formelfeld: 12+6+24+8=50\text{ min}

Ergebnis im gespeicherten Dokument: 08:28; insgesamt 50 Uhr; min

### b)

Wandle 24 Minuten in Stunden um: 24 ÷ 60 = 0,4 Stunden.

Formelfeld: 24\div60=0{,}4\text{ h}

Teile die Strecke von 12 km durch die Fahrzeit von 0,4 h.

Formelfeld: 12\div0{,}4=30

Ergebnis im gespeicherten Dokument: 30 km/h

### c)

Der Bus kommt neun Minuten später; die Busfahrt und der letzte Fußweg bleiben gleich. Daher verschiebt sich die Ankunft von 08:28 Uhr auf 08:37 Uhr.

Formelfeld: 08{:}28+9\text{ min}=08{:}37

Vergleiche die Ankunft mit Unterrichtsbeginn um 08:35 Uhr.

Formelfeld: 08{:}37-08{:}35=2\text{ min}

Ergebnis im gespeicherten Dokument: Mira kommt um 08:37 Uhr an und ist damit 2 Minuten zu spät. Uhr; min

## Änderungen in V3

Die Arbeitsanweisungen stammen vom Modell. V2 kürzte einige davon anhand des ersten Verbs und übertrug Einheiten beim Setzen der Formel. V3 gibt der KI fachbezogene Regeln, erlaubt direkte Antworten und erhält inhaltlich eigenständige Begründungen. Einheiten werden nicht mehr aus benachbarten Zahlen erraten. Der Setzer entfernt identische Ergebniszeilen und bewahrt einen ausdrücklich formulierten Antwortsatz.

## Tatsächliche V3-Antwort

Die folgenden Auszüge stammen aus der neuen normalisierten Android-Antwort. Die Uhrzeitentabelle und der unabhängige Rechenvergleich stehen im [Prüfbericht](Testbericht_V3.md).

**a)** Die Rechnung nennt alle vier Dauern mit Minuten. Die Uhrzeiten stehen in der ausgefüllten Tabelle. Der Ergebnissatz lautet „Mira kommt um 08:28 Uhr an. Die gesamte Zeit beträgt 50 min.“

**b)** Auf „Die Fahrzeit wird in Stunden umgerechnet.“ folgt 24 min = 24/60 h = 0,4 h. Die nächste Erklärung lautet „Geschwindigkeit ist Strecke geteilt durch Zeit.“ Die Rechnung nennt 30 km/h. Hinter der Einsetzung steht noch die allgemeine Formel v = s/t. Der Antwortsatz lautet „Der Bus fährt im Durchschnitt 30 km/h.“

**c)** Die Erklärung „Der Bus startet neun Minuten später. Dazu kommt der Fußweg von acht Minuten.“ nennt die verspätete Abfahrt und den Schlussabschnitt. Die Rechnung berücksichtigt auch die unveränderte Busfahrt von 24 Minuten. Es folgt „Vergleiche die Ankunftszeit mit dem Unterrichtsbeginn.“ Der geforderte vollständige Antwortsatz lautet „Mira kommt um 08:37 Uhr in der Schule an und ist damit 2 Minuten zu spät.“

## Was sich verändert hat

| Merkmal in den ausgewerteten Textfeldern | V2 | V3 |
|---|---:|---:|
| Erklärungs- und Ergebnisfelder | 8 | 8 |
| Wortbestandteile inklusive Zahlen | 98 | 74 |
| Längstes Feld in durch Leerraum getrennten Teilen | 25 | 16 |
| Erkannte Aufforderungen am Feldanfang | 4 | 1 |
| Semikolons | 4 | 0 |
| Identische vollständige Felder | 0 | 0 |
| Erkannte einleitende Chatbot-Floskeln | 0 | 0 |

Die [Auswertung](Auswertung_V3.json) zählt die früher archivierten Erklärungen und Ergebniszeilen sowie die neuen Schritt- und Ergebnisfelder. Formelfelder, Tabellen und Aufgabentexte sind ausgeschlossen. Zahlen und Uhrzeitteile gehen in die Wortzählung ein. Das längste Feld ist eine andere Messgröße als die Länge eines einzelnen Satzes. Eine vollständig strukturierte V2-Antwort lag für diese Auswertung nicht vor.

**Sprache.** Die gezählten Wortbestandteile sinken um 24 bzw. 24,5 %. Bei a und b berichtet V3 überwiegend über den Rechenweg. Die frühere Aneinanderreihung von Aufforderungen ist seltener. Die Sätze sind für dieses Schulblatt verständlich. Bei c bleibt die Aufforderung „Vergleiche …“ als Wechsel in die Aufgabenstellerrolle erhalten. „Die Ankunft liegt zwei Minuten nach Unterrichtsbeginn“ würde die Aussage direkt treffen. Eine einzelne Antwort belegt keine allgemeine Verbesserung der Tonalität.

**Einheiten.** Die vorherigen Rohdaten enthielten am Ende von a und c abgetrennte Einheiten und bei a eine unpassende Verbindung von Dauer und Uhrzeit. V2 korrigierte einen Teil davon beim Setzen. In V3 sind die Einheiten schon im Antworttext sinnvoll eingeordnet. Der letzte Satz gibt Ankunft und Verspätung ohne angehängte Einheitenliste wieder.

**Platz auf dem Papier.** Im [PDF-Vergleich](Vergleich_V2_V3.pdf) sind bei V3 fünf Zeilen mehr sichtbar. Gezählt wurden Text-, Formel- und Tabellenzeilen bis einschließlich „KI-Lernhilfe“, ohne Seitenzahl. V2 belegt 18, V3 23 Zeilen. Der frühere Setzer ließ mehrere Erklärungen weg. V3 zeigt auch zusätzliche Formeln und längere Antwortzeilen. Dieser Unterschied betrifft Antwort und Satz gemeinsam.

**Wichtigster Verbesserungsbedarf.** Bei b steht nach dem Zahlenwert erneut v = s/t und dann der Antwortsatz mit 30 km/h. Die Formulierung ist zwar nicht wortgleich, inhaltlich wird das Ergebnis mehrfach präsentiert. Verständlicher wäre die Reihenfolge allgemeine Formel, Einsetzung, kurzer Antwortsatz. Bei a ließe sich der alleinstehende Zeilenumbruch vor „50 min.“ durch knapperen Satzbau vermeiden. Die tatsächliche Ausgabe blieb für die Abnahme unverändert.
