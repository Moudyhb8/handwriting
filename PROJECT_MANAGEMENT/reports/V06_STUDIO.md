# V6 · Oberfläche und Dokumente

## Im isolierten Gastprofil geprüft

Die Übersicht hat oben rechts einen Ordner neben dem Profil. Sie zeigt die drei zuletzt bearbeiteten Dokumente. Die vollständige Liste lädt aus Room nur Kennung, Titel und Änderungszeit. Suche und Sortierung verändern keine Quelldateien. Umbenennen ist auf 100 Zeichen begrenzt. Löschen erfordert Bestätigung. PDF speichern und Teilen bleiben in der Vorschau.

Im Flugmodus das vorhandene synthetische Dokument „Lösungen“ über das Menü dupliziert, die Kopie in „Rechenblatt“ umbenannt, nach Namen sortiert und mit „rechen“ gefunden. Die Vorschau der Kopie enthält 37 und 31. Im ersten Durchlauf zeigte der zusammengefasste Hinweis „Seiten 2, 3“. Die vom Solver bereits ab eins gezählten Seiten wurden zweimal hochgezählt. WorksheetMessage.scanLabel verarbeitet jetzt die Originalnummern. Siehe WorksheetLayoutTest und die [Aufnahmen 79 bis 86](../screenshots/index.html) vor der Korrektur.

Der Vergleich ist beim ersten Start und in „Meine Dokumente“ erreichbar. Die App erzeugt das Musterblatt mit synthetischen Konturen aus dem lokalen Renderer. Es gibt keinen Profilzugriff und keine Netzanfrage. Die erste Vorschau war zu klein und zu dünn. Die Beispielgröße wurde von 26 auf 34 pt angehoben.

## Technische Belege

- LibraryTest prüft Namensregeln, Suche, Sortierung sowie unveränderte Profilrevision, Seed und Herkunft einer kopierten Lösung.
- LibraryDeviceTest verwendet eine eigene Room-Datenbank im Arbeitsspeicher. Eine fehlende Ebene verhindert die Kopie. Nach erfolgreicher Duplizierung sind Seitendaten und Ebenendatei selbst nach Löschen des synthetischen Originals vorhanden. Separater Test der Beispielseite in beiden Sprachen.
- [25 Android-Tests](../test-results/android-v6.txt) und [Debug-Build](../test-results/gradle-v6.txt) erfolgreich. Kein Benutzerprofil entfernt, kein Benutzerkonto nötig.
- Noch offen sind ein echter TalkBack-Durchgang, das Wiederholen einzelner Cloud-Aufgaben ohne Doppelkosten und die Abnahme auf physischen Geräten.

## Wiederholung nach dem Update

Nach Installation mit Erhalt der Daten waren Profil und „Rechenblatt“ verfügbar. Die [Vorschau](../screenshots/87-Seiten-Korrigiert-DE.png) zeigt jetzt „Seiten 1, 2“ genau einmal. Das [korrigierte Beispiel](../screenshots/88-Beispiel-Korrigiert-DE.png) behält beide vollständigen Zeilen. Der einzelne Kaltstart mit am start -W dauerte 2104 ms. Dies ist ein Emulatorwert.
- [Anzeigeprüfung](V10_QUALITAET.md) nach der Anpassung an große Schrift und Querformat. Alle zehn Konfigurationen zeigen Ordner und PDF-Aktion im ersten Bild. Der separate Erststart ohne Profil und der Rückweg nach entzogenem Dateizugriff bestanden.
## Erneuter Export, Teilen und Wiederherstellung

Im Testgast wurde die lokale Kopie „Rechenblatt“ mit den beiden per OCR gelesenen Aufgaben wieder geöffnet. Über [Stil ändern](../screenshots/89-Stil-DE.png) wurden blaue Tinte und [kariertes Papier](../screenshots/90-Stil-Optionen-DE.png) ausgewählt. [Die Vorschau](../screenshots/91-Kariert-Blau-DE.png) zeigt die beiden Seitennummern und den Hinweis, dass nur 22 von 54 Zeichen aus dem synthetischen Testprofil stammen.

