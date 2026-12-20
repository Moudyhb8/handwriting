# HANDWRITING · Marketingbericht vom 20. Dezember 2026

HANDWRITING ist ein PDF-Werkzeug für Studierende, die aus einer getippten Zusammenfassung und einer eigenen Schriftprobe offline eine neue PDF in ihrer Handschrift erstellen möchten.

**Nachtrag zu RC2.** Die folgenden Beobachtungen und Testzahlen beziehen sich weiterhin auf den damaligen Marketingstand. Die spätere [RC2-Abnahme](release/rc2/TESTS.md) dokumentiert den separaten Release-Build, die gültige Android-Freigabe und die kompakteren Hinweise bei gleichzeitig fehlenden und angenäherten Zeichen. [Play-Fassung RC2](release/rc2/play/README.md)

## Für wen sich die Einrichtung lohnt

**Erste Zielgruppe als Hypothese.** Studierende und erwachsene Lernende mit eigenen, regelmäßig aktualisierten Lernblättern sind ein guter Ausgangspunkt. Besonders geeignet sind Personen, die schon digitale Mitschriften haben und ihre Zusammenfassungen als Text-PDF exportieren können. Wer jede Woche ein neues Blatt erstellt, kann das Schriftprofil wiederverwenden. Der Aufwand für das Ausfüllen oder Prüfen der Probe fällt beim ersten Blatt besonders ins Gewicht. Ob diese Personen den persönlichen Stil dafür wertvoll genug finden, ist offen.

Das stärkste Beispiel ist ein einseitiges Lernblatt mit Überschrift, kurzen Absätzen und einer Grafik wie „Der Mond“. So werden eigene Zeichen und erhaltene Seitenelemente sichtbar. Reine Scans, lange Skripte und komplexe Formelsammlungen sind schlechtere Erstbeispiele. Die Umwandlung braucht lesbaren Computertext, ist auf 50 Eingabeseiten begrenzt und kann Seiten unverändert lassen. Für einen Lerneffekt, Zeitgewinn oder die Wiedererkennbarkeit echter Schrift gibt es keine Messung. [PILOT.md](PILOT.md) enthält den geplanten Versuch.

| Vergleich anhand der Anbieterangaben | Was die Person dort tut | Konsequenz für HANDWRITING |
|---|---|---|
| HandtextAI · Q7 | Importiert PDF-Inhalt in einen Editor und lässt ihn auf gewähltem Papier neu setzen. Der Anbieter beschreibt ein verändertes Layout und unterstützt auch Scans. | Das Originalformat am Beispiel zeigen und den Bedarf an markierbarem Text früh nennen. Keine pauschale Layoutgarantie. |
| Calligraphr · Q8 | Füllt eine Vorlage aus, lädt sie hoch, baut eine Schriftdatei und kann diese installieren. | Schon bei der Vorlage erklären, wozu sie dient. Das Endprodukt ist eine PDF. Niemand muss eine Schriftdatei installieren. |
| Goodnotes · Q9 | Schreibt mit dem Stift, kommentiert PDFs und organisiert Lernmaterial. | Vorhandene Mitschriften als mögliche Quelle für den Stil erklären. Wer Folien von Hand kommentieren will, hat einen anderen Bedarf. |

Die Produktseiten zeigen Anwendungsfälle. Sie belegen weder Marktanteile noch Nachfrage oder einen Qualitätsvorsprung. Der Zielgruppenvorschlag ändert keine Altersfreigabe. Für die Gewinnung erster Testpersonen bietet sich ein freiwilliger Test mit einer Hochschul-Lerngruppe an, die eigene PDF-Zusammenfassungen nutzt.

## Entscheidungen und Nachweise

Ausgangspunkt war Git-Stand `ac03d3f`. Status, Arbeitsdiff und Index waren leer. Geprüft wurden [README](README.md), [Fortschrittsprotokoll](HANDWRITING_FORTSCHRITT.md), [Release](release/rc1/RELEASE.md), [Testprotokoll](release/rc1/TESTS.md), [Play-Unterlagen](release/rc1/play/Console.md), die bisherigen Aufnahmen und die Aufrufe ab `MainActivity.kt`. Die Kürzel Q1 bis Q9 verweisen auf externe Quellen am Ende. Die Probleme in den folgenden Abschnitten sind Beobachtungen an Text, Code und Bildschirm. Jede erwartete Wirkung auf Menschen bleibt eine Hypothese.

