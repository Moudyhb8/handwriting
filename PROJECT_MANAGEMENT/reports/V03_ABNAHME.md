# V3 · Einzelversuch und getrennte Offline-Prüfung

[Fortsetzung vom 30.12.2026](V03_V05_FORTSETZUNG.md) · Der erneute Android-Satz der gespeicherten Lösung belegt 18 statt 23 sichtbare Zeilen. Der [Vergleich](../comparisons/continuation/v35/Vergleich.pdf) erhält die früheren Ausgaben.

## Tatsächlicher Lauf vom 29.12.2026

[Android-Lösung](../../Ergebnis_V3/Hausaufgaben_Loesung_V3.pdf) · [Gegenüberstellung](../../Ergebnis_V3/Vergleich_V2_V3.pdf) · [Prüfbericht](../../Ergebnis_V3/Testbericht_V3.md) · [Sprache](../../Ergebnis_V3/Sprachvergleich.md) · [Kosten](../../Ergebnis_V3/Kostenanalyse.md) · [Anonymisierte Auswertung](../../Ergebnis_V3/Auswertung_V3.json)

Der autorisierte Einzelversuch erfolgte getrennt vom unten dokumentierten Probelauf. Das Android-Testgerät Handwriting01 mit API 37 verwendete dieselbe Ausgangsprobe, Profilrevision 2 und Seed −4774148085197798867. Die Instrumentierung prüfte den Profilbezug, die PDF-Prüfsumme und die Abweichung des neuen Vorgangs vom älteren Ergebnis. Android erzeugte die Vorschau und den PDF-Export selbst.

Die temporäre Funktion mit [separater Zugangskontrolle](../verification/v03/gate.ts) prüfte JWT, bestätigtes Konto, genaue Übereinstimmung der 180.029 Byte großen Anfrage und ein auf fünf Minuten begrenztes Zeitfenster. Der Vorabtest mit HTTP 418 erreichte keinen Anbieter. Danach folgte ein einziger echter Aufruf über Supabase mit Blatttext und Bild, HTTP 200. Die SQL-Dublettensperre für zehn Minuten und ein lokaler Testmarker verhinderten eine Wiederholung derselben Freigabe. Die CLI bestätigte nach Abschluss die Entfernung der temporären Funktion. Die regulären Funktionen blieben auf Version 1.

| Karten | Nachweis für dieses Blatt |
|---|---|
| V03-040 und 041 | Frühere archivierte Antwort und eine frische, separat erzeugte Android-Antwort. |
| V03-042 bis 045 | 3.002 Eingabe- und 936 Ausgabetokens, null gelesene Cachetokens, 7.648 ms Android-HTTP-Zeit. Standardrechnung 0,0007682 USD, oberes Tarifszenario 0,000927575 USD, SQL-Rechnung 0,001598 USD. Kein Anbieterbeleg. |
| V03-046 | Unabhängig nachgerechnet und in der PDF geprüft. Alle 13 automatischen Prüfindikatoren bestanden. |
| V03-047 | Weniger Aufforderungen und sauberere Einheiten. Eine Aufforderung bleibt sichtbar. Die überflüssige Wiederholung der Geschwindigkeitsformel beansprucht Platz. |
| V03-048 | Je eine Seite. Maßstabsgleiche Sichtprüfung mit PyMuPDF. V3 zeigt fünf Zeilen mehr, weiterhin vollständige Tabellenwerte und keine sichtbare Überlappung. |

Die automatisierte Auswertung beurteilt die bereitgestellten Dateien. Die Herkunft und die Beschränkung auf einen Versuch sind über Instrumentierung und Ablaufkontrolle belegt. Ein deutscher Einzeltest ist kein Nachweis für alle Sprachen, Aufgabentypen und Geräte.

## Vorheriger Offline-Probelauf

[Originalaufgabe](../../HANDWRITING_Test_01/Eingabe/Aufgabe.pdf) · [V2-Ausgabe](../../Ergebnis_V2/Loesung_Handschrift_V2.pdf) · [Offline-Messprotokoll](../verification/v03/offline-result.json) · [Elf bestandene Prüfungen](../verification/v03/offline-tests.txt)

