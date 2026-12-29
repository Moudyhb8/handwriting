# Qualität und Segmentierung beim lokalen Import

## Kontrollblatt

Die [Testseite](Schriftgroesse.pdf) enthält zweimal „Eine kleine Notiz“ in Caveat. Die erste Zeile belegt 15 Pixel Höhe im Arbeitsbild. Die zweite belegt 64 Pixel. Handwriting01 unter Android API 37 las „Eine Weine Notiz“ und „Eine kleine Notiz“.

Der erste Versuch zeigte [keine Warnung](../screenshots/58-Kleine-Notiz-DE.png) bei 15 Pixeln. Nach der Anpassung warnt die App bei länglichen Ausschnitten mit höchstens 16 Pixeln Höhe. Die [erste Zeile](../screenshots/60-Hinweis-Groesse-DE.png) erhielt die Empfehlung, einen vergrößerten Ausschnitt zu laden. Bei der [zweiten](../screenshots/61-Kontrolle-Groesse-DE.png) blieb sie aus. Ein Schnitt durch das E löschte den alten Textvorschlag und zeigte den [konkreten Hinweis zum Regler](../screenshots/62-Schnitt-DE.png).

Die lokale Prüfung unterscheidet durchtrennte Striche, zu wenig sichtbare Tinte, geringe Zeichenhöhe, Unschärfe und mehrdeutige Abstände. Sie gibt pro Auswahl einen Hinweis. Bei einem Hinweis oder unverändertem automatischem Vorschlag muss der Nutzer die Aufteilung bestätigen. Flache mathematische Zeichen wie das Gleichheitszeichen sind bei entsprechender Beschriftung vom Größenhinweis ausgenommen. Es handelt sich um Heuristiken zur Bildqualität. Die Richtigkeit einzelner Zeichen lässt sich daraus nicht ableiten.

## Prüfungen

- SampleLayoutTest prüft 10, 15, 16 und 17 Pixel Höhe, eine blasse Maske, uneindeutige Wortlücken und Zuschnitte von links und rechts. Überlappende Ober- und Unterlängen bleiben bei zwei getrennten Zeilen vollständig erhalten. Die Summe belegter Pixel ist identisch. [JVM](jvm.txt)
- NotesTest liest sechs Zeilen auf drei Seiten und prüft nach [Drehung](deskew.md) und [Projektion](perspective.md) die Anzahl und Abmessungen von Zeilen und Wortbereichen. [Android](android-continuation.txt)
- In der App wurden die Wortgrenzen beider perspektivisch verzerrten Zeilen kontrolliert. Bei falsch gelesenen Wörtern bleibt [manuelle Korrektur](ocr-review.md) erforderlich. Übereinander geschriebene, tatsächlich miteinander verbundene Zeilen können weiterhin zusammenfallen.

## Einzelzeichen mit versetztem Punkt

Die lokale OCR schlug auf [Punkte.pdf](Punkte.pdf) korrekt „ioioio“ vor. Die Einzelprüfung zeigte [zunächst nur drei o](../screenshots/64-Punkte-vorher-DE.png). Eine zwei Pixel breite Lücke zwischen Punkt und Stamm genügte zur fälschlichen Trennung. Beide Teile des i wurden einzeln verworfen.

Die gemeinsame Segmentierung für Einzelzeichen und Buchstabenverbindungen sucht oberhalb des Stamms nach kleinen, seitlich verschobenen Punkten. Ausschließlich ein eindeutig benachbarter Stamm kann einen Punkt erhalten. Das gleiche Blatt ergab [alle sechs vollständigen Formen](../screenshots/66-Punkte-nachher-DE.png). Die Felder blieben bis zur manuellen Beschriftung leer. SampleLayoutTest prüft die Pixelanzahl und den Verzicht bei zwei möglichen Stämmen.

## Bestätigte Verbindungen

NoteMatch vergleicht neue Ausschnitte lokal auch mit ausdrücklich gespeicherten Buchstabenverbindungen. Bisher waren nur ganze Wörter und Einzelzeichen im Vergleich. Bei zwei konkurrierenden Beschriftungen bleibt die Zuordnung offen. Die App zerlegt eine zusammenhängende Kontur nicht anhand einer vorgegebenen Buchstabenanzahl.

NotesTest.joinedInkIsRecognizedOnlyWithAnUnambiguousSavedLabel prüfte eine synthetische Verbindung „it“. Ohne Profil blieb der Vorschlag leer, nach Speichern und Laden erschien „it“. Dieselbe Form zugleich als „tt“ gespeichert ergab keinen Vorschlag. Beim Rendern von „mit“ blieb „it“ als Einheit aus der Probe erhalten. Der ursprüngliche Test erwartete fälschlich eine unveränderte PNG-Maske. Die V4-Verarbeitung wandelt sie in Mittellinien um. Der korrigierte Test prüft Herkunft, Dichtegitter, Formtyp und nicht leere Stiftpfade. Die resultierende temporäre PDF wurde in Android wieder als eine Seite geöffnet. Der Test belegt das Wiedererkennen bereits zugeordneter Verbindungen. Unbekannte Schreibschrift benötigt weiterhin OCR oder eine Beschriftung.

## Ausführung

Der lokale Debug-Lauf mit HW_LUNA=true umfasst assembleDebug, assembleDebugAndroidTest und testDebugUnitTest im Gradle-Offlinebetrieb. Die Android-Instrumentierung lief als isolierter Gast unter Nutzer 10 auf Handwriting01 mit API 37. Es wurden PositionTest, CompactTest.focusedWorkbookKeepsSlotIdentity, CompactTest.v2RoundTrip, ProfilePdfTest und NotesTest ausgewählt. [Build](gradle-continuation.txt) · [JVM](jvm.txt) · [Instrumentierung](android-continuation.txt)

Die Testseiten sind synthetisch und enthalten keine persönlichen Notizen. Der Lauf prüft die lokale Verarbeitung. Keine Anmeldung an einem Produktivkonto, keine Modellanfrage und keine Veröffentlichung.

## Seitliche Skizzen

Auf [Skizze.pdf](Skizze.pdf) überbrückt ein gezeichnetes Haus rechts neben den beiden Textzeilen den Zwischenraum. [Vorher](../screenshots/68-Skizze-vorher2-DE.png) lag es im Ausschnitt der zweiten Zeile. Nach der Korrektur sind die [erste Zeile](../screenshots/69-Skizze-Text1-DE.png), die [zweite Zeile](../screenshots/70-Skizze-Text2-DE.png) und das [Haus](../screenshots/71-Skizze-Einzeln-DE.png) getrennt. Das Haus bleibt manuell zugänglich und bekommt keine automatische Beschriftung. Die zweite Zeile braucht weiterhin die Korrektur „kleihe“ zu „kleine“.

Der lokale Test überprüft links und rechts stehende Skizzen, die Zahl erhaltener Pixel und den Ausschluss aus Einzelzeichen und den für Luna zusammengestellten Proben. Der Lauf verwendet keine Cloud-Verbindung. Die Trennung setzt eine breite freie Spalte und zwei kürzere, getrennte Textzeilen voraus. Eine isolierte Formel neben nur einer Zeile löst diese Heuristik nicht aus. Überlappende Zeichnungen, Randnotizen und andere Seitenaufteilungen bleiben manuell zu prüfen.
