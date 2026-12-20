# HANDWRITING · Erster Test mit eigener Handschrift

Stand 20.12.2026 · [Leeres Messblatt](release/rc1/pilot.csv) · [Release-Protokoll](release/rc1/RELEASE.md)

**Bisher gibt es keine Ergebnisse von Menschen oder aus Goodnotes.** Alle bisherigen Messungen, PDFs und Bildschirmaufnahmen dokumentieren synthetische Eingaben. Die Beobachtung beginnt erst mit Einwilligung. Ohne private Inhalte, Namen, Unterschriften und Schul- oder Kundendaten arbeiten. Die Dateien bleiben auf dem Testgerät. Eine Weitergabe erfordert eine gesonderte Zustimmung. Abbrechen ist jederzeit möglich.

## Für die Testperson

Du brauchst die Test-App, Goodnotes und eine selbst erstellte PDF mit markierbarem Text, einer kleinen Tabelle oder einem Bild. Verwende einen neuen Satz, zum Beispiel „Heute gieße ich zwölf Blumen.“, einmal darin. Schreibe ihn auch auf Papier und lege das Papier zur Seite. Lass den Satz aus den Schriftproben heraus.

1. Starte die Uhr beim ersten Öffnen der App. Versuche zunächst ohne Hilfe, eine PDF in deiner Schrift zu speichern. Die beobachtende Person notiert, wo du suchst, zurückgehst oder Hilfe brauchst. Lies erst dann die weiteren Schritte.
2. Wähle „Ohne Anmeldung fortfahren“, „PDF erstellen“ und „Vorlage verwenden“. Speichere „Allgemein“, öffne die PDF in Goodnotes und schreibe die Zeichen mit dunkler Tinte in die Felder. Lass die vier Eckmarken frei. Schreibe die mehrfach angebotenen Zeichen jeweils neu.
3. Exportiere dasselbe ausgefüllte Blatt als bearbeitbare und als flache PDF, soweit Goodnotes diese Optionen anbietet. Notiere die genauen Optionsnamen. Importiere die erste Datei über „Ausgefüllte Vorlage importieren“ und speichere das Profil. Wähle deine getippte PDF. Prüfe das Originalformat und speichere. Stoppe die Zeit, sobald du die gespeicherte Datei öffnen kannst.
4. Vergleiche den neuen Satz in der Ausgabe mit deinem handgeschriebenen Satz. Erkennst du deine Schrift wieder? Nenne die auffälligsten Buchstaben, Wortabstände und Verbindungen. Zähle Korrekturen und notiere, ob weitere Proben nötig waren.
5. Öffne in der Vorschau „Stil ändern“ und „Neues Papier“. Prüfe auch die Hinweise zu fehlenden Bildern und Tabellen. Bestätige nur, wenn du diese Änderungen erwartest. Speichere mit anderem Namen. Vergleiche Seiten, Textfolge, Schriftgröße, Zeilenumbrüche, Tabelle und Bilder in beiden Dateien mit der Quelle.
6. Importiere über „Meine Handschrift“ und „Schriftprobe ergänzen“ die zweite Exportart. Unter den Erkennungsdetails „Als neues Profil speichern“ wählen, damit beide Proben unabhängig vergleichbar sind. Wiederhole die Ausgabe mit demselben Satz. Teste anschließend das Ergänzen einer Probe im selben Profil, bei Bedarf auch über „Mathematik“.
7. Teste „Eigene Notizen importieren“ separat in einem leeren Testprofil auf einer frischen Testinstallation. Verwende ein bis drei selbst geschriebene PDF-Seiten mit getrennten und verbundenen Wörtern. Prüfe jeden Vorschlag, korrigiere eine falsche Zuordnung oder schließe die Zeile aus. Aktiviere die Übernahme geprüfter Einzelzeichen nur für gute Trennungen. Erstelle dieselbe PDF, sobald genug Zeichen erkannt sind.

## Für die Beobachtung

Pro Versuch eine Zeile in der CSV anlegen, auch bei Abbruch. Nur zufällige Testkennung verwenden. Fehlende Exportoptionen als „nicht verfügbar“ vermerken, keine Resultate schätzen. Wiedererkennbarkeit von 1 (gar nicht) bis 5 (eindeutig). Zeiten in Sekunden inklusive Einrichten, zusätzlich die Zeit fürs Ausfüllen getrennt messen. Erwarteten Verlust von Grafiken bei neuem Papier gesondert markieren. Vor dem Test mit der Person die Löschfrist festlegen. Danach Testprofile, Dokumente, Dateien in Downloads und Goodnotes sowie geteilte Kopien nach Vereinbarung entfernen. Keine persönlichen App-Daten zurücksetzen.

## Mitschriften ohne KI

Die Schriftformen stammen aus den Proben. Im RC liefert die lokale OCR optionale Beschriftungsvorschläge. Für den Vergleich OCR-Fehler, ausgeschlossene Zeilen und die Anzahl erkannter Zeichen getrennt erfassen. Der frühere synthetische Testplan bleibt in der Git-Historie und im Fortschrittsbericht nachvollziehbar.

<details>
<summary>Frühere Ideen für spätere Versionen, außerhalb des Piloten</summary>

## Experimente und Reihenfolge

1. Mehrere Profile, Varianten, nachträgliche Zeichen, Text- und PDF-Empfang sind integriert. Formeln mit der bisherigen Engine gegen einen Überlaufkorpus prüfen. Das Debug-Experiment für Lernkarten nutzt vier Felder pro Seite. Eine Leerzeile wechselt das Feld. Vor Freigabe Papierausdruck und Schnitt prüfen.
2. Für freie Schriftproben zuerst einwilligungsbasierten DE/EN-Korpus besorgen. Eine bis drei Zeilen auswählen, Transkription aus Textschicht oder manueller Eingabe bestätigen, Wörter ausrichten und nur sicher trennbare Glyphen importieren. Verbundene Formen als Wortproben behalten. ML Kit Text Recognition anhand des Korpus bewerten. Digital Ink nur bei echten Stiftdaten.
3. Scan-OCR benötigt Unsicherheitsanzeige. Im Modus Originalpositionen die Geometrie mehrspaltiger Seiten mit Originalen prüfen. Für die Textkopie die Lesereihenfolge separat vergleichen. Für durchsuchbare PDFs echte Auswahl, Suche und Kopieren prüfen. Danach DOCX/Markdown, Bilder, Tabellen und einen Korpus für Überläufe, Beschnitt und Überlagerungen ergänzen. Für Arabisch zunächst RTL, BiDi, Kontextformen, Diakritika und gemischte Zahlen mit Lesenden testen.
4. OpenType separat mit Font-Werkzeugen und Textabdeckung validieren. Backup erst nach Revisionstests und Datenschutzkonzept. Supabase Auth/Postgres/Storage nur bei bestätigtem Sync-Bedarf mit RLS-Isolation und Löschtests. VATr nur bei gemessener Schwäche im Blindtest. Vor einem Modellversuch Lizenzen, Texttreue, Auflösung und Laufzeit vergleichen. LiteRT oder ONNX Runtime Mobile erst danach bewerten.
5. Kein aktives Preismodell. Kostenlosen Einstieg mit einem Profil und ersten Exporten gegen lokalen Einmalkauf testen. Abo setzt laufenden Mehrwert voraus. Bei einer separaten Billing-Freigabe Testprodukte, Wiederherstellung, Pending Purchases, Acknowledgement und serverseitige Prüfung für serverseitige Vorteile testen.

</details>