Die Kotlin-Dateien der Oberfläche liegen unter [android/app/src/main/java/com/handscript/app/presentation/studio/](android/app/src/main/java/com/handscript/app/presentation/studio/).

### 1 · Erstes Öffnen

- **Vorher** führte „Loslegen“ in [Welcome.kt](android/app/src/main/java/com/handscript/app/presentation/studio/Welcome.kt) zur Eingabe eines Namens und je nach Gerät zur Bestätigung der Gerätesperre. Der direkte Weg stand darunter. „Deine Worte“ ließ offen, ob man in der App tippt.
- **Jetzt** nennt „Deine PDF. Deine Schrift.“ den Gegenstand. Der Satz darunter nennt Eingabe, neue PDF und Schriftprobe. „Ohne Anmeldung starten“ führt zur Übersicht. „Anzeigenamen festlegen“ bleibt freiwillig. Die Illustration nimmt bei wenig Höhe weniger Platz ein.
- **Grund** ist die Gewichtung der beiden Wege in der App. Q4 dokumentiert, wie leicht ein wenig sichtbarer Gastzugang übersehen wird. Die frühere App erlaubte den Einstieg schon ohne Konto.

### 2 · Übersicht und Weg zur Datei

- **Vorher** konnte „PDF erstellen“ in [Home.kt](android/app/src/main/java/com/handscript/app/presentation/studio/Home.kt) sowohl die Einrichtung als auch den Dateidialog öffnen. Die daneben angebotene Profilkarte startete die Einrichtung ohne anschließende Dateiauswahl. Der Unterschied war vor dem Tippen unsichtbar.
- **Jetzt** folgt die Hauptaktion der vorhandenen Profilprüfung. Ohne Profil heißt sie „Handschrift einrichten“, beim begonnenen Profil „Schriftprobe ergänzen“, bei verfügbarer Schrift „Getippte PDF wählen“. Die erste Karte und der erste Button führen über [Studio.kt](android/app/src/main/java/com/handscript/app/presentation/studio/Studio.kt) zum gleichen Ablauf. Bei vorhandenem geeignetem Profil bleibt die Karte der Zugang zur Verwaltung. Auch dort gibt es eine direkte Dateiauswahl. Der Hinweis auf markierbaren Text steht vor dem Dateidialog. Ein englischer Beispieltext ersetzt den deutschen Ersatzsatz in der englischen Karte.
- **Grund** ist der unterschiedliche Navigationszustand `creating`. Q5 stützt Hilfe im Moment der Entscheidung. Bei mehreren Profilen gilt wie bisher auch ein anderes geeignetes Profil. Ein reines Matheprofil kann erst nach dem Einlesen eines Textblatts weitere Buchstaben erfordern.

### 3 · Schriftprobe, Vorlage und Rückweg

