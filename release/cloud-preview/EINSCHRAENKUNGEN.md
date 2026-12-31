# Grenzen dieser Vorschau

**Nur für den isolierten Test.** Die APK besitzt eine Testsignatur. Die App hat die reguläre Paketkennung. Das AAB ist unsigniert. Die Testversion ist weder zur Weitergabe an eine Pilotgruppe noch zum Play-Upload freigegeben.

## Das funktioniert lokal

Profile aus Vorlagen, Notizprüfung, Umwandlung markierbarer PDFs, Vorschau, Papier und Tinte, Bibliothek, Export, die Übergabe an den Android-Teilen-Dialog sowie lokale OCR und begrenzte Rechenfälle wurden auf Emulatoren geprüft. Die Android-Auswahl eines Ziels zum tatsächlichen Versand wurde abgebrochen. Für „Lokal rechnen“ sind einfache Rechnungen, ausgewählte Gleichungen und bestimmte Tabellen geeignet. Bei Aufgaben mit Diagrammen, freiem Text und unbekannten Formeln ist eine fachliche Prüfung nötig.

- **Erkennung** · Bei einer getrennten Kontrollseite war unter 46 Ausschnitten nur eine Zuordnung eindeutig richtig. In 16 Fällen war die richtige Form unter den angebotenen Optionen. Kontrolliere die Beschriftung, auch bei OCR. Bei einer Testnotiz wurde ein L als C gelesen.
- **Schriftbild** · Wenig Material erzeugt viele angenäherte Zeichen. Das kleine e wirkt bisweilen schmal, einzelne Zweien ähneln einer 6. Wiederholungen und enge Wortabstände kommen vor.
- **Layout** · Bei Platzmangel können Speichern und Teilen gesperrt sein. Prüfe die hervorgehobene Stelle. Wähle eine kleinere Schrift oder neues Papier. Neues Papier setzt den Text um und übernimmt Grafiken und Spalten nicht zuverlässig.
- **Geräte** · Zwei API-37-Emulatoren decken keine echte Kamera, physische Tablets, alle Android-Versionen oder den Betrieb mit 16-KiB-Speicherseiten ab. Der Test bei hoher Last ergab drei Zeitüberschreitungen. Die Wiederholung bestand.

## Was eine Freigabe noch verhindert

Die Vorschau enthält den echten Supabase-Endpunkt. Die beiden aktiven Dienste für KI und Kontolöschung stehen auf Version 1. Fünf lokale Migrationen und spätere Funktionen sind noch nicht ausgerollt. Anmeldung, Mailzustellung, Modellantwort, Meldungsbearbeitung und Löschung wurden in dieser Version nicht Ende zu Ende am produktiven Dienst geprüft. Das Paket enthält keine Play-Kaufberechtigung. Es gab keinen echten Kauf und keinen Pilotversuch.

Es fehlen unter anderem die Bestätigung der Play-Konfiguration und Signatur, Zahlungsprodukte bei Monetarisierung, produktive Mail- und Supportwege, die öffentliche Datenschutz- und Löschseite, Anbieterfristen, rechtliche Prüfung sowie die Freigabe zum Test mit Personen. Die Pilotunterlagen enthalten nur synthetische Beispiele und eine leere Rückmeldetabelle.
