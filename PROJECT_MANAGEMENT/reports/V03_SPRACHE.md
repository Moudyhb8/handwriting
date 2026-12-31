# V3 · Sprachregeln und Beleglage

[Fortsetzung vom 30.12.2026](V03_V05_FORTSETZUNG.md) · Der erneute Android-Satz der gespeicherten Lösung belegt 18 statt 23 sichtbare Zeilen. Der [Vergleich](../comparisons/continuation/v35/Vergleich.pdf) erhält die früheren Ausgaben.

29.12.2026 · Der [anschließende echte V3-Einzelversuch](V03_ABNAHME.md) und die [Gegenüberstellung mit dem Neusatz](../../Ergebnis_V3/Vergleich_V2_V3_Neusatz.pdf) sind separat dokumentiert.

## Lokaler Vorlauf auf ai_mode
 Die folgenden Tests prüfen Programmverhalten und die tatsächlich zusammengesetzte Anweisung. Alle Anbieterantworten im neuen Lauf sind synthetische Platzhalter. Kein Produktionszugriff, kein Versand eines Arbeitsblatts und keine API-Kosten.

## Lokal reproduzieren

```powershell
deno test --cached-only --no-lock supabase/tests/language_v3.test.ts
deno test --cached-only --no-lock supabase/tests/language_v3.test.ts supabase/tests/v3.test.ts supabase/tests/maths_v5.test.ts
```

[31 neue Tests](../../supabase/tests/language_v3.test.ts) bestanden. Der zweite Lauf bestand mit 50 von 50 inklusive der neuen Fälle sowie der [bestehenden Handler-Tests](../../supabase/tests/v3.test.ts) und [Mathematiktests](../../supabase/tests/maths_v5.test.ts). Die 24 Operatorfälle verwenden den echten [Handler](../../supabase/functions/ai-solve/handler.ts) mit simulierten Anmeldungs-, Reservierungs-, Anbieter- und Abrechnungsantworten. Sie prüfen je einen Anbieteraufruf, unveränderte Seiteninhalte, Sprache, Nummer, Teilaufgabe und Trennung der Daten von den [Anweisungen](../../supabase/functions/ai-solve/prompt.ts). Die übrigen sieben Tests prüfen die Fachauswahl, Sprachregeln, den konstanten Anfang und den Erhalt von Syntax.

Als separater Nachweis wurden bereits vorliegende lokale JUnit-Ergebnisse für [AnswerSheetV3Test](../../android/app/src/test/java/com/handscript/app/AnswerSheetV3Test.kt), LanguageTest, HybridWorksheetTest und SolutionDocumentValidatorTest gesichtet. Belegt waren drei bisherige Tests des Antwortsatzes sowie sechs Sprach-, ein Hybrid- und drei Validatorfälle ohne Fehler. Diese XML-Ergebnisse stammen aus einem separaten Android-Lauf. Der anschließende JVM-Lauf bestätigte auch den vierten Fall in AnswerSheetV3Test für „Certainly,“ und „Certainly!“ in Schritten und Endergebnis in beiden Buildtypen.

## Empfehlungen je Karte

„Belegt“ bezieht sich auf den angegebenen technischen Umfang. „Teilweise“ lässt die Prüfung mit realen Antworten bzw. weiteren Beispielen offen. Die Bewertung beschreibt keine Freigabe des Gesamtsystems.