- **Vorher** nannten [Profiles.kt](android/app/src/main/java/com/handscript/app/presentation/studio/Profiles.kt) und [Home.kt](android/app/src/main/java/com/handscript/app/presentation/studio/Home.kt) eine Empfehlung und Seitenzahl. Warum eine handgeschriebene PDF nötig ist und welche Datei anschließend gefragt ist, blieb teilweise offen. Die englische Vorlage verwies auf ein bestimmtes Fremdprodukt und ein anderes Blatt.
- **Jetzt** steht der Zweck der Probe über „Vorlage verwenden“ und „Eigene Notizen importieren“. Die Wahl lautet Felder ausfüllen oder vorhandene Zeilen prüfen. Die Anleitung nennt Speichern, externes Ausfüllen und Rückimport. [CompactSheet.kt](android/app/src/main/java/com/handscript/app/document/sample/CompactSheet.kt) beschriftet die erzeugten Blätter einschließlich Titel und Beispiel in der App-Sprache. Feldpositionen und Seitencodes bleiben gleich.
- **Vorher** fehlte beim Speichern einer ausreichenden Probe der Hinweis auf den automatisch folgenden Dateidialog. Bei unvollständiger Vorlage wurden auch für Rechnungen pauschal Buchstaben empfohlen.
- **Jetzt** geben `Studio.kt`, `Profiles.kt` und [NoteReview.kt](android/app/src/main/java/com/handscript/app/presentation/studio/NoteReview.kt) den nächsten Schritt an. Die getippte Datei wird gewählt, eine wartende PDF öffnet sich automatisch oder der Weg führt zurück zur bereits geöffneten Vorschau. Bei unvollständigem Profil werden Fortschritt, passende Zeichengruppe und Ergänzung angeboten. Die Schwellenwerte in [Coverage.kt](android/app/src/main/java/com/handscript/app/handwriting/model/Coverage.kt) sind unverändert. Acht verschiedene brauchbare Buchstaben reichen für ein Textprofil, weitere Zeichen können im konkreten Dokument fehlen.
- **Grund** sind die drei verschiedenen Rückwege im Code und die Verwechslungsgefahr zwischen zwei PDFs. Q5 und der Vorlagenablauf in Q8 geben Orientierung für die Formulierungen.

### 4 · Vorschau und Export

- **Vorher** ließ [Editor.kt](android/app/src/main/java/com/handscript/app/presentation/studio/Editor.kt) je Seite 26 dp Rand. Der allgemeine Schätzhinweis stand unter dem Blatt, einzelne Zeichen erst in den Details. Auf kleinen Displays konnte man bereits speichern, bevor man den Hinweis gesehen hatte.
- **Jetzt** bleiben je 12 dp Rand. Auf einem 320 dp breiten Bildschirm stehen rechnerisch 296 statt 268 dp für das Blatt zur Verfügung. Bis zu acht fehlende oder angenäherte Zeichen stehen direkt beim jeweiligen Hinweis vor dem Blatt. Die Details bleiben ausklappbar. Bei Platzmangel wird auf Schriftgröße und Papier verwiesen. Auch der englische Stilhinweis nennt entfallende Grafiken.
- **Beibehalten** wurden das feste „PDF speichern“, die Bestätigungen für Ersatzschrift und Seiten sowie die Einstellungen unter „Stil ändern“. Q6 begründet die Trennung häufiger und zusätzlicher Aktionen. Bei Warnungen bleibt weniger Höhe für die Seite, damit die nötige Entscheidung sichtbar ist.

### 5 · Fortschrittsdialog beim Import

Der erste Gerätetest `lostGrantReturnsToPicker` scheiterte in `Studio.kt` beim Zugriff auf `work!!`. Zwischen Öffnen und Zeichnen konnte der Import bereits beendet sein. Der Dialog verwendet jetzt denselben vorhandenen Zustand für Titel und Fortschritt. So kann beim Verlust von Dateirechten die vorgesehene Möglichkeit zur Neuauswahl erscheinen. Grundlage ist der Stacktrace des ersten Laufs, keine externe Designempfehlung.

### 6 · Auffindbarkeit und Vertrauen bei Google Play

Die bisherigen [deutschen](release/rc1/play/de/Store.md) und [englischen](release/rc1/play/en/Store.md) Fassungen beschrieben den grundsätzlichen Ablauf bereits korrekt. Der Titel „HANDWRITING“ ließ PDF-Umwandlung, Stifteingabe und Schrifterkennung gleichermaßen offen. Im Deutschen konnte „getippte Vorlage“ mit der Schreibvorlage verwechselt werden. Die ersten beiden Bilder zeigten die Einrichtung, das Ergebnis folgte als drittes Bild.