Der SHA-256-Wert der einseitigen Aufgabe stimmt mit dem im [Android-Test](../../android/app/src/androidTest/java/com/handscript/app/LiveAnswerTest.kt) hinterlegten Wert überein. Das Skript extrahiert Text und Bild mit PyMuPDF im Speicher. Die Android-PDF-Bibliothek kann andere Umbrüche und JPEG-Bytes erzeugen. Das Prüfergebnis belegt deshalb die gemeinsame Eingabe, keine Bytegleichheit des daraus gebildeten Modellauftrags.

Der [lokale Testadapter](../verification/v03/fixture.ts) übergibt die Aufgabe an den echten [Handler](../../supabase/functions/ai-solve/handler.ts). Er simuliert Konto, Reservierung, Modell und Abschluss. Deno arbeitet mit lokalem Paketcache und verweigerten Netzwerk-, Datei-, Prozess-, Umgebungs- und FFI-Berechtigungen. Kein Ersatzweg zum Anbieter ist enthalten. Ein zweites Einreichen mit derselben Auftragskennung ergab HTTP 409. Genau eine simulierte Antwort gelangte durch die Normalisierung. Die simulierten Nutzungswerte bleiben unbekannt. Die Ausgabe enthält weder Blatttext noch Kontodaten. Typprüfung und Deno-Lint für den Testadapter bestanden.

### Vergleichskriterien

| Teil | Sollwert | Verifikation |
|---|---|---|
| a | 07:38 bis 07:50, 07:50 bis 07:56, 07:56 bis 08:20, 08:20 bis 08:28 | Zur Startzeit nacheinander 12, 6, 24 und 8 Minuten addieren. Vier Tabellenzeilen und insgesamt 50 Minuten. |
| b | 0,4 Stunden und 30 km/h | 24 Minuten durch 60 teilen, dann 12 km durch die Fahrzeit in Stunden. |
| c | 08:37 Uhr, zwei Minuten zu spät | Neun Minuten zur regulären Ankunft addieren und mit 08:35 Uhr vergleichen. Vollständigen Antwortsatz lesen. |

Die [Auswertung](../verification/v03/evaluate.py) prüft die Teilaufgaben, Seite, Zeiten, Tabellenstruktur, Geschwindigkeit, Verspätung und Indizien für Rechenweg und Antwortsatz. Sie markiert auffällige Wiederholungen, Imperative, Floskeln und Semikolons. Diese Textmuster können alternative korrekte Formulierungen übersehen oder falsche Aussagen mit den richtigen Zahlen überbewerten. Die pädagogische Beurteilung sowie Sichtprüfung von Schrift, Formeln, Auslassungen und Tabellen bleiben eigenständige Schritte.

Die [frühere Antwort](../../Ergebnis_V3/Sprachvergleich.md) enthält in den archivierten Erklärungen und Ergebniszeilen 98 Wörter, vier erkannte Imperative und vier Semikolons. Ohne vollständiges V2-JSON ist die Zählung auf diese Passagen beschränkt. Formeln und Tabellen bleiben aus der Wortzählung heraus. V2 verwendete das Profil „Meine Mitschrift“, Revision 2 und Seed −4774148085197798867 laut [V2-Bericht](../../Ergebnis_V2/Testbericht.md). Die neue Abnahme muss dieselbe gespeicherte Basis prüfen. Weder der PDF-Prüfwert noch die Sprachzählung bestätigen eine Profilidentität.

## Prüfung des Budgets

Der [Test-01-Bericht](../../HANDWRITING_Test_01/Ergebnis/Testbericht.md) enthält für die erfolgreiche Aufgabe 2.779 Eingabe- und 943 Ausgabetokens. Zum Standardtarif ergeben sich 0,0007494 USD. Die damalige interne Buchung betrug 0,001543 USD. Ein Cacheanteil und eine Laufzeit fehlen. Die Kosten der verworfenen Antworten stehen separat in der [Betriebsrechnung](V08_MONETARISIERUNG.md).