| Karte | Befund | Empfehlung |
|---|---|---|
| V03-001 | Für die Gesamtbewertung fehlen neue Sprache, Zeiten und PDF. | Offen |
| V03-002 | Aktive Verben, geläufige Wörter und abwechslungsreiche Sätze sind in beiden Sprachen vorgegeben. | Teilweise |
| V03-003 | Kurze Antworten und der Ergebnis-Modus sind vorgesehen. Kein echter Längenvergleich. | Teilweise |
| V03-004 | Fakten dürfen ohne zusätzliche Schritte geliefert werden. Geforderte Begründungen haben Vorrang. | Teilweise |
| V03-005 | Floskeln und Vorreden werden im Prompt adressiert. Android warnt bei einzelnen Formulierungen. | Teilweise |
| V03-006 | Der Cloud-Satz übernimmt die erkannte Frage nicht als eigenen Absatz. Eine Wiederholung innerhalb der freien Erklärung bleibt möglich. | Teilweise |
| V03-007 | Der Setzer vermeidet direkte Dubletten und ein schon gezeigtes Gleichungsergebnis im geprüften Fall. | Belegt für identische Ergebnisse |
| V03-008 | Der Cloud-Text beginnt im Einzelfall mit dem Aufgabenzeichen. Die erforderliche KI-Kennzeichnung bleibt am Ende. | Belegt für die vom Setzer erzeugte Überschrift |
| V03-009 | Regeln gegen überflüssige Auszeichnung sind enthalten. Keine Gesamtprüfung der Darstellung. | Teilweise |
| V03-010 | Kurze und mittellange Sätze werden verlangt. Keine echte Längenverteilung. | Teilweise |
| V03-011 | Der lokale Abgleich behandelt ausgewählte Rechenaufgaben. Offene Fächer benötigen fachliche Prüfung. | Teilweise |
| V03-012 | Klassenangabe, Wortwahl, Material und Verfahren dienen als Hinweise. Das erschlossene Niveau wurde nicht bewertet. | Teilweise |
| V03-013 | Alle zwölf Operatorpaare sind im Prompt repräsentiert. Eine eigenständige Klassifizierung wurde nicht nachgewiesen. | Teilweise |
| V03-014 | DE- und EN-Zweige sowie die Sprachvorgabe funktionieren im Handler. Sprachqualität und Ausgabeinhalt bleiben offen. | Belegt für Sprachrouting |
| V03-015 | Weniger Semikolons in Prosa sind vorgegeben, SQL-Zeichen bleiben erhalten. | Teilweise |
| V03-016 | Android markiert freistehende doppelte Bindestriche. Das SQL-Literal bleibt unverändert. | Teilweise |
| V03-017 | Gedankenstriche sind im Prompt adressiert. Android prüft einzelne abgesetzte Varianten. | Teilweise |
| V03-018 | Einzelne Einleitungen werden markiert. Kein vollständiger Übergangsprüfer. | Teilweise |
| V03-019 | Überflüssige Zusammenfassungen werden vermieden, ausdrücklich geforderte Zusammenfassungen bleiben vorgesehen. | Teilweise |
| V03-020 | Unnötige Klammern in Prosa sind adressiert. Formel- und Codeklammern bleiben erlaubt. | Teilweise |
| V03-021 | Dekorative Zeichen und Emojis sind in den Vorgaben enthalten. Der Test bewahrt Minuszeichen und Dezimalkommas. | Teilweise |

### V03-022 bis V03-033 · Je zwei durchlaufene Handlerfälle

Alle folgenden Karten sind **teilweise** belegt. Der Prompt enthält beide Sprachfassungen in jeweils getrennten Zweigen. Die passende Regel steht im statischen Sprachblock der jeweiligen Sprache. Der Test prüft die Instruktion und den Transport. Die Befolgung durch ein Modell bleibt offen.

| Karte | Deutsch | Englisch | Kontrollierte Vorgabe |
|---|---|---|---|
| V03-022 | Nenne | Name | Nur verlangte Fakten |
| V03-023 | Berechne | Calculate | Entscheidende Schritte |
| V03-024 | Bestimme | Determine | Entscheidende Schritte |
| V03-025 | Erkläre | Explain | Zusammenhang erläutern |
| V03-026 | Begründe | Justify | Behauptung begründen |
| V03-027 | Beschreibe | Describe | Sachlich beschreiben |
| V03-028 | Vergleiche | Compare | Beide Seiten berücksichtigen |
| V03-029 | Diskutiere | Discuss | Argumente abwägen |
| V03-030 | Analysiere | Analyse | An Material anknüpfen |
| V03-031 | Beweise | Prove | Vollständigen Beweis verlangen |
| V03-032 | Skizziere | Sketch | Darstellungsgrenzen benennen und ohne Zusatzwort wie „Diagramm“ die Grafikregel aktivieren |
| V03-033 | Fasse zusammen | Summarise | Verlangte Verdichtung |

### Promptaufbau und Vergleichsbasis

