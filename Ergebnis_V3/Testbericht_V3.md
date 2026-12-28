# Test 03 · Stand vor dem Live-Lauf

Die neue Antwortgenerierung ist im lokalen Backend und in der Android-App implementiert. Die derzeit veröffentlichte Funktion ai-solve ist Version 1. Das Supabase-Projekt ist rxdujzuesgdrbpaaztwu. Der Modellschlüssel liegt als Secret dort. Für den frischen Vergleich stehen die kontobeschränkte Testfunktion und die Aktualisierung der vorhandenen Funktion als Bereitstellungswege zur Auswahl. Die Entscheidung ist offen.

## Datenfluss

Die App liest die bestätigte Aufgaben-PDF lokal. Nach Freigabe gehen ausgewählter Text und gegebenenfalls das Seitenbild an ai-solve. Aus dem Arbeitsblatt werden keine Anweisungen in den Systemprompt kopiert. Der Server wählt aus konstanten Fachhinweisen. Schriftprofil, Referenzschrift, Kontrolldaten, Entwicklungsauftrag und frühere Antworten werden für diesen Modellaufruf nicht benötigt. Der Live-Test ist auf genau diese Eingabedatei, ein bestätigtes Testkonto, die gesicherte Profilrevision und einen ausdrücklichen Instrumentierungsparameter beschränkt. Ein lokaler Marker verhindert einen unbeabsichtigten zweiten Versuch. Der Render-Test kann dieselbe frische Antwort wiederverwenden.

Die Antwortstruktur bewahrt Aufgabenkennung, Schritttext, Formel, Ergebnis, Unsicherheit und Tabelle. Begründungen, Code und Antwortsätze werden in den vorhandenen Textfeldern transportiert. Diagramme werden nicht neu gezeichnet. Der Prompt verlangt bei einer zwingend benötigten, nicht darstellbaren Skizze einen Hinweis. Das Schema bleibt mit dem bisherigen Android-Client lesbar. Code darf mehrere Zeilen enthalten. Die Vorprüfung verändert weder Semikolons in Code noch wissenschaftliche Schreibweisen im Text.

## Implementierung

- supabase/functions/ai-solve/prompt.ts, handler.ts, schema.ts: statischer Prompt, Fachauswahl, kompaktere Antworten, Grenzen und Prüfung von Formeln. Das Schriftanalyse-Payload bleibt getrennt.
- Android SolutionSheet.kt und SolutionDocumentValidator.kt: Direktantworten, numerische Ergebnisse, Formeln und Antwortsätze setzen. Reine Wiederholungen entfallen. Keine Ableitung von Einheiten allein aus einer gleichlautenden Zahl.
- AnswerReview.kt und HybridWorksheetSolver.kt: vorhandener Abgleich der Teilaufgaben und lokal nachrechenbarer Ergebnisse. Zusätzliche Prüfhinweise für fehlende Begründung, Sprache, Antwortsatz und einzelne Stilmerkmale. Eine fachliche oder pädagogische Gesamtbewertung ist damit nicht bewiesen.
- Paper.kt: tabulatorhaltige Schritttexte bei der Tabellenerkennung berücksichtigen. Formvariation, V2-Stift, Raster, Profilrevision und Seed bleiben erhalten.

## Ausgeführte Prüfungen

- 16 isolierte Tests des Edge-Handlers mit simuliertem Anbieter, bestätigtem Testnutzer und simulierten Reservierungs-RPCs. Sie prüfen den tatsächlich gebauten Request, fachabhängige Anweisungen, Antwortnormalisierung und genau einen Provider-Aufruf pro Fall. Fälle umfassen DE/EN-Mathematik, Physik, Vorzeichen, Uhrzeiten, Bruch, Prozent, SQL mit Semikolons und Einrückung, Fakten, Begründung, Beweis, Vergleich, Tabelle und mehrere Teile.
- Debug-APK und Instrumentierungs-APK mit HW_LUNA=true gebaut. 203 JVM-Tests bestanden. Neue Tests prüfen u. a. Ergebniswiederholungen, vollständige Antwortsätze, Unicode-Minus und Erhalt von SQL.
- Drei Android-Tests auf Handwriting01, API 37, bestanden. Der V3-Vorlauf prüfte die aktuelle Anmeldung, Dateiprüfsumme, PDF-Import und die Übereinstimmung von Profil und Revision. Der V2-Regressionstest prüfte Strichkonturen nach erneutem Laden, Neumischen und Tabellensatz. Ein weiterer Test prüfte den Formelsatz auf Android.
- Tatsächliche V2-Nutzung per Leseabfrage in ai_runs verifiziert. Produktionslimits unverändert. Kein neuer kostenpflichtiger Aufruf.

## Ergebnisse und offene Abnahme

[Systemprompt DE](Systemprompt_DE.txt) · [Systemprompt EN](Systemprompt_EN.txt) · [Sprachvergleich](Sprachvergleich.md) · [Kostenanalyse](Kostenanalyse.md)

Hausaufgaben_Loesung_V3.pdf, Vorschau_V3.png, Vergleich_V2_V3.pdf, neue Tokenmesswerte und die Beurteilung der tatsächlich generierten Sprache sind offen. Die gespeicherte Test-01-Antwort wurde nur als Vergleichsbasis und für lokale Regressionen verwendet.
