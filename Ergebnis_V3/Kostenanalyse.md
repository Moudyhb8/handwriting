# Kostenvergleich · Test 03

**V3 benötigte 223 Eingabetokens mehr und sieben Ausgabetokens weniger.** Zum Standardpreis ohne Cache liegt der neue Vergleichswert um 0,0000188 USD pro erfolgreicher Anfrage höher. Das entspricht 2,51 % oder 1,88 USD je 100.000 gleich großen Anfragen.

[Neue Messung](Messung_V3.json) · [Anonymisierte Auswertung](Auswertung_V3.json) · [Historischer Test](../HANDWRITING_Test_01/Ergebnis/Testbericht.md) · [Prüfbericht](Testbericht_V3.md)

## Messwerte

| Merkmal | V2-Grundlage | V3 | Differenz V3 minus V2 |
|---|---:|---:|---:|
| Eingabetokens | 2.779 | 3.002 | +223 |
| Ausgabetokens | 943 | 936 | −7 |
| Tokens insgesamt | 3.722 | 3.938 | +216 |
| Gelesene Cachetokens | unbekannt | 0 | offen |
| Cache-Schreibtokens | unbekannt | unbekannt | offen |
| Android-HTTP-Laufzeit | unbekannt | 7,648 s | offen |

V2 verwendete die erfolgreiche Modellantwort aus Test 01 erneut. Dieser damalige Erfolg liefert den Referenzverbrauch. Die Wiederverwendung selbst verursachte keine neue Modellgebühr. V3 nutzte genau einen echten Auftrag mit Text und Seitenbild. Die Messung des Android-Interceptors erfasst den HTTP-Aufruf einschließlich Netzwerk und Backend. Ein Zeitvergleich ist mangels vergleichbarer historischer Messung nicht möglich.

## Preisannahmen und Grenzen

Die [offizielle Luna-Preisseite](https://developers.openai.com/api/docs/models/gpt-6-luna) nennt für die hier relevanten Standardanfragen bis 272.000 Eingabetokens je Million Tokens 0,10 USD für reguläre Eingabe, 0,01 USD für Cache-Lesen, 0,125 USD für Cache-Schreiben und 0,50 USD für Ausgabe. Regionale Verarbeitung kann einen Aufschlag von 10 % verursachen.

- **Standard** rechnet alle Eingabetokens regulär. Die 223 zusätzlichen Eingabetokens kosten darin 0,0000223 USD. Die sieben eingesparten Ausgabetokens sparen 0,0000035 USD. Für einen Ausgleich wären bei 223 zusätzlichen Eingabetokens mindestens 45 eingesparte Ausgabetokens nötig gewesen.
- **Oberes Tarifszenario** setzt mangels gesonderter Schreibdaten vorsorglich sämtliche Eingabetokens beider Läufe als Cache-Schreiben an und erhöht Eingabe und Ausgabe um 10 %. Die Differenz der oberen Szenarien ist kein gesicherter Mehrbetrag auf der Rechnung.
- **Interne Buchung** nutzt die [SQL-Formel](../supabase/migrations/20261226010000_luna.sql) mit Rundung auf volle Mikro-USD je Aufruf. Sie ergibt 0,001543 USD für V2 und 0,001598 USD für V3. Für V2 ist der Betrag aus der früheren Datenbankprüfung dokumentiert. V3 ist aus den gemessenen Tokens nachgerechnet.
- **Tatsächlicher Zahlbetrag** bleibt unbelegt. Eine Anbieterrechnung und separate Angaben zum Cache-Schreiben liegen nicht vor. Die folgenden Beträge enthalten keine Steuern, Fehlversuche, Datenübertragung, Hosting, Zahlungsgebühren oder einmalige Profilanalyse.

## Hochrechnung in USD

Jede Zeile nimmt gleich große, erfolgreiche Einzelanfragen an. Es wurden keine Massenanfragen ausgeführt.

| Anfragen | V2 Standard | V3 Standard | Differenz |
|---:|---:|---:|---:|
| 1 | 0,0007494 | 0,0007682 | +0,0000188 |
| 1.000 | 0,7494 | 0,7682 | +0,0188 |
| 10.000 | 7,494 | 7,682 | +0,188 |
| 100.000 | 74,94 | 76,82 | +1,88 |

| Anfragen | V2 oberes Tarifszenario | V3 oberes Tarifszenario | Differenz |
|---:|---:|---:|---:|
| 1 | 0,0009007625 | 0,000927575 | +0,0000268125 |
| 1.000 | 0,9007625 | 0,927575 | +0,0268125 |
| 10.000 | 9,007625 | 9,27575 | +0,268125 |
| 100.000 | 90,07625 | 92,7575 | +2,68125 |

| Anfragen | V2 intern | V3 intern | Differenz |
|---:|---:|---:|---:|
| 1 | 0,001543 | 0,001598 | +0,000055 |
| 1.000 | 1,543 | 1,598 | +0,055 |
| 10.000 | 15,43 | 15,98 | +0,55 |
| 100.000 | 154,30 | 159,80 | +5,50 |

## Budget und Einordnung

Das freigegebene zusätzliche Testbudget betrug 0,10 USD. Im oberen Tarifszenario beansprucht die gemessene V3-Nutzung rund 0,93 % davon. Auch der nachgerechnete interne Betrag liegt darunter. Die unveränderte technische Vorabreservierung von 0,40 USD ist ein vorläufiger Sperrbetrag im Backend. Sie ist weder eine Modellgebühr noch eine Erhöhung des autorisierten Testbudgets. Weitere Versuche wurden nicht angesetzt.

Bei Test 01 wurden vor dem übernommenen Ergebnis vier Aufgabenversuche verworfen. Zusammen verbuchten die fünf Aufgabenversuche damals 0,007856 USD. Für den direkten Vergleich wird nur die übernommene Antwort herangezogen. Ein einzelner erfolgreicher V3-Lauf erlaubt keine Aussage zur durchschnittlichen Fehlerquote.

Die [lokale Promptzählung](../PROJECT_MANAGEMENT/reports/V03_SPRACHE.md) verglich einen archivierten Mathematikblock von 574 deutschen bzw. 474 englischen Tokens mit einem neueren Block von 608 bzw. 508 Tokens. Der früheste deutsche Vorlauf hatte 328 Tokens. Diese Zählungen umfassen nur Anweisungen. Für die beobachteten 223 zusätzlichen Eingabetokens spielen auch Seitentext, Bild, Schema und Nachrichtenrahmen eine Rolle. Die Messung erlaubt keine eindeutige Zuordnung des Mehrverbrauchs zum Prompt allein.

**Fazit.** Die sieben eingesparten Ausgabetokens gleichen den gestiegenen Eingabeverbrauch im Standardmodell nicht aus. Eine Kostensenkung ist für dieses Blatt nicht belegt. Ein erneuter Sprachkorrekturaufruf oder eine erneute Schriftanalyse waren nicht nötig.