Der neue Entwurf [release/play/de/Store.md](release/play/de/Store.md) und [release/play/en/Store.md](release/play/en/Store.md) verbindet den Namen mit „PDF umwandeln“ bzw. „PDF Converter“. Die Kurztexte sprechen Lernende an. Die getrennten Abschnitte erklären Stil und Inhalt. Es gibt keine Aussage zu Suchvolumen oder Ranking. Q1 bis Q3 begründen knappe, zutreffende Texte und lokalisierte App-Aufnahmen. Die Entscheidung für das Lernblatt und die Reihenfolge ist eine Hypothese.

Die [neue Bildfolge mit Beschreibungstexten](release/play/README.md) zeigt Ergebnis, Auswahl der Schriftprobe, Vorlage, Übersicht mit fertiger Schrift und Stil. Die Übersicht ersetzt eine zweite fast identische Vorschau. Die Bilder sind echte Emulatoraufnahmen des geänderten Debug-Codes mit synthetischen Beispielen. Das erste Bild zeigt die Vorschau kurz vor dem Speichern. Es wurden keine zusätzlichen Werbetexte in die Bilder eingebaut.

| Prüfung nach Entfernen der Markdown-Formatierung | Deutsch | Englisch | Grundlage |
|---|---:|---:|---|
| Titel | 27 | 27 | maximal 30 Zeichen, Q1 |
| Kurztext | 77 | 71 | maximal 80 Zeichen, Q1 |
| Beschreibung | 1.799 | 1.587 | maximal 4.000 Zeichen, Q1 |
| Smartphone-Bilder | 5 | 5 | 2 bis 8, Q2 |

Alle zehn Dateien sind RGB-PNGs ohne Alpha mit 1080 × 1920 Pixeln, jeweils unter 8 MB. Der Vergleich mit den Originalaufnahmen ergab unveränderte RGB-Pixel. Die Anzahl und Auflösung erfüllen auch die Bildkriterien für bestimmte Empfehlungsformate in Q2. Das ist keine Zusage einer Platzierung.

**Release-Abgleich.** [Gradle](android/app/build.gradle.kts), [RC-Manifest](release/rc1/reports/manifest.xml) und das neu zusammengeführte Release-Manifest stimmen für `HW_OCR=true` und `HW_AUTH=false` überein. Die App fordert nur ihre eigene Signaturberechtigung an. Es gibt kein Internetrecht und keinen aktiven Online-Kontoweg. Die getestete Umwandlung mit lokalen Dateien lief im Flugmodus ohne Anmeldung. Die Aussage gilt für diese Variante. Ein externer Dateianbieter kann synchronisieren, die [Datenschutzhinweise](android/app/src/main/assets/privacy-de.txt) nennen mögliche technische SDK-Daten. Ein Netzwerkmitschnitt oder eine abschließende Datensicherheitsprüfung erfolgte nicht.

Der [RC 1](release/rc1/RELEASE.md) ist ein historischer Prüfstand mit festen Prüfsummen. Sein AAB ist unverändert und enthält diese Änderungen nicht. Der neue Entwurf liegt deshalb getrennt in `release/play/`. [README.md](README.md) verweist darauf und beschreibt die neuen Schaltflächen. [PILOT.md](PILOT.md) ordnet beide Fassungen ein, damit der Test nach dem freien ersten Versuch mit den richtigen Bezeichnungen fortgesetzt werden kann. Kein neuer Release, kein Upload, keine Werbung und keine Änderungen an Preisen, Bezahlschranken, Tracking oder Umwandlungslogik.

## Tatsächlich ausgeführte Prüfungen

Windows, JDK 21, Test-AVD Medium_Phone mit Android API 37 im Flugmodus, 1080 × 1920 Pixel. Regulär 440 dpi, für die kleine Darstellung 540 dpi mit 130 % Systemschrift, entsprechend 320 dp Breite. Die Gerätesprache der Dateidialoge blieb Englisch. Die App-Sprache wurde über Android gewechselt. Alle ADB-Aktionen waren auf den separaten Emulator beschränkt.

