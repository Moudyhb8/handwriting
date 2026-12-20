# HANDWRITING · Nutzertest RC2

**Stand 20.12.2026 · Noch keine Tests mit echten Menschen.** Die technische [Abnahme von RC2](release/rc2/RELEASE.md) arbeitet mit synthetischen Schriftproben. Sie belegt keine Wiedererkennbarkeit bei echter Handschrift.

[Lokales Testpaket als ZIP](release/rc2/HANDWRITING-RC2-Pilot.zip) · [Anleitung für die Moderation](release/rc2/pilot/START.md) · [Leeres Messblatt](release/rc2/pilot/Moderation/Beobachtung.csv)

## Vor dem ersten Versuch

Nur mit Zustimmung testen, Abbruch jederzeit ermöglichen. Vorab Löschfrist und Verwendung der Daten besprechen. Keine Namen, privaten Inhalte, Unterschriften, Schul- oder Kundendaten sammeln. Echte Handschrift nur nach ausdrücklicher Einwilligung und nur auf dem Testgerät verwenden. Keine Kopien weitergeben. Bei Ablehnung stehen synthetische Beispiele zur Verfügung.

Die Moderation bereitet eine frische, getrennte Installation der [Test-APK](release/rc2/pilot/HANDWRITING-RC2-test.apk) im Flugmodus vor. Sie verwendet einen lokalen Testschlüssel. Keine bestehende private App überschreiben. Nur das [Lernblatt](release/rc2/pilot/Material/Lernblatt.pdf) in Downloads ablegen. Schreib-App mit PDF-Export und Stift verfügbar halten. Das Gespräch vorab auf die Einwilligung beschränken.

## Unbegleiteter Einstieg

Zuerst nur den [Store-Ausschnitt](release/rc2/pilot/Material/01-Store.pdf) zeigen, dann wieder weglegen. Das Lernblatt zeigen, die App beim ersten Öffnen übergeben und ohne weiteren Hinweis genau diese Aufgabe stellen.

> Wandle dieses Lernblatt in deine Handschrift um.

Ab jetzt die Zeit messen. Die erste Dateiwahl und jeden Rücksprung notieren. Nur beobachten, auch wenn die Person nicht sofort weiterkommt. Bei Bitte um Hilfe oder drohendem Abbruch zuerst die Stelle und die Frage festhalten. Ab dem ersten Hinweis als unterstützt werten. Speichererfolg durch Öffnen der neuen Datei außerhalb der App überprüfen.

## Auswertung und freiwillige Vertiefung

- Erst jetzt nach der ursprünglichen Erwartung fragen. Kann die Person erklären, welche Datei die Form der Zeichen geliefert hat und welche den Inhalt? Passt die Erklärung zum beobachteten Verhalten?
- Pro Versuch eine CSV-Zeile mit zufälliger Kennung anlegen. Zeit bis zur ersten Hilfe und zum Export, selbstständiges Speichern, Öffnen und Abbruch getrennt erfassen. Nicht beobachtete Merkmale als „nicht geprüft“ markieren.
- Bei echter Schrift denselben Satz zusätzlich von Hand schreiben lassen und danebenlegen. „Woran erkennst du deine Handschrift wieder?“ Bewertung von 1 (gar nicht) bis 5 (eindeutig), auffällige Buchstaben und Unterschiede festhalten. Bei synthetischen Proben diese Wertung auslassen.
- Danach bei Interesse die Schreibvorlage in einer Schreib-App wie Goodnotes ausfüllen und als flache und bearbeitbare PDF vergleichen, soweit verfügbar. Die benötigte Zeit fürs Ausfüllen getrennt messen. Zusätzlich eine Mitschrift prüfen, falsche Vorschläge korrigieren und nur trennbare Einzelzeichen übernehmen. Fehlende Exportoptionen ausdrücklich festhalten.
- Für einen zweiten Durchgang ein Lernblatt aus einer anderen App teilen und ein begonnenes Profil ergänzen. Beobachten, ob die Person die automatische Rückkehr erwartet. „Neues Papier“ ausprobieren und den Verlust von Grafiken mit der Erwartung abgleichen.
- Nach dem Versuch Testprofile, Dokumente, Downloads und Kopien in der Schreib-App vereinbarungsgemäß löschen. Die CSV lokal geschützt aufbewahren. Keine ausgefüllten Protokolle oder echten Proben im Repository speichern.

<details>
<summary>Frühere Ideen für spätere Versionen, außerhalb des Piloten</summary>

## Experimente und Reihenfolge

1. Mehrere Profile, Varianten, nachträgliche Zeichen, Text- und PDF-Empfang sind integriert. Formeln mit der bisherigen Engine gegen einen Überlaufkorpus prüfen. Das Debug-Experiment für Lernkarten nutzt vier Felder pro Seite. Eine Leerzeile wechselt das Feld. Vor Freigabe Papierausdruck und Schnitt prüfen.
2. Für freie Schriftproben zuerst einwilligungsbasierten DE/EN-Korpus besorgen. Eine bis drei Zeilen auswählen, Transkription aus Textschicht oder manueller Eingabe bestätigen, Wörter ausrichten und nur sicher trennbare Glyphen importieren. Verbundene Formen als Wortproben behalten. ML Kit Text Recognition anhand des Korpus bewerten. Digital Ink nur bei echten Stiftdaten.
3. Scan-OCR benötigt Unsicherheitsanzeige. Im Modus Originalpositionen die Geometrie mehrspaltiger Seiten mit Originalen prüfen. Für die Textkopie die Lesereihenfolge separat vergleichen. Für durchsuchbare PDFs echte Auswahl, Suche und Kopieren prüfen. Danach DOCX/Markdown, Bilder, Tabellen und einen Korpus für Überläufe, Beschnitt und Überlagerungen ergänzen. Für Arabisch zunächst RTL, BiDi, Kontextformen, Diakritika und gemischte Zahlen mit Lesenden testen.
4. OpenType separat mit Font-Werkzeugen und Textabdeckung validieren. Backup erst nach Revisionstests und Datenschutzkonzept. Supabase Auth/Postgres/Storage nur bei bestätigtem Sync-Bedarf mit RLS-Isolation und Löschtests. VATr nur bei gemessener Schwäche im Blindtest. Vor einem Modellversuch Lizenzen, Texttreue, Auflösung und Laufzeit vergleichen. LiteRT oder ONNX Runtime Mobile erst danach bewerten.
5. Kein aktives Preismodell. Kostenlosen Einstieg mit einem Profil und ersten Exporten gegen lokalen Einmalkauf testen. Abo setzt laufenden Mehrwert voraus. Bei einer separaten Billing-Freigabe Testprodukte, Wiederherstellung, Pending Purchases, Acknowledgement und serverseitige Prüfung für serverseitige Vorteile testen.

</details>