Die [gespeicherte Android-Datei](../comparisons/v5/Rechenblatt-kariert.pdf) kam im Systemdialog als HW_V6_Kariert_2912.pdf in den Download-Ordner des Testgasts. Die zurückgelesene Kopie wurde separat in PyMuPDF geöffnet. Eine A4-Seite mit 595 × 842 pt, kariertem Hintergrund und [blauen Ergebnissen](../comparisons/v5/Rechenblatt-kariert.png). Nachgerechnet wurden 25 + 12 = 37 und 48 − 17 = 31. Der Teilen-Knopf öffnete Android ChooserActivity. Der Dialog wurde ohne Zielwahl geschlossen. Kein Versand.

Nach Ende des App-Prozesses mit am force-stop im Gast und Kaltstart über MainActivity wurde „Rechenblatt“ erneut geöffnet. Der [Aufnahme nach dem Neustart](../screenshots/92-Neustart-Kariert-DE.png) entspricht der Vorschau im Bereich der Bildschirmzeilen 600 bis 1829 exakt. Die mittlere absolute Differenz der RGB-Werte ist dort null. Das ist eine Kontrolle eines vollständig gespeicherten Dokuments. Ein Abbruch im laufenden Schreibvorgang oder ein Geräte-Neustart ist damit nicht überprüft.
## Einzelne lokale Aufgaben neu rechnen

[Details und Korrekturdialog](../screenshots/93-Korrektur-DE.png) · [Kopie mit Ergebnis 32](../screenshots/94-Korrektur-Kopie-DE.png) · [Beide Dokumente](../screenshots/95-Korrektur-Original-DE.png)

Unter „Details anzeigen“ kann eine Aufgabe aus einer lokalen Lösung ausgewählt werden. Im Test wurde auf Seite 2 ausschließlich 48 − 17 durch 48 − 16 ersetzt. Der lokale Solver prüfte die Rechnung erneut. Die Kopie enthält 37 und 32, das wieder geöffnete Original weiterhin 37 und 31. Papierraster und Farbe blieben erhalten. Gleiche Aufgabennummern auf verschiedenen Seiten werden anhand ihres Eintrags in der ursprünglichen Reihenfolge unterschieden. Im JVM-Test bleiben auch Seed, Profilrevision und Warnungen zum ursprünglichen Scan erhalten. Die Kopie wird erst bei eindeutigem verifiziertem Ergebnis angelegt. Eine neue Cloud-Anfrage und eine Änderung vorhandener KI-Meldungsreferenzen sind ausgeschlossen. KI-Aufträge können bisher nicht einzeln erneut beauftragt werden.

Ein Test mit eingefügtem Zeilenumbruch zeigte eine unzuverlässige Behandlung im einzeiligen Eingabefeld. Die App behält eine ungültige Eingabe jetzt zur Korrektur sichtbar, sperrt dabei die Bestätigung und prüft beim Rechnen nochmals auf mehr als eine Aufgabe, Steuerzeichen und die Grenze von 500 Zeichen. Der Inhalt bleibt während der Eingabe im Dialog. Eine Änderung wird erst durch ausdrückliche Bestätigung übernommen.

## Verarbeitung und Abbruch

Die Anzeige trennt das Einlesen von der Handschrifterkennung. Für Aufgaben gibt es eigene Zustände beim Lesen, lokalen Rechnen, Prüfen und Erzeugen der Handschrift. Das PDF wird separat vorbereitet. Der Erfolgszustand meldet die tatsächlich gespeicherte Datei. Die Belegung des laufenden Auftrags erfolgt mit compareAndSet. Die Ladeanzeige zeigt Seitenzahlen nur bei vorhandener Gesamtzahl. Nach einer fehlgeschlagenen oder leeren Layoutberechnung gab es vorher dieselbe leere Ausgabe wie bei einer laufenden Berechnung. Die Vorschau zeigt jetzt einen Hinweis mit einer lokalen Wiederholung. Eine ältere Berechnung kann dabei nicht zum Export freigegeben werden. PreviewResultTest trennt Fehler, Abbruch, leere Ausgabe und erfolgreichen erneuten Aufbau. Der Abbruch einer veralteten Berechnung bleibt ein Abbruch. Das Neuladen der Vorschau greift weder auf das Aufgabenblatt noch auf einen KI-Dienst zu.
