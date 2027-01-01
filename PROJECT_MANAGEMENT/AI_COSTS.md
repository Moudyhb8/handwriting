# Modellbudget · 01.01.2027

In diesem Entwicklungslauf wurden **0 Anfragen an ein kostenpflichtiges Modell** versandt. Angefallene Modellkosten im Lauf **0,00 USD**. Kein Abruf eines Anbieter-Kontostands. Für den Nachtauftrag ist kein bezahlter Versuch freigegeben.

Der [bestehende Handler](../supabase/functions/ai-solve/handler.ts) verlangt gpt-6-luna mit Standard-Tarif, JSON-Schema und store=false. Text und ausgewählte Bildausschnitte. Ausgabelimit 12.000 Tokens für Aufgaben und 3.500 für Schrifterkennung. [Modellseite](https://developers.openai.com/api/docs/models/gpt-6-luna) am 01.01.2027 geprüft. Je Million Texttokens in USD kosten Eingabe 0,10, Cachetreffer 0,01, Cache-Schreiben 0,125 und Ausgabe 0,50. Die Textpreise sind keine Messung der konkreten Bildkosten. Kein Modellwechsel. [Datenverarbeitung](https://developers.openai.com/api/docs/guides/your-data) am 01.01.2027 geprüft. store=false ist keine Zusicherung sofortiger vollständiger Entfernung. Missbrauchsprotokolle können im Standardfall bis zu 30 Tage bestehen. Ausnahmen für Bild- und Dateieingaben sowie konkrete Kontoeinstellungen vor einer Freigabe prüfen.

|Vorgang|Modell im Normalfall|Beleg oder offene Prüfung|
|---|---|---|
|Login, Liste, Abgleich, Gerätewechsel, Rücknahme, Löschung|0|Datenbank und Auth, kein Aufruf an ai-solve|
|Beispiel, Vorlage, lokales Layout, getippte PDF, Export|0|lokaler Renderer|
|Freie Probe, Aufgabenblatt|je 1 bei bestätigtem Versand einer geeigneten Auswahl|vorhandener Dienst, kein Live-Test|
|Scan-Transkription, Frage, Vorschlag|höchstens 1 pro bestätigtem Einzelwunsch vorgesehen|kein produktiv abgenommener Aufruf|
|Vergleichen, Verwerfen, Übernehmen, Stil, Melden|0|kein neuer Modellauftrag erforderlich|

[SQL-Bestand](../supabase/migrations/20261226010000_luna.sql) rechnet mit Mikro-USD. 1.000.000 pro UTC-Tag, 5.000.000 im Monat, zwei parallele Reservierungen insgesamt und eine je Konto. Vorab 400.000. Ohne auswertbaren Verbrauch bleibt die Reservierung erhalten. Bestehende konservative Formel ceil((Eingabe × 0,25 + Ausgabe × 0,75) × 1,10) weicht von den aktuellen Listenpreisen ab. Weder Limits noch die alten Migrationen wurden geändert. Für reale Kosten sind die Anbieter-Verbrauchsfelder je Antwort und die Rechnung getrennt abzugleichen. Die Datenbankreservierung ist kein Rechnungsbetrag.

Beispielrechnung mit 1.000 ungecachten Eingabetokens und 500 Ausgabetokens ohne Bild oder Werkzeug ergibt 0,00035 USD laut Liste und 688 Mikro-USD nach bestehender Schutzformel. Rein rechnerisch. Neue Kostenabnahme mit realen Messwerten, Cacheaufteilung, Bildanteil und Grenzfalltests steht aus.

## Messprotokoll vom 01.01.2027

Keine externen Modellaufrufe und 0 USD tatsächliche Modellkosten. Der lokale Testprozess darf nur die beiden Loopback-Ports des Labors erreichen. Die in [lab_edge.ts](../supabase/tests/lab_edge.ts) festgelegten Verbrauchswerte sind künstlich. Bei der Aufgabenlösung sind es 100 Eingabe- und 20 Ausgabetokens, bei Frage und Vorschlag je 100 und 50. Nach der konservativen SQL-Formel rechnerisch 44, 69 und 69 Mikro-USD. Keine Schätzung einer typischen Rechnung. Der Simulator kennt keine echten Bildpreise, Cachetreffer oder Ausfallkosten.

Der frühere Test [Lauf 12](test-results/Flow17/device12.txt) begann mit einem bereitgestellten Lösungsdokument. Die Datenbank zählte zwei Aufträge für Frage und Änderung. Der komplette Weg mit einem einzelnen gesendeten Arbeitsblatt erwartet drei. Die Zuordnung von Seiten und Dialogen zum Kontingent ist noch nicht überall für Nutzer sichtbar. Es fehlt eine durchgehende Ansicht vor jeder Anforderung. Die Limits wurden nicht geändert.

[Telefon](test-results/Flow17/device28.txt) und [Tablet-Ansicht](test-results/Flow17/device29.txt) zählten in jeder Sprache jeweils exakt drei simulierte Aufträge in ai_runs. Der Test deckt einen Doppeltipp beim ersten Senden, die Frage zu b), den Änderungsvorschlag, das Speichern, Rückgängig, Gerätewechsel, PDF-Upload, Download nach Neustart, Dokumentvergleich, Erstellen einer Kopie und die separate getippte PDF-Umwandlung ab. Die Zahl der Modellaufträge änderte sich nur bei den drei ausdrücklich ausgelösten Anforderungen. Die Menge wurde über Datenbankeinträge geprüft. Eine unabhängige Abrechnung oder Live-Preismessung fand nicht statt.