| Änderung | Beobachtung im Emulator |
|---|---|
| 1 und 2 · Einstieg | Mit frischen App-Daten auf Deutsch und Englisch gestartet. Die Hauptaktion führt ohne Namenseingabe zur Übersicht. „Handschrift einrichten“ öffnete beide Importwege. Auch ein Tipp auf die leere Karte führte zur Einrichtung. Mit fertiger Schrift öffneten Übersicht und Profilverwaltung die Dateiauswahl. Nach der Sichtprüfung wurde die Ergänzung im fertigen Profil optisch zurückgestuft. Auf Englisch anschließend eine blaue Hauptaktion und eine weiße Nebenaktion gesehen. |
| 3 · Vorlage | [Demo.pdf](verification/Demo.pdf) über den Systemdialog eingelesen. In beiden Sprachen nach dem Profilspeichern die automatische Dateiauswahl gesehen. [Einzelprobe.pdf](release/rc1/pdf/Einzelprobe.pdf) ergab im ersten Durchlauf „1 von 8 Buchstaben erkannt“ und die direkte Ergänzungsaktion. Das Vorschaubild der englischen Vorlage zeigte „My handwriting“. `CompactTest.v2RoundTrip` erzeugt und liest leere sowie synthetisch ausgefüllte Formulare. |
| 3 · Notizen | Der Notizimport akzeptierte beim ersten Versuch auch ein versehentlich gewähltes Formular als freie Seite. Zurückgegangen und [Mitschrift-Demo.pdf](verification/Mitschrift-Demo.pdf) gewählt. Den OCR-Vorschlag „Ioh sehreibe“ in „Ich schreibe“ korrigiert, Einzelzeichen geprüft und übernommen. Danach stand dort „7 von 8 Buchstaben erkannt“. Das erklärt, warum die Texte von Vorschlägen und Prüfung sprechen. |
| 3 und 5 · Rückkehr | Ein per ADB geteiltes Dokument ohne nutzbares Leserecht führte zum Dialog „Andere PDF wählen“. Darüber [Lernblatt.pdf](release/rc1/pdf/Lernblatt.pdf) gewählt. Die App zeigte „Deine PDF wartet“. Nach erzwungenem Prozessende und Neustart waren die PDF und der Stand 7 von 8 noch vorhanden. Durch eine temporäre Teilprobe mit den ersten beiden Buchstabenreihen von Demo.pdf ergänzt. „Der Mond“ öffnete automatisch ohne erneute Auswahl. Eine direkte Freigabe mit gültigem Zugriff wurde in diesem Lauf nicht nachgewiesen. |
| 4 · Vorschau | Die Teilprobe löste Hinweise zu fehlenden und angenäherten Zeichen aus. Speichern war zunächst deaktiviert. Aus der Vorschau heraus Demo.pdf ergänzt. Die App kehrte zu „Der Mond“ zurück und erlaubte das Speichern. Beim Scrollen auf dem kleinen Display blieben „Stil ändern“ und „PDF speichern“ erreichbar. Die längeren Optionen und die Seite erforderten Scrollen. |
| 4 und 6 · Export | Mit [Lernblatt.pdf](release/rc1/pdf/Lernblatt.pdf) und [Worksheet.pdf](release/rc1/pdf/Worksheet.pdf) jeweils „Stil ändern“ geöffnet, Blau gewählt und über Android gespeichert. Dritter Export nach der Ergänzung in Schwarz. „PDF gespeichert“ bzw. „PDF saved“ gesehen. Alle drei Dateien mit PyMuPDF geöffnet, gerendert und betrachtet. Je eine Seite mit 470 × 558 pt, sichtbarer Mondgrafik und Text in der gewählten Tinte. 181, 155 und 181 Bildplatzierungen, keine extrahierbare Textschicht. Die Zahlen beschreiben die Beispieldateien und messen keine Schriftqualität. |