| Karte | Befund | Empfehlung |
|---|---|---|
| V03-034 | Grundanweisungen im Standardmodus mit o200k_base lokal gemessen. 587 Tokens auf Deutsch und 487 auf Englisch. | Belegt für den Grundblock |
| V03-035 | Neun Eingabegruppen je Sprache prüfen Abwesenheit, Einzelwahl und kombinierte Wahl der sechs Fachhinweise einschließlich Reihenfolge. | Belegt für geprüfte Auslöser |
| V03-036 | Pro erfolgreichem Erkennungsfall genau ein simulierter Anbieteraufruf. Kein zusätzlicher Stilaufruf. | Belegt für Handlerpfad |
| V03-037 | Kurze Antworten und begrenzte Felder sind implementiert. Tatsächlicher Ausgabetokenverbrauch bleibt offen. | Teilweise |
| V03-038 | Die ersten drei statischen Blöcke bleiben für alle drei Modi und für wechselnde Aufgaben je Sprache gleich. Kein Cachetreffer nachgewiesen. | Teilweise |
| V03-039 | Lokale [Textprüfung](../../android/app/src/main/java/com/handscript/app/ai/local/AnswerReview.kt), [Satzlogik](../../android/app/src/main/java/com/handscript/app/ai/local/SolutionSheet.kt) und [Schema](../../supabase/functions/ai-solve/schema.ts) prüfen und bewahren Begründungen, Zahlen und Syntax. | Belegt für deterministische Prüfung |
| V03-040 | [V2-Bericht](../../Ergebnis_V2/Testbericht.md) und [Sprachvergleich](../../Ergebnis_V3/Sprachvergleich.md) dokumentieren die echte, aus Test 01 wiederverwendete Antwort. | Belegt als historische Basis |

### Lokaler Tokenvergleich mit dem archivierten Vorlauf

`python -B PROJECT_MANAGEMENT/verification/prompt_tokens.py` führt die aktuelle Funktion `homeworkPrompt` mit Deno im Cache-Modus aus. Das [Messprogramm](../verification/prompt_tokens.py) zählt die fertigen Anweisungen und die gespeicherten [deutschen](../../Ergebnis_V3/Systemprompt_DE.txt) und [englischen](../../Ergebnis_V3/Systemprompt_EN.txt) Vorlauftexte mit demselben lokalen Tokenizer. Geprüfter Quellstand von prompt.ts nach SHA-256 ist `ef9159f64acdc9a914eb1924509ed862776efaa1ef1acff286f72b2ec86439b5`.

| Anweisungen | DE | EN |
|---|---:|---:|
| Archivierter Vorlauf mit mathematischem Hinweis | 574 | 474 |
| Aktuell ohne Fachhinweis, mit Lösungsweg | 587 | 487 |
| Aktuell Mathematik, nur Ergebnis | 607 | 507 |
| Aktuell Mathematik, mit Lösungsweg | 608 | 508 |
| Aktuell Mathematik, ausführlich | 610 | 510 |
| Aktuell SQL, mit Lösungsweg | 614 | 514 |
| Synthetischer Grenzfall mit allen sechs Fachhinweisen, mit Lösungsweg | 735 | 635 |

Der Grundblock einschließlich Antwortmodus und Sprachangabe liegt im angestrebten Bereich von 300 bis 600 Tokens. Fachhinweise können die deutsche Gesamtanweisung über 600 Tokens bringen. In beiden Archivdateien stand genau ein mathematischer Hinweis. Beim vergleichbaren aktuellen Fall mit Lösungsweg kommen pro Sprache 34 Tokens hinzu. Die Änderung umfasst auch Regeln für den Antwortmodus und ausdrücklich verlangte Begründungen. Aus dieser Mehrlänge lässt sich weder die Antwortqualität noch eine Änderung der Gesamtkosten ableiten.

Für die Messung wurden CPython 3.13 unter Windows x64, Deno aus dem lokalen Werkzeugcache, das vorhandene tiktoken-0.14.0-Wheel und die gespeicherten o200k_base-Rangdaten verwendet. Das Skript prüft die SHA-256-Werte beider Cachedateien und bricht bei fehlenden Dateien oder abweichender Archivzählung ab. Der native Tokenizer wird vorübergehend lokal geladen und nach Beendigung des Hilfsprozesses entfernt. Weder Installation noch Netzwerkzugriff sind erforderlich. Die frühere Bibliotheksversion ist im Vorlauf nicht belegt. Beide damaligen Zählwerte wurden exakt reproduziert.

Die [Kostenanalyse](../../Ergebnis_V3/Kostenanalyse.md) dokumentiert 2.779 Eingabe- und 943 Ausgabetokens des bereits verwendeten V1/V2-Vorgangs. Diese Anbieterwerte umfassen eine andere Nutzlast. Der lokale Vergleich zählt ausschließlich den Anweisungstext und lässt Seitentext, Bilder, Schema, Nachrichtenrahmen, Antwort und mögliche Cachetreffer aus. V03-041 bis V03-048 wurden anschließend für das freigegebene Einzelblatt abgeschlossen. Der [Testbericht](../../Ergebnis_V3/Testbericht_V3.md) trennt Vorlauf und echte Messung.
