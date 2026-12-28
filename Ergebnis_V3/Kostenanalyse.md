# Kosten der Antwortgenerierung

Der erfolgreiche Vergleichslauf aus Test 01 wurde anhand seiner Vorgangs-ID erneut in der produktiven Tabelle ai_runs gelesen. V2 verwendete dieselbe Antwort. Luna meldete **2.779 Eingabetokens und 943 Ausgabetokens**. Das Backend verbuchte konservativ **0,001543 USD**. Zum Standardtarif ohne Cache, Regionalzuschlag oder Steuern ergeben sich rechnerisch **0,0007494 USD**. Die Anbieterrechnung und ein separater Cacheanteil liegen für diesen Lauf nicht vor.

| Vergleichsbasis | 1 Aufgabe | 1.000 | 10.000 | 100.000 |
|---|---:|---:|---:|---:|
| Erfolgreicher V1/V2-Aufruf, Standardtarif (USD) | 0,0007494 | 0,7494 | 7,494 | 74,94 |
| Erfolgreicher V1/V2-Aufruf, konservative Backend-Verbuchung (USD) | 0,001543 | 1,543 | 15,43 | 154,30 |
| V3 live | offen | offen | offen | offen |

Die Hochrechnung setzt für jede Anfrage dieselbe Nutzlast und einen erfolgreichen Modellversuch voraus. Beim ersten Entwicklungstest wurden vier weitere Aufgabenversuche verworfen. Zusammen verbuchten die fünf Aufgabenversuche 0,007856 USD. Die separate Schriftanalyse ist einmalige Profileinrichtung. Hosting, Auth, andere Arbeitsblätter und unterschiedlich lange Antworten sind in dieser Rechnung nicht enthalten.

## Was bereits messbar ist

Für den deutschen Testfall enthält der alte Systemtext lokal 328 Tokens, der neue 574. Englischer V3-Testprompt: 474 Tokens. Gemessen mit o200k_base. Das ist eine vergleichbare lokale Tokenisierung der Anweisungen. Die tatsächliche Responses-Nutzung beinhaltet zusätzlich Schema, Nachrichten, Bild und Ausgabe. Die statischen Regeln stehen vor Fachhinweisen und Aufgabeninhalt. Nur Regeln für relevante Fächer werden angehängt. Es gibt keinen zugesicherten Cachetreffer oder künstlich verlängerten Prompt.

Die 246 zusätzlichen lokalen deutschen Prompttokens würden zum Standardtarif pro Anfrage etwa 0.00002460 USD kosten. Bei sonst gleicher Nutzlast würden rund 50 eingesparte Ausgabetokens diesen Betrag ausgleichen. Der neue Vertrag erlaubt kurze Fakten ohne Modellschritte und eine Formel ohne ausgeschriebene Wiederholung. Ob das tatsächlich Tokens spart, lässt sich erst mit einer frischen Modellantwort messen. Ein zweiter Modellaufruf zur Korrektur ist nicht vorgesehen.

V3 hat bislang 0 USD an Modellkosten verursacht. Für den autorisierten Live-Test gilt das zusätzliche Budget von 0,10 USD. Die vorhandene interne Vorabreservierung von 0,40 USD und die globalen Limits bleiben bestehen. Die Reservierung ist eine Buchungsregel, keine Anbieterrechnung.

[Modellpreise](https://developers.openai.com/api/docs/models/gpt-6-luna) · [Prompt-Caching und Mindestlänge](https://developers.openai.com/api/docs/guides/prompt-caching)