Für bis zu 272.000 Eingabetokens verwendet die Rechnung die dokumentierten [Luna-Tarife](https://developers.openai.com/api/docs/models/gpt-6-luna) in USD je Million Tokens. Eingabe 0,10, Cache-Lesen 0,01, Cache-Schreiben 0,125, Ausgabe 0,50. Die Auswertung weist den ungekürzten Standardpreis, ein Szenario mit den bekannten Cacheangaben und ein oberes Szenario mit unbekannten Schreibanteilen und 10 % Regionalzuschlag aus. Unbekannte Mengen bleiben in den Messfeldern leer. Es handelt sich um Modellkosten vor gegebenenfalls anfallenden Steuern und Infrastrukturkosten. Der Betrag einer echten Anbieterrechnung ist daraus nicht ablesbar.

Die [reguläre Migration](../../supabase/migrations/20261226010000_luna.sql) reserviert 400.000 Mikro-USD. Bei vollständig fehlenden Nutzungsdaten kann diese Reserve stehen bleiben. Das verfügbare Testbudget von 100.000 Mikro-USD ist kleiner. Die [Auftragskennung](../../supabase/migrations/20261229020000_ai_request_id.sql) begrenzt Wiederholungen desselben Vorgangs. Eine neue Kennung kann einen weiteren Vorgang auslösen. Eine lokale Android-Markerdatei kann nach einem Cacheverlust fehlen.

| Prüfung | Resultat in USD |
|---|---:|
| Maximale interne Nachbuchung bei 1.050.000 Eingabe- und 12.000 Ausgabetokens laut Handlergrenzen | 0,298650 |
| Hypothetische interne Reservierung für nachweislich maximal 272.000 Eingabe- und 12.000 Ausgabetokens | 0,084700 |
| Unter derselben Annahme alle Eingaben als Cache-Schreiben, einschließlich 10 % Zuschlag auf beide Tokenarten | 0,044000 |

Die SQL-Formel lautet aufgerundet (Eingabetokens + 3 × Ausgabetokens) × 11 / 40 in Mikro-USD. Die Eingabegrenze des Handlers ist eine Prüfung **nach** dem Aufruf. Sie garantiert weder einen Vorabpreis noch die tatsächliche Eingabemenge. Ein Seitenlimit, die lokale Promptzählung oder ein nachträglicher Kostenvergleich allein reichen für eine harte Obergrenze nicht aus.

Der [Offline-Versuch](../verification/v03/offline.py) prüft das Einmalbudget mit einer temporären SQLite-Datenbank. Bei 16 parallelen Anläufen aus acht Threads gelang genau eine Reservierung. Ein weiterer Versuch nach erneutem Verbindungsaufbau scheiterte ebenfalls. Unbekannte Eingaben, abweichende Dokumente, Langkontext und überhöhte Reservierungen werden vor dem simulierten Aufruf abgewiesen. Die Testdatenbank wird nach jedem isolierten Lauf verworfen. Sie ist kein Produktionsschutz. **Reale Kosten sind in diesem Prüfpfad auf null begrenzt**, da weder ein Live-Schalter noch ein externer Transport existiert.

Der spätere autorisierte Test nutzte den getrennten, befristeten Zugang. Die Offline-Prüfung blieb unverändert vom realen Versand getrennt. Das lokale SQL-Beispiel wurde nicht als Freigabe für einen kostenpflichtigen Aufruf verwendet.

## Lokal wiederholen

Python mit PyMuPDF und Deno mit lokalem Paketcache werden benötigt.

```powershell
Set-Location C:\handwriting\PROJECT_MANAGEMENT\verification\v03
python -B offline.py
python -B -m unittest -v test_v03
```

Der [Auswerter](../verification/v03/evaluate.py) nimmt separat bereitgestellte Ergebnisse entgegen. `fresh.json` ist die normalisierte Android-Antwort. Die Abrechnungsdatei enthält `input_tokens`, `output_tokens`, `cached_tokens` und `elapsed_ms`, optional `cache_write_tokens` und `run_id`. Eine angegebene Vorgangskennung muss zur Android-Datei passen. Die Dateien allein beweisen weder die Herkunft aus einem speziellen Backend noch die Aktualität der Antwort. Das Werkzeug liefert keine Freigabe für weitere Anfragen.

```powershell
python -B evaluate.py --solution fresh.json --receipt receipt.json --pdf v3.pdf --comparison Vergleich_V2_V3.pdf
```

Der optionale PDF-Vergleich positioniert je zwei Originalseiten bei identischer physischer Größe nebeneinander und prüft das gerenderte Ergebnis mit PyMuPDF. Vorhandene Zieldateien und mit V2 identische Seitenbilder werden abgewiesen. Ohne `--comparison` schreibt der Auswerter keine Dateien. Die JSON-Ausgabe enthält nur Messwerte, Prüfindikatoren und Prüfsummen.