**Abschließende Sichtprüfung.** Bei der ersten Fassung folgte hinter der gekürzten Liste fehlender Zeichen ein zusätzlicher Punkt. Im letzten Build stehen die Zeichen in Klammern, die Handlung in einer eigenen Zeile. Mit einer neuen Teilprobe und demselben Lernblatt auf [Deutsch](verification/marketing/320-de.png) und [Englisch](verification/marketing/320-en.png) bei 320 dp und 130 % geprüft. Die Hinweise sind lesbar. Wenn beide erscheinen, ist zunächst nur der obere Rand des Blattes sichtbar. Nach dem Scrollen bleibt die Speicheraktion am unteren Rand. Ein vierter Export mit ausdrücklich zugelassener Ersatzschrift gelang auf Englisch. PyMuPDF zeigte eine Seite mit 470 × 558 pt und 159 Bildplatzierungen. Die Ersatzzeichen waren als Text extrahierbar und besonders bei Großbuchstaben deutlich zu erkennen. [Zustand nach dem Neustart](verification/marketing/Rueckkehr.png).

**Automatisierung.** Im Ordner `android` ausgeführt mit `-PHW_OCR=true -PHW_AUTH=false`. Der [Navigationstest](android/app/src/androidTest/java/com/handscript/app/SmokeNavigationTest.kt) folgt den neuen Beschriftungen, prüft das Fehlen der Dateiauswahl vor der Einrichtung und den Hinweis auf die spätere getippte PDF.

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug assembleDebugAndroidTest processReleaseMainManifest lintDebug --offline -PHW_OCR=true -PHW_AUTH=false --continue --max-workers=3
```

Debug-Build erfolgreich. Die XML-Berichte weisen 168 bestandene JVM-Tests ohne Auslassungen aus. Lint meldet 0 Fehler und 49 Warnungen. Debug- und Test-APK gezielt im Test-AVD installiert, danach `adb -s emulator-5580 shell am instrument -w com.handscript.app.debug.test/androidx.test.runner.AndroidJUnitRunner`. Erst 28 von 29, nach der Dialogkorrektur 29 von 29, im letzten Build erneut 29 von 29. Auf dem letzten Stand zusätzlich die deutsche Navigation und die Vorlagentests separat wiederholt, 5 von 5 bestanden. Die vollständigen manuellen Durchläufe und Aufnahmen erfolgten während der Überarbeitung. Die letzte Änderung am Warntext wurde separat mit der Teilprobe geprüft. Git-Diff auf Leerraumfehler geprüft.

**Grenzen.** Synthetische Eingaben, ein Emulator, kein Test mit echten Personen, Stift oder externer Schreib-App. Keine neue Abnahme auf einem physischen Gerät, kein vollständiger TalkBack-Test. Der Aufwand für das Ausfüllen der Vorlage wurde nicht gemessen. Keine Store-Daten und kein Vergleich realer Abschlussraten.

## Quellen

Alle folgenden Quellen wurden am **20.12.2026** abgerufen. Q1 bis Q3 sind offizielle Play-Unterlagen. Q4 bis Q6 liefern übertragbare Beobachtungen und Gestaltungsempfehlungen, keine Testergebnisse für HANDWRITING. Q7 bis Q9 sind Selbstauskünfte der Anbieter.

| Nr. | Titel und URL | Herausgeber | Konkreter Befund und Verwendung |
|---|---|---|---|
| Q1 | [Create and set up your app](https://support.google.com/googleplay/android-developer/answer/9859152?hl=en) | Google, Play Console Help | 30 Zeichen für den Namen, 80 für die Kurzbeschreibung und 4.000 für den Volltext. Die drei Felder je Sprache getrennt geprüft. |
| Q2 | [Add preview assets to showcase your app](https://support.google.com/googleplay/android-developer/answer/9866151?hl=en) | Google, Play Console Help | Kurzer Kernnutzen und aktuelle Bedienoberfläche. Zwei bis acht Telefonbilder, JPEG oder 24-Bit-PNG ohne Alpha. Für bestimmte Empfehlungsformate mindestens vier App-Bilder mit mindestens 1080 × 1920 im Hochformat. Fünf echte Aufnahmen pro Sprache gewählt. |
| Q3 | [Metadata](https://support.google.com/googleplay/android-developer/answer/9898842?hl=en) | Google, Play Console Help | Titel und Texte müssen die Funktion zutreffend beschreiben. Unpassende Suchbegriffe, Rankings und Werbeversprechen vermeiden. Der Titel benennt die PDF-Aufgabe. |
| Q4 | [Login Walls Stop Users in Their Tracks](https://www.nngroup.com/articles/login-walls/) | Nielsen Norman Group | Beispiele aus mobilen Apps zeigen, wie Nutzer wenig sichtbare Zugänge ohne Anmeldung übersehen können. Direkter Start als Hauptaktion. |
| Q5 | [Onboarding Tutorials vs. Contextual Help](https://www.nngroup.com/articles/onboarding-tutorials/) | Nielsen Norman Group | Einführungen werden häufig übersprungen oder vergessen. Den nächsten Dateischritt bei der Probe und beim Speichern erklären. |
| Q6 | [Progressive Disclosure](https://www.nngroup.com/articles/progressive-disclosure/) | Nielsen Norman Group | Weniger häufig benötigte Optionen können auf einer zweiten Ansicht bleiben. „Stil ändern“ und Details beibehalten, blockierende Probleme direkt zeigen. |
| Q7 | [PDF to Handwriting Converter: PDF and Word to Handwritten Notes](https://handtextai.com/blog/pdf-to-handwriting) | HandtextAI | Der Anbieter beschreibt den Neusatz auf gewähltem Papier mit veränderten Seitenumbrüchen. Für HANDWRITING das Originalformat im ersten Bild demonstrieren. |
| Q8 | [How to create your first font](https://www.calligraphr.com/en/docs/tutorial1/) | Calligraphr | Vorlage herunterladen, ausfüllen, wieder einlesen und eine Schrift erzeugen. Das Zwischenprodukt klar vom gewünschten PDF-Ergebnis trennen. |
| Q9 | [Goodnotes for Students: Learn Smarter](https://www.goodnotes.com/learning/students) | Goodnotes | Stiftnotizen und PDF-Anmerkungen sind konkrete Lernanwendungen. Anschluss an vorhandene Notizen ist plausibel. Das Interesse an automatischer Umwandlung bleibt offen. |

## Offene Hypothesen

- Studierende mit wiederkehrenden Text-PDFs sehen genug Nutzen im persönlichen Stil, um die Einrichtung einmal zu durchlaufen. Für eine Einzeldatei könnte der Aufwand zu groß sein.
- Ein Ergebnisbild an erster Stelle und die getrennten Begriffe für Schriftprobe und Inhalt machen das Angebot verständlicher. Das ist keine Prognose zur Installationsrate.
- Die zustandsabhängige Hauptaktion und der angekündigte Rückweg verringern falsche Dateiwahlen. Ob der sichtbare Unterschied bei Ersatzschrift akzeptabel ist, bleibt offen.

## Drei priorisierte Tests mit Menschen

1. **Verständnis vor dem ersten Tippen.** Studierenden und erwachsenen Lernenden zunächst nur den Store-Ausschnitt, anschließend den Startbildschirm zeigen. „Was kannst du damit machen und was hast du am Ende?“ Antworten wörtlich festhalten. Auf Verwechslungen mit PDF-Kommentaren, Texterkennung und dem Erstellen einer Schriftdatei achten.
2. **Dateien und Rückweg.** Eine handgeschriebene Mitschrift, eine ausgefüllte Vorlage und ein getipptes Lernblatt mit neutralen Dateinamen anbieten. „Erstelle aus dem Lernblatt eine PDF in deiner Schrift.“ Bei einem Teil der Versuche mit bereits gewähltem Lernblatt beginnen. Erste Dateiwahl, Rücksprünge, erneute Auswahl und Hilfe dokumentieren.
3. **Erstes Speichern und Wiedererkennen.** Ohne Hilfestellung eine eigene, unkritische Probe einrichten, das Ergebnis speichern und außerhalb der App öffnen lassen. Abschluss ohne Hilfe, Zeit bis zum Öffnen und erste Blockade festhalten. Dann mit einem zurückgehaltenen handgeschriebenen Satz vergleichen lassen. Nach auffälligen Buchstaben und der Bereitschaft fragen, ein zweites Lernblatt umzuwandeln.
